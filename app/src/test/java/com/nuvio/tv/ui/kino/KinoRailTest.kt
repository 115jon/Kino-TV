package com.nuvio.tv.ui.kino

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class KinoRailTest : KinoUiTest() {
    @Composable
    private fun Rail(expanded: Boolean = true, onClick: (Int) -> Unit = {}) {
        val labels = listOf(
            R.string.nav_home, R.string.nav_discover, R.string.nav_search,
            R.string.nav_library, R.string.nav_calendar, R.string.nav_settings
        )
        Box(
            Modifier
                .fillMaxHeight()
                .width(if (expanded) KinoRail.OpenWidth else KinoRail.ClosedWidth)
                .background(KinoPalette.Background)
                .padding(KinoRail.Padding)
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart).offset(y = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (id in labels) {
                    KinoRailButton(
                        label = stringResource(id),
                        iconRes = when (id) {
                            R.string.nav_search -> R.raw.sidebar_search
                            R.string.nav_library -> R.raw.sidebar_library
                            R.string.nav_settings -> R.raw.sidebar_settings
                            else -> null
                        },
                        icon = when (id) {
                            R.string.nav_home -> Icons.Default.Home
                            R.string.nav_discover -> Icons.Default.Explore
                            R.string.nav_calendar -> Icons.Default.CalendarMonth
                            else -> null
                        },
                        selected = id == R.string.nav_home,
                        expanded = expanded,
                        modifier = Modifier.width(if (expanded) KinoRail.OpenRowWidth else KinoRail.ClosedRowWidth),
                        onClick = { onClick(id) }
                    )
                }
            }
        }
    }

    @Test
    fun movingFocusDoesNotChangeTheSelectedRoute() {
        val calls = mutableListOf<Int>()
        show(backdrop = KinoPalette.Card) { Rail { calls += it } }
        focus(named(R.string.nav_home))
        named(R.string.nav_home).assertIsSelected().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        picture("rail_selected_focused")
        press(Key.DirectionDown)
        named(R.string.nav_discover).assertIsFocused().assertIsNotSelected()
        named(R.string.nav_home).assertIsSelected()
        picture("rail_focused")
        for (next in listOf(R.string.nav_search, R.string.nav_library, R.string.nav_calendar, R.string.nav_settings)) {
            press(Key.DirectionDown)
            named(next).assertIsFocused()
        }
        press(Key.DirectionUp)
        named(R.string.nav_calendar).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf(R.string.nav_calendar), calls)
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "w800dp-h450dp-land-xhdpi")
    fun sixRoutesClearTheProfileOnShortScreens() {
        show(backdrop = KinoPalette.Card) { Rail() }
        focus(named(R.string.nav_home))
        val first = named(R.string.nav_home).getUnclippedBoundsInRoot()
        val last = named(R.string.nav_settings).getUnclippedBoundsInRoot()
        assertTrue("Header overlaps Home: $first", first.top >= KinoSafeArea.Vertical + KinoRail.RowHeight)
        assertTrue("Settings is clipped: $last", last.bottom <= 450.dp - KinoSafeArea.Vertical)
        assertInsideSafeArea()
    }

    @Test
    fun collapsedRailDoesNotTakeFocusFromContent() {
        show(backdrop = KinoPalette.Card) {
            Rail(expanded = false)
            Box(Modifier.align(Alignment.Center).size(64.dp).testTag("content").clickable {})
        }
        focus(compose.onNodeWithTag("content"))
        press(Key.DirectionLeft)
        compose.onNodeWithTag("content").assertIsFocused()
        compose.onNodeWithContentDescription(string(R.string.nav_home)).assertIsSelected()
        picture("rail_collapsed")
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "de-$TV_SCREEN")
    fun germanLargeText() {
        show(fontScale = 1.3f, backdrop = KinoPalette.Card) { Rail() }
        focus(named(R.string.nav_library))
        picture("rail_german_130")
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "ar-$TV_SCREEN")
    fun arabic() {
        show(backdrop = KinoPalette.Card) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize()) { Rail() }
            }
        }
        focus(named(R.string.nav_home))
        press(Key.DirectionDown)
        named(R.string.nav_discover).assertIsFocused()
        picture("rail_arabic")
        assertInsideSafeArea()
    }
}
