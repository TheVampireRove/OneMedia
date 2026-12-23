package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppFontOption
import com.example.data.model.LinkedFolderEntity
import com.example.data.model.ProgressBarColorTheme
import com.example.data.model.ProgressBarStyle
import com.example.data.model.StartupTab
import com.example.data.model.VideoEndBehavior
import com.example.data.model.VideoFolderSummary
import com.example.data.prefs.OneMediaPreferences
import com.example.ui.components.ExpressiveWavyScrubber
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.components.OneUiGroupedCard
import com.example.ui.components.OneUiListQuickScrollbar
import com.example.ui.components.OneUiReachabilityScaffold
import com.example.ui.components.ThemeColorPickerSheet
import com.example.ui.components.formatHexRgb
import com.example.ui.components.rememberOneUiReachabilityHeaderState
import com.example.ui.components.resolveProgressBarColorStops
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.OneUiPalette
import com.example.ui.theme.bodyFontFamily
import com.example.ui.theme.displayFontFamily
import com.example.ui.theme.readableContentColorOn
import com.example.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: OneMediaPreferences,
    linkedFolders: List<LinkedFolderEntity>,
    allAlbums: List<VideoFolderSummary>,
    totalVideos: Int,
    totalSizeBytes: Long,
    totalDurationMs: Long,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentPaletteChange: (OneUiPalette) -> Unit,
    onCustomAccentColorChange: (Int) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onVideoEndBehaviorChange: (VideoEndBehavior) -> Unit,
    onAutoResumeChange: (Boolean) -> Unit,
    onGesturesChange: (Boolean) -> Unit,
    onShowTabletopFilmstripChange: (Boolean) -> Unit,
    onDefaultStartupTabChange: (StartupTab) -> Unit,
    onAppFontChange: (AppFontOption) -> Unit,
    onProgressBarStyleChange: (ProgressBarStyle) -> Unit,
    onProgressBarColorThemeChange: (ProgressBarColorTheme) -> Unit,
    onSetAlbumHidden: (String, Boolean) -> Unit,
    hasMediaPermission: Boolean,
    onRequestMediaPermission: () -> Unit,
    onAddFolderClick: () -> Unit,
    onImportDownloadsClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onRescanClick: () -> Unit,
    onUnlinkFolder: (String) -> Unit,
    onMenuClick: (() -> Unit)? = null,
    bottomOverlayPadding: Dp = 112.dp,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val supportsMonet = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    var showCustomColorPicker by remember { mutableStateOf(false) }
    var fontDropdownExpanded by remember { mutableStateOf(false) }
    var scrubberStyleDropdownExpanded by remember { mutableStateOf(false) }
    var showAllAlbumsInSettings by remember { mutableStateOf(false) }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        labelColor = colorScheme.onSurface,
        iconColor = colorScheme.onSurfaceVariant,
        selectedContainerColor = colorScheme.primaryContainer,
        selectedLabelColor = colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = colorScheme.onPrimaryContainer
    )

    val isScrolledDown by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120
        }
    }
    val headerState = rememberOneUiReachabilityHeaderState(
        isAtTop = {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        },
        initialCollapsed = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
    )

    OneUiReachabilityScaffold(
        title = "Settings",
        subtitle = "One UI 9.0 · Monet Engine & Player",
        headerState = headerState,
        eyebrow = "Preferences",
        onMenuClick = onMenuClick,
        isScrolledDown = isScrolledDown,
        isScrollInProgress = listState.isScrollInProgress,
        onScrollToTop = { scope.launch { listState.animateScrollToItem(0) } },
        scrollToTopBottomPadding = if (bottomOverlayPadding > 48.dp) bottomOverlayPadding - 16.dp else 20.dp,
        modifier = modifier
    ) { topContentPadding ->
        val settingsSectionLabels = remember {
            listOf(
                "Startup",
                "Theme",
                "Fonts",
                "Playback",
                "Progress Bar",
                "Albums",
                "Folders",
                "Library"
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 20.dp,
                    top = topContentPadding + 6.dp,
                    bottom = navBarBottomDp + bottomOverlayPadding
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
            // Startup & Navigation
            item(key = "startup_navigation") {
                OneUiGroupedCard(title = stringResource(R.string.settings_startup_section)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_default_tab_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_default_tab_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StartupTab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    StartupTab.VIDEOS -> Icons.Rounded.VideoLibrary
                                    StartupTab.ALBUMS -> Icons.Rounded.PhotoAlbum
                                    StartupTab.COLLECTIONS -> Icons.Rounded.CollectionsBookmark
                                    StartupTab.SETTINGS -> Icons.Rounded.Settings
                                }
                                FilterChip(
                                    selected = preferences.defaultStartupTab == tab,
                                    onClick = { onDefaultStartupTabChange(tab) },
                                    label = { Text(tab.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    colors = chipColors,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("startup_tab_${tab.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Appearance & Monet Theme Engine + 16M Custom Color Wheel & HEX
            item(key = "theme_engine") {
                val activeThemeSummary = when {
                    preferences.useCustomAccentColor -> "Custom ${formatHexRgb(preferences.customAccentArgb)}"
                    preferences.useDynamicColor && supportsMonet -> "Monet active"
                    else -> preferences.accentPalette.displayName
                }

                OneUiGroupedCard(title = "One UI 9.0 & Android Monet Theme") {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Appearance Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppearanceMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.appearanceMode == mode,
                                    onClick = { onAppearanceModeChange(mode) },
                                    label = { Text(mode.displayName) },
                                    colors = chipColors,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("appearance_mode_${mode.name}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // Android Monet Dynamic Color Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = supportsMonet) {
                                onDynamicColorChange(!preferences.useDynamicColor)
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Android Monet Engine",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = if (supportsMonet) {
                                        "Extract adaptive wallpaper palette automatically"
                                    } else {
                                        "Requires Android 12+ (using One UI palette)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.useDynamicColor && !preferences.useCustomAccentColor && supportsMonet,
                            onCheckedChange = onDynamicColorChange,
                            enabled = supportsMonet,
                            modifier = Modifier.testTag("monet_toggle_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // One UI Curated Accent Palettes
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "One UI Accent Palette",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = activeThemeSummary,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OneUiPalette.entries.forEach { palette ->
                                val selected = preferences.accentPalette == palette &&
                                    !preferences.useCustomAccentColor &&
                                    !(preferences.useDynamicColor && supportsMonet)
                                val swatchColor = Color(palette.previewHex)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onAccentPaletteChange(palette) }
                                            .testTag("palette_swatch_${palette.name}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(3.dp, colorScheme.onSurface, CircleShape)
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = palette.displayName,
                                                    tint = readableContentColorOn(swatchColor),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = palette.displayName.substringBefore(' '),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // 16 Million Color Wheel & HEX Code Theme Picker Trigger
                        val customColor = Color(preferences.customAccentArgb)
                        val spectrumBrush = remember {
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFF3B30),
                                    Color(0xFFFFCC00),
                                    Color(0xFF34C759),
                                    Color(0xFF00C7BE),
                                    Color(0xFF007AFF),
                                    Color(0xFFAF52DE),
                                    Color(0xFFFF2D55),
                                    Color(0xFFFF3B30)
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (preferences.useCustomAccentColor) {
                                colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = if (preferences.useCustomAccentColor) 1.5.dp else 1.dp,
                                color = if (preferences.useCustomAccentColor) {
                                    colorScheme.primary
                                } else {
                                    colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { showCustomColorPicker = true }
                                .testTag("open_custom_color_wheel_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(spectrumBrush)
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (preferences.useCustomAccentColor) customColor else colorScheme.surface
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ColorLens,
                                        contentDescription = null,
                                        tint = if (preferences.useCustomAccentColor) {
                                            readableContentColorOn(customColor)
                                        } else {
                                            colorScheme.onSurface
                                        },
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Custom Color Wheel & HEX",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (preferences.useCustomAccentColor) {
                                            "Active: ${formatHexRgb(preferences.customAccentArgb)} · Tap to change"
                                        } else {
                                            "Choose from 16.7 million colors or enter a HEX code"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = if (preferences.useCustomAccentColor) {
                                            formatHexRgb(preferences.customAccentArgb)
                                        } else {
                                            "Pick"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // App Font & Typography (Compact Dropdown Selector)
            item(key = "app_font") {
                val activeFont = preferences.appFont
                val activeDisplayFamily = displayFontFamily(activeFont)
                val activeBodyFamily = bodyFontFamily(activeFont)
                val chevronRotation by animateFloatAsState(
                    targetValue = if (fontDropdownExpanded) 180f else 0f,
                    label = "font_dropdown_chevron"
                )

                OneUiGroupedCard(title = stringResource(R.string.settings_font_section)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.FontDownload,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_font_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_font_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    width = if (fontDropdownExpanded) 1.5.dp else 1.dp,
                                    color = if (fontDropdownExpanded) colorScheme.primary else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { fontDropdownExpanded = true }
                                    .testTag("app_font_dropdown_trigger")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Aa",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = activeDisplayFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeFont.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = activeDisplayFamily
                                            ),
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activeFont.tagline,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = activeBodyFamily
                                            ),
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose app font",
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .rotate(chevronRotation)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = fontDropdownExpanded,
                                onDismissRequest = { fontDropdownExpanded = false },
                                shape = RoundedCornerShape(22.dp),
                                containerColor = colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .heightIn(max = 360.dp)
                                    .testTag("app_font_dropdown_menu")
                            ) {
                                AppFontOption.entries.forEach { option ->
                                    val selected = preferences.appFont == option
                                    val optionDisplayFont = displayFontFamily(option)
                                    val optionBodyFont = bodyFontFamily(option)
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = option.displayName,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = optionDisplayFont,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = option.tagline,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = optionBodyFont
                                                    ),
                                                    color = colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "Aa",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontFamily = optionDisplayFont,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            onAppFontChange(option)
                                            fontDropdownExpanded = false
                                        },
                                        modifier = Modifier.testTag("app_font_option_${option.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Video Player Preferences
            item(key = "player_prefs") {
                OneUiGroupedCard(title = "Native Video Player") {
                    SettingsSwitchItem(
                        title = "Auto-Resume Playback",
                        subtitle = "Continue local videos from where you left off",
                        checked = preferences.autoResumePlayback,
                        onCheckedChange = onAutoResumeChange,
                        tag = "setting_auto_resume"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "When a Video Ends",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = preferences.videoEndBehavior.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoEndBehavior.entries.forEach { behavior ->
                                val icon = when (behavior) {
                                    VideoEndBehavior.PLAY_NEXT -> Icons.Rounded.SkipNext
                                    VideoEndBehavior.REPLAY -> Icons.Rounded.RepeatOne
                                    VideoEndBehavior.STOP -> Icons.Rounded.StopCircle
                                }
                                FilterChip(
                                    selected = preferences.videoEndBehavior == behavior,
                                    onClick = { onVideoEndBehaviorChange(behavior) },
                                    label = { Text(behavior.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    colors = chipColors,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("video_end_behavior_${behavior.name.lowercase()}")
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsSwitchItem(
                        title = "Swipe & Hold Gestures",
                        subtitle = "Slide for brightness, volume, seek, and hold for 2x speed",
                        checked = preferences.enablePlayerGestures,
                        onCheckedChange = onGesturesChange,
                        tag = "setting_player_gestures"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsSwitchItem(
                        title = "Tabletop Mode Film Strip",
                        subtitle = "Show the Up Next video thumbnail strip along the bottom of Tabletop Mode",
                        checked = preferences.showTabletopFilmstrip,
                        onCheckedChange = onShowTabletopFilmstripChange,
                        tag = "setting_tabletop_filmstrip"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default Playback Speed",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                                FilterChip(
                                    selected = kotlin.math.abs(preferences.defaultPlaybackSpeed - speed) < 0.01f,
                                    onClick = { onDefaultSpeedChange(speed) },
                                    label = { Text("${speed}x") },
                                    colors = chipColors,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Video Progress Bar Style & Color Customization (Scrubber Design as Compact Dropdown)
            item(key = "progress_bar_style") {
                var previewProgress by remember { mutableFloatStateOf(0.56f) }
                val scrubberChevronRotation by animateFloatAsState(
                    targetValue = if (scrubberStyleDropdownExpanded) 180f else 0f,
                    label = "scrubber_dropdown_chevron"
                )

                OneUiGroupedCard(title = "Video Progress Bar Style") {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Live Interactive Scrubber Preview
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF0E1018),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preferences.progressBarStyle.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = preferences.progressBarColorTheme.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                ExpressiveWavyScrubber(
                                    progress = previewProgress,
                                    isPlaying = true,
                                    onScrubStart = { previewProgress = it },
                                    onScrubChange = { previewProgress = it },
                                    onScrubFinished = { previewProgress = it },
                                    activeStartColor = colorScheme.primary,
                                    activeEndColor = colorScheme.tertiary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                    thumbColor = colorScheme.primary,
                                    style = preferences.progressBarStyle,
                                    colorTheme = preferences.progressBarColorTheme,
                                    modifier = Modifier.testTag("settings_progress_preview_scrubber")
                                )
                            }
                        }

                        // Color & Gradient Controls
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Color & Gradient",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = preferences.progressBarColorTheme.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(ProgressBarColorTheme.entries, key = { it.name }) { theme ->
                                    val selected = preferences.progressBarColorTheme == theme
                                    val stops = resolveProgressBarColorStops(
                                        colorTheme = theme,
                                        defaultStart = colorScheme.primary,
                                        defaultEnd = colorScheme.tertiary
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.width(56.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onProgressBarColorThemeChange(theme) }
                                                .testTag("settings_progress_color_${theme.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(stops))
                                                    .then(
                                                        if (selected) {
                                                            Modifier.border(2.5.dp, colorScheme.onSurface, CircleShape)
                                                        } else {
                                                            Modifier.border(1.dp, colorScheme.outlineVariant, CircleShape)
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = theme.displayName,
                                                        tint = readableContentColorOn(stops.first()),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = theme.displayName.substringBefore(' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Compact Dropdown List for Scrubber Design
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Scrubber Design",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                    border = BorderStroke(
                                        width = if (scrubberStyleDropdownExpanded) 1.5.dp else 1.dp,
                                        color = if (scrubberStyleDropdownExpanded) colorScheme.primary else colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { scrubberStyleDropdownExpanded = true }
                                        .testTag("scrubber_style_dropdown_trigger")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                            Text(
                                                text = preferences.progressBarStyle.displayName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = preferences.progressBarStyle.tagline,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Choose scrubber design",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .rotate(scrubberChevronRotation)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = scrubberStyleDropdownExpanded,
                                    onDismissRequest = { scrubberStyleDropdownExpanded = false },
                                    shape = RoundedCornerShape(22.dp),
                                    containerColor = colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .heightIn(max = 360.dp)
                                        .testTag("scrubber_style_dropdown_menu")
                                ) {
                                    ProgressBarStyle.entries.forEach { option ->
                                        val selected = preferences.progressBarStyle == option
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = option.displayName,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = option.tagline,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            },
                                            trailingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                onProgressBarStyleChange(option)
                                                scrubberStyleDropdownExpanded = false
                                            },
                                            modifier = Modifier.testTag("settings_progress_style_${option.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Album Visibility (Hide & Unhide Albums without deleting files)
            item(key = "album_visibility") {
                val hiddenCount = allAlbums.count { it.folderName in preferences.hiddenAlbums }
                val collapsedLimit = maxOf(6, hiddenCount + 3)
                val visibleList = if (showAllAlbumsInSettings || allAlbums.size <= collapsedLimit) {
                    allAlbums
                } else {
                    allAlbums.take(collapsedLimit)
                }

                OneUiGroupedCard(title = "Album Visibility") {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (hiddenCount > 0) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hide & Unhide Albums",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = if (hiddenCount > 0) {
                                        "$hiddenCount hidden · Hidden albums and their videos stay safe on your device"
                                    } else {
                                        "Hide albums and their videos from view without deleting any files"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (allAlbums.isEmpty()) {
                            Text(
                                text = "No video albums found yet. Once albums appear, you can hide or unhide them here or by pressing and holding any album.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            visibleList.forEachIndexed { idx, album ->
                                val isHidden = album.folderName in preferences.hiddenAlbums
                                if (idx > 0) {
                                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val previewUri = preferences.albumCoverUris[album.folderName]
                                            ?: album.previewUris.firstOrNull()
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
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (isHidden) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.55f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VisibilityOff,
                                                    contentDescription = "Hidden album",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.folderName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("${album.videoCount} ${if (album.videoCount == 1) "video" else "videos"}")
                                                if (isHidden) append(" · Hidden")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (isHidden) {
                                        Button(
                                            onClick = { onSetAlbumHidden(album.folderName, false) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.primaryContainer,
                                                contentColor = colorScheme.onPrimaryContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("unhide_album_btn_${album.folderName}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Unhide", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onSetAlbumHidden(album.folderName, true) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = colorScheme.onSurface
                                            ),
                                            border = BorderStroke(1.dp, colorScheme.outline),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("hide_album_btn_${album.folderName}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Hide", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                        }
                                    }
                                }
                            }

                            if (allAlbums.size > collapsedLimit) {
                                TextButton(
                                    onClick = { showAllAlbumsInSettings = !showAllAlbumsInSettings },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("toggle_all_albums_visibility_list")
                                ) {
                                    Text(
                                        text = if (showAllAlbumsInSettings) {
                                            "Show fewer albums"
                                        } else {
                                            "Show all ${allAlbums.size} albums"
                                        },
                                        color = colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Linked Local Folders & Auto-Sync Permission
            item(key = "linked_folders") {
                OneUiGroupedCard(title = "Local Library Sources") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !hasMediaPermission) { onRequestMediaPermission() }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Device Videos & Downloads Auto-Sync",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (hasMediaPermission) {
                                    "Active · Downloads, Camera & local albums sync automatically on launch"
                                } else {
                                    "Grant video media access to auto-sync the entire Downloads folder"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasMediaPermission) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Granted",
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onRequestMediaPermission,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settings_grant_video_permission_button")
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    if (linkedFolders.isEmpty()) {
                        Text(
                            text = "No folders linked yet. Link local folders like Movies or Camera to keep your gallery synced automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    } else {
                        linkedFolders.forEachIndexed { idx, folder ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    color = colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = folder.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Synced ${Formatters.formatDateShort(folder.lastScannedAtMs)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onUnlinkFolder(folder.treeUri) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove folder",
                                        tint = colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddFolderClick,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier.weight(1f).testTag("settings_add_folder_button")
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Folder", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickVideosClick,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier.weight(1f).testTag("settings_pick_videos_button")
                        ) {
                            Icon(
                                Icons.Rounded.VideoLibrary,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Videos", maxLines = 1)
                        }
                    }
                }
            }

            // Local Storage & Privacy Summary
            item(key = "storage_summary") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Private On-Device Library",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$totalVideos local videos · ${Formatters.formatFileSize(totalSizeBytes)} · ${Formatters.formatDuration(totalDurationMs)} total runtime",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "100% local on-device gallery with automatic MediaStore video sync and scoped folder access.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
            }

            OneUiListQuickScrollbar(
                listState = listState,
                topPadding = topContentPadding,
                bottomPadding = navBarBottomDp + bottomOverlayPadding,
                onQuickScrollStart = { headerState.collapseImmediate() },
                labelForItemIndex = { idx ->
                    settingsSectionLabels.getOrNull(idx.coerceIn(0, settingsSectionLabels.lastIndex))
                }
            )
        }
    }

    if (showCustomColorPicker) {
        ThemeColorPickerSheet(
            initialArgb = preferences.customAccentArgb,
            onApplyColor = onCustomAccentColorChange,
            onDismiss = { showCustomColorPicker = false }
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
