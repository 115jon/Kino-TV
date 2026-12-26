@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.kino

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.player.PlaybackTimelineState
import com.nuvio.tv.ui.screens.player.PlayerChapter
import com.nuvio.tv.ui.screens.player.PlayerChapters
import com.nuvio.tv.ui.screens.player.PlayerScrubRates
import com.nuvio.tv.ui.screens.player.formatTime
import com.nuvio.tv.ui.util.contentTextDirection

private val TimeSlotWidth = 72.dp
private val TrackColor = Color.White.copy(alpha = 0.24f)
private val BufferedColor = Color.White.copy(alpha = 0.16f)

private fun PlaybackTimelineState.fraction(positionMs: Long): Float =
    if (duration > 0L) (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f

/** Drawing only. The caller owns focus and keys, and gives this its focus band's height. */
@Composable
internal fun KinoSeekBar(
    timeline: () -> PlaybackTimelineState,
    chapterStarts: List<Long>,
    focused: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val state = timeline()
    val played = animateFloatAsState(
        targetValue = state.fraction(state.currentPosition),
        animationSpec = tween(100),
        label = "kinoSeekPlayed"
    )
    val buffered = animateFloatAsState(
        targetValue = if (state.bufferedPosition > state.currentPosition) state.fraction(state.bufferedPosition) else 0f,
        animationSpec = tween(200),
        label = "kinoSeekBuffered"
    )
    val trackHeight = animateDpAsState(
        targetValue = if (focused()) 10.dp else 6.dp,
        animationSpec = tween(KinoMotion.FocusInMs, easing = KinoMotion.Easing),
        label = "kinoSeekTrack"
    )
    val playedBrush = kinoProgressBrush()
    val trackBrush = remember { SolidColor(TrackColor) }
    val bufferedBrush = remember { SolidColor(BufferedColor) }
    val gaps = remember(chapterStarts, state.duration) {
        if (state.duration <= 0L) {
            emptyList()
        } else {
            chapterStarts.map { it.toFloat() / state.duration.toFloat() }.filter { it > 0f && it < 1f }.sorted()
        }
    }
    val clip = remember { Path() }

    Spacer(
        modifier = modifier.drawBehind {
            val height = trackHeight.value.toPx()
            val top = (size.height - height) / 2f
            val halfGap = 1.5.dp.toPx()
            clip.rewind()
            clip.addRoundRect(RoundRect(0f, top, size.width, top + height, CornerRadius(height / 2f)))
            clipPath(clip) {
                for (index in 0..gaps.size) {
                    val start = if (index == 0) 0f else gaps[index - 1] * size.width + halfGap
                    val end = if (index == gaps.size) size.width else gaps[index] * size.width - halfGap
                    fun fill(brush: androidx.compose.ui.graphics.Brush, until: Float) {
                        val right = minOf(end, until)
                        if (right > start) drawRect(brush, Offset(start, top), Size(right - start, height))
                    }
                    fill(trackBrush, size.width)
                    fill(bufferedBrush, size.width * buffered.value)
                    fill(playedBrush, size.width * played.value)
                }
            }
            if (focused()) {
                val center = Offset(size.width * played.value, size.height / 2f)
                drawCircle(Color.Black, radius = 13.dp.toPx(), center = center)
                drawCircle(KinoPalette.Bone, radius = 10.dp.toPx(), center = center)
            }
        }
    )
}

/**
 * Chapter title, elapsed time, bar and total time. Always left to right. Without [onSeekPreview]
 * it is a display and cannot take focus.
 */
@Composable
internal fun KinoSeekBlock(
    timeline: () -> PlaybackTimelineState,
    chapters: List<PlayerChapter>,
    showChapterTitle: Boolean,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    onUpKey: () -> Unit = {},
    onDownKey: () -> Unit = {},
    onClick: () -> Unit = {},
    onFocused: () -> Unit = {},
    onSeekPreview: ((Long) -> Unit)? = null,
    onSeekCommit: () -> Unit = {}
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            if (showChapterTitle && chapters.isNotEmpty()) KinoChapterTitle(chapters, timeline)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = KinoPlayerMetrics.SeekRowHeight),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KinoTime(end = false) { formatTime(timeline().currentPosition) }
                val band = Modifier.weight(1f).height(KinoPlayerMetrics.SeekRowHeight)
                if (onSeekPreview == null) {
                    KinoSeekBar(
                        timeline = timeline,
                        chapterStarts = remember(chapters) { chapters.map { it.startMs } },
                        focused = { false },
                        modifier = band
                    )
                } else {
                    KinoSeekBand(
                        timeline = timeline,
                        chapters = chapters,
                        focusRequester = focusRequester,
                        upFocusRequester = upFocusRequester,
                        onUpKey = onUpKey,
                        onDownKey = onDownKey,
                        onClick = onClick,
                        onFocused = onFocused,
                        onSeekPreview = onSeekPreview,
                        onSeekCommit = onSeekCommit,
                        modifier = band
                    )
                }
                // An unknown length leaves the slot empty rather than showing 0:00.
                KinoTime(end = true) { timeline().duration.takeIf { it > 0L }?.let(::formatTime).orEmpty() }
            }
        }
    }
}

