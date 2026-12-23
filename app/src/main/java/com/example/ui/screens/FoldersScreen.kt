package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlbumSortBy
import com.example.data.model.SortOrder
import com.example.data.model.VideoFolderSummary
import com.example.ui.components.FrostedGlassPill
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.components.OneUiCircleIconButton
import com.example.ui.components.OneUiGridQuickScrollbar
import com.example.ui.components.OneUiReachabilityScaffold
import com.example.ui.components.VideoOverlayBadge
import com.example.ui.components.rememberOneUiReachabilityHeaderState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    folders: List<VideoFolderSummary>,
    albumCoverUris: Map<String, String> = emptyMap(),
    albumSortBy: AlbumSortBy,
    albumSortOrder: SortOrder,
    isExpandedScreen: Boolean,
    onAlbumSortChange: (AlbumSortBy, SortOrder) -> Unit,
    onFolderClick: (VideoFolderSummary) -> Unit,
    onHideAlbum: (String) -> Unit = {},
    onAddFolderClick: () -> Unit,
    onImportDownloadsClick: () -> Unit,
    onRescanClick: () -> Unit,
    onMenuClick: (() -> Unit)? = null,
    bottomOverlayPadding: Dp = 112.dp,
    gridState: LazyGridState = rememberLazyGridState(),
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var longPressedFolder by remember { mutableStateOf<VideoFolderSummary?>(null) }
    val haptics = LocalHapticFeedback.current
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

    val displayedFolders = remember(folders, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            folders
        } else {
            folders.filter { it.folderName.contains(trimmed, ignoreCase = true) }
        }
    }

    val orderDescription = when (albumSortBy) {
        AlbumSortBy.DATE -> if (albumSortOrder == SortOrder.DESCENDING) "Newest" else "Oldest"
        AlbumSortBy.NAME -> if (albumSortOrder == SortOrder.ASCENDING) "A–Z" else "Z–A"
        AlbumSortBy.SIZE -> if (albumSortOrder == SortOrder.DESCENDING) "Largest" else "Smallest"
        AlbumSortBy.VIDEO_COUNT -> if (albumSortOrder == SortOrder.DESCENDING) "Most" else "Fewest"
    }

    OneUiReachabilityScaffold(
        title = stringResource(R.string.nav_albums),
        subtitle = "${displayedFolders.size} ${if (displayedFolders.size == 1) "album" else "albums"} · ${displayedFolders.sumOf { it.videoCount }} videos",
        headerState = headerState,
        onMenuClick = onMenuClick,
        isScrolledDown = isScrolledDown,
        isScrollInProgress = gridState.isScrollInProgress,
        onScrollToTop = { scope.launch { gridState.animateScrollToItem(0) } },
        scrollToTopBottomPadding = if (bottomOverlayPadding > 48.dp) bottomOverlayPadding - 16.dp else 20.dp,
        modifier = modifier,
        pinnedActions = {
            if (folders.isNotEmpty()) {
                OneUiCircleIconButton(
                    icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_albums),
                    active = searchOpen || searchQuery.isNotBlank(),
                    onClick = {
                        searchOpen = !searchOpen
                        if (searchOpen) {
                            headerState.collapseImmediate()
                        } else {
                            searchQuery = ""
                        }
                    },
                    modifier = Modifier.testTag("albums_search_toggle_button")
                )
            }
            OneUiCircleIconButton(
                icon = Icons.Rounded.CreateNewFolder,
                contentDescription = stringResource(R.string.action_add_folder),
                onClick = onAddFolderClick,
                modifier = Modifier.testTag("folders_add_button")
            )
        },
        pinnedSubContent = {
            AnimatedVisibility(visible = searchOpen && folders.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.albums_search_placeholder)) },
                    singleLine = true,
                    shape = CircleShape,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("albums_search_input")
                )
            }
        }
    ) { topContentPadding ->
        if (folders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = topContentPadding,
                        bottom = navBarBottomDp + bottomOverlayPadding
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.empty_folders_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Link device folders like Movies or Camera to browse them as albums.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onAddFolderClick,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_folders_link_button")
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Folder", maxLines = 1)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(if (isExpandedScreen) 3 else 2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 20.dp,
                        top = topContentPadding + 4.dp,
                        bottom = navBarBottomDp + bottomOverlayPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("folders_grid")
                ) {
                // Frosted Glass Album Sort & Order Filter Bar inside the flowing grid
                item(span = { GridItemSpan(maxLineSpan) }, key = "albums_sort_bar_header") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("albums_sort_bar")
                    ) {
                        items(AlbumSortBy.entries, key = { it.name }) { option ->
                            val selected = albumSortBy == option
                            FrostedGlassPill(
                                selected = selected,
                                onClick = {
                                    if (selected) {
                                        val flipped = if (albumSortOrder == SortOrder.DESCENDING) {
                                            SortOrder.ASCENDING
                                        } else {
                                            SortOrder.DESCENDING
                                        }
                                        onAlbumSortChange(option, flipped)
                                    } else {
                                        val defaultOrder = if (option == AlbumSortBy.NAME) {
                                            SortOrder.ASCENDING
                                        } else {
                                            SortOrder.DESCENDING
                                        }
                                        onAlbumSortChange(option, defaultOrder)
                                    }
                                },
                                modifier = Modifier.testTag("album_sort_${option.name.lowercase()}")
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = if (albumSortOrder == SortOrder.ASCENDING) {
                                            Icons.Rounded.ArrowUpward
                                        } else {
                                            Icons.Rounded.ArrowDownward
                                        },
                                        contentDescription = orderDescription,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        item(key = "album_sort_direction") {
                            FrostedGlassPill(
                                selected = false,
                                onClick = {
                                    val flipped = if (albumSortOrder == SortOrder.DESCENDING) {
                                        SortOrder.ASCENDING
                                    } else {
                                        SortOrder.DESCENDING
                                    }
                                    onAlbumSortChange(albumSortBy, flipped)
                                },
                                modifier = Modifier.testTag("album_sort_order_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Toggle sort direction",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = orderDescription,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (displayedFolders.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "no_matching_albums") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching albums",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try a different album name or clear your search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(displayedFolders, key = { it.folderName }) { folder ->
                        FolderAlbumCard(
                            folder = folder,
                            customCoverUri = albumCoverUris[folder.folderName],
                            isDark = isDark,
                            onClick = { onFolderClick(folder) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                longPressedFolder = folder
                            }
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
                        if (displayedFolders.isEmpty()) return@OneUiGridQuickScrollbar null
                        // Index 0 is the sort bar header
                        val folderIndex = (gridIndex - 1).coerceIn(0, displayedFolders.lastIndex)
                        val folder = displayedFolders[folderIndex]
                        when (albumSortBy) {
                            AlbumSortBy.NAME -> Formatters.formatAlphabetIndex(folder.folderName)
                            AlbumSortBy.DATE -> Formatters.formatMonthYear(folder.latestDateMs)
                            AlbumSortBy.SIZE -> Formatters.formatFileSize(folder.totalSizeBytes)
                            AlbumSortBy.VIDEO_COUNT -> "${folder.videoCount} videos"
                        }
                    }
                )
            }
        }
    }

    longPressedFolder?.let { targetFolder ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val previewUri = albumCoverUris[targetFolder.folderName] ?: targetFolder.previewUris.firstOrNull()
        ModalBottomSheet(
            onDismissRequest = { longPressedFolder = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewUri != null) {
                            LocalVideoThumbnail(
                                uriString = previewUri,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = targetFolder.folderName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${targetFolder.videoCount} ${if (targetFolder.videoCount == 1) "video" else "videos"} · ${Formatters.formatFileSize(targetFolder.totalSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Hiding this album removes it and its videos from OneMedia without deleting any files. You can unhide it anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { longPressedFolder = null },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val name = targetFolder.folderName
                            longPressedFolder = null
                            onHideAlbum(name)
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("confirm_hide_album_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hide Album", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderAlbumCard(
    folder: VideoFolderSummary,
    customCoverUri: String?,
    isDark: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("folder_card_${folder.folderName}"),
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isDark) Color.White.copy(alpha = 0.13f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        tonalElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                if (!customCoverUri.isNullOrBlank()) {
                    LocalVideoThumbnail(
                        uriString = customCoverUri,
                        contentDescription = folder.folderName,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (folder.previewUris.size >= 4) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            LocalVideoThumbnail(
                                uriString = folder.previewUris[0],
                                contentDescription = null,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                            LocalVideoThumbnail(
                                uriString = folder.previewUris[1],
                                contentDescription = null,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            LocalVideoThumbnail(
                                uriString = folder.previewUris[2],
                                contentDescription = null,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                            LocalVideoThumbnail(
                                uriString = folder.previewUris[3],
                                contentDescription = null,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            )
                        }
                    }
                } else if (folder.previewUris.isNotEmpty()) {
                    LocalVideoThumbnail(
                        uriString = folder.previewUris.first(),
                        contentDescription = folder.folderName,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                VideoOverlayBadge(
                    text = "${folder.videoCount} ${if (folder.videoCount == 1) "video" else "videos"}",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = folder.folderName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${Formatters.formatFileSize(folder.totalSizeBytes)} · ${Formatters.formatDuration(folder.totalDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
