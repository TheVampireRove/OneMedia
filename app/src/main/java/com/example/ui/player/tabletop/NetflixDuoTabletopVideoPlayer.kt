package com.example.ui.player.tabletop

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.ProgressBarColorTheme
import com.example.data.model.ProgressBarStyle
import com.example.ui.components.ExpressiveWavyScrubber
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.components.OneUiTooltipPopup
import com.example.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Media descriptor for the Netflix Duo tabletop queue and folder strip.
 */
data class VideoQueueItem(
    val id: String,
    val uri: String,
    val title: String,
    val subtitle: String,
    val durationMs: Long
)

enum class VideoLoopMode { OFF, LOOP_ALL, LOOP_ONE }

/**
 * Full-screen "Netflix Duo Style" Tabletop / Flex Mode video player shell combining:
 * - Hardware [FoldingFeature] hinge-bounds split (or 50/50 fallback when simulated).
 * - Unobstructed top video stage against pure OLED `#000000` theater backdrop.
 * - Blurred-glass One UI 9.0 lower deck with precision timeline, oversized spring transport tiles,
 *   integrated trackpad scrubbing zone (drag to seek + double-tap ±10s), speed/CC/loop/mute controls,
 *   compact Up Next thumbnail strip, and expandable quick-scroll folder queue drawer.
 */
