package com.nuvio.tv.ui.kino

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import com.nuvio.tv.ui.screens.player.PlayerEvent
import com.nuvio.tv.ui.screens.player.PlayerScrubRates

/** The player's buttons, in row order. The ones after [More] are on its second page. */
internal enum class KinoPlayerAction {
    PlayPause, NextEpisode, Subtitles, Audio, Chapters, Sources, DiscTitles, Episodes, Party, More,
    Speed, AspectRatio, SwitchEngine, OpenExternally, StreamInfo, Report, CloseMore;

    val onSecondPage: Boolean get() = this > More
}

/**
 * Remembers which button opened a panel. The controls leave composition while a panel is open, so
 * this lives with the player screen and hands the focus requesters out by button.
 */
@Stable
internal class KinoPlayerFocusMemory {
    private val requesters = mutableMapOf<KinoPlayerAction, FocusRequester>()
    private val shown = mutableSetOf<KinoPlayerAction>()
    private var opener: KinoPlayerAction? = null
    private var lastFocused: KinoPlayerAction? = null

    fun requester(action: KinoPlayerAction): FocusRequester = requesters.getOrPut(action) { FocusRequester() }

    fun onShown(action: KinoPlayerAction) {
        shown += action
    }

    fun onGone(action: KinoPlayerAction) {
        shown -= action
    }

    fun onFocused(action: KinoPlayerAction) {
        lastFocused = action
    }

    fun onClicked(action: KinoPlayerAction) {
        opener = action
    }

    /** Back to the button that opened the panel, or to [fallback] when it is gone. */
    fun restore(fallback: FocusRequester) = focus(opener, fallback)

    /** Down from the seek bar goes back to the button focus came from. */
    fun returnToRow(fallback: FocusRequester) = focus(lastFocused, fallback)

    fun clear() {
        opener = null
        lastFocused = null
    }

    private fun focus(action: KinoPlayerAction?, fallback: FocusRequester) {
        val target = when {
            action == null -> null
            action in shown -> action
            // Its page has closed; the button that opens the page stands in for it.
            action.onSecondPage && KinoPlayerAction.More in shown -> KinoPlayerAction.More
            else -> null
        }
        val focused = target != null && runCatching { requester(target).requestFocus() }.getOrDefault(false)
        if (!focused) runCatching { fallback.requestFocus() }
    }
}

@Composable
internal fun rememberKinoPlayerFocusMemory(controlsVisible: Boolean): KinoPlayerFocusMemory {
    val memory = remember { KinoPlayerFocusMemory() }
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) memory.clear()
    }
    return memory
}

/**
 * Keeps the remote's media keys working while a panel is open; upstream drops them there. D-pad
 * keys are never touched. Returns true when the key was used.
 */
internal fun kinoPanelMediaKey(
    event: ComposeKeyEvent,
    panelOpen: Boolean,
    onEvent: (PlayerEvent) -> Unit
): Boolean {
    val native = event.nativeKeyEvent
    if (!panelOpen || native.action != KeyEvent.ACTION_DOWN) return false
    val playerEvent = when (native.keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> PlayerEvent.OnPlayPause.takeIf { native.repeatCount == 0 }
        KeyEvent.KEYCODE_MEDIA_PLAY -> PlayerEvent.OnSetPlaybackPaused(paused = false)
        KeyEvent.KEYCODE_MEDIA_PAUSE -> PlayerEvent.OnSetPlaybackPaused(paused = true)
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
        KeyEvent.KEYCODE_MEDIA_REWIND -> PlayerEvent.OnSeekBy(
            PlayerScrubRates.deltaMsForKeyRepeat(
                repeatCount = native.repeatCount,
                forward = native.keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            )
        )
        else -> return false
    }
    playerEvent?.let(onEvent)
    return true
}
