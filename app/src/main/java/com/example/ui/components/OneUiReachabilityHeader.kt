package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Floating frosted-glass tooltip popup displayed on long-press of icon-only buttons.
 * Auto-dismisses cleanly after [durationMs] so it never lingers on screen.
 */
@Composable
fun OneUiTooltipPopup(
    label: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    preferBelow: Boolean = false,
    durationMs: Long = 2_200L
) {
    if (!visible || label.isBlank()) return

    val density = LocalDensity.current
    val yOffsetPx = with(density) { (if (preferBelow) 54.dp else (-48).dp).roundToPx() }
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    LaunchedEffect(visible, label) {
        delay(durationMs)
        onDismiss()
    }

    Popup(
        alignment = if (preferBelow) Alignment.BottomCenter else Alignment.TopCenter,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isDark) {
                colorScheme.surfaceContainerHighest.copy(alpha = 0.94f)
            } else {
                colorScheme.inverseSurface.copy(alpha = 0.94f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isDark) {
                    colorScheme.outlineVariant.copy(alpha = 0.55f)
                } else {
                    colorScheme.primary.copy(alpha = 0.28f)
                }
            ),
            shadowElevation = 10.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) colorScheme.onSurface else colorScheme.inverseOnSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

/**
 * Reusable long-press tooltip wrapper for any icon-only interactive control.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneUiTooltipAnchor(
    tooltipLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    preferBelow: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var showTooltip by remember { mutableStateOf(false) }
    var tooltipKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(tooltipKey) {
        if (showTooltip) {
            delay(2_200L)
            showTooltip = false
        }
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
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
                    tooltipKey++
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
        OneUiTooltipPopup(
            label = tooltipLabel,
            visible = showTooltip,
            onDismiss = { showTooltip = false },
            preferBelow = preferBelow
        )
    }
}

/**
 * State holder for the Samsung One UI expandable & collapsible reachability header.
 * Tracks [collapseFraction] (`0f` = expanded Viewing Area, `1f` = collapsed floating controls),
 * coordinates nested scroll + direct header drags, and snaps cleanly with a spring at 50%.
 */
