package com.example.ui.player.tabletop

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collectLatest

/**
 * Snapshot of the device's physical fold posture and horizontal hinge bounds in window coordinates.
 */
data class FoldPostureState(
    val isHalfOpened: Boolean = false,
    val isHorizontalHinge: Boolean = false,
    val isTabletop: Boolean = false,
    val hingeBoundsPx: Rect? = null
)

/**
 * Safely unwraps a Compose [Context] to its hosting [Activity].
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Observes Jetpack WindowManager's [WindowInfoTracker.windowLayoutInfo] for the hosting [Activity]
 * and emits [FoldPostureState] updates whenever the hinge changes state, orientation, or bounds.
 */
@Composable
fun rememberFoldPostureState(): State<FoldPostureState> {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val postureState = remember { mutableStateOf(FoldPostureState()) }

    LaunchedEffect(activity) {
        if (activity == null) {
            postureState.value = FoldPostureState()
            return@LaunchedEffect
        }
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collectLatest { layoutInfo ->
                    val foldingFeature = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()

                    if (foldingFeature != null) {
                        val isHalfOpened = foldingFeature.state == FoldingFeature.State.HALF_OPENED
                        val isHorizontal = foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL
                        postureState.value = FoldPostureState(
                            isHalfOpened = isHalfOpened,
                            isHorizontalHinge = isHorizontal,
                            isTabletop = isHalfOpened && isHorizontal,
                            hingeBoundsPx = if (isHorizontal && foldingFeature.bounds.height() >= 0 && foldingFeature.bounds.top > 0) {
                                Rect(foldingFeature.bounds)
                            } else {
                                null
                            }
                        )
                    } else {
                        postureState.value = FoldPostureState()
                    }
                }
        } catch (_: Exception) {
            postureState.value = FoldPostureState()
        }
    }

    return postureState
}

/**
 * Automatic tabletop posture controller combining:
 * 1. Jetpack WindowManager [FoldingFeature] (`HALF_OPENED` + `HORIZONTAL`).
 * 2. Hardware `Sensor.TYPE_HINGE_ANGLE` fallback (60°..135° enters tabletop, >165° exits)
 *    on expanded landscape inner displays to avoid portrait book-mode false triggers.
 */
@Composable
fun FoldableAutoTabletopTracker(
    enabled: Boolean,
    onTabletopModeChange: (Boolean) -> Unit,
    onPostureStateChange: (FoldPostureState) -> Unit = {}
) {
    if (!enabled) return

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return
    val configuration = LocalConfiguration.current

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isInnerDisplay = configuration.smallestScreenWidthDp >= 580

    // 1. Primary: Jetpack WindowManager FoldingFeature stream (supports both Z Fold & Z Flip horizontal hinges)
    LaunchedEffect(activity, enabled) {
        try {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collectLatest { layoutInfo ->
                    val foldingFeature = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()

                    if (foldingFeature != null) {
                        val isHalfOpened = foldingFeature.state == FoldingFeature.State.HALF_OPENED
                        val isHorizontal = foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL
                        val isTabletop = isHalfOpened && isHorizontal
                        val state = FoldPostureState(
                            isHalfOpened = isHalfOpened,
                            isHorizontalHinge = isHorizontal,
                            isTabletop = isTabletop,
                            hingeBoundsPx = if (isHorizontal && foldingFeature.bounds.top > 0) {
                                Rect(foldingFeature.bounds)
                            } else {
                                null
                            }
                        )
                        onPostureStateChange(state)

                        if (isTabletop) {
                            onTabletopModeChange(true)
                        } else if (foldingFeature.state == FoldingFeature.State.FLAT || !isHorizontal) {
                            onTabletopModeChange(false)
                        }
                    } else {
                        onPostureStateChange(FoldPostureState())
                    }
                }
        } catch (_: Exception) {
            // Gracefully ignore OEM WindowManager unavailability
        }
    }

    // 2. Fallback: Hardware Hinge Angle Sensor (strictly on expanded landscape inner display)
    DisposableEffect(context, enabled, isLandscape, isInnerDisplay) {
        if (!isLandscape || !isInnerDisplay) {
            onDispose {}
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val hingeSensor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                sensorManager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
            } else {
                null
            }

            var listener: SensorEventListener? = null
            if (hingeSensor != null && sensorManager != null) {
                listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val angle = event?.values?.getOrNull(0) ?: return
                        if (angle in 60f..135f) {
                            onTabletopModeChange(true)
                        } else if (angle > 165f) {
                            onTabletopModeChange(false)
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                try {
                    sensorManager.registerListener(listener, hingeSensor, SensorManager.SENSOR_DELAY_NORMAL)
                } catch (_: Exception) {}
            }

            onDispose {
                listener?.let {
                    try {
                        sensorManager?.unregisterListener(it)
                    } catch (_: Exception) {}
                }
            }
        }
    }
}
