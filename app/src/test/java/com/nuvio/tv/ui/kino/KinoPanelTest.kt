package com.nuvio.tv.ui.kino

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.unit.LayoutDirection
import com.nuvio.tv.ui.screens.player.ChaptersSidePanel
import com.nuvio.tv.ui.screens.player.PlayerChapter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class KinoPanelTest : KinoUiTest() {
    private fun chapters(name: String, prefix: String, rtl: Boolean = false) {
        val titles = List(12) { "$prefix ${it + 1}" }
        val chapters = titles.mapIndexed { index, title -> PlayerChapter(index * 60_000L, title) }
        val clicks = mutableListOf<Int>()
        show(backdrop = KinoPalette.Bone) {
            val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.fillMaxSize()) {
                    ChaptersSidePanel(
                        chapters = chapters,
                        positionMs = 495_000L,
                        durationMs = 720_000L,
                        focusRequester = remember { FocusRequester() },
                        onChapterSelected = { clicks += it },
                        onClose = {},
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        withText(titles[8]).assertIsFocused()
        assertInsideSafeArea()
        picture("panel_chapters_$name")
        press(Key.DirectionDown)
        withText(titles[9]).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf(9), clicks)
        assertInsideSafeArea()
        picture("panel_chapters_${name}_next")
    }

    @Test
    fun opensOnCurrentChapterAndSelectsTheNext() = chapters("current", "Chapter")

    @Test
    @Config(qualifiers = "de-$TV_SCREEN")
    fun german() = chapters("german", "Die Rückkehr in die verlassene Stadt, Teil")

    @Test
    @Config(qualifiers = "ar-$TV_SCREEN")
    fun arabic() = chapters("arabic", "الفصل", rtl = true)
}
