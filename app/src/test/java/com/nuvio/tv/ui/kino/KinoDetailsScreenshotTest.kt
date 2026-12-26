package com.nuvio.tv.ui.kino

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.graphics.Color
import com.nuvio.tv.R
import com.nuvio.tv.core.tracking.TrackingProviderId
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.NextToWatch
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

@Composable
internal fun FakeDetailsHero(
    meta: Meta = fakeMeta(),
    nextToWatch: NextToWatch? = null,
    playable: Boolean = true,
    inLibrary: Boolean = false,
    watched: Boolean = false,
    watchedPending: Boolean = false,
    rating: Double? = null,
    ratings: MDBListRatings? = null,
    trailerPlaying: Boolean = false,
    shuffle: Boolean = false,
    restoreToken: Int = 0,
    onCall: (String) -> Unit = {}
) = KinoDetailsHero(
    meta = meta,
    nextEpisode = null,
    nextToWatch = nextToWatch ?: NextToWatch(null, false, null, null, null, "Play"),
    onPlayClick = { onCall("play") },
    isPlayEnabled = playable,
    onPlayLongPress = { onCall("playLong") },
    isInLibrary = inLibrary,
    onToggleLibrary = { onCall("library") },
    onLibraryLongPress = { onCall("libraryLong") },
    isMovieWatched = watched,
    isMovieWatchedPending = watchedPending,
    onToggleMovieWatched = { onCall("watched") },
    ratingState = TrackingRatingState(TrackingProviderId.TRAKT, rating),
    onRateClick = { onCall("rate") },
    trailerAvailable = true,
    onTrailerClick = { onCall("trailer") },
    showRandomEpisodeButton = shuffle,
    onRandomEpisodeClick = { onCall("shuffle") },
    mdbListRatings = ratings,
    hideMetaInfoImdb = ratings != null,
    isTrailerPlaying = trailerPlaying,
    restorePlayFocusToken = restoreToken,
    onPlayFocusRestored = { onCall("restored") },
    onShowFullDescription = { onCall("synopsis") }
)

class KinoDetailsScreenshotTest : KinoUiTest() {
    private fun showHero(
        fontScale: Float = 1f,
        backdrop: Color? = null,
        grey: Boolean = false,
        hero: @Composable () -> Unit
    ) = show(fontScale = fontScale, backdrop = backdrop ?: Color.Black, grey = grey) {
        if (backdrop == null) FakeArtwork()
        hero()
    }

    @Test
    @Config(qualifiers = "w800dp-h450dp-land-xhdpi")
    fun playFitsInAShortLazyListViewport() {
        showHero {
            LazyColumn {
                item { FakeDetailsHero(ratings = fakeRatings) }
            }
        }
        val play = withText("Play")
        focus(play)
        val bounds = play.getUnclippedBoundsInRoot()
        assertTrue("Play clipped: $bounds", bounds.bottom <= 431.dp && bounds.height >= 48.dp)
        picture("details_short_viewport")
    }

    @Test
    fun states() {
        showHero { FakeDetailsHero() }
        picture("details_movie")
        assertInsideSafeArea()
        focus(withText("Play"))
        picture("details_focus_play")
        focus(named(R.string.hero_mark_watched))
        picture("details_focus_watched")
        focus(named(R.string.hero_synopsis_read_more))
        picture("details_focus_synopsis")

        showHero {
            FakeDetailsHero(
                meta = fakeMeta(type = ContentType.SERIES).copy(status = "Continuing", releaseInfo = "2024-"),
                nextToWatch = fakeResume,
                inLibrary = true,
                rating = 8.0,
                ratings = fakeRatings,
                shuffle = true
            )
        }
        picture("details_series_all")
        assertInsideSafeArea()
        focus(withText("Resume S2E5"))
        picture("details_series_focus_resume")

        showHero(backdrop = Color.White) {
            FakeDetailsHero(meta = fakeMeta(name = "The Exceptionally Long and Winding Chronicles of Harbour Lights"), watched = true)
        }
        picture("details_white_long_title")
        assertInsideSafeArea()

        showHero(backdrop = KinoPalette.Background) { FakeDetailsHero(playable = false, inLibrary = true, watched = true) }
        focus(named(R.string.hero_mark_unwatched))
        picture("details_no_art_not_playable")

        showHero { FakeDetailsHero(trailerPlaying = true) }
        compose.mainClock.advanceTimeBy(1_000L)
        picture("details_trailer")
    }

    @Test
    fun greyscale() {
        showHero(grey = true) { FakeDetailsHero(inLibrary = true, watched = true) }
        focus(withText("Play"))
        picture("details_grey_play")
        focus(named(R.string.hero_mark_unwatched))
        picture("details_grey_watched")
        focus(named(R.string.hero_synopsis_read_more))
        picture("details_grey_synopsis")
    }

    @Test
    @Config(qualifiers = "de-$TV_SCREEN")
    fun germanLargeText() {
        showHero(fontScale = 1.3f) {
            FakeDetailsHero(
                meta = fakeMeta(name = "Die Donaudampfschifffahrtsgesellschaftskapitänswitwe"),
                nextToWatch = fakeResume.copy(displayText = "S2E5 fortsetzen"),
                ratings = fakeRatings
            )
        }
        focus(named(R.string.hero_add_to_library))
        picture("details_german_130")
        assertInsideSafeArea()
    }

    @Test
    @Config(qualifiers = "ar-$TV_SCREEN")
    fun arabic() {
        showHero {
            FakeDetailsHero(
                meta = fakeMeta(
                    name = "أضواء الميناء",
                    description = "عندما تفشل آخر عبّارة في الموسم في الوصول، تنطلق مرشدة الميناء وشقيقها للبحث عنها وسط عاصفة. ".repeat(4)
                ),
                nextToWatch = fakeResume.copy(displayText = "استئناف"),
                rating = 8.0
            )
        }
        focus(named(R.string.hero_play_trailer))
        picture("details_arabic")
        assertInsideSafeArea()
    }
}
