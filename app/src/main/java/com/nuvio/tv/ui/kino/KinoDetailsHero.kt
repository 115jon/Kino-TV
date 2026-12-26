@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.kino

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.EpisodeShuffleSettings
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.MDBListSettings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.isSeriesWithWatchableEpisodes
import com.nuvio.tv.domain.model.isWatchedAsOneItem
import com.nuvio.tv.ui.components.ImdbRatingSourceLabel
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.screens.detail.formatRating
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private const val MAX_VISIBLE_GENRES = 6

/** Above this font scale the hero gives up a synopsis line and some logo height. */
private const val COMPACT_FONT_SCALE = 1.15f

private val HeroHeight = 540.dp
private val TextWidth = 544.dp

/** Secondary text must stay on the strong part of the scrim. */
private val CreditWidth = 472.dp
private val SynopsisInset = 12.dp

private enum class HeroAction { Library, Watched, Rate, Trailer, Shuffle }

/** Kino's version of upstream's `HeroContentSection`, with the same parameters. */
@Composable
internal fun KinoDetailsHero(
    meta: Meta,
    @Suppress("UNUSED_PARAMETER") nextEpisode: Video?,
    nextToWatch: NextToWatch?,
    onPlayClick: () -> Unit,
    isPlayEnabled: Boolean = true,
    onPlayLongPress: (() -> Unit)? = null,
    isInLibrary: Boolean,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    isMovieWatched: Boolean,
    isMovieWatchedPending: Boolean,
    onToggleMovieWatched: () -> Unit,
    ratingState: TrackingRatingState = TrackingRatingState(),
    onRateClick: () -> Unit = {},
    trailerAvailable: Boolean = false,
    onTrailerClick: () -> Unit = {},
    showRandomEpisodeButton: Boolean = false,
    episodeShuffle: EpisodeShuffleSettings = EpisodeShuffleSettings(),
    shuffleActionPending: Boolean = false,
    onRandomEpisodeClick: () -> Unit = {},
    randomEpisodeFocusRequester: FocusRequester? = null,
    hideLogoDuringTrailer: Boolean = false,
    mdbListRatings: MDBListRatings? = null,
    mdbListRatingOrder: List<String> = MDBListSettings.DEFAULT_RATING_ORDER,
    hideMetaInfoImdb: Boolean = false,
    tmdbRating: Float? = null,
    showFullReleaseDate: Boolean = true,
    isTrailerPlaying: Boolean = false,
    playButtonFocusRequester: FocusRequester? = null,
    restorePlayFocusToken: Int = 0,
    onHeroActionFocused: () -> Unit = {},
    onPlayFocusRestored: () -> Unit = {},
    onShowFullDescription: () -> Unit = {},
    onTruncationChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val type = kinoTextStyles()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val compact = screenHeight < HeroHeight || LocalDensity.current.fontScale > COMPACT_FONT_SCALE
    val playRequester = playButtonFocusRequester ?: remember { FocusRequester() }
    val synopsisRequester = remember { FocusRequester() }
    var synopsisTruncated by remember(meta.id, meta.description) { mutableStateOf(false) }

    val logoModel = remember(context, meta.logo) {
        meta.logo?.let { ImageRequest.Builder(context).data(it).crossfade(true).build() }
    }
    var logoLoadFailed by remember(meta.logo) { mutableStateOf(false) }
    val shouldShowLogo = !meta.logo.isNullOrBlank() && !logoLoadFailed

    // With the logo hidden the whole block slides down and fades; leaving the trailer snaps back.
    val hideForTrailer = isTrailerPlaying && hideLogoDuringTrailer
    val shrinkForTrailer = isTrailerPlaying && !hideLogoDuringTrailer
    val hideSlideOffset = animateDpAsState(
        targetValue = if (hideForTrailer) 140.dp else 0.dp,
        animationSpec = if (hideForTrailer) tween(600) else snap(),
        label = "kinoHeroSlide"
    )
    val logoHideAlpha = animateFloatAsState(
        targetValue = if (hideForTrailer) 0f else 1f,
        animationSpec = if (hideForTrailer) tween(NuvioMotion.tokens.durations.overlay) else snap(),
        label = "kinoHeroLogoAlpha"
    )
    val logoPadding by animateDpAsState(
        targetValue = if (shrinkForTrailer) 24.dp else 16.dp,
        animationSpec = tween(600),
        label = "kinoHeroLogoPadding"
    )
    val logoHeight by animateDpAsState(
        targetValue = when {
            shrinkForTrailer -> 60.dp
            compact -> 72.dp + 16.dp
            else -> 96.dp + 16.dp
        },
        animationSpec = tween(600),
        label = "kinoHeroLogoHeight"
    )
    val logoWidth by animateDpAsState(
        targetValue = if (shrinkForTrailer) 216.dp else 384.dp,
        animationSpec = tween(600),
        label = "kinoHeroLogoWidth"
    )
    // The lazy list measures items without a height limit. Keep Play in the viewport.
    val heroHeight by animateDpAsState(
        targetValue = if (isTrailerPlaying) screenHeight else minOf(HeroHeight, screenHeight),
        animationSpec = tween(600),
        label = "kinoHeroHeight"
    )
    val scrimAlpha = animateFloatAsState(
        targetValue = if (isTrailerPlaying) 0f else 1f,
        animationSpec = tween(NuvioMotion.tokens.durations.overlay),
        label = "kinoHeroScrim"
    )

    Box(modifier = Modifier.fillMaxWidth().height(heroHeight)) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .heroScrim(NuvioTheme.colors.Background) { scrimAlpha.value }
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .graphicsLayer { translationY = hideSlideOffset.value.toPx() }
                .animateContentSize(animationSpec = tween(600))
                .padding(
                    start = KinoSafeArea.Horizontal,
                    end = KinoSafeArea.Horizontal,
                    bottom = KinoSafeArea.Vertical
                )
        ) {
            if (shouldShowLogo) {
                AsyncImage(
                    model = logoModel,
                    contentDescription = meta.name,
                    onError = { logoLoadFailed = true },
                    modifier = Modifier
                        .height(logoHeight)
                        .width(logoWidth)
                        .padding(bottom = logoPadding)
                        .graphicsLayer { alpha = logoHideAlpha.value },
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
            } else {
                AnimatedVisibility(
                    visible = !isTrailerPlaying,
                    enter = fadeIn(tween(NuvioMotion.tokens.durations.overlay)),
                    exit = fadeOut(tween(NuvioMotion.tokens.durations.overlay))
                ) {
                    Text(
                        text = meta.name,
                        style = type.display,
                        color = KinoPalette.Bone,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = TextWidth).padding(bottom = 16.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = shrinkForTrailer,
                enter = fadeIn(tween(600)),
                exit = fadeOut(tween(300))
            ) {
                Text(
                    text = stringResource(R.string.hero_press_back_trailer),
                    style = type.caption,
                    color = KinoPalette.Bone
                )
            }

            AnimatedVisibility(
                visible = !isTrailerPlaying,
                enter = EnterTransition.None,
                exit = ExitTransition.None
            ) {
                val contentAlpha = transition.animateFloat(
                    transitionSpec = { tween(NuvioMotion.tokens.durations.overlay) },
                    label = "kinoHeroContentAlpha"
                ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = contentAlpha.value
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                ) {
                    // Weighted, so whatever happens above, the actions keep their room.
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        HeroMeta(
                            meta = meta,
                            hideImdbRating = hideMetaInfoImdb,
                            showFullReleaseDate = showFullReleaseDate,
                            tmdbRating = tmdbRating,
                            style = type.meta
                        )
                        HeroCredits(meta = meta, style = type.caption)
                        if (mdbListRatings?.isEmpty() == false) {
                            MDBListRatingsRow(
                                ratings = mdbListRatings,
                                order = mdbListRatingOrder,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        meta.description?.takeIf { it.isNotBlank() }?.let { description ->
                            HeroSynopsis(
                                description = description,
                                maxLines = if (compact) 2 else 3,
                                truncated = synopsisTruncated,
                                onTruncated = { synopsisTruncated = it },
                                focusRequester = synopsisRequester,
                                downFocusRequester = playRequester,
                                onFocused = onHeroActionFocused,
                                onClick = onShowFullDescription
                            )
                            LaunchedEffect(synopsisTruncated) { onTruncationChanged(synopsisTruncated) }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    HeroActions(
                        meta = meta,
                        nextToWatch = nextToWatch,
                        onPlayClick = onPlayClick,
                        isPlayEnabled = isPlayEnabled,
                        onPlayLongPress = onPlayLongPress,
                        isInLibrary = isInLibrary,
                        onToggleLibrary = onToggleLibrary,
                        onLibraryLongPress = onLibraryLongPress,
                        isMovieWatched = isMovieWatched,
                        isMovieWatchedPending = isMovieWatchedPending,
                        onToggleMovieWatched = onToggleMovieWatched,
                        ratingState = ratingState,
                        onRateClick = onRateClick,
                        trailerAvailable = trailerAvailable,
                        onTrailerClick = onTrailerClick,
                        showRandomEpisodeButton = showRandomEpisodeButton,
                        episodeShuffle = episodeShuffle,
                        shuffleActionPending = shuffleActionPending,
                        onRandomEpisodeClick = onRandomEpisodeClick,
                        randomEpisodeFocusRequester = randomEpisodeFocusRequester,
                        playRequester = playRequester,
                        upRequester = if (synopsisTruncated) synopsisRequester else FocusRequester.Cancel,
                        restorePlayFocusToken = restorePlayFocusToken,
                        onHeroActionFocused = onHeroActionFocused,
                        onPlayFocusRestored = onPlayFocusRestored
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActions(
    meta: Meta,
    nextToWatch: NextToWatch?,
    onPlayClick: () -> Unit,
    isPlayEnabled: Boolean,
    onPlayLongPress: (() -> Unit)?,
    isInLibrary: Boolean,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    isMovieWatched: Boolean,
    isMovieWatchedPending: Boolean,
    onToggleMovieWatched: () -> Unit,
    ratingState: TrackingRatingState,
    onRateClick: () -> Unit,
    trailerAvailable: Boolean,
    onTrailerClick: () -> Unit,
    showRandomEpisodeButton: Boolean,
    episodeShuffle: EpisodeShuffleSettings,
    shuffleActionPending: Boolean,
    onRandomEpisodeClick: () -> Unit,
    randomEpisodeFocusRequester: FocusRequester?,
    playRequester: FocusRequester,
    upRequester: FocusRequester,
    restorePlayFocusToken: Int,
    onHeroActionFocused: () -> Unit,
    onPlayFocusRestored: () -> Unit
) {
    var focusedAction by remember { mutableStateOf<HeroAction?>(null) }
    fun focusChange(action: HeroAction): (Boolean) -> Unit = { focused ->
        if (focused) {
            focusedAction = action
            onHeroActionFocused()
        } else if (focusedAction == action) {
            focusedAction = null
        }
    }
    val canToggleWatched = remember(meta) {
        meta.isWatchedAsOneItem() || meta.isSeriesWithWatchableEpisodes()
    }
    val libraryName = stringResource(
        if (isInLibrary) R.string.hero_remove_from_library else R.string.hero_add_to_library
    )
    val watchedName = stringResource(
        if (isMovieWatched) R.string.hero_mark_unwatched else R.string.hero_mark_watched
    )
    val rating = ratingState.rating
    val rateName = if (rating != null) {
        "${stringResource(R.string.rating_your_rating)}, ${stringResource(R.string.rating_value, formatRating(rating))}"
    } else {
        stringResource(R.string.rating_rate)
    }
    val trailerName = stringResource(R.string.hero_play_trailer)
    val shuffleName = stringResource(
        if (episodeShuffle.enabled) R.string.shuffle_stop else R.string.random_episode_title
    )
    val resume = nextToWatch?.takeIf { it.isResume }?.watchProgress?.progressPercentage?.takeIf { it > 0f }
    val up = Modifier.focusProperties { this.up = upRequester }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.kinoRowFocus(entry = playRequester).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KinoPlayButton(
                text = if (isPlayEnabled) nextToWatch?.displayText else stringResource(R.string.playback_unavailable),
                enabled = isPlayEnabled,
                onClick = onPlayClick,
                modifier = up,
                onLongPress = onPlayLongPress,
                focusRequester = playRequester,
                restoreFocusToken = restorePlayFocusToken,
                onFocusRestored = {
                    onHeroActionFocused()
                    onPlayFocusRestored()
                },
                progress = resume?.takeIf { isPlayEnabled }
            )

            val libraryPress = rememberKinoPress(
                enabled = true,
                onClick = onToggleLibrary,
                onLongPress = onLibraryLongPress
            )
            KinoIconButton(
                icon = if (isInLibrary) {
                    rememberVectorPainter(Icons.Default.Bookmark)
                } else {
                    rememberRawSvgPainter(R.raw.library_add_plus)
                },
                name = libraryName,
                onClick = libraryPress.onClick,
                selected = isInLibrary,
                modifier = up.then(libraryPress.modifier),
                onFocusChanged = focusChange(HeroAction.Library)
            )

            if (canToggleWatched) {
                KinoIconButton(
                    icon = rememberVectorPainter(
                        if (isMovieWatched) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    ),
                    name = watchedName,
                    onClick = onToggleMovieWatched,
                    enabled = !isMovieWatchedPending,
                    selected = isMovieWatched,
                    modifier = up.semantics {
                        role = Role.Checkbox
                        toggleableState = ToggleableState(isMovieWatched)
                    },
                    onFocusChanged = focusChange(HeroAction.Watched)
                )
            }

            if (ratingState.isAvailable) {
                KinoIconButton(
                    icon = rememberVectorPainter(
                        if (rating != null) Icons.Rounded.Star else Icons.Rounded.StarOutline
                    ),
                    name = rateName,
                    onClick = onRateClick,
                    selected = rating != null,
                    // The number already says it is rated.
                    mark = KinoIconMark.None,
                    value = rating?.let(::formatRating),
                    modifier = up,
                    onFocusChanged = focusChange(HeroAction.Rate)
                )
            }

            if (trailerAvailable) {
                KinoIconButton(
                    icon = rememberRawSvgPainter(R.raw.trailer_play_button),
                    name = trailerName,
                    onClick = onTrailerClick,
                    modifier = up,
                    onFocusChanged = focusChange(HeroAction.Trailer)
                )
            }

            if (showRandomEpisodeButton) {
                KinoIconButton(
                    icon = rememberVectorPainter(
                        if (episodeShuffle.enabled) Icons.Default.Stop else Icons.Default.Shuffle
                    ),
                    name = shuffleName,
                    onClick = { if (!shuffleActionPending) onRandomEpisodeClick() },
                    modifier = up.then(
                        if (randomEpisodeFocusRequester != null) {
                            Modifier.focusRequester(randomEpisodeFocusRequester)
                        } else {
                            Modifier
                        }
                    ),
                    onFocusChanged = focusChange(HeroAction.Shuffle)
                )
            }
        }

        KinoActionName(
            name = when (focusedAction) {
                HeroAction.Library -> libraryName
                HeroAction.Watched -> watchedName
                HeroAction.Rate -> rateName
                HeroAction.Trailer -> trailerName
                HeroAction.Shuffle -> shuffleName
                null -> null
            },
            modifier = Modifier.weight(1f).padding(start = 16.dp)
        )
    }
}

/** Kino's version of upstream's `PlayButton`: same parameters, plus the resume line. */
@Composable
internal fun KinoPlayButton(
    text: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    restoreFocusToken: Int = 0,
    onFocusRestored: () -> Unit = {},
    progress: Float? = null
) {
    val fallbackLabel = stringResource(R.string.hero_play)
    LaunchedEffect(restoreFocusToken) {
        if (restoreFocusToken > 0 && focusRequester != null) focusRequester.requestFocusAfterFrames()
    }
    val press = rememberKinoPress(enabled = enabled, onClick = onClick, onLongPress = onLongPress)
    KinoButton(
        text = text,
        icon = rememberRawSvgPainter(R.raw.ic_player_play),
        onClick = press.onClick,
        primary = true,
        enabled = enabled,
        minWidth = 140.dp,
        progress = progress?.let { value -> { value } },
        onFocusChanged = { if (it) onFocusRestored() },
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(press.modifier)
            .focusProperties { up = FocusRequester.Cancel }
            .then(
                if (text == null) Modifier.semantics { contentDescription = fallbackLabel } else Modifier
            )
    )
}

@Composable
private fun HeroSynopsis(
    description: String,
    maxLines: Int,
    truncated: Boolean,
    onTruncated: (Boolean) -> Unit,
    focusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val type = kinoTextStyles()
    val readMore = stringResource(R.string.hero_synopsis_read_more)
    var focused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .padding(top = 8.dp)
            .offset(x = -SynopsisInset)
            .width(TextWidth + SynopsisInset * 2)
            .then(
                if (truncated) {
                    Modifier
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            focused = it.isFocused
                            if (it.isFocused) onFocused()
                        }
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = downFocusRequester
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick
                        )
                        .semantics { contentDescription = readMore }
                        .then(
                            if (focused) {
                                Modifier.border(KinoRingWidth, KinoPalette.Bone, KinoShape.Control)
                            } else {
                                Modifier
                            }
                        )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = SynopsisInset, vertical = 6.dp)
    ) {
        Text(
            text = description,
            style = type.body.copy(textDirection = description.contentTextDirection()),
            color = KinoPalette.Bone,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { onTruncated(it.hasVisualOverflow) },
            modifier = Modifier.fillMaxWidth()
        )
        if (truncated) {
            Text(
                text = readMore,
                style = type.caption,
                color = if (focused) KinoPalette.Ink else KinoPalette.Bone,
                maxLines = 1,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .offset(x = if (focused) 0.dp else (-8).dp)
                    .background(if (focused) KinoPalette.Bone else Color.Transparent, KinoShape.Badge)
                    .padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun HeroCredits(meta: Meta, style: TextStyle) {
    val isSeries = remember(meta.apiType) {
        meta.apiType.equals("series", ignoreCase = true) || meta.apiType.equals("tv", ignoreCase = true)
    }
    val director = remember(meta.director) { meta.director.joinToString(", ").takeIf { it.isNotBlank() } }
    val writer = remember(meta.writer) { meta.writer.joinToString(", ").takeIf { it.isNotBlank() } }
    val line = when {
        director != null -> stringResource(if (isSeries) R.string.hero_creator else R.string.hero_director, director)
        writer != null -> stringResource(R.string.hero_writer, writer)
        else -> return
    }
    Text(
        text = line,
        style = style.copy(textDirection = line.contentTextDirection()),
        color = KinoPalette.TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 10.dp).width(CreditWidth)
    )
}

/** Two lines: when, how long, what and how good, then ratings board, status, country, language. */
@Composable
private fun HeroMeta(
    meta: Meta,
    hideImdbRating: Boolean,
    showFullReleaseDate: Boolean,
    tmdbRating: Float?,
    style: TextStyle
) {
    val context = LocalContext.current
    val genres = remember(meta.genres) {
        meta.genres.take(MAX_VISIBLE_GENRES)
            .joinToString(", ") { localizedGenreLabel(context, it) }
            .takeIf { it.isNotBlank() }
    }
    val runtime = remember(meta.runtime) { meta.runtime?.let(::formatRuntime)?.takeIf { it.isNotBlank() } }
    val release = remember(meta.releaseInfo, meta.released, meta.type, showFullReleaseDate) {
        val fullDate = if (showFullReleaseDate && meta.type == ContentType.MOVIE) {
            meta.released?.let(::formatFullDate)
        } else {
            null
        }
        fullDate ?: meta.releaseInfo?.trim()?.takeIf { it.isNotBlank() }
    }
    val imdbRating = if (hideImdbRating) null else meta.imdbRating
    val ageRating = meta.ageRating?.trim()?.takeIf { it.isNotBlank() }
    val status = statusLabel(meta)
    val country = remember(meta.country) {
        meta.country?.trim()?.takeIf { it.isNotBlank() }?.let(::normalizeCountryLabel)
    }
    val language = meta.language?.trim()?.takeIf { it.isNotBlank() }
        // Codes read as codes; a full name keeps its own case.
        ?.let { if (it.length <= 3) it.uppercase() else it }

    if (release != null || runtime != null || genres != null || imdbRating != null || tmdbRating != null) {
        Row(
            modifier = Modifier.widthIn(max = TextWidth).heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            release?.let { MetaText(it, style) }
            runtime?.let { MetaText(it, style) }
            genres?.let { MetaText(it, style, Modifier.weight(1f, fill = false)) }
            imdbRating?.let { value ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ImdbRatingSourceLabel(
                        logoModifier = Modifier.size(28.dp),
                        textStyle = style,
                        textColor = KinoPalette.Bone
                    )
                    MetaText(remember(value) { String.format(Locale.getDefault(), "%.1f", value) }, style)
                }
            }
            tmdbRating?.let { value ->
                val model = remember(context) {
                    ImageRequest.Builder(context).data(R.raw.mdblist_tmdb).build()
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        contentScale = ContentScale.Fit
                    )
                    MetaText(remember(value) { (value * 10).toInt().toString() }, style)
                }
            }
        }
    }

    if (ageRating != null || status != null || country != null || language != null) {
        Row(
            modifier = Modifier.padding(top = 6.dp).widthIn(max = TextWidth).heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ageRating?.let { MetaBadge(it) }
            status?.let { MetaText(it, style) }
            country?.let { MetaText(it, style, Modifier.weight(1f, fill = false)) }
            language?.let { MetaText(it, style) }
        }
    }
}

@Composable
private fun MetaText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = style,
        color = KinoPalette.Bone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun MetaBadge(text: String) {
    Text(
        text = text,
        style = kinoTextStyles().caption,
        color = KinoPalette.Bone,
        maxLines = 1,
        modifier = Modifier
            .border(1.dp, KinoPalette.Bone.copy(alpha = 0.6f), KinoShape.Badge)
            .padding(horizontal = 8.dp, vertical = 1.dp)
    )
}

@Composable
private fun statusLabel(meta: Meta): String? {
    val raw = meta.status?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    val id = when (raw.lowercase()) {
        "ended" -> if (isSeries) R.string.series_status_ended else R.string.movie_status_ended
        "continuing", "returning series" ->
            if (isSeries) R.string.series_status_continuing else R.string.movie_status_continuing
        "current" -> if (isSeries) R.string.series_status_current else R.string.movie_status_current
        "cancelled", "canceled" ->
            if (isSeries) R.string.series_status_cancelled else R.string.movie_status_cancelled
        "released" -> if (isSeries) R.string.series_status_released else R.string.movie_status_released
        "planned" -> if (isSeries) R.string.series_status_planned else R.string.movie_status_planned
        "rumored" -> if (isSeries) R.string.series_status_rumored else R.string.movie_status_rumored
        "in production" ->
            if (isSeries) R.string.series_status_in_production else R.string.movie_status_in_production
        "post production" ->
            if (isSeries) R.string.series_status_post_production else R.string.movie_status_post_production
        else -> return raw
    }
    return stringResource(id)
}

private const val SCRIM_TAIL_STEPS = 16

/**
 * Darkens the backdrop behind the text enough for a pure white image. Static: only [alpha] moves.
 * It fades out below the hero in thin steps, so no edge shows while the page scrolls.
 */
private fun Modifier.heroScrim(color: Color, alpha: () -> Float): Modifier = drawWithCache {
    val width = size.width
    val clear = color.copy(alpha = 0f)
    val stops = arrayOf(
        0f to color.copy(alpha = 0.74f),
        520f / 960f to color.copy(alpha = 0.74f),
        608f / 960f to color.copy(alpha = 0.62f),
        860f / 960f to clear
    )
    val side = if (layoutDirection == LayoutDirection.Rtl) {
        Brush.horizontalGradient(*stops, startX = width, endX = 0f)
    } else {
        Brush.horizontalGradient(*stops, startX = 0f, endX = width)
    }
    val bottomTop = size.height - 140.dp.toPx()
    val foot = Brush.verticalGradient(
        0f to clear,
        1f to color.copy(alpha = 0.78f),
        startY = bottomTop,
        endY = size.height - 90.dp.toPx()
    )
    val step = 6.dp.toPx()
    onDrawBehind {
        val strength = alpha()
        if (strength <= 0f) return@onDrawBehind
        drawRect(side, alpha = strength)
        drawRect(
            foot,
            topLeft = Offset(0f, bottomTop),
            size = Size(width, size.height - bottomTop),
            alpha = strength
        )
        repeat(SCRIM_TAIL_STEPS) { index ->
            val fade = strength * (1f - (index + 1f) / (SCRIM_TAIL_STEPS + 1f))
            val strip = Offset(0f, size.height + step * index)
            drawRect(side, topLeft = strip, size = Size(width, step), alpha = fade)
            drawRect(foot, topLeft = strip, size = Size(width, step), alpha = fade)
        }
    }
}

private fun formatFullDate(released: String): String? {
    val date = runCatching { OffsetDateTime.parse(released).toLocalDate() }.getOrNull() ?: return null
    val locale = Locale.getDefault()
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMMy")
    val instant = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
    return SimpleDateFormat(pattern, locale).format(Date(instant.toEpochMilli()))
}

private fun normalizeCountryLabel(raw: String): String {
    val displayLocale = Locale.getDefault()
    return raw.split(",").joinToString(", ") { part ->
        val code = part.trim()
        if (code.matches(Regex("[A-Za-z]{2}"))) {
            Locale("", code).getDisplayCountry(displayLocale).takeIf { it.isNotBlank() } ?: code
        } else {
            code
        }
    }
}

/** Null when the runtime is zero: TMDB sends 0 for a length it does not know. */
private fun formatRuntime(runtime: String): String? {
    val trimmed = runtime.trim()
    if (trimmed.contains('h') || trimmed.contains('m')) {
        val hours = Regex("(\\d+)\\s*h").find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val minutes = Regex("(\\d+)\\s*m").find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        formatRuntimeMinutes(hours * 60 + minutes)?.let { return it }
    }
    if (trimmed.contains(':')) {
        val parts = trimmed.split(':')
        val hours = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0
        formatRuntimeMinutes(hours * 60 + minutes)?.let { return it }
    }
    val minutes = trimmed.filter { it.isDigit() }.toIntOrNull() ?: return runtime
    return formatRuntimeMinutes(minutes)
}
