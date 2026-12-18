package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.LocalVideoEntity
import com.example.data.model.StartupTab
import com.example.ui.adaptive.FoldablePosture
import com.example.ui.adaptive.rememberFoldablePosture
import com.example.ui.components.OneMusicFloatingNavRail
import com.example.ui.components.OneUiFloatingBottomBar
import com.example.ui.components.OneUiNavItem
import com.example.ui.player.NativeVideoPlayerScreen
import com.example.ui.screens.AddToPlaylistSheet
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.GridCustomizationSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoGridScreen
import com.example.ui.screens.VideoInspectorBottomSheet
import com.example.ui.screens.VideoInspectorContent
import com.example.ui.theme.OneMediaTheme
import com.example.viewmodel.OneMediaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data object LibraryHomeRoute

@Serializable
private data object NativePlayerRoute

private typealias OneMediaTab = StartupTab

/**
 * Custom zero-permission SAF contract that opens Android's system file picker directly inside
 * the Downloads directory with multi-selection enabled, bypassing Android 11+'s restriction on
 * ACTION_OPEN_DOCUMENT_TREE for the root Download folder while keeping persistable read access.
 */
private class OpenDownloadsVideosContract : ActivityResultContract<Unit, List<Uri>>() {
    override fun createIntent(context: Context, input: Unit): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "video/*",
                    "application/octet-stream"
                )
            )
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val downloadsInitialUri = Uri.parse(
                    "content://com.android.externalstorage.documents/document/primary%3ADownload"
                )
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, downloadsInitialUri)
            }
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val result = LinkedHashSet<Uri>()
        intent.data?.let { result.add(it) }
        val clipData = intent.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i)?.uri?.let { result.add(it) }
            }
        }
        return result.toList()
    }
}

