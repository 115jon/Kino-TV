@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.kino

import android.text.format.DateFormat
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.local.InternalPlayerEngine
import com.nuvio.tv.domain.model.StreamBadge
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.party.ConfirmDialog
import com.nuvio.tv.ui.screens.player.PlaybackIssueReportStatus
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import com.nuvio.tv.ui.screens.player.PlayerBadges
import com.nuvio.tv.ui.screens.player.PlayerChapter
import com.nuvio.tv.ui.screens.player.PlayerEvent
import com.nuvio.tv.ui.screens.player.PlayerUiState
import com.nuvio.tv.ui.screens.player.PlayerViewModel
import com.nuvio.tv.ui.screens.player.PostPlayMode
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import java.util.Date
import kotlin.math.ceil
import kotlinx.coroutines.delay

private val SubtitleGap = 8.dp

private val TopScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.80f),
    0.60f to Color.Black.copy(alpha = 0.64f),
    0.80f to Color.Black.copy(alpha = 0.30f),
    1f to Color.Transparent
)

private val BottomScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.33f to Color.Black.copy(alpha = 0.62f),
    1f to Color.Black.copy(alpha = 0.86f)
)

/** Kino's version of upstream's `PlayerControlsOverlay`: the same parameters after [focusMemory]. */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun KinoPlayerControlsOverlay(
    focusMemory: KinoPlayerFocusMemory,
    uiState: PlayerUiState,
    playerBadges: List<StreamBadge>,
    viewModel: PlayerViewModel,
    playPauseFocusRequester: FocusRequester,
    progressBarFocusRequester: FocusRequester,
    streamInfoFocusRequester: FocusRequester,
    progressBarUpFocusRequester: FocusRequester? = null,
    onPlayPause: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onShowChaptersPanel: () -> Unit,
    onShowEpisodesPanel: () -> Unit,
    onShowSourcesPanel: () -> Unit,
    onShowPartyPanel: (() -> Unit)?,
    partyActive: Boolean,
    onShowAudioDialog: () -> Unit,
    onShowSubtitleDialog: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onShowDiscTitles: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onSwitchPlayerEngine: () -> Unit,
    onReportPlaybackIssue: () -> Unit,
    onToggleMoreActions: () -> Unit,
    onOpenInExternalPlayer: (() -> Unit)?,
    onShowStreamInfo: () -> Unit,
    onResetHideTimer: () -> Unit,
    onHideControls: () -> Unit,
    onBack: () -> Unit,
    reportCodeVisible: Boolean,
    skipButtonVisible: Boolean = false,
    subtitleReportingActive: Boolean = true,
    onSubtitleClearanceChanged: (Float) -> Unit = {},
    onSubtitleTitleBoundsChanged: (Float, Float) -> Unit = { _, _ -> }
) {
    // Held as a state and read where it is drawn, so a tick never recomposes the buttons.
    val timeline = viewModel.playbackTimeline.collectAsState()
    KinoPlayerControls(
        uiState = uiState,
        timeline = { timeline.value },
        focusMemory = focusMemory,
        playerBadges = playerBadges,
        playPauseFocusRequester = playPauseFocusRequester,
        progressBarFocusRequester = progressBarFocusRequester,
        streamInfoFocusRequester = streamInfoFocusRequester,
        progressBarUpFocusRequester = progressBarUpFocusRequester,
        onPlayPause = onPlayPause,
        onPlayNextEpisode = onPlayNextEpisode,
        onSeekPreview = { viewModel.onEvent(PlayerEvent.OnPreviewSeekBy(it)) },
        onSeekCommit = { viewModel.onEvent(PlayerEvent.OnCommitPreviewSeek) },
        onShowChaptersPanel = onShowChaptersPanel,
        onShowEpisodesPanel = onShowEpisodesPanel,
        onShowSourcesPanel = onShowSourcesPanel,
        onShowPartyPanel = onShowPartyPanel,
        partyActive = partyActive,
        onShowAudioDialog = onShowAudioDialog,
        onShowSubtitleDialog = onShowSubtitleDialog,
        onToggleSubtitles = onToggleSubtitles,
        onShowSpeedDialog = onShowSpeedDialog,
        onShowDiscTitles = onShowDiscTitles,
        onToggleAspectRatio = onToggleAspectRatio,
        onSwitchPlayerEngine = onSwitchPlayerEngine,
        onReportPlaybackIssue = onReportPlaybackIssue,
        onToggleMoreActions = onToggleMoreActions,
        onOpenInExternalPlayer = onOpenInExternalPlayer,
        onShowStreamInfo = onShowStreamInfo,
        onResetHideTimer = onResetHideTimer,
        onHideControls = onHideControls,
        reportCodeVisible = reportCodeVisible,
        active = subtitleReportingActive,
        onSubtitleClearanceChanged = onSubtitleClearanceChanged,
        onSubtitleTitleBoundsChanged = onSubtitleTitleBoundsChanged
    )
}

