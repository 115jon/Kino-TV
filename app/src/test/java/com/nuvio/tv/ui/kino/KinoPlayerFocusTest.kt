package com.nuvio.tv.ui.kino

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import com.nuvio.tv.ui.screens.player.PlayerEvent
import com.nuvio.tv.ui.screens.player.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KinoPlayerFocusTest : KinoUiTest() {
    private fun showPlayer(stage: KinoPlayerStage = KinoPlayerStage()): KinoPlayerStage {
        show { stage.Content() }
        return stage
    }

    @Test
    fun buttonRow() {
        val stage = showPlayer()
        focus(named(R.string.cd_pause))
        press(Key.DirectionLeft)
        named(R.string.cd_pause).assertIsFocused()
        for (name in listOf(
            R.string.next_episode_label, R.string.cd_subtitles, R.string.cd_audio_tracks, R.string.player_chapters,
            R.string.cd_sources, R.string.cd_episodes, R.string.party_title, R.string.cd_more_actions,
            // The row ends here.
            R.string.cd_more_actions
        )) {
            press(Key.DirectionRight)
            named(name).assertIsFocused()
        }

        focus(named(R.string.cd_subtitles))
        press(Key.DirectionCenter)
        hold(Key.DirectionCenter)
        assertEquals(listOf("subtitles", "toggleSubtitles"), stage.calls.toList())

        stage.calls.clear()
        press(Key.DirectionDown)
        assertEquals(listOf("hide"), stage.calls.toList())
    }

    @Test
    fun seekBar() {
        val stage = showPlayer()
        focus(named(R.string.cd_audio_tracks))
        press(Key.DirectionUp)
        named(R.string.cd_seek_bar).assertIsFocused()

        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        assertEquals(listOf("forward", "commit", "back", "commit"), stage.calls.toList())
        named(R.string.cd_seek_bar).assertIsFocused()

        stage.calls.clear()
        hold(Key.DirectionRight)
        assertTrue("holding repeats", stage.calls.count { it == "forward" } > 1)
        assertEquals(1, stage.calls.count { it == "commit" })

        stage.calls.clear()
        hold(Key.DirectionCenter)
        assertEquals("holding OK toggles once", listOf("playPause"), stage.calls.toList())

        press(Key.DirectionDown)
        named(R.string.cd_audio_tracks).assertIsFocused()

        stage.calls.clear()
        press(Key.DirectionUp)
        press(Key.DirectionUp)
        assertEquals(listOf("hide"), stage.calls.toList())
    }

    @Test
    fun upFromSeekFallsBackWhenTheNextCardHasGone() {
        val stage = showPlayer(KinoPlayerStage(upRequester = FocusRequester()))
        focus(named(R.string.cd_seek_bar))
        press(Key.DirectionUp)
        assertEquals(listOf("hide"), stage.calls.toList())
    }

    @Test
    fun leavingMoreAfterPlayDoesNotStealFocusBack() {
        val stage = showPlayer()
        focus(named(R.string.cd_more_actions))
        press(Key.DirectionCenter)
        press(Key.DirectionLeft)
        press(Key.DirectionCenter)
        stage.state = stage.state.copy(showMoreDialog = false)
        compose.waitForIdle()
        named(R.string.cd_more_actions).assertIsFocused()
        press(Key.DirectionLeft)
        compose.mainClock.advanceTimeBy(300)
        named(R.string.party_title).assertIsFocused()
    }

    @Test
    fun morePage() {
        showPlayer()
        focus(named(R.string.cd_more_actions))
        press(Key.DirectionCenter)
        named(R.string.cd_playback_speed).assertIsFocused()
        press(Key.DirectionLeft)
        named(R.string.cd_pause).assertIsFocused()
        focus(named(R.string.cd_close_more_actions))
        press(Key.DirectionCenter)
        named(R.string.cd_more_actions).assertIsFocused()
    }

    @Test
    fun focusReturnsToTheButtonThatOpenedAPanel() {
        val stage = KinoPlayerStage()
        var controls by mutableStateOf(true)
        show { if (controls) stage.Content() }

        fun openAndClosePanel(button: Int) {
            focus(named(button))
            press(Key.DirectionCenter)
            controls = false
            compose.waitForIdle()
            // Every panel closes the second page too.
            stage.state = stage.state.copy(showMoreDialog = false)
            controls = true
            compose.waitForIdle()
            compose.runOnUiThread { stage.memory.restore(stage.play) }
            compose.waitForIdle()
        }

        openAndClosePanel(R.string.cd_sources)
        named(R.string.cd_sources).assertIsFocused()

        stage.state = stage.state.copy(showMoreDialog = true)
        compose.waitForIdle()
        openAndClosePanel(R.string.cd_playback_speed)
        named(R.string.cd_more_actions).assertIsFocused()

        // The next episode may not have the button any more.
        openAndClosePanel(R.string.cd_audio_tracks)
        stage.state = stage.state.copy(audioTracks = emptyList())
        compose.waitForIdle()
        compose.runOnUiThread { stage.memory.restore(stage.play) }
        compose.waitForIdle()
        named(R.string.cd_pause).assertIsFocused()

        focus(named(R.string.cd_sources))
        compose.runOnUiThread {
            stage.memory.clear()
            stage.memory.restore(stage.play)
        }
        compose.waitForIdle()
        named(R.string.cd_pause).assertIsFocused()
    }

    @Test
    fun liveHasNoSeekBar() {
        val stage = showPlayer(
            KinoPlayerStage(state = fakePlayer.copy(isLive = true), timeline = PlaybackTimelineState(isLive = true))
        )
        named(R.string.cd_seek_bar).assertDoesNotExist()
        focus(named(R.string.cd_sources))
        press(Key.DirectionUp)
        named(R.string.cd_sources).assertIsFocused()
        assertTrue(stage.calls.isEmpty())
    }

    @Test
    fun aTickDoesNotRebuildTheButtons() {
        var reads = 0
        val tracks = object : AbstractList<TrackInfo>() {
            override val size: Int
                get() {
                    reads++
                    return 1
                }

            override fun get(index: Int) = fakePlayer.audioTracks[index]
        }
        val stage = showPlayer(KinoPlayerStage(state = fakePlayer.copy(audioTracks = tracks)))
        val before = reads
        repeat(5) {
            stage.timeline = stage.timeline.copy(currentPosition = stage.timeline.currentPosition + 1_000L)
            compose.waitForIdle()
        }
        assertEquals(before, reads)
        assertTrue(stage.clearancePx > 0f)
    }

    @Test
    fun mediaKeysWorkOverAPanel() {
        val events = mutableListOf<PlayerEvent>()
        fun send(keyCode: Int, open: Boolean = true) = kinoPanelMediaKey(
            event = androidx.compose.ui.input.key.KeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode)),
            panelOpen = open,
            onEvent = { events += it }
        )
        assertTrue(send(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertTrue(send(KeyEvent.KEYCODE_MEDIA_PAUSE))
        assertTrue(send(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD))
        assertEquals(3, events.size)
        assertFalse(send(KeyEvent.KEYCODE_DPAD_LEFT))
        assertFalse(send(KeyEvent.KEYCODE_DPAD_CENTER))
        assertFalse(send(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, open = false))
        assertEquals(3, events.size)
    }
}
