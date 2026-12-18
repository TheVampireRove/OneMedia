package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * OneMusic / One UI 9.0 Reachability Header with bold sculptural title and frosted action cluster.
 */
@Composable
fun OneUiViewingHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (eyebrow != null) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailingActions
            )
        }
    }
}

/**
 * OneMusic Frosted Glass Grouped Card Section with luminous hairline rim border.
 */
@Composable
fun OneUiGroupedCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    }
    val rimColor = if (isDark) {
        Color.White.copy(alpha = 0.13f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 18.dp, bottom = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = cardColor,
            tonalElevation = 1.dp,
            border = BorderStroke(width = 1.dp, color = rimColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                content = content
            )
        }
    }
}

/**
 * Circular frosted-glass OneMusic icon button with 48dp accessibility touch target
 * and an auto-dismissing long-press tooltip popup displaying its button name.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneUiCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    active: Boolean = false,
    preferTooltipBelow: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val haptics = LocalHapticFeedback.current
    var showTooltip by remember { mutableStateOf(false) }

    val bg by animateColorAsState(
        targetValue = when {
            active -> colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)
                .compositeOver(colorScheme.surfaceContainerHigh)
                .copy(alpha = 0.88f)
            isDark -> colorScheme.primary.copy(alpha = 0.14f)
                .compositeOver(colorScheme.surfaceContainerHigh)
                .copy(alpha = 0.78f)
            else -> containerColor.copy(alpha = 0.88f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circle_btn_bg"
    )
    val rim by animateColorAsState(
        targetValue = when {
            active -> colorScheme.primary.copy(alpha = 0.82f)
            isDark -> Color.White.copy(alpha = 0.22f)
            else -> colorScheme.outlineVariant.copy(alpha = 0.72f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circle_btn_rim"
    )
    val fg by animateColorAsState(
        targetValue = if (active) colorScheme.primary else contentColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circle_btn_fg"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = {
                    showTooltip = false
                    onClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    showTooltip = true
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, rim),
            shadowElevation = if (isDark) 8.dp else 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        OneUiTooltipPopup(
            label = contentDescription,
            visible = showTooltip,
            onDismiss = { showTooltip = false },
            preferBelow = preferTooltipBelow
        )
    }
}

data class OneUiNavItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * OneMusic Floating Frosted-Glass Capsule Bottom Navigation Bar for compact displays.
 *
 * - Symmetric, unclipped fluid resizing: relies purely on [AnimatedVisibility] horizontal expansion
 *   around the centered pill (removing conflicting nested `animateContentSize` boundaries that previously
 *   clipped the right border).
 * - Soft frosted edge-to-edge bottom scrim so scrolling lists flow visibly underneath the floating pill.
 * - Long-pressing any unselected icon-only tab reveals an auto-dismissing tooltip popup with its name.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneUiFloatingBottomBar(
    items: List<OneUiNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val haptics = LocalHapticFeedback.current

    // High-intensity frosted glass capsule following the active One UI / Monet / Custom theme
    val capsuleBaseColor by animateColorAsState(
        targetValue = if (isDark) {
            colorScheme.primaryContainer.copy(alpha = 0.28f)
                .compositeOver(colorScheme.surfaceContainerHighest)
                .copy(alpha = 0.93f)
        } else {
            colorScheme.primaryContainer.copy(alpha = 0.16f)
                .compositeOver(colorScheme.surfaceContainerHighest)
                .copy(alpha = 0.96f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_capsule_color"
    )
    val rimColor by animateColorAsState(
        targetValue = if (isDark) {
            Color.White.copy(alpha = 0.24f)
                .compositeOver(colorScheme.primary.copy(alpha = 0.35f))
        } else {
            colorScheme.primary.copy(alpha = 0.26f)
                .compositeOver(colorScheme.outline.copy(alpha = 0.55f))
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_rim_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            shadowElevation = if (isDark) 18.dp else 12.dp,
            border = BorderStroke(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (isDark) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.90f),
                        rimColor
                    )
                )
            )
        ) {
            Box(modifier = Modifier.clip(RoundedCornerShape(34.dp))) {
                // Bounded frosted blur backing layer (Rectangle treatment prevents edge washout/transparency)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(28.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                            } else Modifier
                        )
                        .background(capsuleBaseColor)
                )
                // Luminous frosted glass specular sheen overlay for tactile depth & button clarity
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.15f else 0.42f),
                                    Color.White.copy(alpha = if (isDark) 0.04f else 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.id == selectedId
                        val interactionSource = remember(item.id) { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        var showTooltip by remember(item.id) { mutableStateOf(false) }

                        val pillColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "nav_pill_color"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                colorScheme.onPrimary
                            } else {
                                colorScheme.onSurface.copy(alpha = 0.88f)
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "nav_content_color"
                        )
                    val pressScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.93f
                            else -> 1f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_press_scale"
                    )
                    val horizontalPadding by animateDpAsState(
                        targetValue = if (isSelected) 16.dp else 13.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "nav_pad"
                    )

                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier
                                .testTag("nav_tab_${item.id}")
                                .minimumInteractiveComponentSize()
                                .scale(pressScale)
                                .clip(CircleShape)
                                .background(pillColor)
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        showTooltip = false
                                        onSelect(item.id)
                                    },
                                    onLongClick = {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showTooltip = true
                                        }
                                    }
                                )
                                .padding(horizontal = horizontalPadding, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    expandFrom = Alignment.CenterHorizontally
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    shrinkTowards = Alignment.CenterHorizontally
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        OneUiTooltipPopup(
                            label = item.label,
                            visible = showTooltip && !isSelected,
                            onDismiss = { showTooltip = false },
                            preferBelow = false
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Compact dark frosted-glass overlay pill used on video thumbnails (Duration).
 */
@Composable
fun VideoOverlayBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xBB0C0E14),
    contentColor: Color = Color.White
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
