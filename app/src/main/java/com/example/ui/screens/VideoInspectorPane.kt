package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LocalVideoEntity
import com.example.ui.components.ExpressiveWavyScrubber
import com.example.ui.components.FrostedGlassCircleButton
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.components.OneUiGroupedCard
import com.example.ui.components.VideoOverlayBadge
import com.example.util.Formatters

@Composable
fun VideoInspectorContent(
    video: LocalVideoEntity,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemove: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var activeSegment by remember { mutableIntStateOf(0) } // 0 = Preview, 1 = Properties

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // OneMusic-style Top Control Row: [Collapse]  [Preview | Details]  [Share]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onClose != null) {
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onClose,
                    size = 42.dp,
                    iconSize = 22.dp,
                    tintColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("close_inspector_button")
                )
            } else {
                Spacer(modifier = Modifier.size(42.dp))
            }

            // Segmented Frosted Glass Pill Switcher (matching OneMusic's Artwork / Lyrics pill)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape
                    )
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Preview", "Details").forEachIndexed { idx, label ->
                    val selected = activeSegment == idx
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .clickable { activeSegment = idx }
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FrostedGlassCircleButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share",
                onClick = onShare,
                size = 42.dp,
                iconSize = 19.dp,
                tintColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                iconTint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("inspector_share_button")
            )
        }

        if (activeSegment == 0) {
            // Hero Preview Card (matching OneMusic's floating rounded artwork preview)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                    .clickable(onClick = onPlay)
            ) {
                LocalVideoThumbnail(
                    uriString = video.uri,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize()
                )
                VideoOverlayBadge(
                    text = video.resolutionTag,
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                VideoOverlayBadge(
                    text = Formatters.formatDuration(video.durationMs),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                )
            }

            // Title + Folder Metadata + Frosted Favorite Circle (matching OneMusic right-pane metadata row)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.folderName} · ${Formatters.formatFileSize(video.sizeBytes)} · ${Formatters.formatDateShort(video.dateAddedMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FrostedGlassCircleButton(
                    icon = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (video.isFavorite) "Favorited" else "Favorite",
                    onClick = onToggleFavorite,
                    size = 44.dp,
                    iconSize = 20.dp,
                    accentGlow = video.isFavorite,
                    tintColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = if (video.isFavorite) Color(0xFFFF6E7F) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("inspector_favorite_button")
                )
            }

            // Material 3 Expressive Wavy Watch Progress Bar (matching OneMusic's signature wavy scrubber)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveWavyScrubber(
                    progress = video.progressFraction,
                    isPlaying = false,
                    onScrubStart = {},
                    onScrubChange = {},
                    onScrubFinished = {},
                    activeStartColor = MaterialTheme.colorScheme.primary,
                    activeEndColor = MaterialTheme.colorScheme.tertiary,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                    thumbColor = MaterialTheme.colorScheme.primary,
                    interactive = false
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Formatters.formatDuration(video.lastPlayedPositionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bottom Frosted Circular Transport & Utility Cluster (matching OneMusic bottom circles)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    onClick = onAddToPlaylist,
                    size = 48.dp,
                    iconSize = 21.dp,
                    tintColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("inspector_playlist_button")
                )
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.action_play_now),
                    onClick = onPlay,
                    size = 66.dp,
                    iconSize = 34.dp,
                    accentGlow = true,
                    accentColor = MaterialTheme.colorScheme.primary,
                    iconTint = Color.White,
                    modifier = Modifier.testTag("inspector_play_button")
                )
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove from library",
                    onClick = onRemove,
                    size = 48.dp,
                    iconSize = 21.dp,
                    tintColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("inspector_remove_button")
                )
            }
        } else {
            // Technical Media Properties Card
            OneUiGroupedCard(title = "Media Properties") {
                MetadataRow("File Name", video.fileName)
                MetadataDivider()
                MetadataRow("Duration", Formatters.formatDuration(video.durationMs))
                MetadataDivider()
                MetadataRow("File Size", Formatters.formatFileSize(video.sizeBytes))
                MetadataDivider()
                MetadataRow(
                    "Resolution",
                    if (video.width > 0 && video.height > 0) "${video.width} × ${video.height} (${video.resolutionTag})" else "Unknown"
                )
                MetadataDivider()
                MetadataRow("Created / Modified", Formatters.formatDateTimeFull(video.dateAddedMs))
                MetadataDivider()
                MetadataRow("Format", video.mimeType)
                if (video.bitrate > 0L) {
                    MetadataDivider()
                    MetadataRow("Bitrate", Formatters.formatBitrate(video.bitrate))
                }
                if (video.frameRate > 0f) {
                    MetadataDivider()
                    MetadataRow("Frame Rate", "${video.frameRate.toInt()} fps")
                }
                MetadataDivider()
                MetadataRow("Folder", video.folderName)
                MetadataDivider()
                MetadataRow("Times Watched", "${video.playCount}")
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetadataDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoInspectorBottomSheet(
    video: LocalVideoEntity,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemove: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(modifier = Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            VideoInspectorContent(
                video = video,
                onPlay = onPlay,
                onToggleFavorite = onToggleFavorite,
                onShare = onShare,
                onAddToPlaylist = onAddToPlaylist,
                onRemove = onRemove
            )
        }
    }
}
