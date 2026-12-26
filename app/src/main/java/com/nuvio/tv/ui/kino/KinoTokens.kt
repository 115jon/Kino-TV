@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.kino

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography

/** Text and controls stay inside this, with their focused scale and ring. */
internal object KinoSafeArea {
    val Horizontal = 48.dp
    val Vertical = 27.dp
}

internal object KinoShape {
    val Control = RoundedCornerShape(10.dp)
    val Badge = RoundedCornerShape(4.dp)
}

internal object KinoMotion {
    const val FocusInMs = 130
    const val FocusOutMs = 100
    const val PressMs = 80
    val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

/** Distances from the bottom edge of the screen unless named otherwise. */
internal object KinoPlayerMetrics {
    // All four end-aligned panels mirror this padding in RTL. The style editor is top-centred.
    val PanelPadding = PaddingValues(
        start = 24.dp, end = KinoSafeArea.Horizontal,
        top = KinoSafeArea.Vertical, bottom = KinoSafeArea.Vertical
    )
    val AudioPadding = PaddingValues(
        start = KinoSafeArea.Horizontal, end = KinoSafeArea.Horizontal, top = 28.dp, bottom = 64.dp
    )

    val FloatingBottomWithControls = 156.dp
    val FloatingBottom = 36.dp

    /** From the top edge: clear of the title block. */
    val BelowTitle = 120.dp

    val ButtonSize = 48.dp
    val ButtonGap = 8.dp
    val SeekRowHeight = 32.dp
    val SeekRowBottom = 87.dp
    val ChapterTitleHeight = 20.dp
    val ChapterTitleGap = 4.dp
    val BottomScrimHeight = 220.dp
    val TopScrimHeight = 200.dp

    fun floatingBottom(raised: Boolean): Dp = if (raised) FloatingBottomWithControls else FloatingBottom

    fun belowTitle(controlsVisible: Boolean): Dp = if (controlsVisible) BelowTitle else KinoSafeArea.Vertical
}

@Immutable
internal data class KinoTextStyles(
    val display: TextStyle,
    val title: TextStyle,
    val section: TextStyle,
    val bodyLarge: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val meta: TextStyle,
    val caption: TextStyle,
    val badge: TextStyle
)

/** Kino's type scale in the font the user picked. */
@Composable
internal fun kinoTextStyles(): KinoTextStyles {
    val base = MaterialTheme.typography.bodyLarge
    return remember(base) {
        fun role(size: TextUnit, line: TextUnit, weight: FontWeight) = TextStyle(
            fontFamily = base.fontFamily,
            fontSize = size,
            lineHeight = line,
            fontWeight = weight,
            letterSpacing = 0.sp
        )
        KinoTextStyles(
            display = role(40.sp, 46.sp, FontWeight.Bold),
            title = role(28.sp, 36.sp, FontWeight.SemiBold),
            section = role(20.sp, 28.sp, FontWeight.SemiBold),
            bodyLarge = role(18.sp, 24.sp, FontWeight.Medium),
            body = role(16.sp, 24.sp, FontWeight.Normal),
            label = role(16.sp, 22.sp, FontWeight.SemiBold),
            meta = role(16.sp, 22.sp, FontWeight.Medium),
            caption = role(14.sp, 20.sp, FontWeight.Medium),
            badge = role(12.sp, 16.sp, FontWeight.SemiBold)
        )
    }
}

/** Digits of equal width, so a running time does not shift. */
internal fun TextStyle.kinoTabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Lifts the three upstream styles that are too small to read from the sofa. */
internal fun kinoTenFoot(typography: Typography): Typography = typography.copy(
    labelSmall = typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = typography.labelMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodySmall = typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp)
)
