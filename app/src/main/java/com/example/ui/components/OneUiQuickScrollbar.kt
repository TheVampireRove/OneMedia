package com.example.ui.components

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Gesture safety parameters that protect system horizontal edge back-swipes
 * from accidentally engaging the quick scrollbar.
 *
 * @param backSwipeEdgeGuardWidth Width along the extreme right edge where touches are treated as
 *   potential system back-swipe gestures: any leftward drift immediately yields, and engaging
 *   requires a deliberate hold ([edgeGuardHoldActivationMs]) or strictly vertical movement.
 * @param horizontalBackSwipeCancelDistance Leftward horizontal travel before activation that
 *   immediately cancels scrollbar capture so edge back gestures pass through untouched.
 * @param verticalDominanceRatio Minimum `|dy| / |dx|` ratio required for vertical drag activation.
 * @param pressHoldActivationMs Press-and-hold duration on the main scrollbar track to engage
 *   quick-scrubbing and reveal the floating index bubble.
 * @param edgeGuardHoldActivationMs Slightly longer hold duration when touching inside the
 *   [backSwipeEdgeGuardWidth] strip so accidental edge touches never hijack back navigation.
 * @param edgeGuardMaxHorizontalDrift Maximum horizontal wiggle allowed inside the edge guard zone
 *   before yielding to horizontal back navigation.
 */
@Immutable
data class QuickScrollbarGestureConfig(
    val backSwipeEdgeGuardWidth: Dp = 14.dp,
    val horizontalBackSwipeCancelDistance: Dp = 8.dp,
    val verticalDominanceRatio: Float = 1.6f,
    val pressHoldActivationMs: Long = 125L,
    val edgeGuardHoldActivationMs: Long = 220L,
    val edgeGuardMaxHorizontalDrift: Dp = 6.dp
)

/**
 * Quick scrollbar overlay for [LazyGridState] with:
 * - Press-and-hold & slide scrubbing
 * - Floating Samsung One UI index bubble (Alphabet letter for Name sort, Month + Year for Date sort)
 * - Horizontal edge back-swipe protection ([gestureConfig])
 * - Tactile haptic feedback while scrubbing
 */
