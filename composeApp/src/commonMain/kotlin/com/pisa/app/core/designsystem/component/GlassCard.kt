package com.pisa.app.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.theme.PisaGlass
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

private val GlassCardShape = RoundedCornerShape(28.dp)
private val NoCorners = RoundedCornerShape(0.dp)

/**
 * Card made of Haze glass over [GlassBackground]: blur, milky tint, specular highlight and edge
 * lighting all come from [hazeGlass]. Clickable when [onClick] is set.
 *
 * Hover and press feedback is drawn by the glass itself across the whole shape, so there is no
 * Material ripple or state layer (it would be drawn inside the glass and look misplaced). Keyboard
 * focus additionally gets a primary-colored outline, which works with or without a backdrop.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = GlassCardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val clickModifier = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val focusModifier = if (isFocused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .glass(shape, interactionSource.takeIf { onClick != null })
                .then(focusModifier)
                .clip(shape)
                .then(clickModifier),
            content = content,
        )
    }
}

/**
 * Turns this element into milky Haze glass with the given [shape], refracting and blurring the
 * [GlassBackground] behind it. Outside a [GlassBackground] it is just the milky tint.
 *
 * @param shape a rounded-corner shape (including [androidx.compose.foundation.shape.CircleShape]) or
 *   [RectangleShape]; these are the shapes Haze glass can draw.
 * @param interactionSource lets the glass light up on hover, press and focus.
 */
@Composable
fun Modifier.glass(shape: Shape, interactionSource: InteractionSource? = null): Modifier {
    val glassShape = shape.toGlassShape()
    val glassTint = PisaGlass.colors.tint
    val backdrop = LocalGlassBackdrop.current
    // Styles compare by identity, so they must be remembered.
    val style = remember(glassTint, glassShape) {
        GlassStyle.regular.then {
            tint(glassTint)
            shape(glassShape)
        }
    }
    val input = remember(backdrop) { if (backdrop != null) HazeInput.Backdrop(backdrop) else HazeInput.Backdrop() }
    return hazeGlass(input = input, style = style, interactionSource = interactionSource)
}

private fun Shape.toGlassShape(): RoundedCornerShape = when (this) {
    is RoundedCornerShape -> this
    RectangleShape -> NoCorners
    else -> throw IllegalArgumentException("Glass supports rounded-corner and rectangle shapes, not $this")
}

/** Top app bar that lets [GlassBackground] show through. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
)