@Composable
fun NetflixDuoTabletopVideoPlayer(
    currentVideo: VideoQueueItem,
    playlist: List<VideoQueueItem>,
    isPlaying: Boolean,
    positionMs: Long,
    speed: Float,
    volume: Float,
    isFavorite: Boolean,
    loopMode: VideoLoopMode,
    aspectRatioLabel: String = "Fit",
    primaryAccent: Color = MaterialTheme.colorScheme.primary,
    secondaryAccent: Color = MaterialTheme.colorScheme.tertiary,
    controlsScale: Float = 1.0f,
    immersiveMode: Boolean = true,
    enableMirroredReflection: Boolean = true,
    showFilmstrip: Boolean = true,
    progressBarStyle: ProgressBarStyle = ProgressBarStyle.EXPRESSIVE_WAVY,
    progressBarColorTheme: ProgressBarColorTheme = ProgressBarColorTheme.APP_THEME,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekByMs: (Long) -> Unit = { delta ->
        onSeek((positionMs + delta).coerceIn(0L, currentVideo.durationMs.coerceAtLeast(0L)))
    },
    onPreviousVideo: () -> Unit,
    onNextVideo: () -> Unit,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onOpenVideoSettings: () -> Unit,
    onSelectVideo: (VideoQueueItem, Int) -> Unit,
    onExitTabletop: () -> Unit,
    modifier: Modifier = Modifier,
    topVideoSurface: @Composable BoxScope.() -> Unit,
    reflectionOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val density = LocalDensity.current
    val foldPosture by rememberFoldPostureState()

    var rootWindowTopPx by remember { mutableIntStateOf(0) }
    var showPlaylistDrawer by remember { mutableStateOf(false) }

    // Live trackpad / quick feedback pill shown cleanly over the top canvas edge during active scrubs
    var stageHudText by remember { mutableStateOf<String?>(null) }
    var stageHudTick by remember { mutableIntStateOf(0) }
    var isTrackpadActivelyScrubbing by remember { mutableStateOf(false) }

    LaunchedEffect(stageHudTick, isTrackpadActivelyScrubbing) {
        if (stageHudText != null && !isTrackpadActivelyScrubbing) {
            delay(1_100L)
            stageHudText = null
        }
    }

    val postStageHud: (String) -> Unit = { msg ->
        stageHudText = msg
        stageHudTick++
    }

    // Hide status bar cleanly in tabletop immersive mode
    DisposableEffect(immersiveMode, activity) {
        if (immersiveMode && activity != null) {
            runCatching {
                val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controller.hide(WindowInsetsCompat.Type.statusBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
        onDispose {
            if (immersiveMode && activity != null) {
                runCatching {
                    WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                        .show(WindowInsetsCompat.Type.statusBars())
                }
            }
        }
    }

    val tabletopScope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = true) { progress ->
        try {
            progress.collect { backEvent ->
                backEdge = backEvent.swipeEdge
                backProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            if (showPlaylistDrawer) {
                showPlaylistDrawer = false
                backProgress.snapTo(0f)
            } else {
                onExitTabletop()
            }
        } catch (_: CancellationException) {
            tabletopScope.launch {
                backProgress.animateTo(0f, TabletopMotion.expressiveSpring())
            }
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = primaryAccent,
        animationSpec = TabletopMotion.expressiveSpring(),
        label = "tabletop_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryAccent,
        animationSpec = TabletopMotion.expressiveSpring(),
        label = "tabletop_secondary"
    )

    val rootAmbientTop = lerp(Color(0xFF0A0B14), animatedPrimary, 0.22f)
    val rootAmbientBottom = lerp(Color(0xFF06070D), animatedSecondary, 0.14f)
    val insetsToUse = if (immersiveMode) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing

    val backScale = 1f - (backProgress.value * 0.08f)
    val backShiftX = (if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f) * backProgress.value * 32f
    val backCornerDp = (backProgress.value * 26f).dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(insetsToUse)
            .graphicsLayer {
                if (backProgress.value > 0.001f) {
                    scaleX = backScale
                    scaleY = backScale
                    translationX = backShiftX
                }
            }
            .clip(RoundedCornerShape(backCornerDp))
            .onGloballyPositioned { coords ->
                rootWindowTopPx = coords.positionInWindow().y.roundToInt()
            }
            .testTag("tabletop_video_player")
    ) {
        val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val hingeRect = foldPosture.hingeBoundsPx

        // Use physical hinge bounds when horizontal & strictly within 25%..75% of container height
        val useHardwareHinge = foldPosture.isHorizontalHinge && hingeRect != null && run {
            val relTop = hingeRect.top - rootWindowTopPx
            relTop > totalHeightPx * 0.25f && relTop < totalHeightPx * 0.75f
        }

        val topPaneHeightDp: Dp
        val hingeDividerHeightDp: Dp
        val bottomPaneHeightDp: Dp

        if (useHardwareHinge && hingeRect != null) {
            val relTopPx = (hingeRect.top - rootWindowTopPx).coerceIn(
                (totalHeightPx * 0.25f).roundToInt(),
                (totalHeightPx * 0.75f).roundToInt()
            )
            val relBottomPx = (hingeRect.bottom - rootWindowTopPx).coerceIn(
                relTopPx,
                totalHeightPx.roundToInt()
            )
            topPaneHeightDp = with(density) { relTopPx.toDp() }
            hingeDividerHeightDp = with(density) { max(relBottomPx - relTopPx, 0).toDp() }.coerceAtLeast(12.dp)
            bottomPaneHeightDp = (maxHeight - topPaneHeightDp - hingeDividerHeightDp).coerceAtLeast(140.dp)
        } else {
            hingeDividerHeightDp = 14.dp
            topPaneHeightDp = ((maxHeight - hingeDividerHeightDp) * 0.46f).coerceAtLeast(140.dp)
            bottomPaneHeightDp = (maxHeight - topPaneHeightDp - hingeDividerHeightDp).coerceAtLeast(140.dp)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // =========================================================
            // TOP VERTICAL PANE: Unobstructed Pure OLED Black Stage
            // =========================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topPaneHeightDp)
                    .background(Color.Black)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                topVideoSurface()

                // Minimalist transient scrub/action HUD pill (never clutters steady playback)
                androidx.compose.animation.AnimatedVisibility(
                    visible = stageHudText != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                ) {
                    Surface(
                        shape = TabletopPillShape,
                        color = Color(0xCC111420),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF))
                    ) {
                        Text(
                            text = stageHudText.orEmpty(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // =========================================================
            // HINGE / CREASE DIVIDER (One UI 9.0 Physical Fold Band)
            // =========================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(hingeDividerHeightDp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF000000),
                                Color(0xFF151828),
                                Color(0xFF1D2238),
                                rootAmbientTop
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(3.dp)
                        .clip(TabletopPillShape)
                        .background(Color(0x55FFFFFF))
                )
            }

            // =========================================================
            // BOTTOM HORIZONTAL DECK: Netflix Duo Blurred-Glass Console
            // =========================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomPaneHeightDp)
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(rootAmbientTop, rootAmbientBottom)
                            )
                        )
                    }
                    .clipToBounds()
            ) {
                if (enableMirroredReflection && reflectionOverlay != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleY = -1f
                                alpha = 0.46f
                            }
                            .blur(22.dp),
                        content = reflectionOverlay
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x2A000000),
                                    0.55f to Color(0x52000000),
                                    1.0f to Color(0x9406070E)
                                )
                            )
                    )
                }

                NetflixDuoVideoDeck(
                    currentVideo = currentVideo,
                    playlist = playlist,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    speed = speed,
                    volume = volume,
                    isFavorite = isFavorite,
                    loopMode = loopMode,
                    aspectRatioLabel = aspectRatioLabel,
                    primaryColor = animatedPrimary,
                    accentColor = animatedSecondary,
                    controlsScale = controlsScale,
                    showPlaylistDrawer = showPlaylistDrawer,
                    showFilmstrip = showFilmstrip,
                    progressBarStyle = progressBarStyle,
                    progressBarColorTheme = progressBarColorTheme,
                    hasPrevious = hasPrevious,
                    hasNext = hasNext,
                    onTogglePlaylistDrawer = { showPlaylistDrawer = !showPlaylistDrawer },
                    onTogglePlayPause = onTogglePlayPause,
                    onSeek = onSeek,
                    onRewind10s = {
                        onSeekByMs(-10_000L)
                        postStageHud("−10s")
                    },
                    onForward10s = {
                        onSeekByMs(+10_000L)
                        postStageHud("+10s")
                    },
                    onPreviousVideo = onPreviousVideo,
                    onNextVideo = onNextVideo,
                    onSpeedChange = { next ->
                        onSpeedChange(next)
                        postStageHud("Speed ${if (next % 1f == 0f) "${next.toInt()}x" else "${next}x"}")
                    },
                    onVolumeChange = onVolumeChange,
                    onToggleFavorite = {
                        onToggleFavorite()
                        postStageHud(if (!isFavorite) "Added to Favorites" else "Removed from Favorites")
                    },
                    onCycleLoopMode = onCycleLoopMode,
                    onCycleAspectRatio = {
                        onCycleAspectRatio()
                        postStageHud("Aspect: $aspectRatioLabel")
                    },
                    onOpenSettings = onOpenVideoSettings,
                    onSelectVideo = onSelectVideo,
                    onExitTabletop = onExitTabletop,
                    onTrackpadScrubUpdate = { active, previewText ->
                        isTrackpadActivelyScrubbing = active
                        if (previewText != null) {
                            stageHudText = previewText
                            stageHudTick++
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .navigationBarsPadding()
                )
            }
        }
    }
}

