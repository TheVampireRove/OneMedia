package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ProgressBarColorTheme
import com.example.data.model.ProgressBarStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves the gradient color stops (2 or 3 colors) for the video progress bar based on the user's
 * selected [ProgressBarColorTheme], falling back to the app's dynamic Monet/One UI colors.
 */
fun resolveProgressBarColorStops(
    colorTheme: ProgressBarColorTheme,
    defaultStart: Color,
    defaultEnd: Color
): List<Color> {
    val startHex = colorTheme.startHex
    val endHex = colorTheme.endHex
    val midHex = colorTheme.midHex
    return when {
        startHex != null && midHex != null && endHex != null -> listOf(
            Color(startHex),
            Color(midHex),
            Color(endHex)
        )
        startHex != null && endHex != null -> listOf(Color(startHex), Color(endHex))
        else -> listOf(defaultStart, defaultEnd)
    }
}

fun resolveProgressBarColors(
    colorTheme: ProgressBarColorTheme,
    defaultStart: Color,
    defaultEnd: Color
): Pair<Color, Color> {
    val stops = resolveProgressBarColorStops(colorTheme, defaultStart, defaultEnd)
    return stops.first() to stops.last()
}

/**
 * High-frame-rate customizable Video Scrubber supporting Material 3 Expressive and modern styles:
 * - [ProgressBarStyle.EXPRESSIVE_WAVY]: Animated sinusoidal wave + glowing frosted ring thumb
 * - [ProgressBarStyle.EXPRESSIVE_PILL]: Material 3 Expressive bold capsule track + split vertical handle
 * - [ProgressBarStyle.MODERN_GRADIENT]: Sleek luminous gradient bar with ambient bloom glow
 * - [ProgressBarStyle.EXPRESSIVE_WAVEFORM]: Rhythmic animated vertical capsule bars across the timeline
 * - [ProgressBarStyle.NEON_LASER]: Ultra-crisp glowing neon beam + diamond playhead cursor
 * - [ProgressBarStyle.MINIMAL_ONEUI]: Refined Samsung One UI slim track that expands on touch
 */
