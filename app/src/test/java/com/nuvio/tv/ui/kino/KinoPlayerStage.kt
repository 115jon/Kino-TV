package com.nuvio.tv.ui.kino

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.nuvio.tv.domain.model.StreamBadge
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import com.nuvio.tv.ui.screens.player.PlayerUiState

/** The controls with fake state. [calls] records what they asked the player to do. */
internal class KinoPlayerStage(
    state: PlayerUiState = fakePlayer,
    timeline: PlaybackTimelineState = fakeTimeline,
    private val badges: List<StreamBadge> = fakeBadges,
    private val party: Boolean = true,
    private val partyActive: Boolean = false,
    private val upRequester: FocusRequester? = null
) {
    var state by mutableStateOf(state)
    var timeline by mutableStateOf(timeline)
    val calls = mutableStateListOf<String>()
    val memory = KinoPlayerFocusMemory()
    val play = FocusRequester()
    var clearancePx = 0f

    private val seekBar = FocusRequester()
    private val streamInfo = FocusRequester()

    @Composable
    fun Content() {
        KinoPlayerControls(
            uiState = state,
            timeline = { timeline },
            focusMemory = memory,
            playerBadges = badges,
            playPauseFocusRequester = play,
            progressBarFocusRequester = seekBar,
            streamInfoFocusRequester = streamInfo,
            progressBarUpFocusRequester = upRequester,
            onPlayPause = { calls += "playPause" },
            onPlayNextEpisode = { calls += "next" },
            onSeekPreview = { calls += if (it > 0) "forward" else "back" },
            onSeekCommit = { calls += "commit" },
            onShowChaptersPanel = { calls += "chapters" },
            onShowEpisodesPanel = { calls += "episodes" },
            onShowSourcesPanel = { calls += "sources" },
            onShowPartyPanel = if (party) ({ calls += "party" }) else null,
            partyActive = partyActive,
            onShowAudioDialog = { calls += "audio" },
            onShowSubtitleDialog = { calls += "subtitles" },
            onToggleSubtitles = { calls += "toggleSubtitles" },
            onShowSpeedDialog = { calls += "speed" },
            onShowDiscTitles = { calls += "discTitles" },
            onToggleAspectRatio = { calls += "aspect" },
            onSwitchPlayerEngine = { calls += "engine" },
            onReportPlaybackIssue = { calls += "report" },
            onToggleMoreActions = {
                calls += "more"
                state = state.copy(showMoreDialog = !state.showMoreDialog)
            },
            onOpenInExternalPlayer = { calls += "external" },
            onShowStreamInfo = { calls += "info" },
            onResetHideTimer = {},
            onHideControls = { calls += "hide" },
            reportCodeVisible = false,
            onSubtitleClearanceChanged = { clearancePx = it }
        )
    }
}