@Composable
private fun KinoTime(end: Boolean, text: () -> String) {
    // Derived, so the text is measured once a second and not on every position update.
    val latestText by rememberUpdatedState(text)
    val value by remember { derivedStateOf { latestText() } }
    Text(
        text = value,
        style = kinoTextStyles().meta.kinoTabular(),
        color = KinoPalette.Bone,
        maxLines = 1,
        softWrap = false,
        textAlign = if (end) TextAlign.End else TextAlign.Start,
        modifier = Modifier.widthIn(min = TimeSlotWidth)
    )
}

@Composable
private fun KinoSeekBand(
    timeline: () -> PlaybackTimelineState,
    chapters: List<PlayerChapter>,
    focusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    onUpKey: () -> Unit,
    onDownKey: () -> Unit,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    modifier: Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val label = stringResource(R.string.cd_seek_bar)
    val state = timeline()
    val progress = state.fraction(state.currentPosition)
    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                val keyCode = native.keyCode
                val horizontal = keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT ||
                    keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                when (native.action) {
                    AndroidKeyEvent.ACTION_UP -> {
                        if (horizontal) onSeekCommit()
                        horizontal || isKinoSelectKey(keyCode)
                    }
                    AndroidKeyEvent.ACTION_DOWN -> when {
                        horizontal -> {
                            onSeekPreview(
                                PlayerScrubRates.deltaMsForKeyRepeat(
                                    repeatCount = native.repeatCount,
                                    forward = keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                                )
                            )
                            true
                        }
                        isKinoSelectKey(keyCode) -> {
                            // Holding OK must not toggle playback over and over.
                            if (native.repeatCount == 0) onClick()
                            true
                        }
                        keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            onDownKey()
                            true
                        }
                        keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                            // The next-episode card can leave composition as More opens.
                            val moved = upFocusRequester != null &&
                                runCatching { upFocusRequester.requestFocus() }.getOrDefault(false)
                            if (!moved) onUpKey()
                            true
                        }
                        else -> false
                    }
                    else -> false
                }
            }
    ) {
        KinoSeekBar(
            timeline = timeline,
            chapterStarts = remember(chapters) { chapters.map { it.startMs } },
            focused = { focused },
            modifier = Modifier.fillMaxWidth().fillMaxHeight()
        )
    }
}

/** The chapter playing now, or "Chapter N" when the file gives it no name. */
@Composable
private fun KinoChapterTitle(chapters: List<PlayerChapter>, timeline: () -> PlaybackTimelineState) {
    val latestTimeline by rememberUpdatedState(timeline)
    val index by remember(chapters) {
        derivedStateOf { PlayerChapters.indexAt(chapters, latestTimeline().currentPosition) }
    }
    val title = chapters.getOrNull(index)?.let { chapter ->
        chapter.title ?: stringResource(R.string.player_chapter_number, index + 1)
    }.orEmpty()
    Text(
        text = title,
        style = kinoTextStyles().caption.copy(textDirection = title.contentTextDirection()),
        color = KinoPalette.Bone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(bottom = KinoPlayerMetrics.ChapterTitleGap)
            .heightIn(min = KinoPlayerMetrics.ChapterTitleHeight)
    )
}

/** Stands where the seek row is during a live stream. */
@Composable
internal fun KinoLiveRow(timeline: () -> PlaybackTimelineState, modifier: Modifier = Modifier) {
    val latestTimeline by rememberUpdatedState(timeline)
    val watched by remember { derivedStateOf { formatTime(latestTimeline().watchedDurationMs) } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.heightIn(min = KinoPlayerMetrics.SeekRowHeight),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(kinoProgressBrush(), CircleShape))
            Text(
                text = stringResource(R.string.player_live_watched, watched),
                style = kinoTextStyles().meta.kinoTabular(),
                color = KinoPalette.Bone,
                maxLines = 1
            )
        }
    }
}