@Stable
class OneUiReachabilityHeaderState(
    initialCollapseFraction: Float = 0f,
    private val scope: CoroutineScope,
    private val isAtTopProvider: () -> Boolean
) {
    private val animatable = Animatable(initialCollapseFraction.coerceIn(0f, 1f))
    var maxCollapsePx by mutableFloatStateOf(1f)

    val collapseFraction: Float
        get() = animatable.value.coerceIn(0f, 1f)

    fun collapseImmediate() {
        scope.launch {
            animatable.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    fun expandImmediate() {
        scope.launch {
            animatable.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    fun consumeDeltaPx(deltaY: Float): Float {
        val maxPx = maxCollapsePx.coerceAtLeast(1f)
        val currentPx = collapseFraction * maxPx
        // Scrolling up (deltaY < 0) increases collapse; scrolling down (deltaY > 0) decreases collapse
        val nextPx = (currentPx - deltaY).coerceIn(0f, maxPx)
        val consumedPx = currentPx - nextPx
        if (consumedPx != 0f) {
            scope.launch {
                animatable.snapTo((nextPx / maxPx).coerceIn(0f, 1f))
            }
        }
        return consumedPx
    }

    fun snapToNearest() {
        val current = collapseFraction
        if (current <= 0.005f || current >= 0.995f) return
        val target = if (current >= 0.5f) 1f else 0f
        scope.launch {
            animatable.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy < 0f && collapseFraction < 1f) {
                // Scroll UP: collapse Viewing Area before the list starts moving
                val consumedY = consumeDeltaPx(dy)
                return Offset(0f, consumedY)
            }
            if (dy > 0f && collapseFraction > 0f && isAtTopProvider()) {
                // Scroll DOWN while list is at top: expand Viewing Area smoothly
                val consumedY = consumeDeltaPx(dy)
                return Offset(0f, consumedY)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            val dy = available.y
            if (dy > 0f && collapseFraction > 0f && isAtTopProvider()) {
                val consumedY = consumeDeltaPx(dy)
                return Offset(0f, consumedY)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            snapToNearest()
            return Velocity.Zero
        }
    }

    companion object {
        fun saver(
            scope: CoroutineScope,
            isAtTopProvider: () -> Boolean
        ): Saver<OneUiReachabilityHeaderState, Float> = Saver(
            save = { it.collapseFraction },
            restore = { saved ->
                OneUiReachabilityHeaderState(
                    initialCollapseFraction = saved,
                    scope = scope,
                    isAtTopProvider = isAtTopProvider
                )
            }
        )
    }
}

@Composable
fun rememberOneUiReachabilityHeaderState(
    isAtTop: () -> Boolean,
    initialCollapsed: Boolean = false
): OneUiReachabilityHeaderState {
    val scope = rememberCoroutineScope()
    return rememberSaveable(
        saver = OneUiReachabilityHeaderState.saver(
            scope = scope,
            isAtTopProvider = isAtTop
        )
    ) {
        OneUiReachabilityHeaderState(
            initialCollapseFraction = if (initialCollapsed) 1f else 0f,
            scope = scope,
            isAtTopProvider = isAtTop
        )
    }
}

/**
 * Samsung One UI 9.0 Expandable & Collapsible Reachability Scaffold with Floating Controls,
 * Seamless Borderless Top/Bottom Edge Blur, and an Auto-Hiding Scroll-to-Top Floating Button.
 *
 * - **Zero Trays or Hard Borders**: Never paints a rectangular container over the Monet backdrop;
 *   only the actual scrolling cards softly blur right near the status bar (top) and physical
 *   bottom edge (bottom) so the list integrates seamlessly into the app background.
 * - **Floating Action Buttons**: No bar background and no scrolled title text while scrolling.
 * - **Auto-Hiding Scroll-to-Top Button**: Appears smoothly when scrolling down a list and
 *   automatically fades away ~2.2 seconds after scrolling stops.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneUiReachabilityScaffold(
    title: String,
    subtitle: String,
    headerState: OneUiReachabilityHeaderState,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    headerCoverUri: String? = null,
    onHeaderCoverClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    isScrolledDown: Boolean = false,
    isScrollInProgress: Boolean = false,
    onScrollToTop: (() -> Unit)? = null,
    scrollToTopBottomPadding: Dp = 20.dp,
    pinnedActions: @Composable RowScope.() -> Unit = {},
    pinnedSubContent: (@Composable () -> Unit)? = null,
    content: @Composable (topContentPadding: Dp) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pinnedToolbarHeightDp = 58.dp

    // Auto-showing / auto-hiding Scroll-to-Top button state (appears while scrolling, hides 2.2s after stop)
    var showScrollToTop by remember { mutableStateOf(false) }
    LaunchedEffect(isScrollInProgress, isScrolledDown) {
        if (!isScrolledDown) {
            showScrollToTop = false
        } else if (isScrollInProgress) {
            showScrollToTop = true
        } else if (showScrollToTop) {
            delay(2_200L)
            showScrollToTop = false
        }
    }

    val sharpLayer = rememberGraphicsLayer()
    val blurredLayer = rememberGraphicsLayer()
    val edgeSaveLayerPaint = remember { Paint() }
    val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val edgeBlurRadiusPx = with(density) { 16.dp.toPx() }
    val blurEffect = remember(edgeBlurRadiusPx, supportsNativeBlur) {
        if (supportsNativeBlur) {
            BlurEffect(
                radiusX = edgeBlurRadiusPx,
                radiusY = edgeBlurRadiusPx,
                edgeTreatment = TileMode.Clamp
            )
        } else {
            null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerState.nestedScrollConnection)
    ) {
        // Allocate ~36% of viewport height to the expanded Viewing Area (clamped cleanly for cover & main displays)
        val expandedViewingAreaDp = (maxHeight * 0.36f).coerceIn(176.dp, 286.dp)
        val expandedViewingAreaPx = with(density) { expandedViewingAreaDp.toPx() }
        headerState.maxCollapsePx = expandedViewingAreaPx

        val fraction = headerState.collapseFraction
        val currentViewingAreaDp = expandedViewingAreaDp * (1f - fraction)

        // Expanded title fades out cleanly in the first 68% of collapse (and stays hidden while scrolling)
        val expandedTitleAlpha = (1f - (fraction * 1.48f)).coerceIn(0f, 1f)
        val expandedTitleScale = 1f - (fraction * 0.14f)

        // Activate top edge blur ONLY when fully collapsed near the status bar (fraction > 0.90f)
        // so expanding the header NEVER creates a mid-screen horizontal edge or tray!
        val topBlurTargetAlpha = ((fraction - 0.90f) / 0.10f).coerceIn(0f, 1f)
        val topBlurAlpha by animateFloatAsState(
            targetValue = topBlurTargetAlpha,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "reachability_top_edge_blur_alpha"
        )

        // Tight edge blur zones: top blur hugs right up to the status bar; bottom blur hugs the bottom rim
        val topEdgeBlurHeightDp = statusBarTopDp + 30.dp
        val bottomEdgeBlurHeightDp = navBarBottomDp + 34.dp

        val hasHeaderCover = !headerCoverUri.isNullOrBlank()
        val coverFadeAlpha = (1f - (fraction * 1.42f)).coerceIn(0f, 1f)
        val isWidePane = maxWidth >= 560.dp

        // =========================================================================
        // LAYER 0.5: Optional Samsung Gallery-Style Album Cover Hero Backdrop
        //            Fills the expanded Viewing Area with the user's chosen cached
        //            thumbnail and melts organically into the Monet gradient via
        //            offscreen DstIn alpha feathering (zero harsh borders!).
        // =========================================================================
        if (hasHeaderCover && coverFadeAlpha > 0.005f && currentViewingAreaDp > 1.dp) {
            val coverTopPad = if (isWidePane) statusBarTopDp + 4.dp else 0.dp
            val coverHorizontalPad = if (isWidePane) 12.dp else 0.dp
            val coverHeight = (if (isWidePane) {
                currentViewingAreaDp + pinnedToolbarHeightDp * 0.90f
            } else {
                statusBarTopDp + currentViewingAreaDp + pinnedToolbarHeightDp * 0.90f
            }).coerceAtLeast(1.dp)
            val coverShape = if (isWidePane) {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            } else {
                RoundedCornerShape(0.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(
                        start = coverHorizontalPad,
                        end = coverHorizontalPad,
                        top = coverTopPad
                    )
                    .height(coverHeight)
                    .graphicsLayer {
                        alpha = coverFadeAlpha
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .clip(coverShape)
                    .drawWithContent {
                        drawContent()
                        // Silky bottom alpha dissolve straight into the Monet ambient backdrop
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black,
                                    0.56f to Color.Black,
                                    0.76f to Color.Black.copy(alpha = 0.72f),
                                    0.90f to Color.Black.copy(alpha = 0.22f),
                                    1.00f to Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .testTag("album_header_cover_image")
            ) {
                LocalVideoThumbnail(
                    uriString = headerCoverUri!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val parallaxScale = 1.03f + (fraction * 0.08f)
                            scaleX = parallaxScale
                            scaleY = parallaxScale
                            translationY = -fraction * 36f
                        }
                )
                // Soft cinematic vignette for crisp status-bar icons and luminous white album title
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black.copy(alpha = if (isWidePane) 0.14f else 0.34f),
                                    0.26f to Color.Black.copy(alpha = 0.06f),
                                    0.52f to Color.Black.copy(alpha = 0.22f),
                                    0.78f to Color.Black.copy(alpha = 0.58f),
                                    1.00f to Color.Black.copy(alpha = 0.44f)
                                )
                            )
                        )
                )
            }
        }

        // =========================================================================
        // LAYER 1: Seamless Full-Bleed Scrollable Content with Tight Progressive
        //          GPU Edge Blur (ONLY blurs actual content pixels — 100% transparent
        //          over the Monet app background, so ZERO tray or hard border exists!)
        // =========================================================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = currentViewingAreaDp)
                .drawWithContent {
                    if (size.width < 1f || size.height < 1f) {
                        drawContent()
                        return@drawWithContent
                    }

                    val topBlurPx = topEdgeBlurHeightDp.toPx().coerceAtMost(size.height * 0.25f)
                    val bottomBlurPx = bottomEdgeBlurHeightDp.toPx().coerceAtMost(size.height * 0.22f)
                    val shouldDrawTopBlur = topBlurAlpha > 0.005f && topBlurPx > 1f
                    val shouldDrawBottomBlur = bottomBlurPx > 1f

                    if (blurEffect != null && (shouldDrawTopBlur || shouldDrawBottomBlur)) {
                        // Record the scrolling list ONCE into a hardware GraphicsLayer
                        sharpLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        // Draw crisp list across the viewport
                        drawLayer(sharpLayer)

                        // Apply GPU Gaussian blur ONLY to the recorded content layer (transparent background stays transparent!)
                        blurredLayer.renderEffect = blurEffect
                        blurredLayer.record {
                            drawLayer(sharpLayer)
                        }

                        // 1. TOP EDGE PROGRESSIVE BLUR (hugged closely to the status bar)
                        if (shouldDrawTopBlur) {
                            val topRect = Rect(0f, 0f, size.width, topBlurPx)
                            drawIntoCanvas { canvas ->
                                canvas.saveLayer(topRect, edgeSaveLayerPaint)
                                clipRect(0f, 0f, size.width, topBlurPx) {
                                    drawLayer(blurredLayer)
                                }
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Black.copy(alpha = topBlurAlpha),
                                            0.42f to Color.Black.copy(alpha = 0.88f * topBlurAlpha),
                                            0.74f to Color.Black.copy(alpha = 0.30f * topBlurAlpha),
                                            1.00f to Color.Transparent
                                        ),
                                        startY = 0f,
                                        endY = topBlurPx
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, topBlurPx),
                                    blendMode = BlendMode.DstIn
                                )
                                canvas.restore()
                            }
                        }

                        // 2. BOTTOM EDGE PROGRESSIVE BLUR (hugged closely to the bottom rim on both cover & main displays)
                        if (shouldDrawBottomBlur) {
                            val bottomTop = (size.height - bottomBlurPx).coerceAtLeast(0f)
                            val bottomRect = Rect(0f, bottomTop, size.width, size.height)
                            drawIntoCanvas { canvas ->
                                canvas.saveLayer(bottomRect, edgeSaveLayerPaint)
                                clipRect(0f, bottomTop, size.width, size.height) {
                                    drawLayer(blurredLayer)
                                }
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Transparent,
                                            0.32f to Color.Black.copy(alpha = 0.28f),
                                            0.66f to Color.Black.copy(alpha = 0.85f),
                                            1.00f to Color.Black
                                        ),
                                        startY = bottomTop,
                                        endY = size.height
                                    ),
                                    topLeft = Offset(0f, bottomTop),
                                    size = Size(size.width, bottomBlurPx),
                                    blendMode = BlendMode.DstIn
                                )
                                canvas.restore()
                            }
                        }
                    } else {
                        // Graceful soft edge feathering fallback on pre-Android 12 devices
                        drawContent()
                    }
                }
        ) {
            content(statusBarTopDp + pinnedToolbarHeightDp)
        }

        // =========================================================================
        // LAYER 2: Samsung One UI Reachability Header Overlay
        //          - Expanded Viewing Area (at scroll top only)
        //          - Floating Action Buttons (NO tray, NO divider, NO scrolled title)
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            // Status Bar Safe Spacer
            Spacer(modifier = Modifier.height(statusBarTopDp))

            // Expanded Viewing Area (~36% viewport height at scroll top, collapses cleanly to 0dp)
            if (currentViewingAreaDp > 1.dp) {
                val coverTitleShadow = if (hasHeaderCover) {
                    Shadow(
                        color = Color.Black.copy(alpha = 0.62f),
                        offset = Offset(0f, 3f),
                        blurRadius = 14f
                    )
                } else null
                val coverMetaShadow = if (hasHeaderCover) {
                    Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f
                    )
                } else null

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentViewingAreaDp)
                        .then(
                            if (onHeaderCoverClick != null) {
                                Modifier.pointerInput(onHeaderCoverClick) {
                                    detectTapGestures(onTap = { onHeaderCoverClick() })
                                }
                            } else {
                                Modifier
                            }
                        )
                        .pointerInput(headerState) {
                            detectVerticalDragGestures(
                                onDragEnd = { headerState.snapToNearest() },
                                onDragCancel = { headerState.snapToNearest() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    headerState.consumeDeltaPx(dragAmount)
                                }
                            )
                        }
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            bottom = if (hasHeaderCover) 16.dp else 0.dp
                        ),
                    contentAlignment = if (hasHeaderCover) Alignment.BottomCenter else Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = expandedTitleAlpha
                                scaleX = expandedTitleScale
                                scaleY = expandedTitleScale
                            }
                    ) {
                        if (!eyebrow.isNullOrBlank()) {
                            Text(
                                text = eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    shadow = coverMetaShadow
                                ),
                                color = if (hasHeaderCover) {
                                    Color.White.copy(alpha = 0.88f)
                                } else {
                                    colorScheme.primary
                                },
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                shadow = coverTitleShadow
                            ),
                            color = if (hasHeaderCover) Color.White else colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("reachability_expanded_title")
                        )
                        if (subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    shadow = coverMetaShadow
                                ),
                                color = if (hasHeaderCover) {
                                    Color.White.copy(alpha = 0.88f)
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Floating Action Buttons Row (NO background tray, NO scrolled title — buttons float cleanly!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pinnedToolbarHeightDp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    onBackClick != null -> {
                        OneUiCircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBackClick,
                            preferTooltipBelow = true,
                            modifier = Modifier.testTag("scoped_gallery_back_button")
                        )
                    }
                    onMenuClick != null -> {
                        OneUiCircleIconButton(
                            icon = Icons.Rounded.Menu,
                            contentDescription = "Navigation Menu",
                            onClick = onMenuClick,
                            preferTooltipBelow = true,
                            modifier = Modifier.testTag("reachability_menu_button")
                        )
                    }
                }

                // Transparent open center space so scrolling cards remain unobstructed & touchable
                Spacer(modifier = Modifier.weight(1f))

                // Right-aligned Floating Action Icons (Search, Sort/Filter, Overflow menu, etc.)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = pinnedActions
                )
            }

            // Optional collapsible sub-content (e.g., Search field or scanning bar)
            pinnedSubContent?.invoke()
        }

        // =========================================================================
        // LAYER 3: Small Floating Scroll-to-Top Button
        //          Appears while scrolling down and fades out ~2.2s after stopping.
        // =========================================================================
        if (onScrollToTop != null) {
            AnimatedVisibility(
                visible = showScrollToTop && isScrolledDown,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                    scaleIn(initialScale = 0.78f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                    scaleOut(targetScale = 0.78f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = scrollToTopBottomPadding)
            ) {
                var showUpTooltip by remember { mutableStateOf(false) }
                val upInteraction = remember { MutableInteractionSource() }
                val upBg = if (isDark) {
                    colorScheme.primaryContainer.copy(alpha = 0.72f)
                        .compositeOver(colorScheme.surfaceContainerHigh)
                        .copy(alpha = 0.90f)
                } else {
                    colorScheme.primaryContainer.copy(alpha = 0.94f)
                }
                val upRim = colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.35f)

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("scroll_to_top_button")
                        .combinedClickable(
                            interactionSource = upInteraction,
                            indication = ripple(bounded = false, radius = 24.dp),
                            onClick = {
                                showUpTooltip = false
                                showScrollToTop = false
                                onScrollToTop()
                                headerState.expandImmediate()
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                showUpTooltip = true
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = upBg,
                        border = BorderStroke(1.dp, upRim),
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Back to Top",
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    OneUiTooltipPopup(
                        label = "Back to Top",
                        visible = showUpTooltip,
                        onDismiss = { showUpTooltip = false },
                        preferBelow = false
                    )
                }
            }
        }
    }
}
