package com.example.data.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.LocalVideoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class LocalVideoScanner(private val context: Context) {

    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "3gpp", "ts", "mts", "m2ts", "flv", "wmv", "ogv", "mpg", "mpeg"
    )

    private fun isHiddenOrTempFile(name: String?): Boolean {
        val trimmed = name?.trim().orEmpty()
        return trimmed.isEmpty() || trimmed.startsWith(".")
    }

    fun takePersistableReadPermission(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun getFolderDisplayName(treeUri: Uri): String {
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val rawName = doc?.name?.takeIf { it.isNotBlank() }
        if (rawName != null) {
            return if (rawName.equals("Download", ignoreCase = true)) "Downloads" else rawName
        }

        val decoded = Uri.decode(treeUri.lastPathSegment ?: "Videos")
        val resolved = decoded.substringAfterLast('/').substringAfterLast(':').ifBlank { "Local Folder" }
        return if (resolved.equals("Download", ignoreCase = true)) "Downloads" else resolved
    }

    fun inferFolderLabel(uri: Uri, fallback: String): String {
        val authority = uri.authority.orEmpty().lowercase(Locale.US)
        val decoded = Uri.decode(uri.toString()).lowercase(Locale.US)
        if (authority.contains("downloads") ||
            decoded.contains("/download/") ||
            decoded.contains(":download/") ||
            decoded.contains(":downloads/")
        ) {
            return "Downloads"
        }
        return fallback
    }

    suspend fun scanFolderTree(
        treeUri: Uri,
        existingByUri: Map<String, LocalVideoEntity>
    ): List<LocalVideoEntity> = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
        val rootFolderName = getFolderDisplayName(treeUri)
        val results = mutableListOf<LocalVideoEntity>()
        traverseFolder(
            directory = rootDoc,
            currentFolderName = rootFolderName,
            rootTreeUriString = treeUri.toString(),
            existingByUri = existingByUri,
            out = results,
            depth = 0
        )
        results
    }

    /**
     * Scans ALL accessible local video files from Android's MediaStore (including the entire
     * system Download/ folder and every device video album such as Camera, Movies, Screen Recordings).
     * Automatically skips trashed, pending, hidden dot-files, and zero-byte entries.
     */
    suspend fun scanAllDeviceMediaStoreVideos(
        existingByUri: Map<String, LocalVideoEntity>
    ): List<LocalVideoEntity> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<String, LocalVideoEntity>()
        val resolver = context.contentResolver

        runCatching {
            val cols = mutableListOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cols.add(MediaStore.Video.Media.RELATIVE_PATH)
                cols.add(MediaStore.Video.Media.IS_PENDING)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cols.add(MediaStore.Video.Media.IS_TRASHED)
            }

            val selectionParts = mutableListOf("${MediaStore.Video.Media.SIZE} > 0")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                selectionParts.add("${MediaStore.Video.Media.IS_PENDING} = 0")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                selectionParts.add("${MediaStore.Video.Media.IS_TRASHED} = 0")
            }

            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                cols.toTypedArray(),
                selectionParts.joinToString(" AND "),
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val modCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val addedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val wCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    if (isHiddenOrTempFile(rawName)) continue
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    if (size <= 0L) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val uriStr = contentUri.toString()

                    val bucketRaw = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val folderLabel = resolveMediaStoreFolderName(bucketRaw, relPath)

                    val modSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                    val addedSec = if (addedCol >= 0) cursor.getLong(addedCol) else 0L
                    val dateMs = when {
                        modSec > 0L -> modSec * 1000L
                        addedSec > 0L -> addedSec * 1000L
                        else -> System.currentTimeMillis()
                    }
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/mp4" else "video/mp4"
                    val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val width = if (wCol >= 0) cursor.getInt(wCol).coerceAtLeast(0) else 0
                    val height = if (hCol >= 0) cursor.getInt(hCol).coerceAtLeast(0) else 0
                    val existing = existingByUri[uriStr]

                    val cleanName = rawName!!.trim()
                    if (existing != null && existing.sizeBytes == size && existing.durationMs > 0L) {
                        results[uriStr] = existing.copy(
                            folderName = folderLabel,
                            dateAddedMs = dateMs,
                            width = if (width > 0) width else existing.width,
                            height = if (height > 0) height else existing.height
                        )
                    } else {
                        results[uriStr] = LocalVideoEntity(
                            uri = uriStr,
                            title = cleanName.substringBeforeLast('.').ifBlank { cleanName },
                            fileName = cleanName,
                            folderName = folderLabel,
                            folderUri = null,
                            durationMs = duration,
                            sizeBytes = size,
                            dateAddedMs = dateMs,
                            width = width,
                            height = height,
                            mimeType = if (mime.lowercase(Locale.US).startsWith("video/")) mime else "video/mp4",
                            bitrate = existing?.bitrate ?: 0L,
                            frameRate = existing?.frameRate ?: 0f,
                            isFavorite = existing?.isFavorite ?: false,
                            lastPlayedPositionMs = existing?.lastPlayedPositionMs ?: 0L,
                            lastPlayedAtMs = existing?.lastPlayedAtMs ?: 0L,
                            playCount = existing?.playCount ?: 0
                        )
                    }
                }
            }
        }

        // Also include any Downloads provider videos (e.g. .mkv/.webm stored in MediaStore.Downloads)
        val downloadsExtras = scanAccessibleDownloadsMediaStore(existingByUri)
        val seenKeys = results.values.map {
            "${it.folderName.lowercase(Locale.US)}|${it.fileName.lowercase(Locale.US)}|${it.sizeBytes}"
        }.toMutableSet()
        for (extra in downloadsExtras) {
            val key = "${extra.folderName.lowercase(Locale.US)}|${extra.fileName.lowercase(Locale.US)}|${extra.sizeBytes}"
            if (!results.containsKey(extra.uri) && seenKeys.add(key)) {
                results[extra.uri] = extra
            }
        }

        results.values.toList()
    }

    private fun resolveMediaStoreFolderName(bucket: String?, relativePath: String?): String {
        val cleanBucket = bucket?.trim().orEmpty()
        val cleanPath = relativePath?.trim().orEmpty().trimEnd('/')
        if (cleanBucket.equals("Download", ignoreCase = true) ||
            cleanPath.equals("Download", ignoreCase = true) ||
            cleanPath.equals("Downloads", ignoreCase = true)
        ) {
            return "Downloads"
        }
        if (cleanBucket.isNotBlank() && !cleanBucket.startsWith(".")) {
            return cleanBucket
        }
        val pathSegment = cleanPath.substringAfterLast('/')
        if (pathSegment.isNotBlank() && !pathSegment.startsWith(".")) {
            return if (pathSegment.equals("Download", ignoreCase = true)) "Downloads" else pathSegment
        }
        return "Videos"
    }

    /**
     * Queries MediaStore.Downloads (API 29+) and MediaStore.Video for any local video files in
     * the system Downloads directory that are accessible without requiring broad storage permissions.
     */
    suspend fun scanAccessibleDownloadsMediaStore(
        existingByUri: Map<String, LocalVideoEntity>
    ): List<LocalVideoEntity> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<String, LocalVideoEntity>()
        val resolver = context.contentResolver

        // 1. MediaStore.Downloads (Android 10+ / API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.SIZE,
                    MediaStore.Downloads.DATE_MODIFIED,
                    MediaStore.Downloads.MIME_TYPE
                )
                resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Downloads.SIZE)
                    val dateCol = cursor.getColumnIndex(MediaStore.Downloads.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Downloads.MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                        if (isHiddenOrTempFile(name)) continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                        val ext = name?.substringAfterLast('.', "")?.lowercase(Locale.US).orEmpty()
                        val isVideo = (mime?.lowercase(Locale.US)?.startsWith("video/") == true) ||
                            ext in videoExtensions
                        if (!isVideo) continue

                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            id
                        )
                        val uriStr = contentUri.toString()
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        if (size <= 0L) continue
                        val modSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        val modMs = if (modSec > 0L) modSec * 1000L else System.currentTimeMillis()
                        val existing = existingByUri[uriStr]
                        if (existing != null && existing.sizeBytes == size && existing.sizeBytes > 0L && existing.durationMs > 0L) {
                            results[uriStr] = existing.copy(folderName = "Downloads")
                        } else {
                            extractVideoEntity(
                                uri = contentUri,
                                fallbackFileName = name,
                                fallbackSize = size,
                                fallbackDateMs = modMs,
                                fallbackMime = mime,
                                folderName = "Downloads",
                                folderUri = null,
                                existing = existing
                            )?.let { results[uriStr] = it }
                        }
                    }
                }
            }
        }

        // 2. MediaStore.Video.Media filtered to Download/ relative path (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val projection = arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.SIZE,
                    MediaStore.Video.Media.DATE_MODIFIED,
                    MediaStore.Video.Media.MIME_TYPE,
                    MediaStore.Video.Media.DURATION,
                    MediaStore.Video.Media.WIDTH,
                    MediaStore.Video.Media.HEIGHT
                )
                val selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
                val selectionArgs = arrayOf("Download%")
                resolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                    val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                    val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                    val wCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                    val hCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        val uriStr = contentUri.toString()
                        if (results.containsKey(uriStr)) continue

                        val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                        if (isHiddenOrTempFile(name)) continue
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                        if (size <= 0L) continue
                        val modSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                        val modMs = if (modSec > 0L) modSec * 1000L else System.currentTimeMillis()
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/mp4" else "video/mp4"
                        val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                        val width = if (wCol >= 0) cursor.getInt(wCol).coerceAtLeast(0) else 0
                        val height = if (hCol >= 0) cursor.getInt(hCol).coerceAtLeast(0) else 0
                        val existing = existingByUri[uriStr]

                        if (existing != null && existing.sizeBytes == size && existing.sizeBytes > 0L && existing.durationMs > 0L) {
                            results[uriStr] = existing.copy(folderName = "Downloads")
                        } else if (duration > 0L && size > 0L) {
                            val cleanName = name?.takeIf { it.isNotBlank() } ?: "Local Video"
                            results[uriStr] = LocalVideoEntity(
                                uri = uriStr,
                                title = cleanName.substringBeforeLast('.').ifBlank { cleanName },
                                fileName = cleanName,
                                folderName = "Downloads",
                                folderUri = null,
                                durationMs = duration,
                                sizeBytes = size,
                                dateAddedMs = modMs,
                                width = width,
                                height = height,
                                mimeType = mime,
                                bitrate = existing?.bitrate ?: 0L,
                                frameRate = existing?.frameRate ?: 0f,
                                isFavorite = existing?.isFavorite ?: false,
                                lastPlayedPositionMs = existing?.lastPlayedPositionMs ?: 0L,
                                lastPlayedAtMs = existing?.lastPlayedAtMs ?: 0L,
                                playCount = existing?.playCount ?: 0
                            )
                        } else {
                            extractVideoEntity(
                                uri = contentUri,
                                fallbackFileName = name,
                                fallbackSize = size,
                                fallbackDateMs = modMs,
                                fallbackMime = mime,
                                folderName = "Downloads",
                                folderUri = null,
                                existing = existing
                            )?.let { results[uriStr] = it }
                        }
                    }
                }
            }
        }

        results.values.toList()
    }

    private fun traverseFolder(
        directory: DocumentFile,
        currentFolderName: String,
        rootTreeUriString: String,
        existingByUri: Map<String, LocalVideoEntity>,
        out: MutableList<LocalVideoEntity>,
        depth: Int
    ) {
        if (depth > 5) return
        val children = runCatching { directory.listFiles() }.getOrElse { emptyArray() }
        for (child in children) {
            if (child.isDirectory) {
                val subName = child.name?.takeIf { it.isNotBlank() && !it.startsWith(".") } ?: continue
                traverseFolder(
                    directory = child,
                    currentFolderName = if (subName.equals("Download", ignoreCase = true)) "Downloads" else subName,
                    rootTreeUriString = rootTreeUriString,
                    existingByUri = existingByUri,
                    out = out,
                    depth = depth + 1
                )
            } else if (child.isFile && isLocalVideoDocument(child)) {
                val childName = child.name
                if (isHiddenOrTempFile(childName)) continue
                val fileSize = child.length().coerceAtLeast(0L)
                if (fileSize <= 0L) continue
                val uriStr = child.uri.toString()
                val existing = existingByUri[uriStr]
                val lastModified = child.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
                if (existing != null && existing.sizeBytes == fileSize && existing.durationMs > 0L) {
                    out.add(existing.copy(folderName = currentFolderName, folderUri = rootTreeUriString))
                } else {
                    extractVideoEntity(
                        uri = child.uri,
                        fallbackFileName = childName ?: "Video",
                        fallbackSize = fileSize,
                        fallbackDateMs = lastModified,
                        fallbackMime = child.type,
                        folderName = currentFolderName,
                        folderUri = rootTreeUriString,
                        existing = existing
                    )?.let(out::add)
                }
            }
        }
    }

    suspend fun extractSingleVideo(
        uri: Uri,
        folderName: String = "Picked Videos",
        folderUri: String? = null,
        existing: LocalVideoEntity? = null
    ): LocalVideoEntity? = withContext(Dispatchers.IO) {
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != ContentResolver.SCHEME_CONTENT && scheme != ContentResolver.SCHEME_FILE) {
            return@withContext null
        }
        val resolvedFolder = inferFolderLabel(uri, folderName)
        extractVideoEntity(
            uri = uri,
            fallbackFileName = null,
            fallbackSize = 0L,
            fallbackDateMs = 0L,
            fallbackMime = null,
            folderName = resolvedFolder,
            folderUri = folderUri,
            existing = existing
        )
    }

    private fun isLocalVideoDocument(doc: DocumentFile): Boolean {
        val name = doc.name
        if (isHiddenOrTempFile(name)) return false
        val type = doc.type?.lowercase(Locale.US)
        // Important: Downloads and some OEM providers report application/octet-stream for .mkv/.mp4/.webm.
        // Only short-circuit true on video/*; otherwise ALWAYS check file extension!
        if (type != null && type.startsWith("video/")) {
            return true
        }
        val ext = name?.substringAfterLast('.', "")?.lowercase(Locale.US) ?: ""
        return ext in videoExtensions
    }

    private fun extractVideoEntity(
        uri: Uri,
        fallbackFileName: String?,
        fallbackSize: Long,
        fallbackDateMs: Long,
        fallbackMime: String?,
        folderName: String,
        folderUri: String?,
        existing: LocalVideoEntity?
    ): LocalVideoEntity? {
        val resolver = context.contentResolver
        var displayName = fallbackFileName
        var sizeBytes = fallbackSize
        var lastModifiedMs = fallbackDateMs
        var queriedMime: String? = null

        runCatching {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            resolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        val queriedSize = cursor.getLong(sizeIdx)
                        if (queriedSize > 0L) sizeBytes = queriedSize
                    }
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    if (modIdx >= 0 && !cursor.isNull(modIdx)) {
                        val mod = cursor.getLong(modIdx)
                        if (mod > 0L) lastModifiedMs = mod
                    }
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    if (mimeIdx >= 0 && !cursor.isNull(mimeIdx)) {
                        queriedMime = cursor.getString(mimeIdx)
                    }
                }
            }
        }

        // Fallback simple OpenableColumns query if provider rejected DocumentsContract columns (e.g., MediaStore/Downloads)
        if (displayName.isNullOrBlank() || sizeBytes <= 0L) {
            runCatching {
                resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (displayName.isNullOrBlank() && nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeBytes <= 0L && sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            val queriedSize = cursor.getLong(sizeIdx)
                            if (queriedSize > 0L) sizeBytes = queriedSize
                        }
                    }
                }
            }
        }

        // Fallback to AssetFileDescriptor length for providers that omit OpenableColumns.SIZE
        if (sizeBytes <= 0L) {
            runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }
        }

        // Never index zero-byte / unreadable placeholder files or hidden dot-files
        if (sizeBytes <= 0L) return null
        if (!displayName.isNullOrBlank() && isHiddenOrTempFile(displayName)) return null

        var mimeType = listOfNotNull(fallbackMime, queriedMime, runCatching { resolver.getType(uri) }.getOrNull())
            .firstOrNull { it.lowercase(Locale.US).startsWith("video/") }
            ?: fallbackMime
            ?: queriedMime
            ?: runCatching { resolver.getType(uri) }.getOrNull()
            ?: "video/mp4"

        val ext = displayName?.substringAfterLast('.', "")?.lowercase(Locale.US)
            ?: uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase(Locale.US)
            ?: ""

        var durationMs = 0L
        var width = 0
        var height = 0
        var bitrate = 0L
        var frameRate = 0f
        var metadataDateMs: Long? = null
        var retrieverConfirmsVideo = false

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
            val retrieverMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            if (hasVideo.equals("yes", ignoreCase = true) ||
                retrieverMime?.lowercase(Locale.US)?.startsWith("video/") == true
            ) {
                retrieverConfirmsVideo = true
                if (!mimeType.lowercase(Locale.US).startsWith("video/") && retrieverMime != null) {
                    mimeType = retrieverMime
                }
            }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawHeight
                height = rawWidth
            } else {
                width = rawWidth
                height = rawHeight
            }
            if (width > 0 && height > 0) retrieverConfirmsVideo = true
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            frameRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
            val dateStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            metadataDateMs = parseMediaDate(dateStr)
        } catch (_: Throwable) {
            // Keep graceful fallback values if a codec header cannot be read
        } finally {
            runCatching { retriever.release() }
        }

        val isConfirmedVideo = mimeType.lowercase(Locale.US).startsWith("video/") ||
            ext in videoExtensions ||
            retrieverConfirmsVideo

        if (!isConfirmedVideo) return null

        val resolvedFileName = displayName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Local Video" }
            ?: "Local Video"

        if (isHiddenOrTempFile(resolvedFileName)) return null

        val cleanTitle = resolvedFileName.substringBeforeLast('.').ifBlank { resolvedFileName }
        val resolvedDateMs = when {
            lastModifiedMs > 0L -> lastModifiedMs
            metadataDateMs != null && metadataDateMs > 0L -> metadataDateMs
            existing != null -> existing.dateAddedMs
            else -> System.currentTimeMillis()
        }

        return LocalVideoEntity(
            uri = uri.toString(),
            title = cleanTitle,
            fileName = resolvedFileName,
            folderName = folderName,
            folderUri = folderUri,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateAddedMs = resolvedDateMs,
            width = width,
            height = height,
            mimeType = if (mimeType.lowercase(Locale.US).startsWith("video/")) mimeType else "video/mp4",
            bitrate = bitrate,
            frameRate = frameRate,
            isFavorite = existing?.isFavorite ?: false,
            lastPlayedPositionMs = existing?.lastPlayedPositionMs ?: 0L,
            lastPlayedAtMs = existing?.lastPlayedAtMs ?: 0L,
            playCount = existing?.playCount ?: 0
        )
    }

    private fun parseMediaDate(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyyMMdd'T'HHmmss.SSS'Z'",
            "yyyyMMdd'T'HHmmss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(raw)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return null
    }
}
