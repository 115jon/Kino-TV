@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.kino

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker

/** Dark at rest, bone when focused, on every theme. Shared by both buttons. */
@Composable
private fun KinoControlSurface(
    onClick: () -> Unit,
    modifier: Modifier,
    shape: Shape,
    primary: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onLongClick: (() -> Unit)?,
    interactionSource: MutableInteractionSource,
    onFocusChanged: (Boolean) -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val rest = if (primary && enabled) KinoPalette.ControlPrimary else KinoPalette.Control
    // The library fades a disabled surface until "Playback unavailable" cannot be read, so it is
    // never told. We drop the click, set the colours and mark it disabled for TalkBack.
    val restContent = if (enabled) KinoPalette.Bone else KinoPalette.TextTertiary
    val litContainer = if (enabled) KinoPalette.Bone else rest
    val litContent = if (enabled) KinoPalette.Ink else KinoPalette.TextTertiary
    val litBorder = if (enabled) Border.None else Border(BorderStroke(KinoRingWidth, KinoPalette.Bone), shape = shape)
    Surface(
        onClick = { if (enabled) onClick() },
        onLongClick = onLongClick.takeIf { enabled },
        modifier = modifier
            .semantics { if (!enabled) disabled() }
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .kinoFocusScale(interactionSource, enabled),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = rest,
            contentColor = restContent,
            focusedContainerColor = litContainer,
            focusedContentColor = litContent,
            pressedContainerColor = litContainer,
            pressedContentColor = litContent
        ),
        // Our own scale follows the motion tokens; the library's is slower.
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = if (selected) {
                Border(BorderStroke(2.dp, KinoPalette.Bone.copy(alpha = 0.6f)), shape = shape)
            } else {
                Border.None
            },
            focusedBorder = litBorder,
            pressedBorder = litBorder
        ),
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * A button with a text label. [text] may be null while it loads; the button then keeps its width
 * and shows only the icon. [progress] draws a resume line inside the bottom edge.
 */
@Composable
internal fun KinoButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    primary: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    minWidth: Dp = 52.dp,
    onLongClick: (() -> Unit)? = null,
    progress: (() -> Float)? = null,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    KinoControlSurface(
        onClick = onClick,
        modifier = modifier,
        shape = KinoShape.Control,
        primary = primary,
        selected = selected,
        enabled = enabled,
        onLongClick = onLongClick,
        interactionSource = interactionSource,
        onFocusChanged = onFocusChanged
    ) {
        val lit = focused && enabled
        val progressBrush = if (lit) SolidColor(KinoPalette.Ink) else kinoProgressBrush()
        val trackColor = (if (lit) KinoPalette.Ink else KinoPalette.Bone).copy(alpha = 0.25f)
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = minWidth, minHeight = 52.dp)
                .then(
                    if (progress != null) Modifier.resumeLine(progress, progressBrush, trackColor) else Modifier
                )
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                icon != null -> Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
                selected -> Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (text != null) {
                Text(
                    text = text,
                    style = kinoTextStyles().label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 280.dp)
                )
            }
        }
    }
}

private fun Modifier.resumeLine(progress: () -> Float, brush: Brush, track: Color): Modifier = drawWithContent {
    drawContent()
    val inset = 24.dp.toPx()
    val height = 3.dp.toPx()
    val top = size.height - 6.dp.toPx() - height
    val width = size.width - inset * 2f
    val played = width * progress().coerceIn(0f, 1f)
    val radius = CornerRadius(height / 2f)
    val left = if (layoutDirection == LayoutDirection.Rtl) size.width - inset - played else inset
    drawRoundRect(track, Offset(inset, top), Size(width, height), radius)
    if (played > 0f) drawRoundRect(brush, Offset(left, top), Size(played, height), radius)
}

/** What a [KinoIconButton] shows in its top end corner. */
internal enum class KinoIconMark { None, Check, Active }

/**
 * An icon-only button. [name] is its accessibility label and what the row's [KinoActionName] shows.
 * [value] adds a short text after the icon, such as the user's own rating.
 */
@Composable
internal fun KinoIconButton(
    icon: Painter,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    shape: Shape = KinoShape.Control,
    primary: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    mark: KinoIconMark = if (selected) KinoIconMark.Check else KinoIconMark.None,
    value: String? = null,
    iconSize: Dp = 24.dp,
    onLongClick: (() -> Unit)? = null,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    KinoControlSurface(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = name
            role = Role.Button
        },
        shape = shape,
        primary = primary,
        selected = selected,
        enabled = enabled,
        onLongClick = onLongClick,
        interactionSource = interactionSource,
        onFocusChanged = onFocusChanged
    ) {
        Row(
            modifier = Modifier
                .height(size)
                .defaultMinSize(minWidth = size)
                .padding(horizontal = if (value != null) 14.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(iconSize))
            if (value != null) {
                Text(
                    text = value,
                    style = kinoTextStyles().label,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
        }
        val round = shape == CircleShape
        when (mark) {
            KinoIconMark.None -> Unit
            KinoIconMark.Check -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (round) 7.dp else 4.dp)
                    .size(12.dp)
            )
            KinoIconMark.Active -> Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (round) 7.dp else 5.dp)
                    .size(8.dp)
                    .background(if (focused && enabled) SolidColor(KinoPalette.Ink) else kinoProgressBrush(), CircleShape)
            )
        }
    }
}

/** The name of the focused icon button. One fixed slot, so the row never shifts. */
@Composable
internal fun KinoActionName(name: String?, modifier: Modifier = Modifier) {
    Text(
        text = name.orEmpty(),
        style = kinoTextStyles().label,
        color = KinoPalette.Bone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        // The button itself already announces this name.
        modifier = modifier.clearAndSetSemantics {}
    )
}

internal class KinoPress(val onClick: () -> Unit, val modifier: Modifier)

/**
 * Click with an optional long press, by holding OK or with the MENU key. The key-up that ends a
 * long press is swallowed so it does not also click, or click whatever the long press opened.
 */
@Composable
internal fun rememberKinoPress(
    enabled: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?
): KinoPress {
    var longPressTriggered by remember { mutableStateOf(false) }
    val tracker = rememberLongPressKeyTracker()
    return KinoPress(
        onClick = {
            if (longPressTriggered) longPressTriggered = false else onClick()
        },
        modifier = Modifier.onPreviewKeyEvent { event ->
            val native = event.nativeKeyEvent
            val down = native.action == AndroidKeyEvent.ACTION_DOWN
            val up = native.action == AndroidKeyEvent.ACTION_UP
            if (down && native.repeatCount == 0 && isKinoSelectKey(native.keyCode)) longPressTriggered = false
            if (enabled && onLongPress != null) {
                if (down && native.keyCode == AndroidKeyEvent.KEYCODE_MENU) {
                    longPressTriggered = true
                    if (native.repeatCount == 0) onLongPress()
                    return@onPreviewKeyEvent true
                }
                val handled = tracker.handle(native, ::isKinoSelectKey) {
                    longPressTriggered = true
                    onLongPress()
                }
                if (handled) {
                    if (up) longPressTriggered = false
                    return@onPreviewKeyEvent true
                }
            }
            if (up && longPressTriggered &&
                (isKinoSelectKey(native.keyCode) || native.keyCode == AndroidKeyEvent.KEYCODE_MENU)
            ) {
                longPressTriggered = false
                return@onPreviewKeyEvent true
            }
            false
        }
    )
}

internal fun isKinoSelectKey(keyCode: Int): Boolean =
    keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
