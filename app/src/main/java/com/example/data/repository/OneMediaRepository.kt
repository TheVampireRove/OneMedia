package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.OneMediaDatabase
import com.example.data.model.LinkedFolderEntity
import com.example.data.model.LocalVideoEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistSummary
import com.example.data.model.PlaylistVideoCrossRef
import com.example.data.model.VideoBookmarkEntity
import com.example.data.scanner.LocalVideoScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class OneMediaRepository(context: Context) {
    private val db = OneMediaDatabase.getInstance(context)
    private val dao = db.dao()
    private val scanner = LocalVideoScanner(context)

    val allVideos: Flow<List<LocalVideoEntity>> = dao.observeAllVideos()
    val favoriteVideos: Flow<List<LocalVideoEntity>> = dao.observeFavoriteVideos()
    val recentlyWatched: Flow<List<LocalVideoEntity>> = dao.observeRecentlyWatched()
    val linkedFolders: Flow<List<LinkedFolderEntity>> = dao.observeLinkedFolders()

    val playlistsWithVideos: Flow<List<PlaylistSummary>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistRefs(),
        dao.observeAllVideos()
    ) { playlists, refs, videos ->
        val videoMap = videos.associateBy { it.uri }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { playlist ->
            val playlistVideos = refsByPlaylist[playlist.id]
                .orEmpty()
                .mapNotNull { videoMap[it.videoUri] }
            PlaylistSummary(playlist = playlist, videos = playlistVideos)
        }
    }

    fun observeVideo(uri: String): Flow<LocalVideoEntity?> = dao.observeVideoByUri(uri)

    fun observeBookmarks(videoUri: String): Flow<List<VideoBookmarkEntity>> =
        dao.observeBookmarksForVideo(videoUri)

    suspend fun importPickedVideos(
        uris: List<Uri>,
        folderLabel: String = "Picked Videos"
    ): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val existingMap = dao.observeAllVideos().first().associateBy { it.uri }
        val extracted = mutableListOf<LocalVideoEntity>()
        for (uri in uris) {
            scanner.takePersistableReadPermission(uri)
            val entity = scanner.extractSingleVideo(
                uri = uri,
                folderName = folderLabel,
                folderUri = null,
                existing = existingMap[uri.toString()]
            )
            if (entity != null) {
                extracted.add(entity)
            }
        }
        if (extracted.isNotEmpty()) {
            dao.upsertVideos(extracted)
        }
        extracted.size
    }

    suspend fun linkAndScanFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        scanner.takePersistableReadPermission(treeUri)
        val displayName = scanner.getFolderDisplayName(treeUri)
        val now = System.currentTimeMillis()
        dao.upsertLinkedFolder(
            LinkedFolderEntity(
                treeUri = treeUri.toString(),
                displayName = displayName,
                addedAtMs = now,
                lastScannedAtMs = now
            )
        )
        rescanSingleFolder(treeUri)
    }

    suspend fun scanAccessibleDownloads(): Int = withContext(Dispatchers.IO) {
        val existingMap = dao.getAllVideosSnapshot().associateBy { it.uri }
        val discovered = scanner.scanAccessibleDownloadsMediaStore(existingMap)
        if (discovered.isNotEmpty()) {
            dao.upsertVideos(discovered)
        }
        discovered.size
    }

    suspend fun purgeInvalidVideos() = withContext(Dispatchers.IO) {
        dao.deleteInvalidVideos()
    }

    /**
     * Full automatic sync: purges invalid entries, syncs all MediaStore local videos (including
     * the entire system Downloads folder when permission is granted), removes deleted MediaStore
     * files, deduplicates overlapping SAF-linked copies, and refreshes all linked SAF folders.
     */
    suspend fun syncAllLocalVideos(hasMediaPermission: Boolean): Int = withContext(Dispatchers.IO) {
        dao.deleteInvalidVideos()
        val existingList = dao.getAllVideosSnapshot()
        val existingByUri = existingList.associateBy { it.uri }
        var total = 0

        if (hasMediaPermission) {
            val deviceVideos = scanner.scanAllDeviceMediaStoreVideos(existingByUri)
            val discoveredUris = deviceVideos.map { it.uri }.toSet()
            val previousMediaStoreUris = dao.getMediaStoreVideoUris()
            val staleMediaUris = previousMediaStoreUris.filterNot { it in discoveredUris }
            if (staleMediaUris.isNotEmpty()) {
                dao.deleteVideosByUris(staleMediaUris)
            }
            if (deviceVideos.isNotEmpty()) {
                dao.upsertVideos(deviceVideos)
            }

            // Remove duplicate SAF/picked entries that match a freshly indexed MediaStore video
            val mediaSignatures = deviceVideos.map {
                "${it.folderName.lowercase()}|${it.fileName.lowercase()}|${it.sizeBytes}"
            }.toSet()
            val duplicateSafUris = existingList
                .filter { !it.uri.startsWith("content://media/") }
                .filter {
                    val sig = "${it.folderName.lowercase()}|${it.fileName.lowercase()}|${it.sizeBytes}"
                    sig in mediaSignatures
                }
                .map { it.uri }
            if (duplicateSafUris.isNotEmpty()) {
                dao.deleteVideosByUris(duplicateSafUris)
            }
            total += deviceVideos.size
        } else {
            total += scanAccessibleDownloads()
        }

        val folders = dao.getLinkedFolders()
        val refreshedByUri = dao.getAllVideosSnapshot().associateBy { it.uri }
        val mediaSignaturesAfter = refreshedByUri.values
            .filter { it.uri.startsWith("content://media/") }
            .map { "${it.folderName.lowercase()}|${it.fileName.lowercase()}|${it.sizeBytes}" }
            .toSet()

        for (folder in folders) {
            total += rescanSingleFolder(Uri.parse(folder.treeUri), mediaSignaturesAfter)
        }
        total
    }

    suspend fun rescanAllLinkedFolders(hasMediaPermission: Boolean = false): Int =
        syncAllLocalVideos(hasMediaPermission)

    private suspend fun rescanSingleFolder(
        treeUri: Uri,
        existingMediaStoreSignatures: Set<String> = emptySet()
    ): Int {
        val treeUriString = treeUri.toString()
        val existingMap = dao.getAllVideosSnapshot().associateBy { it.uri }
        val scanned = scanner.scanFolderTree(treeUri, existingMap).filterNot { item ->
            val sig = "${item.folderName.lowercase()}|${item.fileName.lowercase()}|${item.sizeBytes}"
            sig in existingMediaStoreSignatures
        }
        val scannedUris = scanned.map { it.uri }.toSet()
        val previouslyInFolder = dao.getVideoUrisByFolderUri(treeUriString)
        val staleUris = previouslyInFolder.filterNot { it in scannedUris }
        if (staleUris.isNotEmpty()) {
            dao.deleteVideosByUris(staleUris)
        }
        if (scanned.isNotEmpty()) {
            dao.upsertVideos(scanned)
        }
        dao.upsertLinkedFolder(
            LinkedFolderEntity(
                treeUri = treeUriString,
                displayName = scanner.getFolderDisplayName(treeUri),
                lastScannedAtMs = System.currentTimeMillis()
            )
        )
        return scanned.size
    }

    suspend fun unlinkFolder(treeUri: String) = withContext(Dispatchers.IO) {
        dao.deleteVideosByFolderUri(treeUri)
        dao.deleteLinkedFolder(treeUri)
    }

    suspend fun removeVideos(uris: List<String>) = withContext(Dispatchers.IO) {
        if (uris.isNotEmpty()) dao.deleteVideosByUris(uris)
    }

    suspend fun toggleFavorite(uri: String) = withContext(Dispatchers.IO) {
        val current = dao.getVideoByUri(uri) ?: return@withContext
        dao.setFavorite(uri, !current.isFavorite)
    }

    suspend fun setFavoritesBatch(uris: List<String>, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (uris.isNotEmpty()) dao.setFavoritesBatch(uris, isFavorite)
    }

    suspend fun savePlaybackProgress(
        uri: String,
        positionMs: Long,
        incrementPlayCount: Boolean = false
    ) = withContext(Dispatchers.IO) {
        dao.updatePlaybackProgress(
            uri = uri,
            positionMs = positionMs.coerceAtLeast(0L),
            playedAtMs = System.currentTimeMillis(),
            incrementPlayCount = if (incrementPlayCount) 1 else 0
        )
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long = withContext(Dispatchers.IO) {
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim()
            )
        )
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistRefs(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addVideosToPlaylist(playlistId: Long, videoUris: List<String>) = withContext(Dispatchers.IO) {
        if (videoUris.isEmpty()) return@withContext
        dao.insertPlaylistRefs(
            videoUris.map { PlaylistVideoCrossRef(playlistId = playlistId, videoUri = it) }
        )
    }

    suspend fun removeVideoFromPlaylist(playlistId: Long, videoUri: String) = withContext(Dispatchers.IO) {
        dao.removeVideoFromPlaylist(playlistId, videoUri)
    }

    suspend fun addBookmark(videoUri: String, positionMs: Long, label: String) = withContext(Dispatchers.IO) {
        dao.insertBookmark(
            VideoBookmarkEntity(
                videoUri = videoUri,
                positionMs = positionMs,
                label = label.ifBlank { "Moment" }
            )
        )
    }

    suspend fun deleteBookmark(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(id)
    }
}
