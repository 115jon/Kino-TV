package com.nuvio.tv.ui.kino

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.model.StreamBadge
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.ui.screens.player.NextEpisodeInfo
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import com.nuvio.tv.ui.screens.player.PlayerChapter
import com.nuvio.tv.ui.screens.player.PlayerUiState
import com.nuvio.tv.ui.screens.player.TrackInfo

private const val MINUTE = 60_000L

internal val fakeTimeline = PlaybackTimelineState(
    currentPosition = 41 * MINUTE + 12_000L,
    duration = 112 * MINUTE + 40_000L,
    bufferedPosition = 52 * MINUTE
)

internal val fakeBadges = listOf(StreamBadge(name = "4K"), StreamBadge(name = "HDR10"), StreamBadge(name = "Atmos"))

/** Every first-page button is present: the widest row there is, apart from disc titles. */
internal val fakePlayer = PlayerUiState(
    isPlaying = true,
    title = "The Long Way Down",
    contentName = "Harbour Lights",
    releaseYear = "2026",
    currentSeason = 2,
    currentEpisode = 5,
    currentEpisodeTitle = "The Long Way Down",
    showControls = true,
    showChapterTitle = true,
    audioTracks = listOf(TrackInfo(index = 0, name = "English 5.1", language = "en")),
    subtitleTracks = listOf(TrackInfo(index = 0, name = "English", language = "en")),
    selectedSubtitleTrackIndex = 0,
    chapters = listOf(
        PlayerChapter(startMs = 0L, title = "Prologue"),
        PlayerChapter(startMs = 18 * MINUTE, title = "The harbour"),
        PlayerChapter(startMs = 37 * MINUTE, title = "Night ferry"),
        PlayerChapter(startMs = 74 * MINUTE, title = "Daybreak")
    ),
    nextEpisode = NextEpisodeInfo(
        videoId = "tt1:2:6",
        season = 2,
        episode = 6,
        title = "Ebb",
        thumbnail = null,
        overview = null,
        released = null,
        hasAired = true,
        unairedMessage = null
    )
)

internal const val LONG_SYNOPSIS =
    "When the last ferry of the season fails to arrive, a harbour pilot and her estranged brother set out " +
        "after it through a storm that has already closed every port on the coast. What they find aboard ties " +
        "the missing passengers to a wreck their father never spoke about, and to a debt the town has been " +
        "paying in silence for thirty years. With the tide turning, they have one night to decide who gets to know."

internal fun fakeMeta(
    type: ContentType = ContentType.MOVIE,
    name: String = "Harbour Lights",
    description: String? = LONG_SYNOPSIS
) = Meta(
    id = "tt1",
    type = type,
    name = name,
    poster = null,
    posterShape = PosterShape.POSTER,
    background = null,
    logo = null,
    description = description,
    releaseInfo = "2026",
    imdbRating = 8.1f,
    genres = listOf("Drama", "Mystery", "Thriller"),
    runtime = "118 min",
    director = listOf("Ana Duarte"),
    writer = listOf("Tom Hale"),
    cast = listOf("Mira Lind", "Jonas Berg"),
    videos = emptyList(),
    ageRating = "PG-13",
    country = "Portugal",
    awards = null,
    language = "English",
    links = emptyList()
)

internal val fakeRatings = MDBListRatings(
    trakt = 82.0,
    imdb = 8.1,
    tmdb = 79.0,
    letterboxd = 3.9,
    tomatoes = 94.0,
    audience = 88.0,
    metacritic = 81.0
)

internal val fakeResume = NextToWatch(
    watchProgress = WatchProgress(
        contentId = "tt1",
        contentType = "series",
        name = "Harbour Lights",
        poster = null,
        backdrop = null,
        logo = null,
        videoId = "tt1:2:5",
        season = 2,
        episode = 5,
        episodeTitle = "The Long Way Down",
        position = 21 * MINUTE,
        duration = 52 * MINUTE,
        lastWatched = 0L
    ),
    isResume = true,
    nextVideoId = "tt1:2:5",
    nextSeason = 2,
    nextEpisode = 5,
    displayText = "Resume S2E5"
)

/** Stands in for a backdrop or a video frame: bright sky on one side, dark shapes on the other. */
@Composable
internal fun FakeArtwork() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2D3A2), Color(0xFF7B8FA8), Color(0xFF1D2A38))))
        drawCircle(Color(0xFFFFF4D6), radius = size.height * 0.16f, center = Offset(size.width * 0.72f, size.height * 0.3f))
        drawCircle(Color(0xFF14202B), radius = size.height * 0.6f, center = Offset(size.width * 0.3f, size.height * 1.2f))
        drawCircle(Color(0xFF2B3C4C), radius = size.height * 0.5f, center = Offset(size.width * 0.9f, size.height * 1.25f))
    }
}
