package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LocalVideoEntity
import com.example.data.model.SortBy
import com.example.data.model.VideoFilter
import com.example.data.prefs.OneMediaPreferences
import com.example.ui.components.FrostedGlassPill
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.components.OneUiCircleIconButton
import com.example.ui.components.OneUiGridQuickScrollbar
import com.example.ui.components.OneUiReachabilityScaffold
import com.example.ui.components.VideoOverlayBadge
import com.example.ui.components.rememberOneUiReachabilityHeaderState
import com.example.util.Formatters
import com.example.viewmodel.OneMediaUiState

@Composable
fun VideoGridScreen(
    uiState: OneMediaUiState,
    isExpandedScreen: Boolean,
    headerTitle: String,
    headerEyebrow: String? = null,
    headerCoverUri: String? = null,
    albumVideosForCoverPicker: List<LocalVideoEntity> = emptyList(),
    onSelectAlbumCover: ((String?) -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    onPlayVideo: (LocalVideoEntity, List<LocalVideoEntity>) -> Unit,
    onInspectVideo: (LocalVideoEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onFavoriteSelected: () -> Unit,
    onAddSelectedToPlaylist: () -> Unit,
    onShareSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (VideoFilter) -> Unit,
    onOpenGridCustomizer: () -> Unit,
    onAddFolderClick: () -> Unit,
    onImportDownloadsClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onImportDocumentsClick: () -> Unit,
    onRescanClick: () -> Unit,
    hasMediaPermission: Boolean = true,
    onRequestMediaPermission: () -> Unit = {},
    bottomOverlayPadding: Dp = 112.dp,
    gridState: LazyGridState = rememberLazyGridState(),
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var overflowMenuOpen by remember { mutableStateOf(false) }
    var coverPickerOpen by remember { mutableStateOf(false) }
    val prefs = uiState.preferences
    val columns = if (isExpandedScreen) prefs.gridColumnsExpanded else prefs.gridColumnsCompact
    val videos = uiState.displayedVideos
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val isScrolledDown by remember(gridState) {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 120
        }
    }

    val headerState = rememberOneUiReachabilityHeaderState(
        isAtTop = {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        },
        initialCollapsed = gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0
    )

    val groupedByDate = remember(videos, prefs.groupByDate) {
        if (!prefs.groupByDate) {
            emptyList()
        } else {
            videos.groupBy { Formatters.formatDateSectionHeader(it.dateAddedMs) }.entries.toList()
        }
    }

    val showPermissionBanner = !hasMediaPermission && onBackClick == null
    val showContinueWatching = onBackClick == null &&
        uiState.activeFilter == VideoFilter.ALL &&
        uiState.searchQuery.isBlank() &&
        uiState.continueWatching.isNotEmpty()

    val gridIndexVideos = remember(
        videos,
        groupedByDate,
        prefs.groupByDate,
        showPermissionBanner,
        showContinueWatching
    ) {
        if (videos.isEmpty()) {
            emptyList()
        } else {
            buildList {
                val firstVideo = videos.first()
                add(firstVideo) // filter_pills_row
                add(firstVideo) // count_sort_row
                if (showPermissionBanner) add(firstVideo)
                if (showContinueWatching) add(firstVideo)
                if (prefs.groupByDate) {
                    groupedByDate.forEach { (_, sectionVideos) ->
                        add(sectionVideos.firstOrNull() ?: firstVideo) // section header
                        addAll(sectionVideos)
                    }
                } else {
                    addAll(videos)
                }
            }
        }
    }

    val totalCountText = buildString {
        append("${videos.size} ${if (videos.size == 1) "video" else "videos"}")
        val totalMs = videos.sumOf { it.durationMs }
        if (totalMs > 0L) {
            append(" · ${Formatters.formatDuration(totalMs)}")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        OneUiReachabilityScaffold(
            title = headerTitle,
            subtitle = if (uiState.allVideos.isEmpty()) "0 videos" else totalCountText,
            headerState = headerState,
            eyebrow = headerEyebrow,
            headerCoverUri = headerCoverUri,
            onHeaderCoverClick = if (onSelectAlbumCover != null) ({ coverPickerOpen = true }) else null,
            onBackClick = onBackClick,
            onMenuClick = onMenuClick,
            isScrolledDown = isScrolledDown,
            isScrollInProgress = gridState.isScrollInProgress,
            onScrollToTop = { scope.launch { gridState.animateScrollToItem(0) } },
            scrollToTopBottomPadding = if (bottomOverlayPadding > 48.dp) bottomOverlayPadding - 16.dp else 20.dp,
            pinnedActions = {
                if (onSelectAlbumCover != null) {
                    OneUiCircleIconButton(
                        icon = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.cd_album_cover),
                        active = !headerCoverUri.isNullOrBlank(),
                        preferTooltipBelow = true,
                        onClick = { coverPickerOpen = true },
                        modifier = Modifier.testTag("album_cover_picker_button")
                    )
                }
                OneUiCircleIconButton(
                    icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    active = searchExpanded || uiState.searchQuery.isNotBlank(),
                    preferTooltipBelow = true,
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (searchExpanded) {
                            headerState.collapseImmediate()
                        } else {
                            onSearchQueryChange("")
                        }
                    },
                    modifier = Modifier.testTag("toggle_search_button")
                )
                OneUiCircleIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_grid_options),
                    preferTooltipBelow = true,
                    onClick = onOpenGridCustomizer,
                    modifier = Modifier.testTag("open_grid_customizer_button")
                )
                Box {
                    OneUiCircleIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "More Options",
                        preferTooltipBelow = true,
                        onClick = { overflowMenuOpen = true },
                        modifier = Modifier.testTag("gallery_overflow_menu_button")
                    )
                    DropdownMenu(
                        expanded = overflowMenuOpen,
                        onDismissRequest = { overflowMenuOpen = false },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        if (onSelectAlbumCover != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (headerCoverUri.isNullOrBlank()) {
                                                R.string.action_set_album_cover
                                            } else {
                                                R.string.action_change_album_cover
                                            }
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                onClick = {
                                    overflowMenuOpen = false
                                    coverPickerOpen = true
                                }
                            )
                            if (!headerCoverUri.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_remove_album_cover)) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                    onClick = {
                                        overflowMenuOpen = false
                                        onSelectAlbumCover(null)
                                    }
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text("Pick Videos") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = {
                                overflowMenuOpen = false
                                onPickVideosClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Link Local Folder") },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                            onClick = {
                                overflowMenuOpen = false
                                onAddFolderClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Browse All Files") },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                            onClick = {
                                overflowMenuOpen = false
                                onImportDocumentsClick()
                            }
                        )
                    }
                }
            },
            pinnedSubContent = {
                AnimatedVisibility(visible = uiState.isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
                AnimatedVisibility(
                    visible = searchExpanded && !uiState.isMultiSelectActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.action_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("search_videos_input")
                    )
                }
            }
        ) { topContentPadding ->
            if (uiState.allVideos.isEmpty()) {
                EmptyLocalLibraryState(
                    hasMediaPermission = hasMediaPermission,
                    onRequestMediaPermission = onRequestMediaPermission,
                    onAddFolderClick = onAddFolderClick,
                    onImportDownloadsClick = onImportDownloadsClick,
                    onPickVideosClick = onPickVideosClick,
                    onImportDocumentsClick = onImportDocumentsClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topContentPadding, bottom = navBarBottomDp + bottomOverlayPadding)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 18.dp,
                            top = topContentPadding + 4.dp,
                            bottom = navBarBottomDp + bottomOverlayPadding
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (columns >= 4) 8.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (columns >= 4) 10.dp else 12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("video_library_grid")
                    ) {
                    // OneMusic Frosted Filter Pill Row (All Videos & Favorites)
                    item(span = { GridItemSpan(maxLineSpan) }, key = "filter_pills_row") {
                        val visibleFilters = remember {
                            listOf(VideoFilter.ALL, VideoFilter.FAVORITES)
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(visibleFilters) { filter ->
                                val selected = uiState.activeFilter == filter
                                FrostedGlassPill(
                                    onClick = { onFilterChange(filter) },
                                    selected = selected,
                                    modifier = Modifier.testTag("filter_chip_${filter.name}")
                                ) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // OneMusic Metadata Count + Sort/Grid Pill Row ("VIDEOS (N)"   [⇅ Sort & Grid])
                    item(span = { GridItemSpan(maxLineSpan) }, key = "count_sort_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "VIDEOS (${videos.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FrostedGlassPill(
                                onClick = onOpenGridCustomizer,
                                selected = false,
                                modifier = Modifier.testTag("sort_pill_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = prefs.sortBy.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    // Compact one-tap permission prompt when full local video / Downloads access isn't granted yet
                    if (!hasMediaPermission && onBackClick == null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "media_permission_banner") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onRequestMediaPermission)
                                    .testTag("grant_video_access_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Auto-Sync Downloads & All Videos",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Grant video access so Downloads and new clips appear automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Allow",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Continue Watching OneMusic Hero Banner (only on main unfiltered home view)
                    if (onBackClick == null &&
                        uiState.activeFilter == VideoFilter.ALL &&
                        uiState.searchQuery.isBlank() &&
                        uiState.continueWatching.isNotEmpty()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "continue_watching_hero") {
                            ContinueWatchingStrip(
                                videos = uiState.continueWatching,
                                onPlay = { video -> onPlayVideo(video, uiState.continueWatching) }
                            )
                        }
                    }

                if (videos.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty_filter") {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_search_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.empty_search_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = {
                                    onSearchQueryChange("")
                                    onFilterChange(VideoFilter.ALL)
                                }) {
                                    Text("Reset filters")
                                }
                            }
                        }
                    }
                } else if (prefs.groupByDate) {
                    groupedByDate.forEach { (sectionLabel, sectionVideos) ->
                        item(span = { GridItemSpan(maxLineSpan) }, key = "section_$sectionLabel") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sectionLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${sectionVideos.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(sectionVideos, key = { it.uri }) { video ->
                            VideoCardSwitch(
                                video = video,
                                columns = columns,
                                prefs = prefs,
                                isSelected = video.uri in uiState.selectedUris,
                                isMultiSelect = uiState.isMultiSelectActive,
                                isInspected = uiState.inspectedVideoUri == video.uri,
                                onClick = {
                                    if (uiState.isMultiSelectActive) {
                                        onToggleSelect(video.uri)
                                    } else {
                                        onPlayVideo(video, videos)
                                    }
                                },
                                onLongClick = { onToggleSelect(video.uri) },
                                onInspect = { onInspectVideo(video) },
                                onToggleFavorite = { onToggleFavorite(video.uri) }
                            )
                        }
                    }
                } else {
                    items(videos, key = { it.uri }) { video ->
                        VideoCardSwitch(
                            video = video,
                            columns = columns,
                            prefs = prefs,
                            isSelected = video.uri in uiState.selectedUris,
                            isMultiSelect = uiState.isMultiSelectActive,
                            isInspected = uiState.inspectedVideoUri == video.uri,
                            onClick = {
                                if (uiState.isMultiSelectActive) {
                                    onToggleSelect(video.uri)
                                } else {
                                    onPlayVideo(video, videos)
                                }
                            },
                            onLongClick = { onToggleSelect(video.uri) },
                            onInspect = { onInspectVideo(video) },
                            onToggleFavorite = { onToggleFavorite(video.uri) }
                        )
                    }
                    }
                    }

                    OneUiGridQuickScrollbar(
                        gridState = gridState,
                        topPadding = topContentPadding,
                        bottomPadding = navBarBottomDp + bottomOverlayPadding,
                        onQuickScrollStart = { headerState.collapseImmediate() },
                        labelForItemIndex = { gridIndex ->
                            val video = gridIndexVideos.getOrNull(
                                gridIndex.coerceIn(0, (gridIndexVideos.size - 1).coerceAtLeast(0))
                            ) ?: return@OneUiGridQuickScrollbar null
                            when (prefs.sortBy) {
                                SortBy.NAME -> Formatters.formatAlphabetIndex(video.title)
                                SortBy.DATE_CREATED -> Formatters.formatMonthYear(video.dateAddedMs)
                                SortBy.RECENTLY_WATCHED -> Formatters.formatMonthYear(
                                    if (video.lastPlayedAtMs > 0L) video.lastPlayedAtMs else video.dateAddedMs
                                )
                                SortBy.DURATION -> Formatters.formatDuration(video.durationMs)
                                SortBy.SIZE -> Formatters.formatFileSize(video.sizeBytes)
                            }
                        }
                    )
                }
            }
        }

        // Floating Multi-Select Bar overlays cleanly above the header when active
        AnimatedVisibility(
            visible = uiState.isMultiSelectActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            MultiSelectHeaderBar(
                selectedCount = uiState.selectedUris.size,
                onClear = onClearSelection,
                onSelectAll = onSelectAll,
                onFavorite = onFavoriteSelected,
                onAddToPlaylist = onAddSelectedToPlaylist,
                onShare = onShareSelected,
                onRemove = onRemoveSelected
            )
        }

        if (coverPickerOpen && onSelectAlbumCover != null) {
            AlbumCoverPickerSheet(
                albumName = headerTitle,
                videos = albumVideosForCoverPicker.ifEmpty { videos },
                currentCoverUri = headerCoverUri,
                isExpandedScreen = isExpandedScreen,
                sortBy = prefs.sortBy,
                onSelectCover = onSelectAlbumCover,
                onDismiss = { coverPickerOpen = false }
            )
        }
    }
}