@Composable
fun BoxScope.OneUiGridQuickScrollbar(
    gridState: LazyGridState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    labelForItemIndex: ((Int) -> String?)? = null,
    onQuickScrollStart: (() -> Unit)? = null,
    gestureConfig: QuickScrollbarGestureConfig = QuickScrollbarGestureConfig(),
    modifier: Modifier = Modifier
) {
    val metrics by remember(gridState) {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            val canScroll = gridState.canScrollForward || gridState.canScrollBackward
            val scrollableRange = (totalItems - visibleItems.size).coerceAtLeast(1)
            val firstVisible = visibleItems.firstOrNull()
            val firstFraction = if (firstVisible != null && firstVisible.size.height > 0) {
                ((-firstVisible.offset.y).toFloat() / firstVisible.size.height.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val progress = when {
                !canScroll || totalItems <= 1 -> 0f
                !gridState.canScrollBackward -> 0f
                !gridState.canScrollForward -> 1f
                else -> ((gridState.firstVisibleItemIndex + firstFraction) / scrollableRange.toFloat())
                    .coerceIn(0f, 1f)
            }
            QuickScrollbarMetrics(
                totalItems = totalItems,
                canScroll = canScroll,
                isListScrolling = gridState.isScrollInProgress,
                scrollProgress = progress
            )
        }
    }

    OneUiQuickScrollbarCore(
        metrics = metrics,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        scrollToItem = { targetIndex ->
            gridState.scrollToItem(index = targetIndex, scrollOffset = 0)
        },
        labelForItemIndex = labelForItemIndex,
        onQuickScrollStart = onQuickScrollStart,
        gestureConfig = gestureConfig,
        modifier = modifier
    )
}

/**
 * Quick scrollbar overlay for [LazyListState] with:
 * - Press-and-hold & slide scrubbing
 * - Floating Samsung One UI index bubble (Alphabet letter for Name sort, Month + Year for Date sort)
 * - Horizontal edge back-swipe protection ([gestureConfig])
 * - Tactile haptic feedback while scrubbing
 */
@Composable
fun BoxScope.OneUiListQuickScrollbar(
    listState: LazyListState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    labelForItemIndex: ((Int) -> String?)? = null,
    onQuickScrollStart: (() -> Unit)? = null,
    gestureConfig: QuickScrollbarGestureConfig = QuickScrollbarGestureConfig(),
    modifier: Modifier = Modifier
) {
    val metrics by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            val canScroll = listState.canScrollForward || listState.canScrollBackward
            val scrollableRange = (totalItems - visibleItems.size).coerceAtLeast(1)
            val firstVisible = visibleItems.firstOrNull()
            val firstFraction = if (firstVisible != null && firstVisible.size > 0) {
                ((-firstVisible.offset).toFloat() / firstVisible.size.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val progress = when {
                !canScroll || totalItems <= 1 -> 0f
                !listState.canScrollBackward -> 0f
                !listState.canScrollForward -> 1f
                else -> ((listState.firstVisibleItemIndex + firstFraction) / scrollableRange.toFloat())
                    .coerceIn(0f, 1f)
            }
            QuickScrollbarMetrics(
                totalItems = totalItems,
                canScroll = canScroll,
                isListScrolling = listState.isScrollInProgress,
                scrollProgress = progress
            )
        }
    }

    OneUiQuickScrollbarCore(
        metrics = metrics,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        scrollToItem = { targetIndex ->
            listState.scrollToItem(index = targetIndex, scrollOffset = 0)
        },
        labelForItemIndex = labelForItemIndex,
        onQuickScrollStart = onQuickScrollStart,
        gestureConfig = gestureConfig,
        modifier = modifier
    )
}

@Immutable
private data class QuickScrollbarMetrics(
    val totalItems: Int,
    val canScroll: Boolean,
    val isListScrolling: Boolean,
    val scrollProgress: Float
)

@Composable
private fun BoxScope.OneUiQuickScrollbarCore(
    metrics: QuickScrollbarMetrics,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollToItem: suspend (Int) -> Unit,
    labelForItemIndex: ((Int) -> String?)?,
    onQuickScrollStart: (() -> Unit)?,
    gestureConfig: QuickScrollbarGestureConfig,
    modifier: Modifier = Modifier
) {
    if (!metrics.canScroll || metrics.totalItems <= 1) return

    val view = LocalView.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var targetScrubIndex by remember { mutableIntStateOf(-1) }
    var activeBubbleLabel by remember { mutableStateOf<String?>(null) }

    // Keep track of resting vs. highlighted scrollbar visibility
    var recentlyActive by remember { mutableStateOf(false) }
    LaunchedEffect(metrics.isListScrolling, isDragging) {
        if (metrics.isListScrolling || isDragging) {
            recentlyActive = true
        } else if (recentlyActive) {
            delay(1_800L)
            recentlyActive = false
        }
    }

    // Drive list scrolling cleanly via snapshotFlow to avoid overlapping scroll coroutines
    val latestScrollToItem by rememberUpdatedState(scrollToItem)
    LaunchedEffect(isDragging) {
        if (isDragging) {
            snapshotFlow { targetScrubIndex }
                .collectLatest { idx ->
                    if (idx >= 0) {
                        latestScrollToItem(idx)
                    }
                }
        }
    }

    val latestTotalItems by rememberUpdatedState(metrics.totalItems)
    val latestLabelProvider by rememberUpdatedState(labelForItemIndex)
    val latestOnQuickScrollStart by rememberUpdatedState(onQuickScrollStart)
    val latestConfig by rememberUpdatedState(gestureConfig)

    val displayedProgress = if (isDragging) dragFraction else metrics.scrollProgress

    val thumbAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> 1f
            recentlyActive -> 0.92f
            else -> 0.42f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick_scrollbar_alpha"
    )
    val thumbWidth by animateDpAsState(
        targetValue = when {
            isDragging -> 9.dp
            recentlyActive -> 6.dp
            else -> 4.5.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_scrollbar_width"
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isDragging) 64.dp else 52.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_scrollbar_height"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            isDragging -> colorScheme.primary
            recentlyActive -> colorScheme.primary.copy(alpha = 0.88f)
            isDark -> colorScheme.onSurface.copy(alpha = 0.65f)
            else -> colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick_scrollbar_color"
    )

    // Haptic state remembered across drag events
    val hapticTracker = remember { ScrollbarHapticTracker() }

    BoxWithConstraints(
        modifier = modifier
            .matchParentSize()
            .padding(
                top = topPadding + 10.dp,
                bottom = bottomPadding + 10.dp
            )
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val thumbHeightPx = with(density) { thumbHeight.toPx() }
        val usableTravelPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val thumbOffsetYPx = (displayedProgress.coerceIn(0f, 1f) * usableTravelPx).roundToInt()
        val latestThumbCenterYPx by rememberUpdatedState(thumbOffsetYPx + thumbHeightPx * 0.5f)
        val latestUsableTravelPx by rememberUpdatedState(usableTravelPx)
        val latestThumbHeightPx by rememberUpdatedState(thumbHeightPx)

        // Subtle track line visible only while actively scrubbing
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 9.dp)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        colorScheme.onSurface.copy(alpha = if (isDark) 0.14f else 0.10f)
                    )
            )
        }

        // Interactive right-edge quick scrollbar gesture strip with edge back-swipe protection
        val touchStripWidth = 36.dp
        val thumbGrabTolerancePx = with(density) { 28.dp.toPx() }

        fun applyScrubPosition(pointerY: Float, forceHapticTick: Boolean = false) {
            val total = latestTotalItems.coerceAtLeast(1)
            val fraction = ((pointerY - latestThumbHeightPx * 0.5f) / latestUsableTravelPx)
                .coerceIn(0f, 1f)
            dragFraction = fraction

            val newIndex = when {
                fraction <= 0.005f -> 0
                fraction >= 0.995f -> total - 1
                else -> (fraction * (total - 1)).roundToInt().coerceIn(0, total - 1)
            }
            val label = latestLabelProvider?.invoke(newIndex)?.takeIf { it.isNotBlank() }
            val indexChanged = newIndex != targetScrubIndex
            targetScrubIndex = newIndex
            activeBubbleLabel = label

            if (forceHapticTick || indexChanged) {
                hapticTracker.onScrubUpdate(
                    view = view,
                    fraction = fraction,
                    index = newIndex,
                    label = label
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(touchStripWidth)
                .pointerInput(Unit) {
                    val touchSlopPx = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        var lastPosY = downPos.y
                        val downTimeMs = SystemClock.uptimeMillis()
                        val cfg = latestConfig
                        val curEdgeGuardPx = cfg.backSwipeEdgeGuardWidth.toPx()
                        val curHorizontalCancelPx = cfg.horizontalBackSwipeCancelDistance.toPx()
                        val curEdgeGuardDriftPx = cfg.edgeGuardMaxHorizontalDrift.toPx()
                        val startedInEdgeGuard = (size.width - downPos.x) <= curEdgeGuardPx
                        val nearThumb = abs(downPos.y - latestThumbCenterYPx) <=
                            (latestThumbHeightPx * 0.5f + thumbGrabTolerancePx)
                        val holdTimeoutMs = if (startedInEdgeGuard) {
                            cfg.edgeGuardHoldActivationMs
                        } else {
                            cfg.pressHoldActivationMs
                        }

                        var engaged = false
                        var aborted = false

                        try {
                            // Phase 1: Intent disambiguation (reject horizontal back swipes, accept hold or vertical thumb slide)
                            while (!engaged && !aborted) {
                                val elapsed = SystemClock.uptimeMillis() - downTimeMs
                                val remainingMs = (holdTimeoutMs - elapsed).coerceAtLeast(1L)
                                val event = withTimeoutOrNull(remainingMs) {
                                    awaitPointerEvent()
                                }

                                if (event == null) {
                                    // Press-and-hold timer completed without horizontal back-swipe drift -> engage!
                                    engaged = true
                                    break
                                }

                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed || change.isConsumed) {
                                    aborted = true
                                    break
                                }

                                lastPosY = change.position.y
                                val dx = change.position.x - downPos.x
                                val dy = change.position.y - downPos.y
                                val absDx = abs(dx)
                                val absDy = abs(dy)

                                // 1. Immediate back-swipe protection: leftward swipe from right edge yields cleanly!
                                val isLeftwardBackSwipe = dx < -curHorizontalCancelPx
                                val isHorizontalDominant = absDx > curHorizontalCancelPx &&
                                    absDx * cfg.verticalDominanceRatio > absDy
                                val exceededEdgeDrift = startedInEdgeGuard && absDx > curEdgeGuardDriftPx

                                if (isLeftwardBackSwipe || isHorizontalDominant || exceededEdgeDrift) {
                                    aborted = true
                                    break
                                }

                                // 2. Immediate vertical drag when grabbing the visible thumb
                                if (nearThumb && absDy > touchSlopPx &&
                                    absDy >= absDx * cfg.verticalDominanceRatio
                                ) {
                                    change.consume()
                                    engaged = true
                                    break
                                }

                                // 3. If user scrolls vertically away from the thumb before hold completes,
                                //    let the normal list scroll handle it seamlessly!
                                if (!nearThumb && absDy > touchSlopPx) {
                                    aborted = true
                                    break
                                }
                            }

                            if (!engaged || aborted) return@awaitEachGesture

                            // Phase 2: Active quick-scrollbar scrubbing
                            isDragging = true
                            hapticTracker.onEngage(view)
                            latestOnQuickScrollStart?.invoke()
                            applyScrubPosition(lastPosY, forceHapticTick = false)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                applyScrubPosition(change.position.y)
                            }
                        } finally {
                            if (engaged) {
                                isDragging = false
                                targetScrubIndex = -1
                                activeBubbleLabel = null
                                hapticTracker.onRelease(view)
                            }
                        }
                    }
                }
                .testTag("quick_scrollbar_track")
        ) {
            // Visible frosted One UI thumb capsule
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(x = 0, y = thumbOffsetYPx) }
                    .padding(end = 6.dp)
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .alpha(thumbAlpha)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .testTag("quick_scrollbar_thumb")
            )
        }

        // Floating Index Bubble (Alphabet letter for Name sort, Month + Year for Date sort)
        val bubbleLabel = activeBubbleLabel
        val isSingleCharacter = (bubbleLabel?.length ?: 0) <= 2
        val bubbleHeightPx = with(density) { (if (isSingleCharacter) 56.dp else 46.dp).toPx() }
        val bubbleYOffsetPx = (thumbOffsetYPx + (thumbHeightPx - bubbleHeightPx) * 0.5f)
            .roundToInt()
            .coerceIn(0, (trackHeightPx - bubbleHeightPx).roundToInt().coerceAtLeast(0))

        AnimatedVisibility(
            visible = isDragging && !bubbleLabel.isNullOrBlank(),
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                scaleIn(
                    initialScale = 0.72f,
                    transformOrigin = TransformOrigin(1f, 0.5f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                scaleOut(
                    targetScale = 0.78f,
                    transformOrigin = TransformOrigin(1f, 0.5f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(x = 0, y = bubbleYOffsetPx) }
                .padding(end = 42.dp)
        ) {
            val bubbleBg = colorScheme.primary.copy(alpha = 0.94f)
                .compositeOver(colorScheme.surfaceContainerHighest)
            val bubbleRim = if (isDark) {
                Color.White.copy(alpha = 0.30f)
            } else {
                colorScheme.onPrimary.copy(alpha = 0.28f)
            }
            val teardropShape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = 28.dp,
                bottomEnd = 8.dp
            )

            Surface(
                shape = teardropShape,
                color = bubbleBg,
                border = BorderStroke(1.2.dp, bubbleRim),
                shadowElevation = 12.dp,
                modifier = if (isSingleCharacter) {
                    Modifier
                        .size(56.dp)
                        .testTag("quick_scrollbar_bubble")
                } else {
                    Modifier
                        .height(46.dp)
                        .testTag("quick_scrollbar_bubble")
                }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (isSingleCharacter) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.padding(horizontal = 18.dp)
                    }
                ) {
                    Text(
                        text = bubbleLabel.orEmpty(),
                        style = if (isSingleCharacter) {
                            MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        } else {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        },
                        color = colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private class ScrollbarHapticTracker {
    private var lastLabel: String? = null
    private var lastTickFraction: Float = -1f
    private var lastTickTimeMs: Long = 0L

    fun onEngage(view: View) {
        lastLabel = null
        lastTickFraction = -1f
        lastTickTimeMs = SystemClock.uptimeMillis()
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun onScrubUpdate(
        view: View,
        fraction: Float,
        index: Int,
        label: String?
    ) {
        val now = SystemClock.uptimeMillis()
        val labelChanged = label != null && label != lastLabel
        if (labelChanged) {
            lastLabel = label
            lastTickFraction = fraction
            lastTickTimeMs = now
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(constant)
            return
        }

        // Subtle continuous scrub tick as thumb moves across the track even within the same letter/month
        val fractionDelta = if (lastTickFraction < 0f) 1f else abs(fraction - lastTickFraction)
        val minIntervalMs = 52L
        if (fractionDelta >= 0.055f && (now - lastTickTimeMs) >= minIntervalMs) {
            lastTickFraction = fraction
            lastTickTimeMs = now
            val constant = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 ->
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(constant)
        }
    }

    fun onRelease(view: View) {
        lastLabel = null
        lastTickFraction = -1f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
        }
    }
}
