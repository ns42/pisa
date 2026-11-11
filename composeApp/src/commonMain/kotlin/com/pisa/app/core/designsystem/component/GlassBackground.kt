package com.pisa.app.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.theme.PisaBrand
import com.pisa.app.core.designsystem.theme.PisaGlass
import com.pisa.app.core.designsystem.theme.darken
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The backdrop that glass surfaces blur. Provided by [GlassBackground]; null outside of it, where
 * [GlassCard] falls back to a plain milky fill.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<HazeState?> { null }

/**
 * One colored disc drifting on an ellipse around [center]. Positions and sizes are fractions of the
 * screen; the disc is shaded from [light] (top-left) to [deep] (bottom-right).
 */
@Immutable
private data class Blob(
    val light: Color,
    val deep: Color,
    val center: Offset,
    val radius: Float,
    val orbit: Offset,
    /** Whole laps per animation cycle, so the loop restarts without a jump. Negative runs the other way. */
    val laps: Int,
    val phase: Float,
)

private const val CYCLE_MILLIS = 60_000

/** Blurs the discs into soft glowing clouds. */
private val BlobBlur = HazeBlurStyle {
    blurRadius(90.dp)
    noiseFactor(0f)
}

/**
 * Screen background for the glass design: heavily blurred colored discs slowly drifting over a dark
 * backdrop, behind [content]. Glass surfaces ([GlassCard], the navigation bar) refract them via
 * [LocalGlassBackdrop].
 *
 * The animation is only read while drawing, so it redraws the canvas but never recomposes [content].
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = PisaGlass.colors
    val backdrop = rememberHazeState()
    val blobs = remember(colorScheme) {
        listOf(
            Blob(colorScheme.primary, colorScheme.primaryContainer, Offset(0.82f, 0.14f), 0.44f, Offset(0.08f, 0.05f), 1, 0f),
            Blob(colorScheme.tertiary, colorScheme.tertiaryContainer, Offset(0.15f, 0.38f), 0.38f, Offset(0.06f, 0.08f), -1, 1.4f),
            Blob(PisaBrand, colorScheme.secondary, Offset(0.70f, 0.62f), 0.30f, Offset(0.20f, 0.06f), 2, 2.6f),
            Blob(colorScheme.primary, colorScheme.tertiaryContainer, Offset(0.25f, 0.88f), 0.36f, Offset(0.08f, 0.04f), -2, 4.1f),
            Blob(colorScheme.tertiary, colorScheme.primaryContainer, Offset(0.92f, 0.92f), 0.33f, Offset(0.05f, 0.05f), 1, 5.3f),
        )
    }
    val time by rememberInfiniteTransition(label = "glassBackground").animateFloat(
        initialValue = 0f,
        targetValue = 2 * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = CYCLE_MILLIS, easing = LinearEasing)),
        label = "blobTime",
    )

    Box(modifier = modifier.fillMaxSize().background(glass.background)) {
        // Only the (blurred) discs are the glass source; the content on top is a sibling, so glass
        // never picks up itself.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(backdrop)
                .hazeBlur(input = HazeInput.Content, style = BlobBlur),
        ) {
            blobs.forEach { blob ->
                val angle = blob.laps * time + blob.phase
                val center = Offset(
                    x = (blob.center.x + blob.orbit.x * sin(angle)) * size.width,
                    y = (blob.center.y + blob.orbit.y * cos(angle)) * size.height,
                )
                val radius = blob.radius * size.minDimension
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(blob.light.darken(), blob.deep.darken()),
                        start = Offset(center.x - radius, center.y - radius),
                        end = Offset(center.x + radius, center.y + radius),
                    ),
                    radius = radius,
                    center = center,
                )
            }
        }
        CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
            content()
        }
    }
}
