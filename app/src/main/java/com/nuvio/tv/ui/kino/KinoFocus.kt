package com.nuvio.tv.ui.kino

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val KinoRingWidth = 3.dp
private val KeylineWidth = 2.dp
private const val FOCUSED_SCALE = 1.06f
private const val PRESSED_SCALE = 0.98f
private val MAX_GROWTH = 2.dp

/** Rings of 2 dp or more become at least 3 dp. Hairlines mark "selected" upstream and stay thin. */
internal fun kinoRingWidth(width: Dp): Dp = if (width >= 2.dp) maxOf(width, KinoRingWidth) else width

/** Drawn under a ring of [ringWidthPx], this leaves a dark line on both sides of it. */
internal fun kinoKeylineStroke(density: Density, ringWidthPx: Float): Stroke =
    Stroke(width = ringWidthPx + with(density) { KeylineWidth.toPx() } * 2f)

/** Grows on focus and dips on press. The value is read in the layer, so frames do not recompose. */
@Composable
internal fun Modifier.kinoFocusScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val target = when {
        !enabled -> 1f
        pressed -> PRESSED_SCALE
        focused -> FOCUSED_SCALE
        else -> 1f
    }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(target) {
        val duration = when (target) {
            PRESSED_SCALE -> KinoMotion.PressMs
            FOCUSED_SCALE -> KinoMotion.FocusInMs
            else -> KinoMotion.FocusOutMs
        }
        scale.animateTo(target, tween(duration, easing = KinoMotion.Easing))
    }
    return graphicsLayer {
        // A wide button would grow into its neighbour, so no side moves out by more than 2 dp.
        val most = if (size.width > 0f) 1f + MAX_GROWTH.toPx() * 2f / size.width else scale.value
        val shown = minOf(scale.value, most)
        scaleX = shown
        scaleY = shown
    }
}

/**
 * For a row in a `focusGroup`: left and right stop at the ends instead of jumping to another
 * part of the screen, and coming up from below lands on [entry].
 */
internal fun Modifier.kinoRowFocus(entry: FocusRequester? = null): Modifier = focusProperties {
    onExit = {
        if (requestedFocusDirection == FocusDirection.Left || requestedFocusDirection == FocusDirection.Right) {
            cancelFocusChange()
        }
    }
    onEnter = {
        if (entry != null && requestedFocusDirection == FocusDirection.Up) entry.requestFocus()
    }
}
