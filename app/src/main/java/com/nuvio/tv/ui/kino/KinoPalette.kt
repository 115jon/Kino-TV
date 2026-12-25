package com.nuvio.tv.ui.kino

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColorPalette
import com.nuvio.tv.ui.theme.accentBrush

/** Bone is where you are, green is what is playing, everything else is the dark room. */
internal object KinoPalette {
    val Background = Color(0xFF0C0C0C)
    val Elevated = Color(0xFF141914)
    val Card = Color(0xFF1D231A)
    val Control = Color(0xFF262C23)
    val ControlPrimary = Color(0xFF30372E)
    val FocusBackground = Color(0xFF3A4336)

    val Bone = Color(0xFFF1EDE6)
    val TextSecondary = Color(0xFFC4C1B8)
    val TextTertiary = Color(0xFF9A9D93)
    val Disabled = Color(0xFF6B6E66)

    /** Content on a bone fill. */
    val Ink = Color(0xFF0C0C0C)
    val Playing = Color(0xFFA5DC96)
    val Error = Color(0xFFF08A80)

    /** The dark line that keeps a bone ring readable on bright artwork. */
    val Keyline = Color(0xFF000000)

    /** Replaces the default theme. The other themes keep their own accents. */
    val White = ThemeColorPalette(
        secondary = Bone,
        secondaryVariant = TextSecondary,
        onSecondary = Ink,
        onSecondaryVariant = Ink,
        accentGradient = listOf(Playing),
        focusRing = Bone,
        focusBackground = FocusBackground,
        background = Background,
        backgroundElevated = Elevated,
        backgroundCard = Card,
        surface = Elevated,
        surfaceVariant = Control,
        panel = Elevated,
        field = Card,
        menu = Elevated,
        modal = Elevated
    )
}

private const val MIN_PROGRESS_LUMINANCE = 0.25f

/** The theme accent, or its lighter focus colour when the accent is too dark to read over video. */
@Composable
@ReadOnlyComposable
internal fun kinoProgressBrush(): Brush {
    val palette = NuvioTheme.palette
    val accent = palette.accentGradient.singleOrNull()
    return if (accent != null && accent.luminance() < MIN_PROGRESS_LUMINANCE) {
        SolidColor(palette.focusRing)
    } else {
        palette.accentBrush()
    }
}