@Composable
private fun VideoCardSwitch(
    video: LocalVideoEntity,
    columns: Int,
    prefs: OneMediaPreferences,
    isSelected: Boolean,
    isMultiSelect: Boolean,
    isInspected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onInspect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    if (columns == 1) {
        VideoListRowCard(
            video = video,
            prefs = prefs,
            isSelected = isSelected,
            isMultiSelect = isMultiSelect,
            isInspected = isInspected,
            onClick = onClick,
            onLongClick = onLongClick,
            onInspect = onInspect,
            onToggleFavorite = onToggleFavorite
        )
    } else {
        VideoGridTileCard(
            video = video,
            columns = columns,
            prefs = prefs,
            isSelected = isSelected,
            isMultiSelect = isMultiSelect,
            isInspected = isInspected,
            onClick = onClick,
            onLongClick = onLongClick,
            onInspect = onInspect
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoGridTileCard(
    video: LocalVideoEntity,
    columns: Int,
    prefs: OneMediaPreferences,
    isSelected: Boolean,
    isMultiSelect: Boolean,
    isInspected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onInspect: () -> Unit
) {
    val compactTile = columns >= 3
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tile_select_scale"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderStroke = when {
        isSelected -> BorderStroke(2.2.dp, MaterialTheme.colorScheme.primary)
        isInspected -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
        isDark -> BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))
        else -> BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("video_grid_card_${video.uri.hashCode()}"),
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = borderStroke,
        tonalElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(prefs.tileAspectRatio.ratio)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            ) {
                LocalVideoThumbnail(
                    uriString = video.uri,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom scrim for badge contrast
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )

                // Top-left multi-selection check
                if (isMultiSelect) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color(0x88000000)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Top-right favorite indicator or info trigger
                if (!isMultiSelect) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (video.isFavorite) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0x990C0E14),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Favorite",
                                        tint = Color(0xFFFF6E7F),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        if (!compactTile) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0x990C0E14),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onInspect)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_video_info),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom-right duration badge
                if (prefs.showDurationBadge) {
                    VideoOverlayBadge(
                        text = Formatters.formatDuration(video.durationMs),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(if (compactTile) 6.dp else 8.dp)
                    )
                }
            }

            // Below-thumbnail metadata section (file size badging omitted on cards for a clean gallery)
            val showFooter = prefs.showVideoTitle || (prefs.showCreationDate && video.dateAddedMs > 0L)

            if (showFooter) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (compactTile) 8.dp else 12.dp,
                            vertical = if (compactTile) 7.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (prefs.showVideoTitle) {
                        Text(
                            text = video.title,
                            style = if (compactTile) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (prefs.showCreationDate && video.dateAddedMs > 0L) {
                        Text(
                            text = Formatters.formatDateShort(video.dateAddedMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListRowCard(
    video: LocalVideoEntity,
    prefs: OneMediaPreferences,
    isSelected: Boolean,
    isMultiSelect: Boolean,
    isInspected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onInspect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("video_list_card_${video.uri.hashCode()}"),
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = when {
            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isInspected -> BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
            isDark -> BorderStroke(1.dp, Color.White.copy(alpha = 0.13f))
            else -> BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        },
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(134.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                LocalVideoThumbnail(
                    uriString = video.uri,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (prefs.showDurationBadge) {
                    VideoOverlayBadge(
                        text = Formatters.formatDuration(video.durationMs),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (prefs.showVideoTitle) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = video.folderName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (prefs.showCreationDate && video.dateAddedMs > 0L) {
                    Text(
                        text = Formatters.formatDateShort(video.dateAddedMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isMultiSelect) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_favorite),
                            tint = if (video.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onInspect) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.cd_video_info),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingStrip(
    videos: List<LocalVideoEntity>,
    onPlay: (LocalVideoEntity) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val featured = videos.firstOrNull() ?: return
    val accent = MaterialTheme.colorScheme.primary

    // OneMusic "NOW PLAYING"-style Hero Resume Card + compact remaining horizontal pills
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) {
                accent.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                1.dp,
                if (isDark) accent.copy(alpha = 0.36f) else accent.copy(alpha = 0.28f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable { onPlay(featured) }
                .testTag("continue_watching_hero_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    LocalVideoThumbnail(
                        uriString = featured.uri,
                        contentDescription = featured.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.24f),
                        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "CONTINUE WATCHING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.5.sp
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = featured.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${Formatters.formatDuration(featured.lastPlayedPositionMs)} / ${Formatters.formatDuration(featured.durationMs)} · ${featured.folderName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = accent,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onPlay(featured) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.action_resume),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiSelectHeaderBar(
    selectedCount: Int,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = "$selectedCount selected",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Row {
                IconButton(onClick = onSelectAll) {
                    Icon(
                        imageVector = Icons.Rounded.SelectAll,
                        contentDescription = stringResource(R.string.action_select_all),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = stringResource(R.string.action_favorite),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onAddToPlaylist) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = stringResource(R.string.action_add_to_playlist),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.action_share),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_remove),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyLocalLibraryState(
    hasMediaPermission: Boolean = true,
    onRequestMediaPermission: () -> Unit = {},
    onAddFolderClick: () -> Unit,
    onImportDownloadsClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onImportDocumentsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f) else MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(
                1.dp,
                if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_gallery_hero_1797337133089),
                    contentDescription = stringResource(R.string.cd_empty_gallery_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(22.dp))
                )

                Text(
                    text = stringResource(R.string.empty_library_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (!hasMediaPermission) {
                        "Allow video library access to automatically load your Downloads, Camera, and local folders every time you open OneMedia."
                    } else {
                        stringResource(R.string.empty_library_body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                if (!hasMediaPermission) {
                    Button(
                        onClick = onRequestMediaPermission,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_grant_access_button")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Allow Video Library Access",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddFolderClick,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_add_folder_button")
                    ) {
                        Icon(
                            Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onPickVideosClick,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_pick_videos_button")
                    ) {
                        Icon(
                            Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo Picker", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                TextButton(
                    onClick = onImportDocumentsClick,
                    modifier = Modifier.testTag("empty_import_files_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Browse All Files")
                }
            }
        }
    }
}