@Composable
fun OneMediaApp(
    windowSizeClass: WindowSizeClass,
    externalVideoUri: Uri? = null,
    onExternalVideoHandled: () -> Unit = {},
    viewModel: OneMediaViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val foldablePosture by rememberFoldablePosture()
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val isExpandedScreen = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded ||
        foldablePosture is FoldablePosture.Book ||
        foldablePosture is FoldablePosture.FlatSeparating
    val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    var activeTab by rememberSaveable { mutableStateOf(OneMediaTab.VIDEOS) }
    var hasAppliedInitialStartupTab by rememberSaveable { mutableStateOf(false) }
    var showGridCustomizer by remember { mutableStateOf(false) }
    var showNavMenuSheet by remember { mutableStateOf(false) }
    var playlistTargetUris by remember { mutableStateOf<List<String>?>(null) }

    LaunchedEffect(uiState.preferencesLoaded, hasAppliedInitialStartupTab) {
        if (uiState.preferencesLoaded && !hasAppliedInitialStartupTab) {
            activeTab = uiState.preferences.defaultStartupTab
            hasAppliedInitialStartupTab = true
        }
    }

    // Hoisted scroll states above NavHost & AnimatedContent so scroll positions are always preserved
    // when entering an album, playing a video, or switching tabs and returning!
    val videosGridState = rememberLazyGridState()
    val albumsGridState = rememberLazyGridState()
    val collectionsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val scopedGridStates = remember { mutableMapOf<String, LazyGridState>() }
    val gridStateForScope: (String) -> LazyGridState = { key ->
        scopedGridStates.getOrPut(key) { LazyGridState() }
    }

    // Runtime video media permission state for full Downloads folder & device-wide auto-sync
    var hasFullMediaPermission by remember { mutableStateOf(hasFullVideoPermission(context)) }
    var hasAnyMediaPermission by remember { mutableStateOf(hasAnyVideoPermission(context)) }
    var hasPromptedPermissionOnce by rememberSaveable { mutableStateOf(false) }

    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val fullGranted = hasFullVideoPermission(context)
        val anyGranted = hasAnyVideoPermission(context)
        hasFullMediaPermission = fullGranted
        hasAnyMediaPermission = anyGranted
        viewModel.autoSyncLibrary(hasMediaPermission = anyGranted, showBanner = anyGranted)
    }

    val requestVideoMediaPermission: () -> Unit = {
        videoPermissionLauncher.launch(requiredVideoMediaPermissions())
    }

    // Prompt once on initial launch if video media access isn't granted yet so Downloads auto-imports
    LaunchedEffect(Unit) {
        if (!hasFullMediaPermission && !hasPromptedPermissionOnce) {
            hasPromptedPermissionOnce = true
            requestVideoMediaPermission()
        } else {
            viewModel.autoSyncLibrary(hasMediaPermission = hasAnyMediaPermission, showBanner = false)
        }
    }

    // Auto-sync whenever the app returns to foreground (ON_RESUME) so newly downloaded videos appear immediately
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val fullNow = hasFullVideoPermission(context)
                val anyNow = hasAnyVideoPermission(context)
                hasFullMediaPermission = fullNow
                hasAnyMediaPermission = anyNow
                viewModel.autoSyncLibrary(hasMediaPermission = anyNow, showBanner = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live MediaStore ContentObserver so videos added/downloaded while OneMedia is open auto-sync immediately
    val observerScope = rememberCoroutineScope()
    DisposableEffect(context, hasAnyMediaPermission) {
        if (!hasAnyMediaPermission) {
            return@DisposableEffect onDispose {}
        }
        var pendingJob: Job? = null
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                pendingJob?.cancel()
                pendingJob = observerScope.launch {
                    delay(550L)
                    viewModel.autoSyncLibrary(hasMediaPermission = true, showBanner = false)
                }
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                contentObserver
            )
        }
        onDispose {
            pendingJob?.cancel()
            runCatching { context.contentResolver.unregisterContentObserver(contentObserver) }
        }
    }

    // Playback queue state for NativeVideoPlayerScreen
    var playerQueue by remember { mutableStateOf<List<LocalVideoEntity>>(emptyList()) }
    var playerStartIndex by remember { mutableIntStateOf(0) }

    // System media, folder & Downloads launchers
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.linkFolder(treeUri)
        }
    }

    val downloadsPickerLauncher = rememberLauncherForActivityResult(
        contract = OpenDownloadsVideosContract()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importDownloadsVideos(uris)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPickedVideos(uris, folderLabel = "Picked Videos")
        }
    }

    val documentVideosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPickedVideos(uris, folderLabel = "Imported Videos")
        }
    }

    val launchFolderPicker = { folderPickerLauncher.launch(null) }
    val launchDownloadsImport: () -> Unit = {
        if (!hasFullMediaPermission) {
            requestVideoMediaPermission()
        } else {
            viewModel.autoSyncLibrary(hasMediaPermission = true, showBanner = true)
        }
    }
    val launchDownloadsPicker = { downloadsPickerLauncher.launch(Unit) }
    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val launchDocumentPicker = { documentVideosLauncher.launch(arrayOf("video/*", "application/octet-stream")) }
    val triggerManualRescan: () -> Unit = {
        viewModel.rescanLinkedFolders(hasMediaPermission = hasAnyMediaPermission)
    }

    val openPlayer: (LocalVideoEntity, List<LocalVideoEntity>) -> Unit = { video, queue ->
        val effectiveQueue = if (queue.any { it.uri == video.uri }) queue else listOf(video)
        val idx = effectiveQueue.indexOfFirst { it.uri == video.uri }.coerceAtLeast(0)
        playerQueue = effectiveQueue
        playerStartIndex = idx
        navController.navigate(NativePlayerRoute) {
            launchSingleTop = true
        }
    }

    // Handle external ACTION_VIEW video intent
    LaunchedEffect(externalVideoUri) {
        if (externalVideoUri != null) {
            viewModel.importExternalVideoAndGetUri(externalVideoUri) { uriStr ->
                val matched = viewModel.uiState.value.allVideos.firstOrNull { it.uri == uriStr }
                    ?: LocalVideoEntity(
                        uri = uriStr,
                        title = externalVideoUri.lastPathSegment?.substringAfterLast('/') ?: "Local Video",
                        fileName = externalVideoUri.lastPathSegment?.substringAfterLast('/') ?: "video.mp4",
                        folderName = "External"
                    )
                openPlayer(matched, listOf(matched))
                onExternalVideoHandled()
            }
        }
    }

    // Status banner toast/snackbar
    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    val navItems = listOf(
        OneUiNavItem(
            id = OneMediaTab.VIDEOS.id,
            label = stringResource(R.string.nav_videos),
            selectedIcon = Icons.Rounded.VideoLibrary,
            unselectedIcon = Icons.Outlined.VideoLibrary
        ),
        OneUiNavItem(
            id = OneMediaTab.ALBUMS.id,
            label = stringResource(R.string.nav_albums),
            selectedIcon = Icons.Rounded.PhotoAlbum,
            unselectedIcon = Icons.Outlined.PhotoAlbum
        ),
        OneUiNavItem(
            id = OneMediaTab.COLLECTIONS.id,
            label = stringResource(R.string.nav_collections),
            selectedIcon = Icons.Rounded.CollectionsBookmark,
            unselectedIcon = Icons.Outlined.CollectionsBookmark
        ),
        OneUiNavItem(
            id = OneMediaTab.SETTINGS.id,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Rounded.Settings,
            unselectedIcon = Icons.Outlined.Settings
        )
    )

    OneMediaTheme(
        appearanceMode = uiState.preferences.appearanceMode,
        useDynamicColor = uiState.preferences.useDynamicColor,
        accentPalette = uiState.preferences.accentPalette,
        useCustomAccentColor = uiState.preferences.useCustomAccentColor,
        customAccentArgb = uiState.preferences.customAccentArgb,
        fontOption = uiState.preferences.appFont
    ) {
        val colorScheme = MaterialTheme.colorScheme
        val isDark = colorScheme.background.luminance() < 0.5f
        val ambientBackdropBrush = Brush.verticalGradient(
            listOf(
                colorScheme.primaryContainer
                    .copy(alpha = if (isDark) 0.14f else 0.18f)
                    .compositeOver(colorScheme.background),
                colorScheme.background,
                colorScheme.tertiaryContainer
                    .copy(alpha = if (isDark) 0.10f else 0.14f)
                    .compositeOver(colorScheme.background)
            )
        )

        NavHost(
            navController = navController,
            startDestination = LibraryHomeRoute,
            enterTransition = { fadeIn() + scaleIn(initialScale = 0.96f) },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() + scaleIn(initialScale = 0.95f) },
            popExitTransition = { fadeOut() + scaleOut(targetScale = 0.90f) }
        ) {
            composable<LibraryHomeRoute> {
                val scope = rememberCoroutineScope()
                val backProgress = remember { Animatable(0f) }
                var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

                val defaultStartupTab = uiState.preferences.defaultStartupTab
                val effectiveActiveTab = if (hasAppliedInitialStartupTab) activeTab else defaultStartupTab

                val hasExpandedInspector = isExpandedScreen && uiState.inspectedVideo != null
                val canHandleInAppBack = uiState.isMultiSelectActive ||
                    hasExpandedInspector ||
                    uiState.selectedFolderName != null ||
                    uiState.selectedPlaylistId != null ||
                    effectiveActiveTab != defaultStartupTab

                PredictiveBackHandler(enabled = canHandleInAppBack) { progressFlow ->
                    try {
                        progressFlow.collect { backEvent ->
                            backSwipeEdge = backEvent.swipeEdge
                            backProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
                        }
                        when {
                            uiState.isMultiSelectActive -> viewModel.clearSelection()
                            hasExpandedInspector -> viewModel.setInspectedVideo(null)
                            uiState.selectedFolderName != null -> viewModel.selectFolderScope(null)
                            uiState.selectedPlaylistId != null -> viewModel.selectPlaylistScope(null)
                            effectiveActiveTab != defaultStartupTab -> {
                                activeTab = defaultStartupTab
                                hasAppliedInitialStartupTab = true
                            }
                        }
                        backProgress.snapTo(0f)
                    } catch (_: CancellationException) {
                        scope.launch {
                            backProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }

                val isBackingContent = !hasExpandedInspector && backProgress.value > 0.001f
                val contentBackScale = if (isBackingContent) 1f - (backProgress.value * 0.06f) else 1f
                val contentBackShift = if (isBackingContent) {
                    val dir = if (backSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    dir * backProgress.value * 36f
                } else 0f
                val contentCornerDp = if (isBackingContent) (backProgress.value * 28f).dp else 0.dp

                val showBottomNav = !useNavigationRail &&
                    !uiState.isMultiSelectActive &&
                    (uiState.preferencesLoaded || hasAppliedInitialStartupTab)
                val bottomOverlayPadding = if (showBottomNav) 112.dp else 24.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ambientBackdropBrush)
                        .imePadding()
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // OneMusic-Style Floating Glass Pill Navigation Rail on Unfolded Foldables & Tablets
                        if (useNavigationRail && (uiState.preferencesLoaded || hasAppliedInitialStartupTab)) {
                            OneMusicFloatingNavRail(
                                items = navItems,
                                selectedId = effectiveActiveTab.id,
                                onSelect = { tabId ->
                                    val nextTab = OneMediaTab.entries.firstOrNull { it.id == tabId }
                                        ?: defaultStartupTab
                                    viewModel.selectFolderScope(null)
                                    viewModel.selectPlaylistScope(null)
                                    activeTab = nextTab
                                    hasAppliedInitialStartupTab = true
                                },
                                onAddFolderClick = launchFolderPicker,
                                onOpenSettingsClick = {
                                    viewModel.selectFolderScope(null)
                                    viewModel.selectPlaylistScope(null)
                                    activeTab = OneMediaTab.SETTINGS
                                    hasAppliedInitialStartupTab = true
                                }
                            )
                        }

                        // True Edge-to-Edge Primary Content Pane:
                        // No top statusBars padding and no bottom nav padding so scrolling lists flow
                        // directly under the blurred reachability toolbar at top and floating nav pill at bottom.
                        val horizontalCutoutInsets = WindowInsets.displayCutout.only(
                            if (useNavigationRail) {
                                WindowInsetsSides.End
                            } else {
                                WindowInsetsSides.Horizontal
                            }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .windowInsetsPadding(horizontalCutoutInsets)
                                .graphicsLayer {
                                    scaleX = contentBackScale
                                    scaleY = contentBackScale
                                    translationX = contentBackShift
                                }
                                .clip(RoundedCornerShape(contentCornerDp))
                        ) {
                            val scopedFolder = uiState.selectedFolderName
                            val scopedPlaylist = uiState.selectedPlaylistId?.let { id ->
                                uiState.playlists.firstOrNull { it.playlist.id == id }
                            }

                            if (uiState.preferencesLoaded || hasAppliedInitialStartupTab) {
                                AnimatedContent(
                                    targetState = Triple(effectiveActiveTab, scopedFolder, scopedPlaylist?.playlist?.id),
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "main_tab_content"
                                ) { (tab, folderScope, playlistScopeId) ->
                                    when {
                                        folderScope != null -> {
                                            val albumVideos = remember(uiState.allVideos, folderScope) {
                                                uiState.allVideos.filter { it.folderName == folderScope }
                                            }
                                            val activeAlbumCoverUri = uiState.preferences.albumCoverUris[folderScope]
                                                ?.takeIf { coverUri -> albumVideos.any { it.uri == coverUri } }
                                            VideoGridScreen(
                                                uiState = uiState,
                                                isExpandedScreen = isExpandedScreen,
                                                headerTitle = folderScope,
                                                headerEyebrow = "Album",
                                                headerCoverUri = activeAlbumCoverUri,
                                                albumVideosForCoverPicker = albumVideos,
                                                onSelectAlbumCover = { selectedUri ->
                                                    viewModel.setAlbumCover(folderScope, selectedUri)
                                                },
                                                onBackClick = { viewModel.selectFolderScope(null) },
                                                onPlayVideo = openPlayer,
                                                onInspectVideo = { viewModel.setInspectedVideo(it.uri) },
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onToggleSelect = viewModel::toggleVideoSelection,
                                                onSelectAll = viewModel::selectAllDisplayed,
                                                onClearSelection = viewModel::clearSelection,
                                                onFavoriteSelected = viewModel::favoriteSelected,
                                                onAddSelectedToPlaylist = {
                                                    playlistTargetUris = uiState.selectedUris.toList()
                                                },
                                                onShareSelected = {
                                                    shareVideoUris(context, uiState.selectedUris.toList())
                                                },
                                                onRemoveSelected = viewModel::removeSelectedFromLibrary,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onFilterChange = viewModel::setActiveFilter,
                                                onOpenGridCustomizer = { showGridCustomizer = true },
                                                onAddFolderClick = launchFolderPicker,
                                                onImportDownloadsClick = launchDownloadsImport,
                                                onPickVideosClick = launchPhotoPicker,
                                                onImportDocumentsClick = launchDocumentPicker,
                                                onRescanClick = triggerManualRescan,
                                                hasMediaPermission = hasFullMediaPermission,
                                                onRequestMediaPermission = requestVideoMediaPermission,
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                gridState = gridStateForScope("folder:$folderScope")
                                            )
                                        }

                                        playlistScopeId != null -> {
                                            val playlistTitle = uiState.playlists
                                                .firstOrNull { it.playlist.id == playlistScopeId }
                                                ?.playlist?.name ?: "Playlist"
                                            VideoGridScreen(
                                                uiState = uiState,
                                                isExpandedScreen = isExpandedScreen,
                                                headerTitle = playlistTitle,
                                                headerEyebrow = "Playlist",
                                                onBackClick = { viewModel.selectPlaylistScope(null) },
                                                onPlayVideo = openPlayer,
                                                onInspectVideo = { viewModel.setInspectedVideo(it.uri) },
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onToggleSelect = viewModel::toggleVideoSelection,
                                                onSelectAll = viewModel::selectAllDisplayed,
                                                onClearSelection = viewModel::clearSelection,
                                                onFavoriteSelected = viewModel::favoriteSelected,
                                                onAddSelectedToPlaylist = {
                                                    playlistTargetUris = uiState.selectedUris.toList()
                                                },
                                                onShareSelected = {
                                                    shareVideoUris(context, uiState.selectedUris.toList())
                                                },
                                                onRemoveSelected = viewModel::removeSelectedFromLibrary,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onFilterChange = viewModel::setActiveFilter,
                                                onOpenGridCustomizer = { showGridCustomizer = true },
                                                onAddFolderClick = launchFolderPicker,
                                                onImportDownloadsClick = launchDownloadsImport,
                                                onPickVideosClick = launchPhotoPicker,
                                                onImportDocumentsClick = launchDocumentPicker,
                                                onRescanClick = triggerManualRescan,
                                                hasMediaPermission = hasFullMediaPermission,
                                                onRequestMediaPermission = requestVideoMediaPermission,
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                gridState = gridStateForScope("playlist:$playlistScopeId")
                                            )
                                        }

                                        tab == OneMediaTab.VIDEOS -> {
                                            VideoGridScreen(
                                                uiState = uiState,
                                                isExpandedScreen = isExpandedScreen,
                                                headerTitle = "Videos",
                                                headerEyebrow = "OneMedia",
                                                onMenuClick = { showNavMenuSheet = true },
                                                onPlayVideo = openPlayer,
                                                onInspectVideo = { viewModel.setInspectedVideo(it.uri) },
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onToggleSelect = viewModel::toggleVideoSelection,
                                                onSelectAll = viewModel::selectAllDisplayed,
                                                onClearSelection = viewModel::clearSelection,
                                                onFavoriteSelected = viewModel::favoriteSelected,
                                                onAddSelectedToPlaylist = {
                                                    playlistTargetUris = uiState.selectedUris.toList()
                                                },
                                                onShareSelected = {
                                                    shareVideoUris(context, uiState.selectedUris.toList())
                                                },
                                                onRemoveSelected = viewModel::removeSelectedFromLibrary,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onFilterChange = viewModel::setActiveFilter,
                                                onOpenGridCustomizer = { showGridCustomizer = true },
                                                onAddFolderClick = launchFolderPicker,
                                                onImportDownloadsClick = launchDownloadsImport,
                                                onPickVideosClick = launchPhotoPicker,
                                                onImportDocumentsClick = launchDocumentPicker,
                                                onRescanClick = triggerManualRescan,
                                                hasMediaPermission = hasFullMediaPermission,
                                                onRequestMediaPermission = requestVideoMediaPermission,
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                gridState = videosGridState
                                            )
                                        }

                                        tab == OneMediaTab.ALBUMS -> {
                                            val validAlbumCoverUris = remember(uiState.preferences.albumCoverUris, uiState.allVideos) {
                                                val allUris = uiState.allVideos.map { it.uri }.toSet()
                                                uiState.preferences.albumCoverUris.filterValues { it in allUris }
                                            }
                                            FoldersScreen(
                                                folders = uiState.folderSummaries,
                                                albumCoverUris = validAlbumCoverUris,
                                                albumSortBy = uiState.preferences.albumSortBy,
                                                albumSortOrder = uiState.preferences.albumSortOrder,
                                                isExpandedScreen = isExpandedScreen,
                                                onAlbumSortChange = viewModel::setAlbumSort,
                                                onFolderClick = { folder ->
                                                    viewModel.selectFolderScope(folder.folderName)
                                                },
                                                onHideAlbum = { folderName ->
                                                    viewModel.setAlbumHidden(folderName, true)
                                                },
                                                onAddFolderClick = launchFolderPicker,
                                                onImportDownloadsClick = launchDownloadsImport,
                                                onRescanClick = triggerManualRescan,
                                                onMenuClick = { showNavMenuSheet = true },
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                gridState = albumsGridState
                                            )
                                        }

                                        tab == OneMediaTab.COLLECTIONS -> {
                                            CollectionsScreen(
                                                favoriteVideos = uiState.favoriteVideos,
                                                playlists = uiState.playlists,
                                                onPlayVideo = openPlayer,
                                                onOpenPlaylist = { summary ->
                                                    viewModel.selectPlaylistScope(summary.playlist.id)
                                                },
                                                onCreatePlaylist = { name, desc ->
                                                    viewModel.createPlaylist(name, desc)
                                                },
                                                onDeletePlaylist = viewModel::deletePlaylist,
                                                onMenuClick = { showNavMenuSheet = true },
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                listState = collectionsListState
                                            )
                                        }

                                        tab == OneMediaTab.SETTINGS -> {
                                            SettingsScreen(
                                                preferences = uiState.preferences,
                                                linkedFolders = uiState.linkedFolders,
                                                allAlbums = uiState.allAlbumSummaries,
                                                totalVideos = uiState.allVideos.size,
                                                totalSizeBytes = uiState.totalSizeBytes,
                                                totalDurationMs = uiState.totalDurationMs,
                                                onAppearanceModeChange = viewModel::setAppearanceMode,
                                                onDynamicColorChange = viewModel::setUseDynamicColor,
                                                onAccentPaletteChange = viewModel::setAccentPalette,
                                                onCustomAccentColorChange = viewModel::setCustomAccentColor,
                                                onDefaultSpeedChange = viewModel::setDefaultPlaybackSpeed,
                                                onVideoEndBehaviorChange = viewModel::setVideoEndBehavior,
                                                onAutoResumeChange = viewModel::setAutoResumePlayback,
                                                onGesturesChange = viewModel::setEnablePlayerGestures,
                                                onShowTabletopFilmstripChange = viewModel::setShowTabletopFilmstrip,
                                                onDefaultStartupTabChange = viewModel::setDefaultStartupTab,
                                                onAppFontChange = viewModel::setAppFont,
                                                onProgressBarStyleChange = viewModel::setProgressBarStyle,
                                                onProgressBarColorThemeChange = viewModel::setProgressBarColorTheme,
                                                onSetAlbumHidden = viewModel::setAlbumHidden,
                                                hasMediaPermission = hasFullMediaPermission,
                                                onRequestMediaPermission = requestVideoMediaPermission,
                                                onAddFolderClick = launchFolderPicker,
                                                onImportDownloadsClick = launchDownloadsPicker,
                                                onPickVideosClick = launchPhotoPicker,
                                                onRescanClick = triggerManualRescan,
                                                onUnlinkFolder = viewModel::unlinkFolder,
                                                onMenuClick = { showNavMenuSheet = true },
                                                bottomOverlayPadding = bottomOverlayPadding,
                                                listState = settingsListState
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // OneMusic-Style Floating Rounded Glass Inspector Pane on Unfolded Foldables & Tablets
                        val inspected = uiState.inspectedVideo
                        val inspectorBackShift = if (hasExpandedInspector) backProgress.value * 140f else 0f
                        AnimatedVisibility(
                            visible = isExpandedScreen && inspected != null,
                            enter = slideInHorizontally { it } + fadeIn(),
                            exit = slideOutHorizontally { it } + fadeOut()
                        ) {
                            if (inspected != null) {
                                val paneFill = if (isDark) {
                                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                                }
                                val paneBorder = if (isDark) {
                                    Color.White.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(
                                                WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                                            )
                                        )
                                        .padding(top = 8.dp, bottom = 10.dp, end = 10.dp, start = 4.dp)
                                        .width(380.dp)
                                        .graphicsLayer {
                                            translationX = inspectorBackShift
                                            alpha = if (hasExpandedInspector) 1f - (backProgress.value * 0.35f) else 1f
                                        }
                                        .clip(RoundedCornerShape(32.dp))
                                        .background(paneFill)
                                        .border(1.dp, paneBorder, RoundedCornerShape(32.dp))
                                ) {
                                    VideoInspectorContent(
                                        video = inspected,
                                        onPlay = { openPlayer(inspected, uiState.displayedVideos) },
                                        onToggleFavorite = { viewModel.toggleFavorite(inspected.uri) },
                                        onShare = { shareVideoUris(context, listOf(inspected.uri)) },
                                        onAddToPlaylist = { playlistTargetUris = listOf(inspected.uri) },
                                        onRemove = { viewModel.removeSingleVideo(inspected.uri) },
                                        onClose = { viewModel.setInspectedVideo(null) }
                                    )
                                }
                            }
                        }
                    }

                    // Overlaid Floating One UI Bottom Navigation Pill (lists scroll right behind it!)
                    if (showBottomNav) {
                        OneUiFloatingBottomBar(
                            items = navItems,
                            selectedId = effectiveActiveTab.id,
                            onSelect = { tabId ->
                                val nextTab = OneMediaTab.entries.firstOrNull { it.id == tabId }
                                    ?: defaultStartupTab
                                if (nextTab != effectiveActiveTab) {
                                    viewModel.selectFolderScope(null)
                                    viewModel.selectPlaylistScope(null)
                                    activeTab = nextTab
                                    hasAppliedInitialStartupTab = true
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Floating Snackbar positioned cleanly above the bottom pill
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (showBottomNav) 92.dp else 16.dp)
                    )
                }

                // One UI Quick Navigation & Library Actions Drawer Sheet
                if (showNavMenuSheet) {
                    OneUiNavigationMenuSheet(
                        navItems = navItems,
                        selectedTabId = effectiveActiveTab.id,
                        onSelectTab = { tabId ->
                            val nextTab = OneMediaTab.entries.firstOrNull { it.id == tabId }
                                ?: defaultStartupTab
                            viewModel.selectFolderScope(null)
                            viewModel.selectPlaylistScope(null)
                            activeTab = nextTab
                            hasAppliedInitialStartupTab = true
                            showNavMenuSheet = false
                        },
                        onLinkFolder = {
                            showNavMenuSheet = false
                            launchFolderPicker()
                        },
                        onPickVideos = {
                            showNavMenuSheet = false
                            launchPhotoPicker()
                        },
                        onDismiss = { showNavMenuSheet = false }
                    )
                }

                // Compact Modal Video Inspector Sheet
                val inspectedCompact = uiState.inspectedVideo
                if (!isExpandedScreen && inspectedCompact != null) {
                    VideoInspectorBottomSheet(
                        video = inspectedCompact,
                        onDismiss = { viewModel.setInspectedVideo(null) },
                        onPlay = {
                            viewModel.setInspectedVideo(null)
                            openPlayer(inspectedCompact, uiState.displayedVideos)
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(inspectedCompact.uri) },
                        onShare = { shareVideoUris(context, listOf(inspectedCompact.uri)) },
                        onAddToPlaylist = { playlistTargetUris = listOf(inspectedCompact.uri) },
                        onRemove = { viewModel.removeSingleVideo(inspectedCompact.uri) }
                    )
                }

                // Grid & Sort Customization Bottom Sheet
                if (showGridCustomizer) {
                    GridCustomizationSheet(
                        preferences = uiState.preferences,
                        isExpandedScreen = isExpandedScreen,
                        onDismiss = { showGridCustomizer = false },
                        onColumnsChange = { cols ->
                            if (isExpandedScreen) {
                                viewModel.setGridColumnsExpanded(cols)
                            } else {
                                viewModel.setGridColumnsCompact(cols)
                            }
                        },
                        onAspectRatioChange = viewModel::setTileAspectRatio,
                        onSortChange = viewModel::setSort,
                        onToggleDuration = viewModel::setShowDurationBadge,
                        onToggleCreationDate = viewModel::setShowCreationDate,
                        onToggleTitle = viewModel::setShowVideoTitle,
                        onToggleGroupByDate = viewModel::setGroupByDate
                    )
                }

                // Add to Playlist Sheet
                val urisForPlaylist = playlistTargetUris
                if (urisForPlaylist != null && urisForPlaylist.isNotEmpty()) {
                    AddToPlaylistSheet(
                        playlists = uiState.playlists,
                        videoCount = urisForPlaylist.size,
                        onSelectPlaylist = { pid ->
                            viewModel.addVideosToPlaylist(pid, urisForPlaylist)
                        },
                        onCreateAndAdd = { name ->
                            viewModel.createPlaylist(name, initialVideoUris = urisForPlaylist)
                        },
                        onDismiss = { playlistTargetUris = null }
                    )
                }
            }

            composable<NativePlayerRoute> {
                NativeVideoPlayerScreen(
                    queue = playerQueue,
                    initialIndex = playerStartIndex,
                    preferences = uiState.preferences,
                    foldablePosture = foldablePosture,
                    viewModel = viewModel,
                    onShareVideo = { video -> shareVideoUris(context, listOf(video.uri)) },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneUiNavigationMenuSheet(
    navItems: List<OneUiNavItem>,
    selectedTabId: String,
    onSelectTab: (String) -> Unit,
    onLinkFolder: () -> Unit,
    onPickVideos: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "OneMedia",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )

            navItems.forEach { item ->
                val selected = item.id == selectedTabId
                OneUiNavDrawerRow(
                    icon = if (selected) item.selectedIcon else item.unselectedIcon,
                    label = item.label,
                    selected = selected,
                    onClick = { onSelectTab(item.id) },
                    testTag = "drawer_nav_${item.id}"
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            Text(
                text = "LIBRARY ACTIONS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )

            OneUiNavDrawerRow(
                icon = Icons.Rounded.CreateNewFolder,
                label = "Link Local Folder",
                selected = false,
                onClick = onLinkFolder,
                testTag = "drawer_action_link_folder"
            )
            OneUiNavDrawerRow(
                icon = Icons.Rounded.VideoFile,
                label = "Pick Videos from Device",
                selected = false,
                onClick = onPickVideos,
                testTag = "drawer_action_pick_videos"
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun OneUiNavDrawerRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

private fun shareVideoUris(context: Context, uriStrings: List<String>) {
    if (uriStrings.isEmpty()) return
    val uris = ArrayList(uriStrings.map { Uri.parse(it) })
    val shareIntent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "video/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share local video"))
    }
}

private fun requiredVideoMediaPermissions(): Array<String> {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }
}

private fun hasFullVideoPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

private fun hasAnyVideoPermission(context: Context): Boolean {
    if (hasFullVideoPermission(context)) return true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        ) == PackageManager.PERMISSION_GRANTED
    }
    return false
}