/**
 * Netflix Duo lower-deck console with:
 * - Row 1: Exit, Metadata Bar (opens Up Next drawer), Prev/Next, Aspect Ratio, Settings
 * - Row 2: Oversized Spring Transport Tiles + Integrated Trackpad Scrubbing Gesture Area
 * - Row 3: Full-Width Precision Scrubbing Timeline Capsule
 * - Row 4: Quick Video Utility Bar (Speed 0.5x–2.0x, Captions, Loop, Mute)
 * - Row 5: Compact Horizontal Up Next / Folder Thumbnail Strip (when playlist has >1 item)
 */
@Composable
fun NetflixDuoVideoDeck(
    currentVideo: VideoQueueItem,
    playlist: List<VideoQueueItem>,
    isPlaying: Boolean,
    positionMs: Long,
    speed: Float,
    volume: Float,
    isFavorite: Boolean,
    loopMode: VideoLoopMode,
    aspectRatioLabel: String,
    primaryColor: Color,
    accentColor: Color,
    controlsScale: Float = 1.0f,
    showPlaylistDrawer: Boolean,
    showFilmstrip: Boolean = true,
    progressBarStyle: ProgressBarStyle = ProgressBarStyle.EXPRESSIVE_WAVY,
    progressBarColorTheme: ProgressBarColorTheme = ProgressBarColorTheme.APP_THEME,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onTogglePlaylistDrawer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onRewind10s: () -> Unit,
    onForward10s: () -> Unit,
    onPreviousVideo: () -> Unit,
    onNextVideo: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleLoopMode: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectVideo: (VideoQueueItem, Int) -> Unit,
    onExitTabletop: () -> Unit,
    onTrackpadScrubUpdate: (Boolean, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val progressTrackBrush = remember(primaryColor, accentColor) {
        Brush.horizontalGradient(listOf(primaryColor, accentColor))
    }
    val iconScaleFactor = controlsScale.coerceIn(0.85f, 2.0f)

    if (showPlaylistDrawer) {
        NetflixDuoPlaylistDrawer(
            currentVideo = currentVideo,
            playlist = playlist,
            accentColor = primaryColor,
            onClose = onTogglePlaylistDrawer,
            onSelectVideo = { item, idx ->
                onSelectVideo(item, idx)
                onTogglePlaylistDrawer()
            },
            modifier = modifier
        )
        return
    }

    // Scrubber & trackpad drag state (zero recomposition outside active scrub)
    var isDraggingScrubber by remember(currentVideo.id) { mutableStateOf(false) }
    var dragFraction by remember(currentVideo.id) { mutableFloatStateOf(0f) }
    val latestDurationMs by rememberUpdatedState(currentVideo.durationMs.coerceAtLeast(1L))
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestOnSeek by rememberUpdatedState(onSeek)
    val currentProgress = if (isDraggingScrubber) {
        dragFraction
    } else {
        (positionMs.toFloat() / latestDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    // Remember last non-zero volume so Mute -> Unmute restores prior level
    var lastNonZeroVolume by remember { mutableFloatStateOf(if (volume > 0.05f) volume else 0.85f) }
    LaunchedEffect(volume) {
        if (volume > 0.05f) lastNonZeroVolume = volume
    }
    val latestVolume by rememberUpdatedState(volume)
    val latestLastNonZeroVolume by rememberUpdatedState(lastNonZeroVolume)
    val latestSpeed by rememberUpdatedState(speed)
    val latestOnVolumeChange by rememberUpdatedState(onVolumeChange)
    val latestOnSpeedChange by rememberUpdatedState(onSpeedChange)

    // Interaction sources & spring physics for all tactile tiles
    val rewindSource = remember { MutableInteractionSource() }
    val playSource = remember { MutableInteractionSource() }
    val forwardSource = remember { MutableInteractionSource() }
    val speedSource = remember { MutableInteractionSource() }
    val favoriteSource = remember { MutableInteractionSource() }
    val loopSource = remember { MutableInteractionSource() }
    val muteSource = remember { MutableInteractionSource() }

    val isRewindPressed by rewindSource.collectIsPressedAsState()
    val isPlayPressed by playSource.collectIsPressedAsState()
    val isForwardPressed by forwardSource.collectIsPressedAsState()

    val rewindSpring = rememberTileSpringTransform(rewindSource, isLargeTile = true)
    val playSpring = rememberTileSpringTransform(playSource, isLargeTile = true)
    val forwardSpring = rememberTileSpringTransform(forwardSource, isLargeTile = true)
    val speedSpring = rememberTileSpringTransform(speedSource)
    val favoriteSpring = rememberTileSpringTransform(favoriteSource)
    val loopSpring = rememberTileSpringTransform(loopSource)
    val muteSpring = rememberTileSpringTransform(muteSource)

    // Auto-dismissing long-press tooltip key for icon-only tabletop buttons
    var activeTooltipKey by remember { mutableStateOf<String?>(null) }

    // Trackpad horizontal drag state on the transport/trackpad area
    var trackpadStartPosMs by remember(currentVideo.id) { mutableLongStateOf(0L) }
    var trackpadAccumX by remember(currentVideo.id) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // =============================================================
        // ROW 1: TOP CONTROL BAR (44dp)
        // [Close] [Title/Subtitle >] [Prev] [Next] [Aspect] [Settings]
        // =============================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Exit Tabletop
            val exitSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TabletopCardFill)
                    .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                    .tactileTap(
                        interactionSource = exitSource,
                        onTap = { onExitTabletop() },
                        onLongPress = { activeTooltipKey = "exit" }
                    )
                    .testTag("duo_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit Tabletop",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                OneUiTooltipPopup(
                    label = "Exit Tabletop",
                    visible = activeTooltipKey == "exit",
                    onDismiss = { if (activeTooltipKey == "exit") activeTooltipKey = null }
                )
            }

            // 2. Center Metadata Bar (tap to open Up Next / Folder queue drawer)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TabletopCardFill)
                    .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                    .bouncableClick(pressedScale = 0.94f, releaseBounceVelocity = 2.8f) { onTogglePlaylistDrawer() }
                    .padding(horizontal = 12.dp)
                    .testTag("duo_metadata_bar"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentVideo.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Text(
                        text = currentVideo.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = Color(0x99FFFFFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Playlist",
                    tint = Color(0x88FFFFFF),
                    modifier = Modifier.size(15.dp)
                )
            }

            // 3. Previous / Next Video in folder/album
            if (playlist.size > 1) {
                val prevSource = remember { MutableInteractionSource() }
                val nextSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TabletopCardFill)
                        .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                        .tactileTap(
                            interactionSource = prevSource,
                            onTap = { if (hasPrevious) onPreviousVideo() },
                            onLongPress = { activeTooltipKey = "prev" }
                        )
                        .testTag("duo_prev_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous video",
                        tint = Color.White.copy(alpha = if (hasPrevious) 1f else 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                    OneUiTooltipPopup(
                        label = "Previous Video",
                        visible = activeTooltipKey == "prev",
                        onDismiss = { if (activeTooltipKey == "prev") activeTooltipKey = null }
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TabletopCardFill)
                        .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                        .tactileTap(
                            interactionSource = nextSource,
                            onTap = { if (hasNext) onNextVideo() },
                            onLongPress = { activeTooltipKey = "next" }
                        )
                        .testTag("duo_next_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next video",
                        tint = Color.White.copy(alpha = if (hasNext) 1f else 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                    OneUiTooltipPopup(
                        label = "Next Video",
                        visible = activeTooltipKey == "next",
                        onDismiss = { if (activeTooltipKey == "next") activeTooltipKey = null }
                    )
                }
            }

            // 4. Aspect Ratio / Fit Mode
            val aspectSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TabletopCardFill)
                    .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                    .tactileTap(
                        interactionSource = aspectSource,
                        onTap = { onCycleAspectRatio() },
                        onLongPress = { activeTooltipKey = "aspect" }
                    )
                    .testTag("duo_aspect_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AspectRatio,
                    contentDescription = "Cycle Aspect Ratio",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                OneUiTooltipPopup(
                    label = "Aspect Ratio",
                    visible = activeTooltipKey == "aspect",
                    onDismiss = { if (activeTooltipKey == "aspect") activeTooltipKey = null }
                )
            }

            // 5. Video Audio / Subtitle Track Settings
            val settingsSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TabletopCardFill)
                    .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                    .tactileTap(
                        interactionSource = settingsSource,
                        onTap = { onOpenSettings() },
                        onLongPress = { activeTooltipKey = "settings" }
                    )
                    .testTag("duo_settings_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Playback Settings",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                OneUiTooltipPopup(
                    label = "Audio & Subtitles",
                    visible = activeTooltipKey == "settings",
                    onDismiss = { if (activeTooltipKey == "settings") activeTooltipKey = null }
                )
            }
        }

        // =============================================================
        // ROW 2: MASSIVE TRANSPORT TILES + INTEGRATED TRACKPAD SURFACE
        // Horizontal drag anywhere across Row 2 scrubs smoothly;
        // Double-tap left/right skips ±10s; Tap triggers spring tiles.
        // =============================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(currentVideo.id) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            trackpadStartPosMs = latestPositionMs
                            trackpadAccumX = 0f
                            isDraggingScrubber = true
                            dragFraction = (trackpadStartPosMs.toFloat() / latestDurationMs.toFloat()).coerceIn(0f, 1f)
                            onTrackpadScrubUpdate(true, null)
                        },
                        onDragEnd = {
                            val targetMs = (dragFraction * latestDurationMs).toLong()
                            isDraggingScrubber = false
                            latestOnSeek(targetMs)
                            onTrackpadScrubUpdate(false, null)
                        },
                        onDragCancel = {
                            isDraggingScrubber = false
                            onTrackpadScrubUpdate(false, null)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            trackpadAccumX += dragAmount
                            val deltaMs = (trackpadAccumX / size.width.toFloat().coerceAtLeast(1f)) * 90_000f
                            val nextMs = (trackpadStartPosMs + deltaMs.toLong())
                                .coerceIn(0L, latestDurationMs)
                            dragFraction = (nextMs.toFloat() / latestDurationMs.toFloat()).coerceIn(0f, 1f)
                            onTrackpadScrubUpdate(true, null)
                        }
                    )
                }
                .testTag("duo_trackpad_zone")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rewind 10s (single or double-tap)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .applyTileSpring(rewindSpring)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isRewindPressed) TabletopCardPressedFill else TabletopCardFill)
                        .border(1.dp, TabletopCardBorder, RoundedCornerShape(20.dp))
                        .tactileTap(
                            interactionSource = rewindSource,
                            onTap = onRewind10s,
                            onDoubleTap = onRewind10s,
                            onLongPress = { activeTooltipKey = "rewind" }
                        )
                        .testTag("duo_rewind_10"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size((46 * iconScaleFactor.coerceIn(0.85f, 1.8f)).dp)
                    )
                    OneUiTooltipPopup(
                        label = "Rewind 10s",
                        visible = activeTooltipKey == "rewind",
                        onDismiss = { if (activeTooltipKey == "rewind") activeTooltipKey = null }
                    )
                }

                // Hero Center Play / Pause (clean uncluttered tile; horizontal trackpad drag still works seamlessly)
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .applyTileSpring(playSpring)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isPlayPressed && !isDraggingScrubber) {
                                TabletopCardPressedFill
                            } else {
                                TabletopCardFill
                            }
                        )
                        .border(
                            1.dp,
                            TabletopCardBorder,
                            RoundedCornerShape(20.dp)
                        )
                        .tactileTap(
                            interactionSource = playSource,
                            onTap = onTogglePlayPause,
                            onLongPress = { activeTooltipKey = "play_pause" }
                        )
                        .testTag("duo_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = { TabletopMotion.iconMorphTransition() },
                        label = "duo_play_icon_morph"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size((54 * iconScaleFactor.coerceIn(0.85f, 2.0f)).dp)
                        )
                    }
                    OneUiTooltipPopup(
                        label = if (isPlaying) "Pause" else "Play",
                        visible = activeTooltipKey == "play_pause",
                        onDismiss = { if (activeTooltipKey == "play_pause") activeTooltipKey = null }
                    )
                }

                // Forward 10s (single or double-tap)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .applyTileSpring(forwardSpring)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isForwardPressed) TabletopCardPressedFill else TabletopCardFill)
                        .border(1.dp, TabletopCardBorder, RoundedCornerShape(20.dp))
                        .tactileTap(
                            interactionSource = forwardSource,
                            onTap = onForward10s,
                            onDoubleTap = onForward10s,
                            onLongPress = { activeTooltipKey = "forward" }
                        )
                        .testTag("duo_forward_10"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size((46 * iconScaleFactor.coerceIn(0.85f, 1.8f)).dp)
                    )
                    OneUiTooltipPopup(
                        label = "Forward 10s",
                        visible = activeTooltipKey == "forward",
                        onDismiss = { if (activeTooltipKey == "forward") activeTooltipKey = null }
                    )
                }
            }
        }

        // =============================================================
        // ROW 3: MATERIAL 3 EXPRESSIVE WAVY SCRUBBER CAPSULE (46dp)
        // =============================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(TabletopCardFill)
                .border(1.dp, TabletopCardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp)
                .testTag("duo_scrubber_capsule"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveWavyScrubber(
                    progress = currentProgress,
                    isPlaying = isPlaying,
                    onScrubStart = { frac ->
                        isDraggingScrubber = true
                        dragFraction = frac
                        onTrackpadScrubUpdate(true, null)
                    },
                    onScrubChange = { frac ->
                        dragFraction = frac
                        onTrackpadScrubUpdate(true, null)
                    },
                    onScrubFinished = { frac ->
                        isDraggingScrubber = false
                        val targetMs = (frac * latestDurationMs).toLong()
                        latestOnSeek(targetMs)
                        onTrackpadScrubUpdate(false, null)
                    },
                    activeStartColor = primaryColor,
                    activeEndColor = accentColor,
                    inactiveTrackColor = Color(0x38FFFFFF),
                    thumbColor = primaryColor,
                    style = progressBarStyle,
                    colorTheme = progressBarColorTheme,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                val displayedPosMs = if (isDraggingScrubber) {
                    (dragFraction * latestDurationMs).toLong()
                } else {
                    positionMs
                }
                Text(
                    text = "${Formatters.formatDuration(displayedPosMs)} / ${Formatters.formatDuration(currentVideo.durationMs)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 11.5.sp
                    )
                )
            }
        }

        // =============================================================
        // ROW 4: BOTTOM UTILITY BAR (42dp, 4 Equal Tiles)
        // [Speed 0.5x–2.0x]  [CC On/Off]  [Loop Mode]  [Mute/Volume]
        // =============================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Playback Speed Cycle (0.5x -> 1.0x -> 1.25x -> 1.5x -> 2.0x)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .applyTileSpring(speedSpring)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (speed != 1f) primaryColor.copy(alpha = 0.22f) else TabletopCardFill)
                    .border(
                        1.dp,
                        if (speed != 1f) primaryColor.copy(alpha = 0.6f) else TabletopCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .tactileTap(speedSource) {
                        val nextSpeed = when {
                            latestSpeed < 0.75f -> 1.0f
                            latestSpeed < 1.15f -> 1.25f
                            latestSpeed < 1.4f -> 1.5f
                            latestSpeed < 1.8f -> 2.0f
                            else -> 0.5f
                        }
                        latestOnSpeedChange(nextSpeed)
                    }
                    .testTag("duo_speed_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Playback Speed ${speed}x",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }

            // 2. Favorite / Heart Toggle (replaces CC button)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .applyTileSpring(favoriteSpring)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isFavorite) Color(0x38FF5E7E) else TabletopCardFill)
                    .border(
                        1.dp,
                        if (isFavorite) Color(0xBBFF5E7E) else TabletopCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .tactileTap(favoriteSource, onTap = onToggleFavorite)
                    .testTag("duo_favorite_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove Favorite" else "Add to Favorites",
                        tint = if (isFavorite) Color(0xFFFF6E8A) else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isFavorite) "Saved" else "Favorite",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isFavorite) Color(0xFFFFB2C2) else Color.White
                        )
                    )
                }
            }

            // 3. Loop / Repeat Mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .applyTileSpring(loopSpring)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (loopMode != VideoLoopMode.OFF) primaryColor.copy(alpha = 0.22f) else TabletopCardFill)
                    .border(
                        1.dp,
                        if (loopMode != VideoLoopMode.OFF) primaryColor.copy(alpha = 0.6f) else TabletopCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .tactileTap(loopSource, onTap = onCycleLoopMode)
                    .testTag("duo_loop_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(
                        targetState = loopMode,
                        transitionSpec = { TabletopMotion.iconMorphTransition() },
                        label = "duo_loop_morph"
                    ) { mode ->
                        Icon(
                            imageVector = if (mode == VideoLoopMode.LOOP_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Loop Mode: ${mode.name}",
                            tint = if (mode == VideoLoopMode.OFF) Color(0x66FFFFFF) else Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (loopMode) {
                            VideoLoopMode.LOOP_ONE -> "1"
                            VideoLoopMode.LOOP_ALL -> "All"
                            VideoLoopMode.OFF -> "Off"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (loopMode == VideoLoopMode.OFF) Color(0x66FFFFFF) else Color.White
                        )
                    )
                }
            }

            // 4. Mute / Unmute Toggle
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .applyTileSpring(muteSpring)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (volume <= 0.05f) primaryColor.copy(alpha = 0.22f) else TabletopCardFill)
                    .border(
                        1.dp,
                        if (volume <= 0.05f) primaryColor.copy(alpha = 0.6f) else TabletopCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .tactileTap(
                        interactionSource = muteSource,
                        onLongPress = { activeTooltipKey = "mute" }
                    ) {
                        val nextVol = if (latestVolume > 0.05f) {
                            0f
                        } else {
                            latestLastNonZeroVolume.coerceAtLeast(0.85f)
                        }
                        latestOnVolumeChange(nextVol)
                    }
                    .testTag("duo_mute_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (volume > 0.05f) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = if (volume <= 0.05f) "Unmute" else "Mute",
                    tint = if (volume <= 0.05f) primaryColor else Color.White,
                    modifier = Modifier.size(20.dp)
                )
                OneUiTooltipPopup(
                    label = if (volume <= 0.05f) "Unmute" else "Mute",
                    visible = activeTooltipKey == "mute",
                    onDismiss = { if (activeTooltipKey == "mute") activeTooltipKey = null }
                )
            }
        }

        // =============================================================
        // ROW 5: OPTIONAL UP NEXT / FOLDER FILM STRIP
        // Controlled via Settings -> Tabletop Mode Film Strip
        // =============================================================
        if (showFilmstrip && playlist.size > 1) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("duo_up_next_strip"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(playlist, key = { _, item -> "strip_${item.id}" }) { index, item ->
                    val isCurrent = item.id == currentVideo.id
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCurrent) primaryColor else TabletopCardBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectVideo(item, index) }
                    ) {
                        LocalVideoThumbnail(
                            uriString = item.uri,
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Expandable lower-deck Playlist / Folder drawer with interactive fast-scroll thumb & popup indicator.
 */
@Composable
private fun NetflixDuoPlaylistDrawer(
    currentVideo: VideoQueueItem,
    playlist: List<VideoQueueItem>,
    accentColor: Color,
    onClose: () -> Unit,
    onSelectVideo: (VideoQueueItem, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentIndex = remember(playlist, currentVideo.id) {
        playlist.indexOfFirst { it.id == currentVideo.id }.coerceAtLeast(0)
    }
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        LazyListState(firstVisibleItemIndex = currentIndex)
    }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TabletopCardFill)
                .border(1.dp, TabletopCardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Up Next (${playlist.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close Playlist", tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                itemsIndexed(playlist, key = { _, item -> item.id }) { index, item ->
                    val isSelected = item.id == currentVideo.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = TabletopMotion.snappySpring(),
                                placementSpec = TabletopMotion.LazyItemPlacementSpring,
                                fadeOutSpec = TabletopMotion.snappySpring()
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) accentColor.copy(alpha = 0.22f) else Color(0x18FFFFFF))
                            .border(
                                1.dp,
                                if (isSelected) accentColor else Color.Transparent,
                                RoundedCornerShape(14.dp)
                            )
                            .bouncableClick(pressedScale = 0.96f) { onSelectVideo(item, index) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LocalVideoThumbnail(
                            uriString = item.uri,
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(width = 64.dp, height = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) accentColor else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0x99FFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = Formatters.formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0x77FFFFFF)
                        )
                    }
                }
            }

            if (playlist.size > 4) {
                Spacer(modifier = Modifier.width(6.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x18FFFFFF))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val totalItems = playlist.size
                    val thumbHeight = 36.dp
                    val maxOffset = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
                    val progress = (listState.firstVisibleItemIndex.toFloat() / (totalItems - 1).coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                    val thumbYOffset = maxOffset * progress

                    var isDraggingThumb by remember { mutableStateOf(false) }
                    var draggedIdx by remember { mutableIntStateOf(0) }

                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .align(Alignment.Center)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(totalItems) {
                                detectTapGestures { offset ->
                                    val ratio = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    val target = (ratio * (totalItems - 1)).toInt().coerceIn(0, totalItems - 1)
                                    draggedIdx = target
                                    scope.launch { listState.scrollToItem(target) }
                                }
                            }
                            .pointerInput(totalItems) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        isDraggingThumb = true
                                        val ratio = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        draggedIdx = (ratio * (totalItems - 1)).toInt().coerceIn(0, totalItems - 1)
                                    },
                                    onDragEnd = { isDraggingThumb = false },
                                    onDragCancel = { isDraggingThumb = false },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        val ratio = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        val target = (ratio * (totalItems - 1)).toInt().coerceIn(0, totalItems - 1)
                                        draggedIdx = target
                                        scope.launch { listState.scrollToItem(target) }
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = thumbYOffset)
                                .align(Alignment.TopCenter)
                                .size(width = 22.dp, height = thumbHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDraggingThumb) accentColor else Color.White.copy(alpha = 0.85f))
                                .border(
                                    1.dp,
                                    if (isDraggingThumb) Color.White else Color(0x33000000),
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Quick Scroll",
                                tint = if (isDraggingThumb) Color.White else Color.Black.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (isDraggingThumb && draggedIdx in playlist.indices) {
                            val badge = playlist[draggedIdx].title.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                            val density = LocalDensity.current
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(
                                    x = -with(density) { 40.dp.roundToPx() },
                                    y = with(density) { thumbYOffset.roundToPx() }
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .shadow(12.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Helper wiring [detectTapGestures] to a [MutableInteractionSource] for spring tile compression.
 */
private fun Modifier.tactileTap(
    interactionSource: MutableInteractionSource,
    onDoubleTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    onTap: () -> Unit
): Modifier = pointerInput(interactionSource, onTap, onDoubleTap, onLongPress) {
    detectTapGestures(
        onPress = { offset ->
            val press = PressInteraction.Press(offset)
            interactionSource.emit(press)
            if (tryAwaitRelease()) {
                interactionSource.emit(PressInteraction.Release(press))
            } else {
                interactionSource.emit(PressInteraction.Cancel(press))
            }
        },
        onTap = { onTap() },
        onDoubleTap = onDoubleTap?.let { handler -> { handler() } },
        onLongPress = onLongPress?.let { handler -> { handler() } }
    )
}
