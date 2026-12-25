package com.nuvio.tv.ui.kino

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import org.junit.Test
import org.robolectric.annotation.Config

class KinoPlayerScreenshotTest : KinoUiTest() {
    private fun showPlayer(
        stage: KinoPlayerStage = KinoPlayerStage(),
        theme: AppTheme = AppTheme.WHITE,
        fontScale: Float = 1f,
        backdrop: Color? = null,
        grey: Boolean = false
    ) = show(theme = theme, fontScale = fontScale, backdrop = backdrop ?: Color.Black, grey = grey) {
        if (backdrop == null) FakeArtwork()
        stage.Content()
        androidx.compose.foundation.layout.Box(
            Modifier.align(Alignment.TopEnd).padding(end = KinoSafeArea.Horizontal, top = KinoSafeArea.Vertical)
        ) {
            KinoPlayerClock(time = "20:14", endsAt = "21:26".takeIf { stage.timeline.duration > 0L })
        }
    }

    @Test
    fun states() {
        showPlayer(backdrop = Color.White)
        picture("player_rest_white")
        assertInsideSafeArea()

        showPlayer()
        picture("player_rest")
        focus(named(R.string.cd_pause))
        picture("player_focus_play")
        focus(named(R.string.cd_audio_tracks))
        picture("player_focus_audio")
        focus(named(R.string.cd_seek_bar))
        picture("player_focus_seek")

        showPlayer(KinoPlayerStage(state = fakePlayer.copy(showMoreDialog = true, playbackIssueReportsEnabled = true)))
        focus(named(R.string.cd_stream_info))
        picture("player_more")
        assertInsideSafeArea()

        showPlayer(
            KinoPlayerStage(
                state = fakePlayer.copy(isLive = true, currentSeason = null, currentEpisode = null, nextEpisode = null),
                timeline = PlaybackTimelineState(isLive = true, watchedDurationMs = 754_000L)
            )
        )
        picture("player_live")
        assertInsideSafeArea()

        showPlayer(
            KinoPlayerStage(
                state = fakePlayer.copy(chapters = emptyList()),
                timeline = PlaybackTimelineState(currentPosition = 65_000L)
            )
        )
        picture("player_unknown_length")

        show {
            FakeArtwork()
            androidx.compose.foundation.layout.Box(Modifier.align(Alignment.BottomCenter)) {
                KinoSeekOverlay(timeline = { fakeTimeline }, chapters = fakePlayer.chapters, showChapterTitle = true)
            }
        }
        picture("player_seek_only")
        assertInsideSafeArea()
    }

    @Test
    fun greyscale() {
        showPlayer(grey = true)
        focus(named(R.string.cd_pause))
        picture("player_grey_play")
        focus(named(R.string.cd_audio_tracks))
        picture("player_grey_audio")
        focus(named(R.string.cd_seek_bar))
        picture("player_grey_seek")
    }

    @Test
    fun themesAndSizes() {
        for (theme in listOf(AppTheme.VIOLET, AppTheme.CRIMSON)) {
            showPlayer(KinoPlayerStage(partyActive = true), theme = theme)
            focus(named(R.string.party_title))
            picture("player_theme_${theme.name.lowercase()}")
        }
        showPlayer(fontScale = 1.3f)
        focus(named(R.string.cd_sources))
        picture("player_font_130")
        assertInsideSafeArea()

        showPlayer(
            KinoPlayerStage(
                state = fakePlayer.copy(
                    contentName = "The Exceptionally Long and Winding Chronicles of Harbour Lights",
                    currentEpisodeTitle = "In Which Everybody Finally Says What They Mean"
                ),
                partyActive = true
            )
        )
        picture("player_party_long_title")
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "de-$TV_SCREEN")
    fun german() {
        showPlayer(
            KinoPlayerStage(
                state = fakePlayer.copy(
                    contentName = "Die Donaudampfschifffahrtsgesellschaftskapitänswitwe und ihre Freunde",
                    currentEpisodeTitle = "Rückkehr der Geschwindigkeitsbegrenzungsverordnung"
                )
            )
        )
        focus(named(R.string.cd_audio_tracks))
        picture("player_german")
        assertInsideSafeArea()
        showPlayer(KinoPlayerStage(state = fakePlayer.copy(showMoreDialog = true)))
        focus(named(R.string.cd_switch_player_engine))
        picture("player_german_more")
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "ar-$TV_SCREEN")
    fun arabic() {
        showPlayer(
            KinoPlayerStage(
                state = fakePlayer.copy(contentName = "أضواء الميناء", currentEpisodeTitle = "الطريق الطويل إلى الأسفل")
            )
        )
        focus(named(R.string.cd_audio_tracks))
        picture("player_arabic")
        assertInsideSafeArea()
    }
}
