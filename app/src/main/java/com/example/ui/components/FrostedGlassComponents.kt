package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Multi-layered Blurred Frosted Glass container that keeps foreground content razor sharp
 * while rendering a luminous frosted blur halo + specular top-rim border behind it.
 */
@Composable
fun FrostedGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = Color(0x78141720),
    highlightColor: Color = Color.White,
    borderAlpha: Float = 0.24f,
    blurRadius: Dp = 18.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            highlightColor.copy(alpha = borderAlpha * 1.45f),
                            highlightColor.copy(alpha = borderAlpha * 0.45f)
                        )
                    )
                ),
                shape = shape
            ),
        contentAlignment = contentAlignment
    ) {
        // Blurred translucent backdrop layer (never blurs foreground icon/text)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurRadius) else Modifier)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            tintColor.copy(alpha = (tintColor.alpha + 0.12f).coerceAtMost(0.92f)),
                            tintColor
                        )
                    )
                )
        )
        // Specular glass sheen overlay
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            highlightColor.copy(alpha = 0.16f),
                            highlightColor.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Circular Blurred Frosted Glass button with spring compression feedback, >=48dp touch accessibility,
 * and an auto-dismissing long-press tooltip popup displaying its label.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FrostedGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    accentGlow: Boolean = false,
    tintColor: Color = Color(0x7A161A24),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    iconTint: Color = Color.White,
    preferTooltipBelow: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    var showTooltip by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "frosted_btn_scale"
    )

    val resolvedTint = if (accentGlow) {
        accentColor.copy(alpha = 0.36f)
    } else {
        tintColor
    }
    val resolvedBorderHighlight = if (accentGlow) accentColor else Color.White

    Box(contentAlignment = Alignment.Center) {
        FrostedGlassContainer(
            shape = CircleShape,
            tintColor = resolvedTint,
            highlightColor = resolvedBorderHighlight,
            borderAlpha = if (accentGlow) 0.55f else 0.28f,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.42f
                }
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = {
                        showTooltip = false
                        onClick()
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showTooltip = true
                    }
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        OneUiTooltipPopup(
            label = contentDescription,
            visible = showTooltip,
            onDismiss = { showTooltip = false },
            preferBelow = preferTooltipBelow
        )
    }
}

/**
 * Pill-shaped Blurred Frosted Glass button for header badges, filter chips, and pop-up pills.
 */
@Composable
fun FrostedGlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseFill by animateColorAsState(
        targetValue = when {
            selected -> accentColor.copy(alpha = if (isDark) 0.24f else 0.16f)
            isDark -> Color.White.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "frosted_pill_fill"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> accentColor.copy(alpha = 0.85f)
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "frosted_pill_border"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(baseFill)
            .border(
                width = if (selected) 1.35.dp else 0.9.dp,
                color = borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

/**
 * OneMusic-inspired tall floating glass navigation rail for unfolded foldables and tablets.
 * Features the glowing top circular brand emblem, vibrant active pill indicator, bottom
 * frosted circular utility buttons, and long-press tooltips on every icon-only control.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneMusicFloatingNavRail(
    items: List<OneUiNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onAddFolderClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    val railFill = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.93f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val railBorder = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    Box(
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .padding(start = 10.dp, top = 8.dp, bottom = 10.dp, end = 6.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .width(74.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(36.dp))
                .background(railFill)
                .border(1.dp, railBorder, RoundedCornerShape(36.dp))
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Glowing Brand Medallion
            var showBrandTooltip by remember { mutableStateOf(false) }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accent, MaterialTheme.colorScheme.tertiary)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .combinedClickable(
                            onClick = { onSelect(items.first().id) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                showBrandTooltip = true
                            }
                        )
                        .testTag("rail_brand_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "OneMedia Home",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                OneUiTooltipPopup(
                    label = "OneMedia Home",
                    visible = showBrandTooltip,
                    onDismiss = { showBrandTooltip = false },
                    preferBelow = true
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Navigation Tabs (icon-only pills with long-press tooltips)
            val mainTabs = items.filterNot { it.id == "settings" }
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                mainTabs.forEach { item ->
                    val selected = item.id == selectedId
                    var showTabTooltip by remember(item.id) { mutableStateOf(false) }
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) accent else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "rail_pill_bg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                        },
                        label = "rail_icon_tint"
                    )

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(50.dp)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .combinedClickable(
                                    onClick = {
                                        showTabTooltip = false
                                        onSelect(item.id)
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showTabTooltip = true
                                    }
                                )
                                .testTag("rail_tab_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        OneUiTooltipPopup(
                            label = item.label,
                            visible = showTabTooltip,
                            onDismiss = { showTabTooltip = false },
                            preferBelow = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Circular Frosted Quick-Action Stack (with long-press tooltips)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    contentDescription = "Link Local Folder",
                    onClick = onAddFolderClick,
                    size = 42.dp,
                    iconSize = 19.dp,
                    tintColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.85f else 0.95f),
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("rail_add_folder_fab")
                )
                val settingsSelected = selectedId == "settings"
                FrostedGlassCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettingsClick,
                    size = 42.dp,
                    iconSize = 19.dp,
                    accentGlow = settingsSelected,
                    tintColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.85f else 0.95f),
                    iconTint = if (settingsSelected) accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("rail_settings_button")
                )
            }
        }
    }
}