@Composable
fun ExpressiveWavyScrubber(
    progress: Float,
    isPlaying: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeStartColor: Color,
    activeEndColor: Color = activeStartColor,
    inactiveTrackColor: Color = Color.White.copy(alpha = 0.24f),
    thumbColor: Color = activeEndColor,
    style: ProgressBarStyle = ProgressBarStyle.EXPRESSIVE_WAVY,
    colorTheme: ProgressBarColorTheme = ProgressBarColorTheme.APP_THEME,
    waveAmplitude: Dp = 4.dp,
    wavelength: Dp = 26.dp,
    trackThickness: Dp = 3.6.dp,
    interactive: Boolean = true
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }

    val gradientStops = remember(colorTheme, activeStartColor, activeEndColor) {
        resolveProgressBarColorStops(colorTheme, activeStartColor, activeEndColor)
    }
    val resolvedStart = gradientStops.first()
    val resolvedEnd = gradientStops.last()
    val resolvedThumb = if (colorTheme == ProgressBarColorTheme.APP_THEME) {
        thumbColor
    } else if (gradientStops.size == 3) {
        if (clampedProgress < 0.5f) {
            lerp(gradientStops[0], gradientStops[1], clampedProgress * 2f)
        } else {
            lerp(gradientStops[1], gradientStops[2], (clampedProgress - 0.5f) * 2f)
        }
    } else {
        lerp(resolvedStart, resolvedEnd, clampedProgress)
    }

    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubChange by rememberUpdatedState(onScrubChange)
    val latestOnScrubFinished by rememberUpdatedState(onScrubFinished)

    val reusablePath = remember { Path() }

    val amplitudeScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 0.55f
            isPlaying -> 1f
            else -> 0.22f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "expressive_wave_amp"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "expressive_thumb_scale"
    )

    val needsPhase = style == ProgressBarStyle.EXPRESSIVE_WAVY ||
        style == ProgressBarStyle.EXPRESSIVE_WAVEFORM ||
        style == ProgressBarStyle.NEON_LASER
    val phase = if (needsPhase) {
        val infiniteTransition = rememberInfiniteTransition(label = "expressive_wave_phase")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_angle"
        )
        if (isPlaying) animatedPhase else 0f
    } else {
        0f
    }

    val interactionModifier = if (interactive) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val padPx = 10.dp.toPx()
                val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
                fun fractionAt(x: Float): Float = ((x - padPx) / usableW).coerceIn(0f, 1f)

                isDragging = true
                var latestFrac = fractionAt(down.position.x)
                latestOnScrubStart(latestFrac)
                down.consume()

                var activeId = down.id
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == activeId }
                        ?: event.changes.firstOrNull()
                        ?: break
                    activeId = change.id
                    if (!change.pressed) {
                        latestFrac = fractionAt(change.position.x)
                        change.consume()
                        break
                    }
                    if (change.position != change.previousPosition) {
                        latestFrac = fractionAt(change.position.x)
                        latestOnScrubChange(latestFrac)
                        change.consume()
                    }
                }
                isDragging = false
                latestOnScrubFinished(latestFrac)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .then(interactionModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            val padPx = 10.dp.toPx()
            val startX = padPx
            val endX = (size.width - padPx).coerceAtLeast(startX + 1f)
            val usableWidth = endX - startX
            val centerY = size.height / 2f
            val thumbX = startX + usableWidth * clampedProgress
            val activeBrush = Brush.horizontalGradient(
                colors = gradientStops,
                startX = startX,
                endX = endX
            )

            when (style) {
                ProgressBarStyle.EXPRESSIVE_WAVY -> {
                    val strokePx = trackThickness.toPx()
                    val ampPx = waveAmplitude.toPx() * amplitudeScale
                    val waveLenPx = wavelength.toPx().coerceAtLeast(12f)
                    val thumbGapPx = 9.dp.toPx() * thumbScale

                    val inactiveStartX = (thumbX + thumbGapPx).coerceAtMost(endX)
                    if (inactiveStartX < endX) {
                        drawLine(
                            color = inactiveTrackColor,
                            start = Offset(inactiveStartX, centerY),
                            end = Offset(endX, centerY),
                            strokeWidth = strokePx * 0.85f,
                            cap = StrokeCap.Round
                        )
                    }

                    val waveEndX = (thumbX - thumbGapPx * 0.72f).coerceAtLeast(startX)
                    if (waveEndX > startX + 1f) {
                        reusablePath.reset()
                        val stepPx = 2.5f
                        var x = startX
                        var first = true
                        while (x <= waveEndX) {
                            val distFromStart = x - startX
                            val distFromEnd = (waveEndX - x).coerceAtLeast(0f)
                            val edgeTaper = (distFromStart / 14f).coerceIn(0f, 1f) *
                                (distFromEnd / 12f).coerceIn(0f, 1f)
                            val angle = (distFromStart / waveLenPx) * (2.0 * PI).toFloat() - phase
                            val y = centerY + sin(angle) * ampPx * edgeTaper
                            if (first) {
                                reusablePath.moveTo(x, y)
                                first = false
                            } else {
                                reusablePath.lineTo(x, y)
                            }
                            x += stepPx
                        }
                        reusablePath.lineTo(waveEndX, centerY)

                        drawPath(
                            path = reusablePath,
                            brush = activeBrush,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    val outerGlowRadius = 11.5.dp.toPx() * thumbScale
                    val ringRadius = 7.5.dp.toPx() * thumbScale
                    val innerDotRadius = 3.2.dp.toPx() * thumbScale

                    drawCircle(
                        color = resolvedThumb.copy(alpha = if (isDragging) 0.34f else 0.22f),
                        radius = outerGlowRadius,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = Color(0xCC181B24),
                        radius = ringRadius,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = resolvedThumb,
                        radius = ringRadius,
                        center = Offset(thumbX, centerY),
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = innerDotRadius,
                        center = Offset(thumbX, centerY)
                    )
                }

                ProgressBarStyle.EXPRESSIVE_PILL -> {
                    // Material 3 Expressive bold split-capsule track + tall pill handle
                    val activeH = (if (isDragging) 12.dp else 10.dp).toPx()
                    val inactiveH = 7.5.dp.toPx()
                    val gapPx = 6.5.dp.toPx()
                    val handleW = (if (isDragging) 5.dp else 4.dp).toPx()
                    val handleH = (if (isDragging) 25.dp else 21.dp).toPx()

                    // Active left capsule
                    val leftEnd = (thumbX - gapPx).coerceAtLeast(startX)
                    if (leftEnd > startX + 1f) {
                        drawRoundRect(
                            brush = activeBrush,
                            topLeft = Offset(startX, centerY - activeH / 2f),
                            size = Size(leftEnd - startX, activeH),
                            cornerRadius = CornerRadius(activeH / 2f, activeH / 2f)
                        )
                    }

                    // Inactive right capsule
                    val rightStart = (thumbX + gapPx).coerceAtMost(endX)
                    if (endX > rightStart + 1f) {
                        drawRoundRect(
                            color = inactiveTrackColor,
                            topLeft = Offset(rightStart, centerY - inactiveH / 2f),
                            size = Size(endX - rightStart, inactiveH),
                            cornerRadius = CornerRadius(inactiveH / 2f, inactiveH / 2f)
                        )
                        // Subtle M3 Expressive end-stop dot
                        drawCircle(
                            color = resolvedEnd.copy(alpha = 0.65f),
                            radius = 2.2.dp.toPx(),
                            center = Offset(endX - inactiveH / 2f, centerY)
                        )
                    }

                    // Expressive vertical pill handle with ambient halo
                    drawRoundRect(
                        color = resolvedThumb.copy(alpha = if (isDragging) 0.32f else 0.2f),
                        topLeft = Offset(thumbX - handleW * 1.15f, centerY - handleH * 0.58f),
                        size = Size(handleW * 2.3f, handleH * 1.16f),
                        cornerRadius = CornerRadius(handleW * 1.15f, handleW * 1.15f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(thumbX - handleW / 2f, centerY - handleH / 2f),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(handleW / 2f, handleW / 2f)
                    )
                }

                ProgressBarStyle.MODERN_GRADIENT -> {
                    // Sleek luminous gradient bar with layered soft bloom + frosted glass orb
                    val trackH = (if (isDragging) 7.dp else 5.2.dp).toPx()
                    val glowH = trackH * 2.5f

                    drawLine(
                        color = inactiveTrackColor,
                        start = Offset(startX, centerY),
                        end = Offset(endX, centerY),
                        strokeWidth = trackH * 0.85f,
                        cap = StrokeCap.Round
                    )

                    if (thumbX > startX + 1f) {
                        // Soft bloom aura
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    resolvedStart.copy(alpha = 0.28f),
                                    resolvedEnd.copy(alpha = 0.34f)
                                ),
                                startX = startX,
                                endX = endX
                            ),
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = glowH,
                            cap = StrokeCap.Round
                        )
                        // Crisp gradient core
                        drawLine(
                            brush = activeBrush,
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round
                        )
                    }

                    // Luminous orb thumb
                    val haloR = 12.dp.toPx() * thumbScale
                    val coreR = 6.5.dp.toPx() * thumbScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                resolvedThumb.copy(alpha = 0.55f),
                                resolvedThumb.copy(alpha = 0.0f)
                            ),
                            center = Offset(thumbX, centerY),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = coreR,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = resolvedThumb,
                        radius = coreR * 0.52f,
                        center = Offset(thumbX, centerY)
                    )
                }

                ProgressBarStyle.EXPRESSIVE_WAVEFORM -> {
                    // Animated rhythmic vertical bars across the full timeline
                    val barCount = (usableWidth / 6.5.dp.toPx()).toInt().coerceIn(24, 68)
                    val step = usableWidth / barCount
                    val barW = (step * 0.54f).coerceIn(2.2.dp.toPx(), 4.2.dp.toPx())
                    val maxBarH = 20.dp.toPx()
                    val minBarH = 4.5.dp.toPx()

                    for (i in 0 until barCount) {
                        val frac = (i + 0.5f) / barCount.toFloat()
                        val bx = startX + frac * usableWidth
                        val isPast = bx <= thumbX

                        // Deterministic musical wave profile + gentle live rhythm while playing
                        val staticEnvelope = (0.35f +
                            0.35f * abs(sin(i * 0.72f + 0.4f)) +
                            0.30f * abs(cos(i * 1.35f))).coerceIn(0.2f, 1f)
                        val livePulse = if (isPast && isPlaying) {
                            (0.84f + 0.16f * sin(phase * 1.5f + i * 0.55f)).coerceIn(0.65f, 1.05f)
                        } else {
                            1f
                        }
                        val barH = (minBarH + (maxBarH - minBarH) * staticEnvelope * livePulse)
                            .coerceAtMost(size.height - 4.dp.toPx())

                        val barColor = if (isPast) {
                            if (gradientStops.size == 3) {
                                if (frac < 0.5f) {
                                    lerp(gradientStops[0], gradientStops[1], frac * 2f)
                                } else {
                                    lerp(gradientStops[1], gradientStops[2], (frac - 0.5f) * 2f)
                                }
                            } else {
                                lerp(resolvedStart, resolvedEnd, frac)
                            }
                        } else {
                            inactiveTrackColor
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(bx - barW / 2f, centerY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }

                    // Glowing vertical playhead needle
                    val needleW = (if (isDragging) 3.8.dp else 2.8.dp).toPx()
                    val needleH = (if (isDragging) 26.dp else 22.dp).toPx()
                    drawRoundRect(
                        color = resolvedThumb.copy(alpha = 0.4f),
                        topLeft = Offset(thumbX - needleW * 1.3f, centerY - needleH * 0.55f),
                        size = Size(needleW * 2.6f, needleH * 1.1f),
                        cornerRadius = CornerRadius(needleW * 1.3f, needleW * 1.3f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(thumbX - needleW / 2f, centerY - needleH / 2f),
                        size = Size(needleW, needleH),
                        cornerRadius = CornerRadius(needleW / 2f, needleW / 2f)
                    )
                }

                ProgressBarStyle.NEON_LASER -> {
                    // Ultra-crisp glowing neon laser beam + diamond cursor
                    val coreStroke = 2.6.dp.toPx()
                    val pulseGlow = if (isPlaying) 0.85f + 0.15f * sin(phase) else 0.78f

                    drawLine(
                        color = inactiveTrackColor.copy(alpha = 0.22f),
                        start = Offset(startX, centerY),
                        end = Offset(endX, centerY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    if (thumbX > startX + 1f) {
                        // Wide outer neon aura
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    resolvedStart.copy(alpha = 0.22f * pulseGlow),
                                    resolvedEnd.copy(alpha = 0.30f * pulseGlow)
                                ),
                                startX = startX,
                                endX = endX
                            ),
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = 11.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Mid neon glow
                        drawLine(
                            brush = activeBrush,
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = 4.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // White-hot inner laser core
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = coreStroke * 0.55f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Diamond playhead cursor
                    val dR = 7.5.dp.toPx() * thumbScale
                    drawCircle(
                        color = resolvedThumb.copy(alpha = 0.34f),
                        radius = dR * 1.65f,
                        center = Offset(thumbX, centerY)
                    )
                    reusablePath.reset()
                    reusablePath.moveTo(thumbX, centerY - dR)
                    reusablePath.lineTo(thumbX + dR * 0.82f, centerY)
                    reusablePath.lineTo(thumbX, centerY + dR)
                    reusablePath.lineTo(thumbX - dR * 0.82f, centerY)
                    reusablePath.close()

                    drawPath(path = reusablePath, color = Color.White)
                    drawPath(
                        path = reusablePath,
                        color = resolvedThumb,
                        style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
                    )
                }

                ProgressBarStyle.MINIMAL_ONEUI -> {
                    // Refined Samsung One UI slim track that swells gracefully while scrubbing
                    val trackW = (if (isDragging) 6.dp else 3.4.dp).toPx()
                    drawLine(
                        color = inactiveTrackColor,
                        start = Offset(startX, centerY),
                        end = Offset(endX, centerY),
                        strokeWidth = trackW,
                        cap = StrokeCap.Round
                    )
                    if (thumbX > startX + 0.5f) {
                        drawLine(
                            brush = activeBrush,
                            start = Offset(startX, centerY),
                            end = Offset(thumbX, centerY),
                            strokeWidth = trackW,
                            cap = StrokeCap.Round
                        )
                    }
                    val dotR = (if (isDragging) 8.5.dp else 6.dp).toPx()
                    drawCircle(
                        color = resolvedThumb.copy(alpha = if (isDragging) 0.28f else 0.16f),
                        radius = dotR * 1.7f,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = dotR,
                        center = Offset(thumbX, centerY)
                    )
                }
            }
        }
    }
}
