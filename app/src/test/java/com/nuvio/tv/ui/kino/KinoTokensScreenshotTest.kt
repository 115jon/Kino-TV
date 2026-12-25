package com.nuvio.tv.ui.kino

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.LightweightCard
import com.nuvio.tv.ui.components.SourceStatusFilterChip
import com.nuvio.tv.ui.screens.settings.SettingsToggleRow
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Test

@OptIn(ExperimentalTvMaterial3Api::class)
class KinoTokensScreenshotTest : KinoUiTest() {
    @Composable
    private fun Buttons() {
        val play = rememberVectorPainter(Icons.Default.PlayArrow)
        val eye = rememberVectorPainter(Icons.Default.Visibility)
        Column(
            modifier = Modifier.padding(horizontal = KinoSafeArea.Horizontal, vertical = KinoSafeArea.Vertical),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KinoButton("Resume S2E5", {}, Modifier.testTag("primary"), icon = play, primary = true, progress = { 0.4f })
                KinoButton("Label", {}, Modifier.testTag("plain"))
                KinoButton("Selected", {}, Modifier.testTag("selected"), selected = true)
                KinoButton("Not available", {}, Modifier.testTag("disabled"), enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KinoIconButton(eye, "Icon", {}, Modifier.testTag("icon"))
                KinoIconButton(eye, "Icon selected", {}, Modifier.testTag("iconSelected"), selected = true)
                KinoIconButton(eye, "Icon rated", {}, selected = true, mark = KinoIconMark.None, value = "8")
                KinoIconButton(eye, "Icon disabled", {}, Modifier.testTag("iconDisabled"), enabled = false)
                KinoIconButton(play, "Round primary", {}, Modifier.testTag("round"), size = 48.dp, shape = CircleShape, primary = true)
                KinoIconButton(eye, "Round active", {}, size = 48.dp, shape = CircleShape, mark = KinoIconMark.Active)
            }
        }
    }

    @Test
    fun buttons() {
        for (grey in listOf(false, true)) {
            val suffix = if (grey) "_grey" else ""
            show(grey = grey) { Buttons() }
            picture("tokens_buttons_rest$suffix")
            for (tag in listOf("primary", "selected", "disabled", "iconSelected", "round")) {
                focus(compose.onNodeWithTag(tag))
                picture("tokens_buttons_focus_$tag$suffix")
            }
        }
    }

    /** Upstream's own parts under the new palette, type sizes and focus ring. */
    @Test
    fun upstreamParts() {
        show(backdrop = Color.White) {
            FakeArtwork()
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                repeat(3) { index ->
                    LightweightCard(
                        onClick = {},
                        shape = RoundedCornerShape(12.dp),
                        containerColor = listOf(Color.White, Color(0xFF7B8FA8), Color(0xFF14202B))[index],
                        focusedBorder = Border(BorderStroke(3.dp, NuvioTheme.colors.FocusRing), shape = RoundedCornerShape(12.dp)),
                        modifier = Modifier.size(width = 200.dp, height = 112.dp).testTag("card$index")
                    ) {}
                }
            }
        }
        repeat(3) { index ->
            focus(compose.onNodeWithTag("card$index"))
            picture("tokens_card_focus_$index")
        }

        show {
            Row(
                modifier = Modifier.padding(horizontal = KinoSafeArea.Horizontal, vertical = KinoSafeArea.Vertical),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Column(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow("Skip intros", "Shows a button when an intro starts", checked = true, onToggle = {})
                    SettingsToggleRow(
                        title = "Autoplay next episode",
                        subtitle = "Starts the next episode when this one ends",
                        checked = false,
                        onToggle = {},
                        modifier = Modifier.testTag("row")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SourceStatusFilterChip(name = "All", isSelected = true, onClick = {})
                        SourceStatusFilterChip(name = "Torrentio", isSelected = false, onClick = {})
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val type = MaterialTheme.typography
                    listOf(
                        "Headline small" to type.headlineSmall,
                        "Title large" to type.titleLarge,
                        "Title medium" to type.titleMedium,
                        "Title small" to type.titleSmall,
                        "Body large" to type.bodyLarge,
                        "Body medium" to type.bodyMedium,
                        "Body small" to type.bodySmall,
                        "Label large" to type.labelLarge,
                        "Label medium" to type.labelMedium,
                        "Label small" to type.labelSmall
                    ).forEach { (name, style) ->
                        Text(
                            text = "$name ${style.fontSize.value.toInt()}/${style.lineHeight.value.toInt()}",
                            style = style,
                            color = NuvioTheme.colors.TextSecondary
                        )
                    }
                }
            }
        }
        picture("tokens_settings_and_type")
        focus(compose.onNodeWithTag("row"))
        picture("tokens_settings_focus")
    }
}