/**
 * Title at the top, seek row and one row of buttons at the bottom. [active] is false while the
 * controls fade out; they must not move focus or report their size then.
 */
@Composable
internal fun KinoPlayerControls(
    uiState: PlayerUiState,
    timeline: () -> PlaybackTimelineState,
    focusMemory: KinoPlayerFocusMemory,
    playerBadges: List<StreamBadge>,
    playPauseFocusRequester: FocusRequester,
    progressBarFocusRequester: FocusRequester,
    streamInfoFocusRequester: FocusRequester,
    progressBarUpFocusRequester: FocusRequester?,
    onPlayPause: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    onShowChaptersPanel: () -> Unit,
    onShowEpisodesPanel: () -> Unit,
    onShowSourcesPanel: () -> Unit,
    onShowPartyPanel: (() -> Unit)?,
    partyActive: Boolean,
    onShowAudioDialog: () -> Unit,
    onShowSubtitleDialog: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onShowDiscTitles: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onSwitchPlayerEngine: () -> Unit,
    onReportPlaybackIssue: () -> Unit,
    onToggleMoreActions: () -> Unit,
    onOpenInExternalPlayer: (() -> Unit)?,
    onShowStreamInfo: () -> Unit,
    onResetHideTimer: () -> Unit,
    onHideControls: () -> Unit,
    reportCodeVisible: Boolean,
    active: Boolean = true,
    onSubtitleClearanceChanged: (Float) -> Unit = {},
    onSubtitleTitleBoundsChanged: (Float, Float) -> Unit = { _, _ -> }
) {
    val isLive = uiState.isLive
    var confirmEngineSwitch by remember { mutableStateOf(false) }
    ReportClearance(
        active = active,
        onClearance = onSubtitleClearanceChanged,
        onTitleBounds = onSubtitleTitleBoundsChanged
    ) { reportModifier ->
        Box(modifier = Modifier.fillMaxSize()) {
            Spacer(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(KinoPlayerMetrics.TopScrimHeight)
                    .background(TopScrim)
            )
            Spacer(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(KinoPlayerMetrics.BottomScrimHeight)
                    .background(BottomScrim)
            )

            PlayerTitle(
                uiState = uiState,
                badges = playerBadges,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = KinoSafeArea.Horizontal, vertical = KinoSafeArea.Vertical)
                    // The party pill sits in the top centre.
                    .widthIn(max = if (partyActive) 300.dp else 600.dp)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(reportModifier)
                    .padding(horizontal = KinoSafeArea.Horizontal)
                    .padding(bottom = KinoSafeArea.Vertical),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLive) {
                    // Absolute, like the button row: transport never mirrors.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        KinoLiveRow(timeline = timeline, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    KinoSeekBlock(
                        timeline = timeline,
                        chapters = uiState.chapters,
                        showChapterTitle = uiState.showChapterTitle,
                        focusRequester = progressBarFocusRequester,
                        upFocusRequester = progressBarUpFocusRequester,
                        onUpKey = onHideControls,
                        onDownKey = { focusMemory.returnToRow(playPauseFocusRequester) },
                        onClick = onPlayPause,
                        onFocused = onResetHideTimer,
                        onSeekPreview = onSeekPreview,
                        onSeekCommit = onSeekCommit
                    )
                }

                PlayerButtonRow(
                    actions = playerActions(
                        uiState = uiState,
                        onPlayPause = onPlayPause,
                        onPlayNextEpisode = onPlayNextEpisode,
                        onShowChaptersPanel = onShowChaptersPanel,
                        onShowEpisodesPanel = onShowEpisodesPanel,
                        onShowSourcesPanel = onShowSourcesPanel,
                        onShowPartyPanel = onShowPartyPanel,
                        partyActive = partyActive,
                        onShowAudioDialog = onShowAudioDialog,
                        onShowSubtitleDialog = onShowSubtitleDialog,
                        onToggleSubtitles = onToggleSubtitles,
                        onShowSpeedDialog = onShowSpeedDialog,
                        onShowDiscTitles = onShowDiscTitles,
                        onToggleAspectRatio = onToggleAspectRatio,
                        onSwitchPlayerEngine = { confirmEngineSwitch = true },
                        onReportPlaybackIssue = onReportPlaybackIssue,
                        onToggleMoreActions = onToggleMoreActions,
                        onOpenInExternalPlayer = onOpenInExternalPlayer,
                        onShowStreamInfo = onShowStreamInfo
                    ),
                    secondPage = uiState.showMoreDialog,
                    active = active,
                    focusMemory = focusMemory,
                    playPauseFocusRequester = playPauseFocusRequester,
                    streamInfoFocusRequester = streamInfoFocusRequester,
                    upFocusRequester = if (isLive) progressBarUpFocusRequester else progressBarFocusRequester,
                    reportCode = uiState.playbackIssueReportId?.takeIf { reportCodeVisible && it.isNotBlank() },
                    onDownKey = onHideControls,
                    onFocused = onResetHideTimer
                )
            }
        }
    }

    if (confirmEngineSwitch) {
        val target = stringResource(
            if (uiState.internalPlayerEngine == InternalPlayerEngine.MVP_PLAYER) {
                R.string.playback_engine_exoplayer
            } else {
                R.string.playback_engine_mvplayer
            }
        )
        ConfirmDialog(
            title = stringResource(R.string.player_engine_switch_title, target),
            message = stringResource(R.string.player_engine_switch_message),
            confirmLabel = stringResource(R.string.action_switch),
            onConfirm = {
                confirmEngineSwitch = false
                onSwitchPlayerEngine()
            },
            onDismiss = { confirmEngineSwitch = false }
        )
    }
}

