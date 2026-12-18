package com.example.ui.player.tabletop

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// One UI 9.0 / M3 Squircle & Pill Shapes for Tabletop Console
val TabletopSquircleLarge = RoundedCornerShape(32.dp)
val TabletopSquircleMedium = RoundedCornerShape(24.dp)
val TabletopSquircleSmall = RoundedCornerShape(16.dp)
val TabletopPillShape = RoundedCornerShape(percent = 50)

// Dark Blurred-Glass Surface Tokens
val TabletopCardFill = Color(0x38202538)
val TabletopCardPressedFill = Color(0x55283048)
val TabletopCardBorder = Color(0x22FFFFFF)
val GlassBorderTop = Color(0x66FFFFFF)
val GlassBorderBottom = Color(0x14FFFFFF)

object TabletopMotion {
    val ExpressiveSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    val PlayfulBounceSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.38f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveSpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = visibilityThreshold
    )

    fun <T> snappySpring(visibilityThreshold: T? = null): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMedium,
        visibilityThreshold = visibilityThreshold
    )

    val LazyItemPlacementSpring: SpringSpec<IntOffset> =
        expressiveSpring(visibilityThreshold = IntOffset.VisibilityThreshold)

    fun iconMorphTransition(): ContentTransform =
        (fadeIn(animationSpec = snappySpring()) + scaleIn(
            initialScale = 0.58f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)
        )) togetherWith (fadeOut(animationSpec = snappySpring()) + scaleOut(
            targetScale = 0.62f,
            animationSpec = snappySpring()
        ))
}

/**
 * Material 3 / One UI translucent glass surface with directional specular border.
 */
fun Modifier.tabletopGlassmorphism(
    shape: Shape = TabletopSquircleMedium,
    backgroundColor: Color = Color(0x40181A32),
    borderWidth: Dp = 1.dp,
    elevation: Dp = 0.dp
): Modifier = this
    .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                backgroundColor.copy(alpha = 0.55f),
                backgroundColor.copy(alpha = 0.35f)
            )
        ),
        shape = shape
    )
    .border(
        border = BorderStroke(
            borderWidth,
            Brush.verticalGradient(colors = listOf(GlassBorderTop, GlassBorderBottom))
        ),
        shape = shape
    )
    .clip(shape)

/**
 * GPU-only press-and-release spring compression modifier (zero layout passes during touch).
 */
fun Modifier.bouncableClick(
    pressedScale: Float = 0.90f,
    springSpec: SpringSpec<Float> = TabletopMotion.PlayfulBounceSpring,
    releaseBounceVelocity: Float = 3.2f,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(interactionSource, pressedScale, springSpec, releaseBounceVelocity) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> launch {
                    scale.animateTo(
                        targetValue = pressedScale,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                    )
                }
                is PressInteraction.Release -> launch {
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = springSpec,
                        initialVelocity = releaseBounceVelocity
                    )
                }
                is PressInteraction.Cancel -> launch {
                    scale.animateTo(targetValue = 1f, animationSpec = springSpec)
                }
            }
        }
    }

    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
}

@Stable
data class TileSpringTransform(
    val scale: Float,
    val translationY: Float
)

/**
 * Shared spring physics for large transport tiles and utility tiles using an external [InteractionSource].
 */
@Composable
fun rememberTileSpringTransform(
    interactionSource: InteractionSource,
    isLargeTile: Boolean = false
): TileSpringTransform {
    val scale = remember { Animatable(1f) }
    val translationY = remember { Animatable(0f) }

    val pressedScale = if (isLargeTile) 0.93f else 0.88f
    val releaseVelocity = if (isLargeTile) 1.8f else 3.2f

    LaunchedEffect(interactionSource, isLargeTile) {
        val pressSpring = spring<Float>(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium)
        val releaseSpring = spring<Float>(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)

        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    launch { scale.animateTo(pressedScale, pressSpring) }
                    launch { translationY.animateTo(1.5f, pressSpring) }
                }
                is PressInteraction.Release -> {
                    launch { scale.animateTo(1f, releaseSpring, initialVelocity = releaseVelocity) }
                    launch { translationY.animateTo(0f, releaseSpring) }
                }
                is PressInteraction.Cancel -> {
                    launch { scale.animateTo(1f, releaseSpring) }
                    launch { translationY.animateTo(0f, releaseSpring) }
                }
            }
        }
    }

    return TileSpringTransform(scale = scale.value, translationY = translationY.value)
}

fun Modifier.applyTileSpring(transform: TileSpringTransform): Modifier = graphicsLayer {
    scaleX = transform.scale
    scaleY = transform.scale
    translationY = transform.translationY
}
