package com.example.ui.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.util.Rational
import android.view.LayoutInflater
import android.view.TextureView
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.LocalVideoEntity
import com.example.data.model.VideoEndBehavior
import com.example.data.prefs.OneMediaPreferences
import com.example.ui.adaptive.FoldablePosture
import com.example.ui.components.ExpressiveWavyScrubber
import com.example.ui.components.FrostedGlassCircleButton
import com.example.ui.components.FrostedGlassContainer
import com.example.ui.components.LocalVideoThumbnail
import com.example.ui.player.tabletop.FoldableAutoTabletopTracker
import com.example.ui.player.tabletop.NetflixDuoTabletopVideoPlayer
import com.example.ui.player.tabletop.TabletopMotion
import com.example.ui.player.tabletop.VideoLoopMode
import com.example.ui.player.tabletop.VideoQueueItem
import com.example.ui.player.tabletop.findActivity
import com.example.ui.screens.VideoInspectorBottomSheet
import com.example.util.Formatters
import com.example.viewmodel.OneMediaViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class GestureHudType { NONE, BRIGHTNESS, VOLUME, SEEK, FAST_FORWARD_2X, SKIP }

@OptIn(UnstableApi::class)
@Composable
fun NativeVideoPlayerScreen(
    queue: List<LocalVideoEntity>,
    initialIndex: Int,
    preferences: OneMediaPreferences,
    foldablePosture: FoldablePosture,
    viewModel: OneMediaViewModel,
    onShareVideo: (LocalVideoEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    // ViewModel-hoisted ExoPlayer: folding, unfolding, or rotating never restarts or re-buffers playback!
    val exoPlayer = viewModel.exoPlayer

    var currentIndex by rememberSaveable(queue.size, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))
    }
    val activeQueueVideo = queue.getOrNull(currentIndex)
    val observedVideo by remember(activeQueueVideo?.uri) {
        activeQueueVideo?.uri?.let { viewModel.observeVideo(it) }
            ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = activeQueueVideo)
    val currentVideo = observedVideo ?: activeQueueVideo

    val bookmarks by remember(currentVideo?.uri) {
        currentVideo?.uri?.let { viewModel.observeBookmarks(it) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    // Tabletop / Flex Mode posture state (auto-tracked via WindowInfoTracker + Hinge Angle Sensor, plus manual toggle)
    var isTabletopMode by rememberSaveable {
        mutableStateOf(foldablePosture is FoldablePosture.Tabletop)
    }

    FoldableAutoTabletopTracker(
        enabled = true,
        onTabletopModeChange = { hardwareTabletop ->
            isTabletopMode = hardwareTabletop
        }
    )

    LaunchedEffect(foldablePosture) {
        if (foldablePosture is FoldablePosture.Tabletop) {
            isTabletopMode = true
        }
    }

    // Live mirrored frame capture from TextureView for the lower half of Tabletop Mode
    var activeTextureView by remember { mutableStateOf<TextureView?>(null) }
    var liveMirroredFrame by remember { mutableStateOf<ImageBitmap?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            liveMirroredFrame = null
            activeTextureView = null
        }
    }

    LaunchedEffect(isTabletopMode, activeTextureView, currentVideo?.uri) {
        if (!isTabletopMode) {
            liveMirroredFrame = null
            return@LaunchedEffect
        }
        val tv = activeTextureView ?: return@LaunchedEffect
        // Double-buffered compact 160x90 bitmaps (zero per-frame GC allocation, <0.5ms GPU copy)
        val bufferA = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
        val bufferB = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
        var toggle = false
        try {
            while (isActive) {
                if (tv.isAvailable && tv.width > 0 && tv.height > 0) {
                    val target = if (toggle) bufferA else bufferB
                    toggle = !toggle
                    val captured = runCatching { tv.getBitmap(target) }.getOrNull()
                    if (captured != null) {
                        liveMirroredFrame = captured.asImageBitmap()
                    }
                }
                // 24fps while playing, gentle 4fps when paused (still updates immediately on seek/scrub)
                delay(if (exoPlayer.isPlaying) 42L else 180L)
            }
        } finally {
            liveMirroredFrame = null
            bufferA.recycle()
            bufferB.recycle()
        }
    }

    // Player UI state
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var isBuffering by remember { mutableStateOf(exoPlayer.playbackState == Player.STATE_BUFFERING) }
    var currentPosMs by remember { mutableLongStateOf(exoPlayer.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember {
        mutableLongStateOf(
            exoPlayer.duration.takeIf { it > 0L } ?: (currentVideo?.durationMs ?: 0L)
        )
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(preferences.defaultPlaybackSpeed) }
    var is2xHoldActive by remember { mutableStateOf(false) }
    var playerVolume by rememberSaveable { mutableFloatStateOf(exoPlayer.volume.coerceIn(0f, 1f)) }
    var resizeModeIndex by rememberSaveable { mutableIntStateOf(0) }
    var repeatMode by rememberSaveable { mutableIntStateOf(exoPlayer.repeatMode) }
    var loopPointA by remember { mutableStateOf<Long?>(null) }
    var loopPointB by remember { mutableStateOf<Long?>(null) }

    // Modal sheets
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showTracksSheet by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showProgressStyleSheet by remember { mutableStateOf(false) }

    // Gesture HUD state
    var hudType by remember { mutableStateOf(GestureHudType.NONE) }
    var hudLevel by remember { mutableFloatStateOf(0.5f) }
    var hudMessage by remember { mutableStateOf("") }
    var isGestureDragging by remember { mutableStateOf(false) }

    // Track selection state
    var audioTrackOptions by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var subtitleTrackOptions by remember { mutableStateOf<List<MediaTrackOption>>(emptyList()) }
    var subtitlesDisabled by rememberSaveable { mutableStateOf(false) }

    val resizeModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
            AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill",
            AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH to "Wide"
        )
    }

    val exitPlayer: () -> Unit = {
        viewModel.pauseAndPersistPlayerSession()
        onBack()
    }

    // Android 17 background audio compliance: pause & save progress on ON_STOP unless in Picture-in-Picture
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                    (activity?.isInPictureInPictureMode == true)
                if (!inPip) {
                    viewModel.pauseAndPersistPlayerSession()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Immersive system bars & keep screen on during playback
    DisposableEffect(activity) {
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Predictive back gesture animation state for fullscreen video playback
    val playerScope = rememberCoroutineScope()
    val backGestureProgress = remember { Animatable(0f) }
    var backGestureEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    BackHandler(enabled = !isTabletopMode && isLocked) {
        hudType = GestureHudType.SKIP
        hudMessage = "Controls locked"
    }

    PredictiveBackHandler(enabled = !isTabletopMode && !isLocked) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backGestureEdge = backEvent.swipeEdge
                backGestureProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            exitPlayer()
        } catch (_: CancellationException) {
            playerScope.launch {
                backGestureProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    // Load video into ViewModel-retained ExoPlayer only when switching to a different video URI
    LaunchedEffect(currentVideo?.uri) {
        val video = currentVideo ?: return@LaunchedEffect
        val reloaded = viewModel.prepareVideoIfNeeded(
            video = video,
            autoResume = preferences.autoResumePlayback,
            playbackSpeed = playbackSpeed
        )
        if (reloaded) {
            loopPointA = null
            loopPointB = null
        }
    }

    // Player listener for playback state, tracks, and video end behavior (Play Next / Replay / Stop)
    DisposableEffect(exoPlayer, currentIndex, queue.size, preferences.videoEndBehavior, repeatMode) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                } else if (state == Player.STATE_ENDED) {
                    currentVideo?.let { viewModel.savePlaybackProgress(it.uri, 0L, false) }
                    when {
                        repeatMode == Player.REPEAT_MODE_ALL && queue.size > 1 -> {
                            currentIndex = (currentIndex + 1) % queue.size
                        }
                        preferences.videoEndBehavior == VideoEndBehavior.REPLAY -> {
                            exoPlayer.seekTo(0L)
                            exoPlayer.play()
                        }
                        preferences.videoEndBehavior == VideoEndBehavior.PLAY_NEXT && currentIndex < queue.lastIndex -> {
                            currentIndex += 1
                        }
                        else -> {
                            controlsVisible = true
                        }
                    }
                }
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val audios = mutableListOf<MediaTrackOption>()
                val subs = mutableListOf<MediaTrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> {
                            for (tIdx in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIdx)
                                val lang = fmt.language?.uppercase() ?: "Track ${audios.size + 1}"
                                val ch = if (fmt.channelCount > 0) " · ${fmt.channelCount}ch" else ""
                                audios.add(
                                    MediaTrackOption(
                                        groupIndex = gIdx,
                                        trackIndex = tIdx,
                                        label = "${fmt.label ?: lang}$ch",
                                        isSelected = group.isTrackSelected(tIdx)
                                    )
                                )
                            }
                        }
                        C.TRACK_TYPE_TEXT -> {
                            for (tIdx in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIdx)
                                val lang = fmt.language?.uppercase() ?: "Subtitle ${subs.size + 1}"
                                subs.add(
                                    MediaTrackOption(
                                        groupIndex = gIdx,
                                        trackIndex = tIdx,
                                        label = fmt.label ?: lang,
                                        isSelected = group.isTrackSelected(tIdx)
                                    )
                                )
                            }
                        }
                    }
                }
                audioTrackOptions = audios
                subtitleTrackOptions = subs
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Display-vsync (60Hz/120Hz) smooth progress updates while playing, plus A-B loop & 3s Room saves
    LaunchedEffect(exoPlayer, currentVideo?.uri, loopPointA, loopPointB, isPlaying) {
        var lastPersistElapsedMs = SystemClock.elapsedRealtime()
        while (isActive) {
            if (isPlaying && !isScrubbing) {
                withFrameNanos {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    currentPosMs = pos
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d

                    val a = loopPointA
                    val b = loopPointB
                    if (a != null && b != null && b > a && pos >= b) {
                        exoPlayer.seekTo(a)
                    }
                }
                val nowElapsed = SystemClock.elapsedRealtime()
                if (nowElapsed - lastPersistElapsedMs >= 3_000L && currentVideo != null) {
                    lastPersistElapsedMs = nowElapsed
                    viewModel.savePlaybackProgress(currentVideo.uri, exoPlayer.currentPosition, false)
                }
            } else {
                if (!isScrubbing) {
                    currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                }
                delay(160L)
            }
        }
    }

    // Auto-hide controls in fullscreen mode after inactivity (keep visible while overflow menu is open)
    LaunchedEffect(controlsVisible, isPlaying, isLocked, isScrubbing, isTabletopMode, showOverflowMenu) {
        if (!isTabletopMode && controlsVisible && isPlaying && !isLocked && !isScrubbing && !showOverflowMenu) {
            delay(4_200L)
            controlsVisible = false
        }
    }

    // Auto-clear transient gesture HUD once scrubbing, dragging, and 2x hold finish
    LaunchedEffect(hudType, hudMessage, is2xHoldActive, isScrubbing, isGestureDragging) {
        if (hudType != GestureHudType.NONE && !is2xHoldActive && !isScrubbing && !isGestureDragging) {
            delay(850L)
            hudType = GestureHudType.NONE
        }
    }

    val enterPip: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val aspectW = (currentVideo?.width ?: 16).coerceAtLeast(1)
            val aspectH = (currentVideo?.height ?: 9).coerceAtLeast(1)
            val ratio = Rational(aspectW, aspectH).let {
                val f = it.toFloat()
                if (f < 0.42f || f > 2.38f) Rational(16, 9) else it
            }
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(ratio)
                .build()
            runCatching { activity.enterPictureInPictureMode(params) }
        }
    }

    val toggleOrientation: () -> Unit = {
        if (activity != null) {
            val isLandscape = activity.resources.configuration.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            activity.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
    }

    val handleAbLoop: () -> Unit = {
        when {
            loopPointA == null -> {
                loopPointA = exoPlayer.currentPosition
                hudType = GestureHudType.SKIP
                hudMessage = "Loop A set at ${Formatters.formatDuration(exoPlayer.currentPosition)}"
            }
            loopPointB == null -> {
                val a = loopPointA ?: 0L
                val now = exoPlayer.currentPosition
                if (now > a + 500L) {
                    loopPointB = now
                    exoPlayer.seekTo(a)
                    hudType = GestureHudType.SKIP
                    hudMessage = "A-B Loop active"
                } else {
                    loopPointA = null
                    hudType = GestureHudType.SKIP
                    hudMessage = "Loop cleared"
                }
            }
            else -> {
                loopPointA = null
                loopPointB = null
                hudType = GestureHudType.SKIP
                hudMessage = "A-B Loop cleared"
            }
        }
    }

    val cycleRepeatMode: () -> Unit = {
        repeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        exoPlayer.repeatMode = if (repeatMode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
    }

    val toggleCaptions: () -> Unit = {
        val nextDisabled = !subtitlesDisabled
        subtitlesDisabled = nextDisabled
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, nextDisabled)
            .build()
    }

    // Hoisted TextureView-backed movable video surface: transfers smoothly between Fullscreen &
    // Tabletop Mode with zero stutter AND enables live mirrored frame capture!
    val sharedVideoSurface = remember(exoPlayer) {
        movableContentOf<Int> { activeResizeMode ->
            PlayerSurfaceView(
                exoPlayer = exoPlayer,
                resizeMode = activeResizeMode,
                onTextureViewReady = { tv -> activeTextureView = tv },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val duoQueueItems = remember(queue) {
        queue.map { v ->
            VideoQueueItem(
                id = v.uri,
                uri = v.uri,
                title = v.title,
                subtitle = "${v.folderName} · ${v.resolutionTag} · ${Formatters.formatFileSize(v.sizeBytes)}",
                durationMs = v.durationMs
            )
        }
    }

    val activeDuoItem = remember(currentVideo, durationMs) {
        currentVideo?.let { v ->
            VideoQueueItem(
                id = v.uri,
                uri = v.uri,
                title = v.title,
                subtitle = "${v.folderName} · ${v.resolutionTag} · ${Formatters.formatFileSize(v.sizeBytes)}",
                durationMs = durationMs.coerceAtLeast(v.durationMs)
            )
        } ?: VideoQueueItem(
            id = "video",
            uri = "",
            title = "Video",
            subtitle = "",
            durationMs = durationMs
        )
    }

    val predictiveScale = 1f - (backGestureProgress.value * 0.14f)
    val predictiveShiftX = (if (backGestureEdge == BackEventCompat.EDGE_LEFT) 1f else -1f) *
        backGestureProgress.value * 44f
    val predictiveCorners = (backGestureProgress.value * 28f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - backGestureProgress.value * 0.45f).coerceIn(0.3f, 1f)))
            .graphicsLayer {
                if (!isTabletopMode && backGestureProgress.value > 0.001f) {
                    scaleX = predictiveScale
                    scaleY = predictiveScale
                    translationX = predictiveShiftX
                }
            }
            .clip(RoundedCornerShape(if (!isTabletopMode) predictiveCorners else 0.dp))
            .testTag("native_video_player_root")
    ) {
        AnimatedContent(
            targetState = isTabletopMode,
            transitionSpec = {
                fadeIn(TabletopMotion.expressiveSpring()) togetherWith fadeOut(TabletopMotion.snappySpring())
            },
            label = "player_posture_transition"
        ) { tabletopActive ->
            if (tabletopActive) {
                val duoLoopMode = when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> VideoLoopMode.LOOP_ONE
                    Player.REPEAT_MODE_ALL -> VideoLoopMode.LOOP_ALL
                    else -> VideoLoopMode.OFF
                }

                NetflixDuoTabletopVideoPlayer(
                    currentVideo = activeDuoItem,
                    playlist = duoQueueItems,
                    isPlaying = isPlaying,
                    positionMs = currentPosMs,
                    speed = playbackSpeed,
                    volume = playerVolume,
                    isFavorite = currentVideo?.isFavorite == true,
                    loopMode = duoLoopMode,
                    aspectRatioLabel = resizeModes[(resizeModeIndex + 1) % resizeModes.size].second,
                    primaryAccent = MaterialTheme.colorScheme.primary,
                    secondaryAccent = MaterialTheme.colorScheme.tertiary,
                    showFilmstrip = preferences.showTabletopFilmstrip,
                    progressBarStyle = preferences.progressBarStyle,
                    progressBarColorTheme = preferences.progressBarColorTheme,
                    onTogglePlayPause = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                    onSeek = { targetMs ->
                        exoPlayer.seekTo(targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L)))
                        currentPosMs = targetMs
                    },
                    onSeekByMs = { delta ->
                        val target = (exoPlayer.currentPosition + delta)
                            .coerceIn(0L, durationMs.coerceAtLeast(0L))
                        exoPlayer.seekTo(target)
                        currentPosMs = target
                    },
                    onPreviousVideo = { if (currentIndex > 0) currentIndex-- },
                    onNextVideo = { if (currentIndex < queue.lastIndex) currentIndex++ },
                    hasPrevious = currentIndex > 0,
                    hasNext = currentIndex < queue.lastIndex,
                    onSpeedChange = { nextSpeed ->
                        playbackSpeed = nextSpeed
                        exoPlayer.playbackParameters = PlaybackParameters(nextSpeed)
                    },
                    onVolumeChange = { nextVol ->
                        playerVolume = nextVol.coerceIn(0f, 1f)
                        exoPlayer.volume = playerVolume
                    },
                    onToggleFavorite = {
                        currentVideo?.let { viewModel.toggleFavorite(it.uri) }
                    },
                    onCycleLoopMode = cycleRepeatMode,
                    onCycleAspectRatio = {
                        resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                    },
                    onOpenVideoSettings = { showTracksSheet = true },
                    onSelectVideo = { _, idx ->
                        if (idx in queue.indices) currentIndex = idx
                    },
                    onExitTabletop = { isTabletopMode = false },
                    topVideoSurface = {
                        sharedVideoSurface(resizeModes[resizeModeIndex].first)
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    },
                    reflectionOverlay = {
                        val liveBitmap = liveMirroredFrame
                        if (liveBitmap != null) {
                            Image(
                                bitmap = liveBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (activeDuoItem.uri.isNotEmpty()) {
                            LocalVideoThumbnail(
                                uriString = activeDuoItem.uri,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                )
            } else {
                // Fullscreen Unobstructed Video Canvas with Bottom Frosted Controls & 3-Dot Popup Menu
                var dragMode by remember { mutableStateOf(GestureHudType.NONE) }
                var dragStartPosMs by remember { mutableLongStateOf(0L) }
                var dragStartBrightness by remember { mutableFloatStateOf(0.5f) }
                var dragStartVolume by remember { mutableIntStateOf(0) }
                var dragAccumX by remember { mutableFloatStateOf(0f) }
                var dragAccumY by remember { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isLocked, preferences.enablePlayerGestures, durationMs) {
                            detectTapGestures(
                                onTap = {
                                    if (showOverflowMenu) {
                                        showOverflowMenu = false
                                    } else {
                                        controlsVisible = !controlsVisible
                                    }
                                },
                                onDoubleTap = { offset ->
                                    if (isLocked || !preferences.enablePlayerGestures) return@detectTapGestures
                                    val isLeft = offset.x < size.width / 2f
                                    val delta = if (isLeft) -10_000L else 10_000L
                                    val target = (exoPlayer.currentPosition + delta)
                                        .coerceIn(0L, durationMs.coerceAtLeast(0L))
                                    exoPlayer.seekTo(target)
                                    hudType = GestureHudType.SKIP
                                    hudMessage = if (isLeft) "−10s" else "+10s"
                                },
                                onLongPress = {
                                    if (isLocked || !preferences.enablePlayerGestures) return@detectTapGestures
                                    is2xHoldActive = true
                                    exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                                    hudType = GestureHudType.FAST_FORWARD_2X
                                    hudMessage = "2.0x Speed"
                                },
                                onPress = {
                                    tryAwaitRelease()
                                    if (is2xHoldActive) {
                                        is2xHoldActive = false
                                        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                                        hudType = GestureHudType.NONE
                                    }
                                }
                            )
                        }
                        .pointerInput(isLocked, preferences.enablePlayerGestures, durationMs) {
                            if (!preferences.enablePlayerGestures) return@pointerInput
                            detectDragGestures(
                                onDragStart = {
                                    if (isLocked) return@detectDragGestures
                                    isGestureDragging = true
                                    dragMode = GestureHudType.NONE
                                    dragAccumX = 0f
                                    dragAccumY = 0f
                                    dragStartPosMs = exoPlayer.currentPosition
                                    val currentWinBright = activity?.window?.attributes?.screenBrightness ?: 0.5f
                                    dragStartBrightness = if (currentWinBright < 0f) 0.5f else currentWinBright
                                    dragStartVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                },
                                onDragEnd = {
                                    if (dragMode == GestureHudType.SEEK && isScrubbing) {
                                        exoPlayer.seekTo(scrubPositionMs)
                                        currentPosMs = scrubPositionMs
                                    }
                                    isScrubbing = false
                                    isGestureDragging = false
                                    dragMode = GestureHudType.NONE
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                    isGestureDragging = false
                                    dragMode = GestureHudType.NONE
                                    hudType = GestureHudType.NONE
                                },
                                onDrag = { change, dragAmount ->
                                    if (isLocked) return@detectDragGestures
                                    change.consume()
                                    dragAccumX += dragAmount.x
                                    dragAccumY += dragAmount.y

                                    if (dragMode == GestureHudType.NONE && (abs(dragAccumX) > 22f || abs(dragAccumY) > 22f)) {
                                        dragMode = if (abs(dragAccumX) > abs(dragAccumY)) {
                                            isScrubbing = true
                                            GestureHudType.SEEK
                                        } else if (change.position.x < size.width / 2f) {
                                            GestureHudType.BRIGHTNESS
                                        } else {
                                            GestureHudType.VOLUME
                                        }
                                    }

                                    when (dragMode) {
                                        GestureHudType.SEEK -> {
                                            val deltaMs = (dragAccumX / size.width.coerceAtLeast(1)) * 90_000f
                                            val nextPos = (dragStartPosMs + deltaMs.toLong())
                                                .coerceIn(0L, durationMs.coerceAtLeast(0L))
                                            scrubPositionMs = nextPos
                                        }
                                        GestureHudType.BRIGHTNESS -> {
                                            val delta = -dragAccumY / (size.height.coerceAtLeast(1) * 0.65f)
                                            val nextBright = (dragStartBrightness + delta).coerceIn(0.02f, 1f)
                                            activity?.window?.let { win ->
                                                val lp = win.attributes
                                                lp.screenBrightness = nextBright
                                                win.attributes = lp
                                            }
                                            hudType = GestureHudType.BRIGHTNESS
                                            hudLevel = nextBright
                                            hudMessage = "${(nextBright * 100).toInt()}%"
                                        }
                                        GestureHudType.VOLUME -> {
                                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            val delta = (-dragAccumY / (size.height.coerceAtLeast(1) * 0.65f)) * maxVol
                                            val nextVol = (dragStartVolume + delta.toInt()).coerceIn(0, maxVol)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                            hudType = GestureHudType.VOLUME
                                            hudLevel = nextVol.toFloat() / maxVol.toFloat()
                                            hudMessage = "${(hudLevel * 100).toInt()}%"
                                        }
                                        else -> Unit
                                    }
                                }
                            )
                        }
                ) {
                    // Unobstructed full video canvas
                    sharedVideoSurface(resizeModes[resizeModeIndex].first)

                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // Transient Gesture HUD Indicator (brightness, volume, 2x speed, discrete taps — no scrub timestamp pill)
                    AnimatedVisibility(
                        visible = hudType != GestureHudType.NONE && hudType != GestureHudType.SEEK,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (controlsVisible && !isLocked) 154.dp else 28.dp)
                    ) {
                        PlayerGestureHud(
                            type = hudType,
                            level = hudLevel,
                            message = hudMessage
                        )
                    }

                    // Controls Overlay (NO center obstructing buttons! Top clean bar + Bottom dock below video)
                    AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isLocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                FrostedGlassContainer(
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable { isLocked = false }
                                        .testTag("player_unlock_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LockOpen,
                                            contentDescription = stringResource(R.string.cd_unlock_screen),
                                            tint = Color.White
                                        )
                                        Text(
                                            "Unlock Controls",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.65f),
                                            0.22f to Color.Transparent,
                                            0.64f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.88f)
                                        )
                                    )
                            ) {
                                // =========================================================
                                // TOP BAR: Frosted Back Button + Metadata + 3-Dot Popup Menu
                                // =========================================================
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .displayCutoutPadding()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .align(Alignment.TopCenter),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FrostedGlassCircleButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                        onClick = exitPlayer,
                                        size = 44.dp,
                                        iconSize = 21.dp,
                                        modifier = Modifier.testTag("player_back_button")
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = currentVideo?.title ?: "Video",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        currentVideo?.let { vid ->
                                            Text(
                                                text = "${vid.resolutionTag} · ${Formatters.formatFileSize(vid.sizeBytes)} · ${vid.folderName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Condensed Three-Dot Frosted Popup Menu (replaces entire toolbar)
                                    Box {
                                        FrostedGlassCircleButton(
                                            icon = Icons.Rounded.MoreVert,
                                            contentDescription = "Player options menu",
                                            onClick = { showOverflowMenu = true },
                                            size = 44.dp,
                                            iconSize = 22.dp,
                                            modifier = Modifier.testTag("player_more_menu_button")
                                        )

                                        DropdownMenu(
                                            expanded = showOverflowMenu,
                                            onDismissRequest = { showOverflowMenu = false },
                                            shape = RoundedCornerShape(22.dp),
                                            containerColor = Color(0xEC141722),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                            modifier = Modifier
                                                .width(236.dp)
                                                .testTag("player_overflow_popup_menu")
                                        ) {
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Splitscreen,
                                                title = "Tabletop / Flex Mode",
                                                onClick = {
                                                    showOverflowMenu = false
                                                    isTabletopMode = true
                                                }
                                            )
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                PlayerMenuRow(
                                                    icon = Icons.Rounded.PictureInPictureAlt,
                                                    title = "Picture-in-Picture",
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        enterPip()
                                                    }
                                                )
                                            }
                                            currentVideo?.let { vid ->
                                                PlayerMenuRow(
                                                    icon = if (vid.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                                    title = if (vid.isFavorite) "Remove Favorite" else "Add to Favorites",
                                                    iconTint = if (vid.isFavorite) Color(0xFFFF6E7F) else Color.White,
                                                    onClick = {
                                                        viewModel.toggleFavorite(vid.uri)
                                                        showOverflowMenu = false
                                                    }
                                                )
                                            }

                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                                color = Color.White.copy(alpha = 0.12f)
                                            )

                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Speed,
                                                title = "Playback Speed",
                                                trailing = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x",
                                                highlight = playbackSpeed != 1f,
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showSpeedSheet = true
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = if (playerVolume <= 0.05f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                title = if (playerVolume <= 0.05f) "Unmute Audio" else "Mute Audio",
                                                highlight = playerVolume <= 0.05f,
                                                onClick = {
                                                    playerVolume = if (playerVolume > 0.05f) 0f else 1f
                                                    exoPlayer.volume = playerVolume
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Subtitles,
                                                title = "Audio & Subtitles",
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showTracksSheet = true
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.AspectRatio,
                                                title = "Aspect Ratio",
                                                trailing = resizeModes[resizeModeIndex].second,
                                                onClick = {
                                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                                    hudType = GestureHudType.SKIP
                                                    hudMessage = "Aspect: ${resizeModes[resizeModeIndex].second}"
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                                title = "Repeat Mode",
                                                trailing = when (repeatMode) {
                                                    Player.REPEAT_MODE_ONE -> "One"
                                                    Player.REPEAT_MODE_ALL -> "All"
                                                    else -> "Off"
                                                },
                                                highlight = repeatMode != Player.REPEAT_MODE_OFF,
                                                onClick = {
                                                    cycleRepeatMode()
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.SkipNext,
                                                title = "When Video Ends",
                                                trailing = when (preferences.videoEndBehavior) {
                                                    VideoEndBehavior.PLAY_NEXT -> "Play Next"
                                                    VideoEndBehavior.REPLAY -> "Replay"
                                                    VideoEndBehavior.STOP -> "Stop"
                                                },
                                                highlight = true,
                                                onClick = {
                                                    val nextBehavior = when (preferences.videoEndBehavior) {
                                                        VideoEndBehavior.PLAY_NEXT -> VideoEndBehavior.REPLAY
                                                        VideoEndBehavior.REPLAY -> VideoEndBehavior.STOP
                                                        VideoEndBehavior.STOP -> VideoEndBehavior.PLAY_NEXT
                                                    }
                                                    viewModel.setVideoEndBehavior(nextBehavior)
                                                    hudType = GestureHudType.SKIP
                                                    hudMessage = "On End: ${nextBehavior.label}"
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Loop,
                                                title = "A-B Loop",
                                                trailing = when {
                                                    loopPointB != null -> "On"
                                                    loopPointA != null -> "A Set"
                                                    else -> null
                                                },
                                                highlight = loopPointA != null,
                                                onClick = {
                                                    handleAbLoop()
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.BookmarkBorder,
                                                title = "Bookmarks",
                                                trailing = if (bookmarks.isNotEmpty()) "${bookmarks.size}" else null,
                                                highlight = bookmarks.isNotEmpty(),
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showBookmarksSheet = true
                                                }
                                            )
                                            if (queue.size > 1) {
                                                PlayerMenuRow(
                                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                                    title = "Up Next Queue",
                                                    trailing = "${queue.size}",
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        showQueueSheet = true
                                                    }
                                                )
                                            }

                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                                color = Color.White.copy(alpha = 0.12f)
                                            )

                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Palette,
                                                title = "Progress Bar Style",
                                                trailing = preferences.progressBarStyle.displayName.substringBefore(' '),
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showProgressStyleSheet = true
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.ViewCarousel,
                                                title = "Tabletop Film Strip",
                                                trailing = if (preferences.showTabletopFilmstrip) "On" else "Off",
                                                highlight = preferences.showTabletopFilmstrip,
                                                onClick = {
                                                    viewModel.setShowTabletopFilmstrip(!preferences.showTabletopFilmstrip)
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.ScreenRotation,
                                                title = "Rotate Screen",
                                                onClick = {
                                                    toggleOrientation()
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Lock,
                                                title = "Lock Controls",
                                                onClick = {
                                                    isLocked = true
                                                    showOverflowMenu = false
                                                }
                                            )
                                            PlayerMenuRow(
                                                icon = Icons.Rounded.Info,
                                                title = "Video Info",
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showInfoSheet = true
                                                }
                                            )
                                        }
                                    }
                                }

                                // =========================================================
                                // BOTTOM CONTROL DOCK (BELOW THE VIDEO — NEVER OBSTRUCTS CENTER)
                                // 1. Timestamps + Material 3 Expressive Wavy Scrubber Bar
                                // 2. Blurred Frosted Glass Transport Buttons Row
                                // =========================================================
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .displayCutoutPadding()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Material 3 Expressive Wavy Scrubber + Time Readout
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val effectiveDur = durationMs.coerceAtLeast(1L)
                                        val effectivePos = if (isScrubbing) scrubPositionMs else currentPosMs
                                        val scrubProgress = (effectivePos.toFloat() / effectiveDur.toFloat()).coerceIn(0f, 1f)

                                        ExpressiveWavyScrubber(
                                            progress = scrubProgress,
                                            isPlaying = isPlaying,
                                            onScrubStart = { frac ->
                                                isScrubbing = true
                                                scrubPositionMs = (frac * effectiveDur).toLong()
                                            },
                                            onScrubChange = { frac ->
                                                scrubPositionMs = (frac * effectiveDur).toLong()
                                            },
                                            onScrubFinished = { frac ->
                                                val targetMs = (frac * effectiveDur).toLong()
                                                scrubPositionMs = targetMs
                                                exoPlayer.seekTo(targetMs)
                                                isScrubbing = false
                                            },
                                            activeStartColor = MaterialTheme.colorScheme.primary,
                                            activeEndColor = MaterialTheme.colorScheme.tertiary,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            style = preferences.progressBarStyle,
                                            colorTheme = preferences.progressBarColorTheme,
                                            modifier = Modifier.testTag("player_seek_slider")
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = Formatters.formatDuration(effectivePos),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White
                                            )
                                            if (loopPointA != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                                ) {
                                                    Text(
                                                        text = if (loopPointB != null) {
                                                            "Loop ${Formatters.formatDuration(loopPointA!!)}–${Formatters.formatDuration(loopPointB!!)}"
                                                        } else {
                                                            "Loop A: ${Formatters.formatDuration(loopPointA!!)}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = Formatters.formatDuration(durationMs),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    }

                                    // Blurred Frosted Glass Transport Row (positioned cleanly below the video!)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FrostedGlassCircleButton(
                                            icon = Icons.Rounded.SkipPrevious,
                                            contentDescription = stringResource(R.string.cd_previous_video),
                                            enabled = currentIndex > 0,
                                            size = 48.dp,
                                            iconSize = 24.dp,
                                            onClick = { if (currentIndex > 0) currentIndex-- },
                                            modifier = Modifier.testTag("player_prev_button")
                                        )
                                        FrostedGlassCircleButton(
                                            icon = Icons.Rounded.Replay10,
                                            contentDescription = stringResource(R.string.cd_rewind_10),
                                            size = 52.dp,
                                            iconSize = 26.dp,
                                            onClick = {
                                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                            },
                                            modifier = Modifier.testTag("player_rewind_button")
                                        )
                                        FrostedGlassCircleButton(
                                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.cd_play_pause),
                                            size = 66.dp,
                                            iconSize = 36.dp,
                                            accentGlow = true,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            iconTint = Color.White,
                                            onClick = {
                                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            },
                                            modifier = Modifier.testTag("player_play_pause_button")
                                        )
                                        FrostedGlassCircleButton(
                                            icon = Icons.Rounded.Forward10,
                                            contentDescription = stringResource(R.string.cd_forward_10),
                                            size = 52.dp,
                                            iconSize = 26.dp,
                                            onClick = {
                                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs))
                                            },
                                            modifier = Modifier.testTag("player_forward_button")
                                        )
                                        FrostedGlassCircleButton(
                                            icon = Icons.Rounded.SkipNext,
                                            contentDescription = stringResource(R.string.cd_next_video),
                                            enabled = currentIndex < queue.lastIndex,
                                            size = 48.dp,
                                            iconSize = 24.dp,
                                            onClick = { if (currentIndex < queue.lastIndex) currentIndex++ },
                                            modifier = Modifier.testTag("player_next_button")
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

    // --- Player Modal Sheets ---

    if (showSpeedSheet) {
        PlaybackSpeedSheet(
            currentSpeed = playbackSpeed,
            onSelectSpeed = { nextSpeed ->
                playbackSpeed = nextSpeed
                exoPlayer.playbackParameters = PlaybackParameters(nextSpeed)
            },
            onDismiss = { showSpeedSheet = false }
        )
    }

    if (showTracksSheet) {
        TracksSelectionSheet(
            audioTracks = audioTrackOptions,
            subtitleTracks = subtitleTrackOptions,
            subtitlesDisabled = subtitlesDisabled,
            onSelectAudio = { option ->
                val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                        .build()
                }
            },
            onSelectSubtitle = { option ->
                if (option == null) {
                    subtitlesDisabled = true
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                } else {
                    subtitlesDisabled = false
                    val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                    if (group != null) {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                            .build()
                    }
                }
            },
            onDismiss = { showTracksSheet = false }
        )
    }

    if (showBookmarksSheet && currentVideo != null) {
        BookmarksSheet(
            currentPositionMs = exoPlayer.currentPosition,
            bookmarks = bookmarks,
            onAddBookmark = { pos, label -> viewModel.addBookmark(currentVideo.uri, pos, label) },
            onSeekTo = { exoPlayer.seekTo(it) },
            onDeleteBookmark = { viewModel.deleteBookmark(it) },
            onDismiss = { showBookmarksSheet = false }
        )
    }

    if (showQueueSheet) {
        PlaybackQueueSheet(
            queue = queue,
            currentIndex = currentIndex,
            onSelectIndex = { currentIndex = it },
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showInfoSheet && currentVideo != null) {
        VideoInspectorBottomSheet(
            video = currentVideo,
            onDismiss = { showInfoSheet = false },
            onPlay = { showInfoSheet = false },
            onToggleFavorite = { viewModel.toggleFavorite(currentVideo.uri) },
            onShare = { onShareVideo(currentVideo) },
            onAddToPlaylist = { showInfoSheet = false },
            onRemove = {
                showInfoSheet = false
                viewModel.removeSingleVideo(currentVideo.uri)
                exitPlayer()
            }
        )
    }

    if (showProgressStyleSheet) {
        ProgressBarStyleSheet(
            currentStyle = preferences.progressBarStyle,
            currentColorTheme = preferences.progressBarColorTheme,
            onSelectStyle = viewModel::setProgressBarStyle,
            onSelectColorTheme = viewModel::setProgressBarColorTheme,
            onDismiss = { showProgressStyleSheet = false }
        )
    }
}

@Composable
private fun PlayerMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    trailing: String? = null,
    highlight: Boolean = false,
    iconTint: Color? = null
) {
    val activeTint = iconTint ?: if (highlight) MaterialTheme.colorScheme.primary else Color.White
    DropdownMenuItem(
        text = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else Color.White
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = activeTint,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = trailing?.let { badge ->
            {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (highlight) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f)
                )
            }
        },
        colors = MenuDefaults.itemColors(
            textColor = Color.White,
            leadingIconColor = activeTint
        ),
        onClick = onClick
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerSurfaceView(
    exoPlayer: ExoPlayer,
    resizeMode: Int,
    onTextureViewReady: (TextureView?) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            val inflated = LayoutInflater.from(ctx)
                .inflate(R.layout.view_texture_player, null, false) as PlayerView
            inflated.apply {
                player = exoPlayer
                useController = false
                this.resizeMode = resizeMode
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onTextureViewReady(videoSurfaceView as? TextureView)
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) view.player = exoPlayer
            view.resizeMode = resizeMode
            onTextureViewReady(view.videoSurfaceView as? TextureView)
        },
        modifier = modifier
    )
}

@Composable
private fun PlayerGestureHud(
    type: GestureHudType,
    level: Float,
    message: String
) {
    FrostedGlassContainer(
        shape = RoundedCornerShape(22.dp),
        tintColor = Color(0xB812151E)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (type) {
                GestureHudType.BRIGHTNESS -> Icon(Icons.Rounded.Brightness6, null, tint = Color.White, modifier = Modifier.size(18.dp))
                GestureHudType.VOLUME -> Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                GestureHudType.FAST_FORWARD_2X -> Icon(Icons.Rounded.Speed, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                else -> Unit
            }
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            if (type == GestureHudType.BRIGHTNESS || type == GestureHudType.VOLUME) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(level.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}