/**
 * Tells the player how far subtitles must lift. The title is at the top now, so there is only one
 * height: the top of the seek block.
 */
@Composable
private fun ReportClearance(
    active: Boolean,
    onClearance: (Float) -> Unit,
    onTitleBounds: (Float, Float) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val gapPx = with(LocalDensity.current) { SubtitleGap.toPx() }
    val latestClearance by rememberUpdatedState(onClearance)
    val latestTitleBounds by rememberUpdatedState(onTitleBounds)
    var clearancePx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, clearancePx) {
        if (active && clearancePx > 0f) {
            latestClearance(clearancePx)
            latestTitleBounds(clearancePx, 0f)
        }
    }
    content(
        Modifier.onGloballyPositioned { coordinates ->
            val rootHeight = coordinates.findRootCoordinates().size.height
            if (rootHeight > 0) {
                clearancePx = (rootHeight - coordinates.boundsInRoot().top + gapPx).coerceAtLeast(0f)
            }
        }
    )
}

@Composable
private fun PlayerTitle(uiState: PlayerUiState, badges: List<StreamBadge>, modifier: Modifier) {
    val type = kinoTextStyles()
    val season = uiState.currentSeason
    val episode = uiState.currentEpisode
    val isEpisode = season != null && episode != null
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (isEpisode) uiState.contentName ?: uiState.title else uiState.title,
            style = type.title,
            color = KinoPalette.Bone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (season != null && episode != null) {
            val code = stringResource(R.string.season_episode_format, season, episode)
            val title = uiState.currentEpisodeTitle
                ?.takeIf { it.isNotBlank() }
                ?.localizeEpisodeTitle(LocalContext.current)
            Text(
                // Isolated, or a right-to-left title would turn "S2 E5" around.
                text = if (title != null) "\u2066$code\u2069 • $title" else code,
                style = type.bodyLarge.copy(textDirection = (title ?: code).contentTextDirection()),
                color = KinoPalette.Bone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val year = uiState.releaseYear?.takeIf { it.isNotBlank() }
        if (year != null || badges.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                year?.let { Text(text = it, style = type.caption, color = KinoPalette.Bone, maxLines = 1) }
                if (badges.isNotEmpty()) {
                    PlayerBadges(badges = badges, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }
    }
}

private class PlayerButton(
    val action: KinoPlayerAction,
    val name: String,
    val icon: Painter,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val enabled: Boolean = true,
    val mark: KinoIconMark = KinoIconMark.None
)

/** The buttons that apply right now: the first page, or the second when "more" is open. */
@Composable
private fun playerActions(
    uiState: PlayerUiState,
    onPlayPause: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onShowChaptersPanel: () -> Unit,
    onShowEpisodesPanel: () -> Unit,
    onShowSourcesPanel: () -> Unit,
    onShowPartyPanel: (() -> Unit)?,
    partyActive: Boolean,
    onShowAudioDialog: () -> Unit,
    onShowSubtitleDialog: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onShowDiscTitles: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onSwitchPlayerEngine: () -> Unit,
    onReportPlaybackIssue: () -> Unit,
    onToggleMoreActions: () -> Unit,
    onOpenInExternalPlayer: (() -> Unit)?,
    onShowStreamInfo: () -> Unit
): List<PlayerButton> {
    val actions = mutableListOf<PlayerButton>()
    val canPause = uiState.isPlaying || uiState.isExoBufferingWithPlayIntent
    actions += PlayerButton(
        action = KinoPlayerAction.PlayPause,
        name = stringResource(if (canPause) R.string.cd_pause else R.string.cd_play),
        // Both are loaded up front, so pausing does not blank the icon while the other one loads.
        icon = rememberRawSvgPainter(R.raw.ic_player_pause).let { pause ->
            val play = rememberRawSvgPainter(R.raw.ic_player_play)
            if (canPause) pause else play
        },
        onClick = onPlayPause
    )
    if (uiState.showMoreDialog) {
        actions += PlayerButton(
            action = KinoPlayerAction.Speed,
            name = stringResource(R.string.cd_playback_speed),
            icon = rememberVectorPainter(Icons.Default.Speed),
            onClick = onShowSpeedDialog
        )
        actions += PlayerButton(
            action = KinoPlayerAction.AspectRatio,
            name = stringResource(R.string.cd_aspect_ratio),
            icon = rememberRawSvgPainter(R.raw.ic_player_aspect_ratio),
            onClick = onToggleAspectRatio
        )
        actions += PlayerButton(
            action = KinoPlayerAction.SwitchEngine,
            name = stringResource(R.string.cd_switch_player_engine),
            icon = rememberVectorPainter(Icons.Default.SwapHoriz),
            onClick = onSwitchPlayerEngine
        )
        if (onOpenInExternalPlayer != null) {
            actions += PlayerButton(
                action = KinoPlayerAction.OpenExternally,
                name = stringResource(R.string.cd_open_external_player),
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.OpenInNew),
                onClick = onOpenInExternalPlayer
            )
        }
        actions += PlayerButton(
            action = KinoPlayerAction.StreamInfo,
            name = stringResource(R.string.cd_stream_info),
            icon = rememberVectorPainter(Icons.Default.Info),
            onClick = onShowStreamInfo
        )
        if (uiState.playbackIssueReportsEnabled) {
            actions += PlayerButton(
                action = KinoPlayerAction.Report,
                name = stringResource(R.string.player_report_issue),
                icon = rememberVectorPainter(Icons.Default.BugReport),
                onClick = onReportPlaybackIssue,
                enabled = uiState.playbackIssueReportStatus != PlaybackIssueReportStatus.Sending &&
                    uiState.playbackIssueReportStatus != PlaybackIssueReportStatus.Sent
            )
        }
        actions += PlayerButton(
            action = KinoPlayerAction.CloseMore,
            name = stringResource(R.string.cd_close_more_actions),
            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowLeft),
            onClick = onToggleMoreActions
        )
        return actions
    }

    val showNextEpisode = uiState.nextEpisode?.hasAired == true &&
        (uiState.postPlayMode as? PostPlayMode.AutoPlay)?.let { !it.searching && it.countdownSec == null } != false
    if (showNextEpisode) {
        actions += PlayerButton(
            action = KinoPlayerAction.NextEpisode,
            name = stringResource(R.string.next_episode_label),
            icon = rememberVectorPainter(Icons.Default.SkipNext),
            onClick = onPlayNextEpisode
        )
    }
    if (uiState.subtitleTracks.isNotEmpty() || uiState.addonSubtitles.isNotEmpty()) {
        val subtitlesOn = uiState.selectedSubtitleTrackIndex >= 0 || uiState.selectedAddonSubtitle != null
        actions += PlayerButton(
            action = KinoPlayerAction.Subtitles,
            name = stringResource(R.string.cd_subtitles),
            icon = if (subtitlesOn) {
                rememberVectorPainter(Icons.Default.ClosedCaption)
            } else {
                rememberRawSvgPainter(R.raw.ic_player_subtitles)
            },
            onClick = onShowSubtitleDialog,
            onLongClick = onToggleSubtitles
        )
    }
    if (uiState.audioTracks.isNotEmpty()) {
        actions += PlayerButton(
            action = KinoPlayerAction.Audio,
            name = stringResource(R.string.cd_audio_tracks),
            icon = rememberRawSvgPainter(R.raw.ic_player_audio_filled),
            onClick = onShowAudioDialog
        )
    }
    if (uiState.chapters.isNotEmpty() && !uiState.isLive) {
        actions += PlayerButton(
            action = KinoPlayerAction.Chapters,
            name = stringResource(R.string.player_chapters),
            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Toc),
            onClick = onShowChaptersPanel
        )
    }
    actions += PlayerButton(
        action = KinoPlayerAction.Sources,
        name = stringResource(R.string.cd_sources),
        icon = rememberRawSvgPainter(R.raw.ic_player_source),
        onClick = onShowSourcesPanel
    )
    if (uiState.discTitles.size > 1 && uiState.internalPlayerEngine != InternalPlayerEngine.MVP_PLAYER) {
        actions += PlayerButton(
            action = KinoPlayerAction.DiscTitles,
            name = stringResource(R.string.player_disc_titles),
            icon = rememberVectorPainter(Icons.Default.Album),
            onClick = onShowDiscTitles
        )
    }
    if (uiState.currentSeason != null && uiState.currentEpisode != null) {
        actions += PlayerButton(
            action = KinoPlayerAction.Episodes,
            name = stringResource(R.string.cd_episodes),
            icon = rememberRawSvgPainter(R.raw.ic_player_episodes),
            onClick = onShowEpisodesPanel
        )
    }
    if (onShowPartyPanel != null) {
        actions += PlayerButton(
            action = KinoPlayerAction.Party,
            name = stringResource(R.string.party_title),
            icon = rememberVectorPainter(Icons.Rounded.Groups),
            onClick = onShowPartyPanel,
            mark = if (partyActive) KinoIconMark.Active else KinoIconMark.None
        )
    }
    actions += PlayerButton(
        action = KinoPlayerAction.More,
        name = stringResource(R.string.cd_more_actions),
        icon = rememberVectorPainter(Icons.AutoMirrored.Filled.KeyboardArrowRight),
        onClick = onToggleMoreActions
    )
    return actions
}

