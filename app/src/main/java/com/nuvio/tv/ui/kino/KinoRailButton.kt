package com.nuvio.tv.ui.kino

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioLayout
import com.nuvio.tv.ui.util.rememberRawSvgPainter

internal object KinoRail {
    val RowHeight = 48.dp
    val OpenRowWidth = 180.dp
    val ClosedRowWidth = 36.dp
    private val End = 12.dp
    val Padding = PaddingValues(
        start = KinoSafeArea.Horizontal,
        end = End,
        top = KinoSafeArea.Vertical,
        bottom = KinoSafeArea.Vertical
    )
    val OpenWidth = KinoSafeArea.Horizontal + OpenRowWidth + End
    val ClosedWidth = KinoSafeArea.Horizontal + ClosedRowWidth + End

    // Keep the existing gap between the closed drawer and the first content column.
    val ContentInset = NuvioLayout.tokens.sidebarContentOffset +
        (ClosedWidth - NuvioComponents.tokens.sidebar.legacyCollapsedWidth)
}

/** The mark identifies the current route even when the remote has moved to another row. */
@Composable
internal fun KinoRailButton(
    label: String,
    iconRes: Int?,
    icon: ImageVector?,
    selected: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val content = when {
        focused -> KinoPalette.Ink
        selected -> KinoPalette.Bone
        expanded -> KinoPalette.TextSecondary
        else -> KinoPalette.TextTertiary
    }
    Box(
        modifier = modifier
            .height(KinoRail.RowHeight)
            .kinoFocusScale(interactions)
            .background(if (focused) KinoPalette.Bone else Color.Transparent, KinoShape.Control)
            .focusProperties { canFocus = expanded }
            .semantics { contentDescription = label }
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        if (selected) {
            Box(Modifier.size(3.dp, 20.dp).background(content, KinoShape.Badge))
        }
        val painter = when {
            icon != null -> rememberVectorPainter(icon)
            iconRes != null -> rememberRawSvgPainter(iconRes)
            else -> null
        }
        if (painter != null) {
            Icon(
                painter = painter,
                contentDescription = null,
                tint = content,
                modifier = Modifier.offset(x = 10.dp).size(NuvioComponents.tokens.sidebar.iconSize)
            )
        }
        if (expanded) {
            Text(
                text = label,
                style = kinoTextStyles().label,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 44.dp, end = 12.dp).clearAndSetSemantics {}
            )
        }
    }
}
