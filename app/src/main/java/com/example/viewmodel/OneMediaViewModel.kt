package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.AlbumSortBy
import com.example.data.model.AppFontOption
import com.example.data.model.LinkedFolderEntity
import com.example.data.model.LocalVideoEntity
import com.example.data.model.PlaylistSummary
import com.example.data.model.ProgressBarColorTheme
import com.example.data.model.ProgressBarStyle
import com.example.data.model.SortBy
import com.example.data.model.SortOrder
import com.example.data.model.StartupTab
import com.example.data.model.TileAspectRatio
import com.example.data.model.VideoBookmarkEntity
import com.example.data.model.VideoEndBehavior
import com.example.data.model.VideoFilter
import com.example.data.model.VideoFolderSummary
import com.example.data.prefs.OneMediaPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.OneMediaRepository
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.OneUiPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OneMediaUiState(
    val allVideos: List<LocalVideoEntity> = emptyList(),
    val displayedVideos: List<LocalVideoEntity> = emptyList(),
    val continueWatching: List<LocalVideoEntity> = emptyList(),
    val favoriteVideos: List<LocalVideoEntity> = emptyList(),
    val folderSummaries: List<VideoFolderSummary> = emptyList(),
    val allAlbumSummaries: List<VideoFolderSummary> = emptyList(),
    val linkedFolders: List<LinkedFolderEntity> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val preferences: OneMediaPreferences = OneMediaPreferences(),
    val preferencesLoaded: Boolean = false,
    val searchQuery: String = "",
    val activeFilter: VideoFilter = VideoFilter.ALL,
    val selectedFolderName: String? = null,
    val selectedPlaylistId: Long? = null,
    val selectedUris: Set<String> = emptySet(),
    val inspectedVideoUri: String? = null,
    val isScanning: Boolean = false,
    val statusBanner: String? = null
) {
    val isMultiSelectActive: Boolean get() = selectedUris.isNotEmpty()
    val totalSizeBytes: Long get() = allVideos.sumOf { it.sizeBytes }
    val totalDurationMs: Long get() = allVideos.sumOf { it.durationMs }
    val inspectedVideo: LocalVideoEntity?
        get() = inspectedVideoUri?.let { uri -> allVideos.firstOrNull { it.uri == uri } }
}

private data class TransientGalleryState(
    val searchQuery: String = "",
    val activeFilter: VideoFilter = VideoFilter.ALL,
    val selectedFolderName: String? = null,
    val selectedPlaylistId: Long? = null,
    val selectedUris: Set<String> = emptySet(),
    val inspectedVideoUri: String? = null,
    val isScanning: Boolean = false,
    val statusBanner: String? = null
)

class OneMediaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OneMediaRepository(application)
    private val prefsRepo = UserPreferencesRepository(application)

    private val syncMutex = kotlinx.coroutines.sync.Mutex()

    init {
        viewModelScope.launch {
            runCatching { repository.purgeInvalidVideos() }
        }
    }

    private var _exoPlayer: ExoPlayer? = null
    private var loadedMediaUri: String? = null

    val exoPlayer: ExoPlayer
        get() = _exoPlayer ?: ExoPlayer.Builder(getApplication()).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }.also { _exoPlayer = it }

    fun prepareVideoIfNeeded(
        video: LocalVideoEntity,
        autoResume: Boolean,
        playbackSpeed: Float
    ): Boolean {
        val player = exoPlayer
        if (loadedMediaUri == video.uri && player.currentMediaItem?.mediaId == video.uri) {
            return false
        }
        loadedMediaUri = video.uri
        val item = MediaItem.Builder()
            .setUri(Uri.parse(video.uri))
            .setMediaId(video.uri)
            .build()
        player.setMediaItem(item)
        player.playbackParameters = PlaybackParameters(playbackSpeed)
        player.prepare()
        if (autoResume &&
            video.lastPlayedPositionMs > 2_000L &&
            (video.durationMs <= 0L || video.lastPlayedPositionMs < (video.durationMs * 0.96).toLong())
        ) {
            player.seekTo(video.lastPlayedPositionMs)
        }
        player.playWhenReady = true
        savePlaybackProgress(video.uri, video.lastPlayedPositionMs, incrementPlayCount = true)
        return true
    }

    fun pauseAndPersistPlayerSession() {
        val player = _exoPlayer ?: return
        val uri = loadedMediaUri
        val pos = player.currentPosition.coerceAtLeast(0L)
        player.pause()
        if (uri != null) {
            savePlaybackProgress(uri, pos, incrementPlayCount = false)
        }
    }

    override fun onCleared() {
        _exoPlayer?.let { player ->
            player.release()
        }
        _exoPlayer = null
        loadedMediaUri = null
        super.onCleared()
    }

    private val transientState = MutableStateFlow(TransientGalleryState())

    private val baseDataFlow = combine(
        repository.allVideos,
        repository.recentlyWatched,
        repository.linkedFolders,
        repository.playlistsWithVideos,
        prefsRepo.preferencesFlow
    ) { videos, recent, linked, playlists, prefs ->
        BaseDataSnapshot(videos, recent, linked, playlists, prefs)
    }

    val uiState: StateFlow<OneMediaUiState> = combine(
        baseDataFlow,
        transientState
    ) { data, transient ->
        val allValidVideos = data.videos.filter {
            it.sizeBytes > 0L && !it.fileName.startsWith(".") && !it.title.startsWith(".")
        }
        val hiddenAlbums = data.prefs.hiddenAlbums
        val validVideos = if (hiddenAlbums.isEmpty()) {
            allValidVideos
        } else {
            allValidVideos.filter { it.folderName !in hiddenAlbums }
        }
        val visiblePlaylists = if (hiddenAlbums.isEmpty()) {
            data.playlists
        } else {
            data.playlists.map { summary ->
                summary.copy(videos = summary.videos.filter { it.folderName !in hiddenAlbums })
            }
        }

        val filtered = computeFilteredSortedVideos(
            videos = validVideos,
            query = transient.searchQuery,
            filter = transient.activeFilter,
            folderName = transient.selectedFolderName,
            playlistId = transient.selectedPlaylistId,
            playlists = visiblePlaylists,
            sortBy = data.prefs.sortBy,
            sortOrder = data.prefs.sortOrder
        )

        val albumComparator: Comparator<VideoFolderSummary> = when (data.prefs.albumSortBy) {
            AlbumSortBy.DATE -> compareBy<VideoFolderSummary> { it.latestDateMs }.thenBy { it.folderName.lowercase() }
            AlbumSortBy.NAME -> compareBy<VideoFolderSummary> { it.folderName.lowercase() }
            AlbumSortBy.SIZE -> compareBy<VideoFolderSummary> { it.totalSizeBytes }.thenBy { it.folderName.lowercase() }
            AlbumSortBy.VIDEO_COUNT -> compareBy<VideoFolderSummary> { it.videoCount }.thenBy { it.folderName.lowercase() }
        }

        val allRawFolderSummaries = allValidVideos
            .groupBy { it.folderName }
            .map { (name, items) ->
                val sortedItems = items.sortedByDescending { it.dateAddedMs }
                VideoFolderSummary(
                    folderName = name,
                    folderUri = sortedItems.firstNotNullOfOrNull { it.folderUri },
                    videoCount = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes },
                    totalDurationMs = items.sumOf { it.durationMs },
                    latestDateMs = sortedItems.firstOrNull()?.dateAddedMs ?: 0L,
                    previewUris = sortedItems.take(4).map { it.uri }
                )
            }

        val allAlbumSummaries = allRawFolderSummaries.sortedWith(
            compareByDescending<VideoFolderSummary> { it.folderName in hiddenAlbums }
                .thenBy { it.folderName.lowercase() }
        )

        val visibleRawFolderSummaries = if (hiddenAlbums.isEmpty()) {
            allRawFolderSummaries
        } else {
            allRawFolderSummaries.filter { it.folderName !in hiddenAlbums }
        }
        val folderSummaries = if (data.prefs.albumSortOrder == SortOrder.DESCENDING) {
            visibleRawFolderSummaries.sortedWith(albumComparator.reversed())
        } else {
            visibleRawFolderSummaries.sortedWith(albumComparator)
        }

        val continueWatching = data.recent.filter { video ->
            video.sizeBytes > 0L && !video.fileName.startsWith(".") && !video.title.startsWith(".") &&
                video.folderName !in hiddenAlbums &&
                video.lastPlayedPositionMs > 1_500L &&
                (video.durationMs <= 0L || video.lastPlayedPositionMs < (video.durationMs * 0.96).toLong())
        }.take(10)

        OneMediaUiState(
            allVideos = validVideos,
            displayedVideos = filtered,
            continueWatching = continueWatching,
            favoriteVideos = validVideos.filter { it.isFavorite },
            folderSummaries = folderSummaries,
            allAlbumSummaries = allAlbumSummaries,
            linkedFolders = data.linked,
            playlists = visiblePlaylists,
            preferences = data.prefs,
            preferencesLoaded = true,
            searchQuery = transient.searchQuery,
            activeFilter = transient.activeFilter,
            selectedFolderName = transient.selectedFolderName?.takeIf { it !in hiddenAlbums },
            selectedPlaylistId = transient.selectedPlaylistId,
            selectedUris = transient.selectedUris,
            inspectedVideoUri = transient.inspectedVideoUri,
            isScanning = transient.isScanning,
            statusBanner = transient.statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = OneMediaUiState()
    )

    private data class BaseDataSnapshot(
        val videos: List<LocalVideoEntity>,
        val recent: List<LocalVideoEntity>,
        val linked: List<LinkedFolderEntity>,
        val playlists: List<PlaylistSummary>,
        val prefs: OneMediaPreferences
    )

    private fun computeFilteredSortedVideos(
        videos: List<LocalVideoEntity>,
        query: String,
        filter: VideoFilter,
        folderName: String?,
        playlistId: Long?,
        playlists: List<PlaylistSummary>,
        sortBy: SortBy,
        sortOrder: SortOrder
    ): List<LocalVideoEntity> {
        var result = videos

        if (folderName != null) {
            result = result.filter { it.folderName == folderName }
        }
        if (playlistId != null) {
            val urisInPlaylist = playlists.firstOrNull { it.playlist.id == playlistId }
                ?.videos?.map { it.uri }?.toSet() ?: emptySet()
            result = result.filter { it.uri in urisInPlaylist }
        }

        result = when (filter) {
            VideoFilter.ALL -> result
            VideoFilter.FAVORITES -> result.filter { it.isFavorite }
            VideoFilter.HD_4K -> result.filter { it.isHighDefinition }
            VideoFilter.SHORT_CLIPS -> result.filter { it.durationMs in 1L..60_000L }
            VideoFilter.LONG_VIDEOS -> result.filter { it.durationMs >= 300_000L }
            VideoFilter.UNWATCHED -> result.filter { it.playCount == 0 }
        }

        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            result = result.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.fileName.contains(trimmed, ignoreCase = true) ||
                    it.folderName.contains(trimmed, ignoreCase = true)
            }
        }

        val comparator: Comparator<LocalVideoEntity> = when (sortBy) {
            SortBy.DATE_CREATED -> compareBy<LocalVideoEntity> { it.dateAddedMs }.thenBy { it.title.lowercase() }
            SortBy.NAME -> compareBy<LocalVideoEntity> { it.title.lowercase() }
            SortBy.DURATION -> compareBy<LocalVideoEntity> { it.durationMs }.thenBy { it.title.lowercase() }
            SortBy.SIZE -> compareBy<LocalVideoEntity> { it.sizeBytes }.thenBy { it.title.lowercase() }
            SortBy.RECENTLY_WATCHED -> compareBy<LocalVideoEntity> { it.lastPlayedAtMs }.thenBy { it.dateAddedMs }
        }

        return if (sortOrder == SortOrder.DESCENDING) {
            result.sortedWith(comparator.reversed())
        } else {
            result.sortedWith(comparator)
        }
    }

    // --- Library Scanning & Importing ---

    fun importPickedVideos(uris: List<Uri>, folderLabel: String = "Picked Videos") {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            transientState.update { it.copy(isScanning = true) }
            val count = repository.importPickedVideos(uris, folderLabel)
            transientState.update {
                it.copy(
                    isScanning = false,
                    statusBanner = if (count > 0) {
                        "Added $count ${if (count == 1) "video" else "videos"} from $folderLabel"
                    } else {
                        "No supported local video files found"
                    }
                )
            }
        }
    }

    fun importDownloadsVideos(uris: List<Uri>) {
        importPickedVideos(uris, folderLabel = "Downloads")
    }

    fun linkFolder(treeUri: Uri) {
        viewModelScope.launch {
            transientState.update { it.copy(isScanning = true) }
            val count = repository.linkAndScanFolder(treeUri)
            transientState.update {
                it.copy(
                    isScanning = false,
                    statusBanner = if (count > 0) {
                        "Linked folder · $count local ${if (count == 1) "video" else "videos"} indexed"
                    } else {
                        "Folder linked · no local video files found inside yet"
                    }
                )
            }
        }
    }

    fun autoSyncLibrary(hasMediaPermission: Boolean, showBanner: Boolean = false) {
        viewModelScope.launch {
            if (!syncMutex.tryLock()) return@launch
            try {
                if (showBanner) {
                    transientState.update { it.copy(isScanning = true) }
                }
                val count = runCatching {
                    repository.syncAllLocalVideos(hasMediaPermission = hasMediaPermission)
                }.getOrDefault(0)
                transientState.update { state ->
                    state.copy(
                        isScanning = false,
                        statusBanner = if (showBanner) {
                            "Library synced · $count local ${if (count == 1) "video" else "videos"} up to date"
                        } else {
                            state.statusBanner
                        }
                    )
                }
            } finally {
                syncMutex.unlock()
            }
        }
    }

    fun rescanLinkedFolders(hasMediaPermission: Boolean = false) {
        autoSyncLibrary(hasMediaPermission = hasMediaPermission, showBanner = true)
    }

    fun unlinkFolder(treeUri: String) {
        viewModelScope.launch {
            repository.unlinkFolder(treeUri)
            transientState.update { it.copy(statusBanner = "Folder removed from OneMedia") }
        }
    }

    fun importExternalVideoAndGetUri(uri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.importPickedVideos(listOf(uri), folderLabel = "External")
            onReady(uri.toString())
        }
    }

    fun clearStatusBanner() {
        transientState.update { it.copy(statusBanner = null) }
    }

    // --- Search, Filtering & Selection ---

    fun updateSearchQuery(query: String) {
        transientState.update { it.copy(searchQuery = query) }
    }

    fun setActiveFilter(filter: VideoFilter) {
        transientState.update { it.copy(activeFilter = filter) }
    }

    fun selectFolderScope(folderName: String?) {
        transientState.update { it.copy(selectedFolderName = folderName, selectedPlaylistId = null) }
    }

    fun selectPlaylistScope(playlistId: Long?) {
        transientState.update { it.copy(selectedPlaylistId = playlistId, selectedFolderName = null) }
    }

    fun toggleVideoSelection(uri: String) {
        transientState.update { state ->
            val next = if (uri in state.selectedUris) state.selectedUris - uri else state.selectedUris + uri
            state.copy(selectedUris = next)
        }
    }

    fun selectAllDisplayed() {
        val allDisplayed = uiState.value.displayedVideos.map { it.uri }.toSet()
        transientState.update { it.copy(selectedUris = allDisplayed) }
    }

    fun clearSelection() {
        transientState.update { it.copy(selectedUris = emptySet()) }
    }

    fun setInspectedVideo(uri: String?) {
        transientState.update { it.copy(inspectedVideoUri = uri) }
    }

    // --- Video Actions ---

    fun toggleFavorite(uri: String) {
        viewModelScope.launch { repository.toggleFavorite(uri) }
    }

    fun favoriteSelected() {
        val selected = uiState.value.selectedUris.toList()
        if (selected.isEmpty()) return
        viewModelScope.launch {
            repository.setFavoritesBatch(selected, true)
            transientState.update {
                it.copy(
                    selectedUris = emptySet(),
                    statusBanner = "Marked ${selected.size} videos as favorite"
                )
            }
        }
    }

    fun removeSelectedFromLibrary() {
        val selected = uiState.value.selectedUris.toList()
        if (selected.isEmpty()) return
        viewModelScope.launch {
            repository.removeVideos(selected)
            transientState.update {
                it.copy(
                    selectedUris = emptySet(),
                    inspectedVideoUri = if (it.inspectedVideoUri in selected) null else it.inspectedVideoUri,
                    statusBanner = "Removed ${selected.size} ${if (selected.size == 1) "video" else "videos"} from library"
                )
            }
        }
    }

    fun removeSingleVideo(uri: String) {
        viewModelScope.launch {
            repository.removeVideos(listOf(uri))
            transientState.update {
                it.copy(
                    inspectedVideoUri = if (it.inspectedVideoUri == uri) null else it.inspectedVideoUri,
                    statusBanner = "Removed video from library"
                )
            }
        }
    }

    fun savePlaybackProgress(uri: String, positionMs: Long, incrementPlayCount: Boolean = false) {
        viewModelScope.launch {
            repository.savePlaybackProgress(uri, positionMs, incrementPlayCount)
        }
    }

    // --- Playlists & Bookmarks ---

    fun createPlaylist(name: String, description: String = "", initialVideoUris: List<String> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name, description)
            if (initialVideoUris.isNotEmpty()) {
                repository.addVideosToPlaylist(id, initialVideoUris)
            }
            transientState.update {
                it.copy(
                    selectedUris = emptySet(),
                    statusBanner = "Created playlist \"$name\""
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            transientState.update {
                it.copy(
                    selectedPlaylistId = if (it.selectedPlaylistId == playlistId) null else it.selectedPlaylistId,
                    statusBanner = "Playlist deleted"
                )
            }
        }
    }

    fun addVideosToPlaylist(playlistId: Long, uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            repository.addVideosToPlaylist(playlistId, uris)
            transientState.update {
                it.copy(
                    selectedUris = emptySet(),
                    statusBanner = "Added ${uris.size} ${if (uris.size == 1) "video" else "videos"} to playlist"
                )
            }
        }
    }

    fun removeVideoFromPlaylist(playlistId: Long, videoUri: String) {
        viewModelScope.launch {
            repository.removeVideoFromPlaylist(playlistId, videoUri)
        }
    }

    fun observeBookmarks(videoUri: String): Flow<List<VideoBookmarkEntity>> =
        repository.observeBookmarks(videoUri)

    fun observeVideo(videoUri: String): Flow<LocalVideoEntity?> =
        repository.observeVideo(videoUri)

    fun addBookmark(videoUri: String, positionMs: Long, label: String) {
        viewModelScope.launch {
            repository.addBookmark(videoUri, positionMs, label)
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    // --- Preferences Updates ---

    fun setAppearanceMode(mode: AppearanceMode) = viewModelScope.launch { prefsRepo.setAppearanceMode(mode) }
    fun setUseDynamicColor(enabled: Boolean) = viewModelScope.launch { prefsRepo.setUseDynamicColor(enabled) }
    fun setAccentPalette(palette: OneUiPalette) = viewModelScope.launch { prefsRepo.setAccentPalette(palette) }
    fun setCustomAccentColor(argb: Int) = viewModelScope.launch { prefsRepo.setCustomAccentColor(argb) }
    fun setGridColumnsCompact(cols: Int) = viewModelScope.launch { prefsRepo.setGridColumnsCompact(cols) }
    fun setGridColumnsExpanded(cols: Int) = viewModelScope.launch { prefsRepo.setGridColumnsExpanded(cols) }
    fun setTileAspectRatio(ratio: TileAspectRatio) = viewModelScope.launch { prefsRepo.setTileAspectRatio(ratio) }
    fun setShowDurationBadge(show: Boolean) = viewModelScope.launch { prefsRepo.setShowDurationBadge(show) }
    fun setShowFileSizeBadge(show: Boolean) = viewModelScope.launch { prefsRepo.setShowFileSizeBadge(show) }
    fun setShowCreationDate(show: Boolean) = viewModelScope.launch { prefsRepo.setShowCreationDate(show) }
    fun setShowResolutionBadge(show: Boolean) = viewModelScope.launch { prefsRepo.setShowResolutionBadge(show) }
    fun setShowVideoTitle(show: Boolean) = viewModelScope.launch { prefsRepo.setShowVideoTitle(show) }
    fun setGroupByDate(group: Boolean) = viewModelScope.launch { prefsRepo.setGroupByDate(group) }
    fun setSort(sortBy: SortBy, order: SortOrder) = viewModelScope.launch { prefsRepo.setSort(sortBy, order) }
    fun setDefaultPlaybackSpeed(speed: Float) = viewModelScope.launch { prefsRepo.setDefaultPlaybackSpeed(speed) }
    fun setAutoPlayNext(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoPlayNext(enabled) }
    fun setVideoEndBehavior(behavior: VideoEndBehavior) = viewModelScope.launch { prefsRepo.setVideoEndBehavior(behavior) }
    fun setAutoResumePlayback(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoResumePlayback(enabled) }
    fun setEnablePlayerGestures(enabled: Boolean) = viewModelScope.launch { prefsRepo.setEnablePlayerGestures(enabled) }
    fun setShowTabletopFilmstrip(show: Boolean) = viewModelScope.launch { prefsRepo.setShowTabletopFilmstrip(show) }
    fun setDefaultStartupTab(tab: StartupTab) = viewModelScope.launch { prefsRepo.setDefaultStartupTab(tab) }
    fun setAlbumSort(sortBy: AlbumSortBy, order: SortOrder) = viewModelScope.launch { prefsRepo.setAlbumSort(sortBy, order) }
    fun setAppFont(font: AppFontOption) = viewModelScope.launch { prefsRepo.setAppFont(font) }
    fun setProgressBarStyle(style: ProgressBarStyle) = viewModelScope.launch { prefsRepo.setProgressBarStyle(style) }
    fun setProgressBarColorTheme(theme: ProgressBarColorTheme) = viewModelScope.launch { prefsRepo.setProgressBarColorTheme(theme) }
    fun setAlbumCover(folderName: String, videoUri: String?) {
        viewModelScope.launch {
            prefsRepo.setAlbumCover(folderName, videoUri)
            transientState.update {
                it.copy(
                    statusBanner = if (videoUri == null) {
                        "Album cover removed"
                    } else {
                        "Updated cover for $folderName"
                    }
                )
            }
        }
    }
    fun setAlbumHidden(folderName: String, hidden: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAlbumHidden(folderName, hidden)
            transientState.update { state ->
                state.copy(
                    selectedFolderName = if (hidden && state.selectedFolderName == folderName) null else state.selectedFolderName,
                    statusBanner = if (hidden) {
                        "Hid \"$folderName\" · Unhide anytime in Settings"
                    } else {
                        "Restored \"$folderName\" to library"
                    }
                )
            }
        }
    }
}