@Composable
private fun PlayerButtonRow(
    actions: List<PlayerButton>,
    secondPage: Boolean,
    active: Boolean,
    focusMemory: KinoPlayerFocusMemory,
    playPauseFocusRequester: FocusRequester,
    streamInfoFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    reportCode: String?,
    onDownKey: () -> Unit,
    onFocused: () -> Unit
) {
    var focusedAction by remember { mutableStateOf<KinoPlayerAction?>(null) }

    // Changing page removes the button that did it, so focus has to be placed by hand.
    val shownPage = remember { mutableStateOf(secondPage) }
    LaunchedEffect(secondPage) {
        if (shownPage.value == secondPage) return@LaunchedEffect
        shownPage.value = secondPage
        if (active) {
            focusMemory.requester(if (secondPage) KinoPlayerAction.Speed else KinoPlayerAction.More)
                .requestFocusAfterFrames(frames = 0)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.kinoRowFocus().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(KinoPlayerMetrics.ButtonGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { button ->
                    key(button.action) {
                        DisposableEffect(button.action) {
                            focusMemory.onShown(button.action)
                            onDispose { focusMemory.onGone(button.action) }
                        }
                        val upstreamRequester = when (button.action) {
                            KinoPlayerAction.PlayPause -> playPauseFocusRequester
                            KinoPlayerAction.StreamInfo -> streamInfoFocusRequester
                            else -> null
                        }
                        KinoIconButton(
                            icon = button.icon,
                            name = button.name,
                            onClick = {
                                focusMemory.onClicked(button.action)
                                button.onClick()
                            },
                            onLongClick = button.onLongClick,
                            size = KinoPlayerMetrics.ButtonSize,
                            shape = CircleShape,
                            primary = button.action == KinoPlayerAction.PlayPause,
                            enabled = button.enabled,
                            mark = button.mark,
                            modifier = Modifier
                                .focusRequester(focusMemory.requester(button.action))
                                .then(
                                    if (upstreamRequester != null) {
                                        Modifier.focusRequester(upstreamRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .rowVerticalKeys(upFocusRequester, onDownKey),
                            onFocusChanged = { focused ->
                                if (focused) {
                                    focusedAction = button.action
                                    focusMemory.onFocused(button.action)
                                    onFocused()
                                } else if (focusedAction == button.action) {
                                    focusedAction = null
                                }
                            }
                        )
                    }
                }
            }
            KinoActionName(
                name = reportCode?.let { "${stringResource(R.string.player_report_issue)}: $it" }
                    ?: actions.firstOrNull { it.action == focusedAction }?.name,
                modifier = Modifier.weight(1f).padding(start = 16.dp)
            )
        }
    }
}

/** Up goes to [up], or nowhere when it is null; down is always the caller's. */
private fun Modifier.rowVerticalKeys(up: FocusRequester?, onDownKey: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        if (native.action != AndroidKeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
        when (native.keyCode) {
            AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                if (up != null) runCatching { up.requestFocus() }
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                onDownKey()
                true
            }
            else -> false
        }
    }

/** The seek row alone, where the full controls show it, for seeking with the controls hidden. */
@Composable
internal fun KinoSeekOverlay(
    timeline: () -> PlaybackTimelineState,
    chapters: List<PlayerChapter>,
    showChapterTitle: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(KinoPlayerMetrics.BottomScrimHeight)
            .background(BottomScrim)
    ) {
        KinoSeekBlock(
            timeline = timeline,
            chapters = chapters,
            showChapterTitle = showChapterTitle,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = KinoSafeArea.Horizontal)
                .padding(bottom = KinoPlayerMetrics.SeekRowBottom)
        )
    }
}

@Composable
internal fun KinoSeekOverlayHost(
    viewModel: PlayerViewModel,
    chapters: List<PlayerChapter>,
    showChapterTitle: Boolean
) {
    val timeline = viewModel.playbackTimeline.collectAsState()
    KinoSeekOverlay(timeline = { timeline.value }, chapters = chapters, showChapterTitle = showChapterTitle)
}

/**
 * The seek overlay is as tall as its scrim, but subtitles only need to clear the seek row. Takes
 * the clearance measured from the overlay's top and returns the one from the row's top.
 */
internal fun kinoSeekClearance(measuredPx: Float, gapPx: Float, hasChapterTitle: Boolean): Float {
    val title = if (hasChapterTitle) KinoPlayerMetrics.ChapterTitleHeight + KinoPlayerMetrics.ChapterTitleGap else 0.dp
    val block = KinoPlayerMetrics.SeekRowBottom + KinoPlayerMetrics.SeekRowHeight + title
    return (measuredPx - gapPx).coerceAtLeast(0f) * (block / KinoPlayerMetrics.BottomScrimHeight) + gapPx
}

@Composable
internal fun KinoPlayerClock(time: String, endsAt: String?) {
    val type = kinoTextStyles()
    Column(horizontalAlignment = Alignment.End) {
        Text(text = time, style = type.meta.kinoTabular(), color = KinoPalette.Bone, maxLines = 1)
        if (endsAt != null) {
            Text(
                text = stringResource(R.string.player_ends_at, endsAt),
                style = type.caption.kinoTabular(),
                color = KinoPalette.Bone,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun KinoPlayerClockHost(viewModel: PlayerViewModel, playbackSpeed: Float) {
    val timeline by viewModel.playbackTimeline.collectAsState()
    val context = LocalContext.current
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay((1_000L - nowMs % 1_000L).coerceAtLeast(250L))
        }
    }
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1f
    val endsAt = if (timeline.isLive || timeline.duration <= 0L) {
        null
    } else {
        val remaining = (timeline.duration - timeline.currentPosition).coerceAtLeast(0L)
        formatter.format(Date(nowMs + ceil(remaining / speed.toDouble()).toLong()))
    }
    KinoPlayerClock(time = formatter.format(Date(nowMs)), endsAt = endsAt)
}
