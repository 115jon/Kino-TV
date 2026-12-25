package com.nuvio.tv.ui.kino

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import org.junit.Assert.assertEquals
import org.junit.Test

class KinoDetailsFocusTest : KinoUiTest() {
    @Test
    fun actionsAndSynopsis() {
        val calls = mutableListOf<String>()
        show {
            LazyColumn {
                item { FakeDetailsHero(shuffle = true, onCall = { calls += it }) }
                item { Box(Modifier.size(200.dp).testTag("below").clickable {}) }
            }
        }
        focus(withText("Play"))
        press(Key.DirectionLeft)
        withText("Play").assertIsFocused()
        for (name in listOf(
            R.string.hero_add_to_library, R.string.hero_mark_watched, R.string.rating_rate, R.string.hero_play_trailer,
            R.string.random_episode_title,
            // The row ends here.
            R.string.random_episode_title
        )) {
            press(Key.DirectionRight)
            named(name).assertIsFocused()
        }

        press(Key.DirectionUp)
        named(R.string.hero_synopsis_read_more).assertIsFocused()
        press(Key.DirectionUp)
        named(R.string.hero_synopsis_read_more).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf("synopsis"), calls - "restored")
        press(Key.DirectionDown)
        withText("Play").assertIsFocused()

        press(Key.DirectionDown)
        compose.onNodeWithTag("below").assertIsFocused()
        press(Key.DirectionUp)
        withText("Play").assertIsFocused()
    }

    @Test
    fun longPressDoesNotAlsoClick() {
        val calls = mutableListOf<String>()
        show { FakeDetailsHero(onCall = { calls += it }) }
        focus(withText("Play"))
        hold(Key.DirectionCenter)
        press(Key.Menu)
        press(Key.DirectionCenter)
        focus(named(R.string.hero_add_to_library))
        hold(Key.DirectionCenter)
        press(Key.DirectionCenter)
        assertEquals(listOf("playLong", "playLong", "play", "libraryLong", "library"), calls - "restored")
    }

    @Test
    fun shortSynopsisIsNotAStop() {
        show { FakeDetailsHero(meta = fakeMeta(description = "A short one.")) }
        named(R.string.hero_synopsis_read_more).assertDoesNotExist()
        focus(named(R.string.hero_mark_watched))
        press(Key.DirectionUp)
        named(R.string.hero_mark_watched).assertIsFocused()
    }

    @Test
    fun focusSurvivesSavingAndComesBackToPlay() {
        val calls = mutableListOf<String>()
        var pending by mutableStateOf(false)
        var watched by mutableStateOf(false)
        var token by mutableIntStateOf(0)
        show {
            FakeDetailsHero(watched = watched, watchedPending = pending, restoreToken = token, onCall = { calls += it })
        }
        focus(named(R.string.hero_mark_watched))
        pending = true
        compose.waitForIdle()
        named(R.string.hero_mark_watched).assertIsFocused().assertIsNotEnabled()
        press(Key.DirectionCenter)
        assertEquals(emptyList<String>(), calls)
        pending = false
        watched = true
        compose.waitForIdle()
        named(R.string.hero_mark_unwatched).assertIsFocused()

        token = 1
        compose.waitForIdle()
        withText("Play").assertIsFocused()
        assertEquals(listOf("restored"), calls)
    }
}
