#!/usr/bin/env python3
"""Put Kino's UI hooks into upstream's files.

Usage, from the repository root: python3 scripts/kino/ui-hooks.py [tokens|details|player|rail|panels|all] [--check]

Each hook swaps one exact piece of text that must occur once. A hook that is already in place is
skipped, so the script can be run again after an upstream merge. Nothing is written unless every
hook in the chosen groups can be applied. --check only reports.
"""
import sys
from pathlib import Path

APP = "app/src/main/java/com/nuvio/tv"
UI = "com.nuvio.tv.ui.kino"
COLORS = f"{APP}/ui/theme/ThemeColors.kt"
PRIMITIVES = f"{APP}/ui/theme/PrimitiveTokens.kt"
PLAYER = f"{APP}/ui/screens/player/PlayerScreen.kt"

PANEL_STATE = """                val panelOrDialogOpen = uiState.showEpisodesPanel || uiState.showSourcesPanel || uiState.showPartyPanel ||
                        uiState.showChaptersPanel ||
                        uiState.showAudioOverlay || uiState.showSubtitleOverlay ||
                        uiState.showSubtitleStylePanel || (uiState.showSpeedDialog || uiState.showDiscTitlesDialog) ||
                        uiState.showSubtitleDelayOverlay || uiState.showSubtitleTimingDialog ||
                        uiState.showMoreDialog ||
                        shouldConfirmNextEpisodeOnEnd ||
                        uiState.postPlayMode is PostPlayMode.StillWatching ||
                        postPlayRecommendationState.isVisible ||
                        uiState.error != null
"""

# (name, file, old text, new text). Each new text must be unique too: finding it is what tells the
# script that the hook is already in place.
HOOKS = {
    "tokens": [
        ("T1 palette", COLORS,
         """    val White = ThemeColorPalette(
        secondary = NuvioPrimitives.neutral100,
        secondaryVariant = NuvioPrimitives.neutral200,
        onSecondary = NuvioPrimitives.neutral925,
        onSecondaryVariant = NuvioPrimitives.neutral925,
        focusRing = NuvioPrimitives.white,
        focusBackground = Color(0xFF303030),
        backgroundCard = NuvioPrimitives.neutral850
    )""",
         f"    val White = {UI}.KinoPalette.White"),
        ("T2 bone text", PRIMITIVES, "val white = Color(0xFFFFFFFF)", "val white = Color(0xFFF1EDE6)"),
        ("T3 tertiary text", PRIMITIVES, "val neutral600 = Color(0xFF808080)", "val neutral600 = Color(0xFF9A9D93)"),
        ("T4 secondary text", PRIMITIVES, "val neutral400 = Color(0xFFB3B3B3)", "val neutral400 = Color(0xFFC4C1B8)"),
        ("T5 ten-foot type", f"{APP}/ui/theme/Theme.kt",
         "val typography = buildNuvioTypography(getFontFamily(appFont))",
         f"val typography = {UI}.kinoTenFoot(buildNuvioTypography(getFontFamily(appFont)))"),
        ("T6 ring width", f"{APP}/ui/theme/FocusRingStyle.kt",
         "return BorderStroke(width, brush(alpha))",
         f"return BorderStroke({UI}.kinoRingWidth(width), brush(alpha))"),
        ("T7 poster title size", f"{APP}/ui/components/ContinueWatchingSection.kt",
         "private const val POSTER_TITLE_SCALE = 0.85f", "private const val POSTER_TITLE_SCALE = 1f"),
        ("T8 ring keyline", f"{APP}/ui/components/LightweightCard.kt",
         """        inset(inset = -border.inset.toPx()) {
            drawOutline(
                outline = borderOutlineCache.get(borderShape, size, layoutDirection, this),
                brush = border.border.brush,""",
         f"""        inset(inset = -border.inset.toPx()) {{
            // Kino: a black line on both sides of the ring, so it shows on bright artwork too.
            drawOutline(
                outline = borderOutlineCache.get(borderShape, size, layoutDirection, this),
                color = {UI}.KinoPalette.Keyline,
                style = {UI}.kinoKeylineStroke(this, strokeWidthPx)
            )
            drawOutline(
                outline = borderOutlineCache.get(borderShape, size, layoutDirection, this),
                brush = border.border.brush,"""),
        ("T9 poster title room", f"{APP}/ui/components/ContinueWatchingSection.kt",
         "private val POSTER_TITLE_BLOCK_HEIGHT = 30.dp", "private val POSTER_TITLE_BLOCK_HEIGHT = 32.dp"),
    ],
    "details": [
        ("D1 details hero", f"{APP}/ui/screens/detail/MetaDetailsScreen.kt",
         "                    HeroContentSection(\n                        meta = meta,",
         f"                    {UI}.KinoDetailsHero(\n                        meta = meta,"),
        ("D2 shuffle play button", f"{APP}/ui/screens/detail/EpisodeShufflePreview.kt",
         "                        PlayButton(\n                            text = stringResource(when {",
         f"                        {UI}.KinoPlayButton(\n                            text = stringResource(when {{"),
    ],
    "player": [
        ("P1 focus memory", PLAYER,
         "    val playPauseFocusRequester = remember { FocusRequester() }\n    val ",
         "    val playPauseFocusRequester = remember { FocusRequester() }\n"
         f"    val kinoFocus = {UI}.rememberKinoPlayerFocusMemory(uiState.showControls)\n    val "),
        ("P2 focus after a panel", PLAYER,
         "            try {\n                playPauseFocusRequester.requestFocus()\n",
         "            try {\n                kinoFocus.restore(playPauseFocusRequester)\n"),
        ("P3 drop deferred focus flag", PLAYER,
         """    var restoreStreamInfoFocus by remember { mutableStateOf(false) }
    var focusPlayAfterMoreBack by remember { mutableStateOf(false) }
    var hideControlsAfterStreamInfo by remember { mutableStateOf(false) }""",
         """    var restoreStreamInfoFocus by remember { mutableStateOf(false) }
    var hideControlsAfterStreamInfo by remember { mutableStateOf(false) }"""),
        ("P4 let the row restore More", PLAYER,
         "            focusPlayAfterMoreBack = true",
         "            // Kino PlayerButtonRow restores More once when the page changes."),
        ("P5 remove delayed focus retry", PLAYER,
         """            restoreStreamInfoFocus = false
        }
    }
    val moreDialogOpen by rememberUpdatedState(uiState.showMoreDialog)
    val controlsVisibleForMoreBack by rememberUpdatedState(uiState.showControls)
    val playerHasError by rememberUpdatedState(uiState.error != null)
    LaunchedEffect(focusPlayAfterMoreBack) {
        if (!focusPlayAfterMoreBack) return@LaunchedEffect
        runCatching { playPauseFocusRequester.requestFocus() }
        delay(200)
        if (!moreDialogOpen && controlsVisibleForMoreBack && !playerHasError) {
            playPauseFocusRequester.requestFocusAfterFrames(frames = 0)
        }
        focusPlayAfterMoreBack = false
    }

    val transparentLetterbox = uiState.transparentLetterbox &&""",
         """            restoreStreamInfoFocus = false
        }
    }
    val transparentLetterbox = uiState.transparentLetterbox &&"""),
        ("P5a media keys before subtitle delay", PLAYER,
         "                // KEY_UP confirm for Sync Line is consumed in onPreviewKeyEvent so it still",
         """                // Route media keys before the subtitle delay overlay consumes other keys.
""" + PANEL_STATE + """                // Kino: the end-of-playback prompts and the error screen still get no media keys.
                val kinoPanelOpen = panelOrDialogOpen && uiState.error == null &&
                        uiState.postPlayMode !is PostPlayMode.StillWatching &&
                        !shouldConfirmNextEpisodeOnEnd && !postPlayRecommendationState.isVisible
                if (com.nuvio.tv.ui.kino.kinoPanelMediaKey(keyEvent, kinoPanelOpen, viewModel::onEvent)) {
                    return@onKeyEvent true
                }

                // KEY_UP confirm for Sync Line is consumed in onPreviewKeyEvent so it still"""),
        ("P5b leave other keys to panels", PLAYER,
         """                    }
                }

                // When a side panel or dialog is open, let it handle all keys
""" + PANEL_STATE + """                if (panelOrDialogOpen) return@onKeyEvent false""",
         """                    }
                }

                if (panelOrDialogOpen) return@onKeyEvent false"""),
        ("P5c only focus a visible next card", PLAYER,
         "uiState.postPlayMode is PostPlayMode.AutoPlay -> nextEpisodeFocusRequester",
         "postPlayOverlayMode is PostPlayMode.AutoPlay -> nextEpisodeFocusRequester"),
        ("P5d party status clears title", PLAYER,
         """                    .padding(top = 28.dp)
                    .then(playerControlsDim)""",
         """                    .padding(horizontal = com.nuvio.tv.ui.kino.KinoSafeArea.Horizontal)
                    .padding(top = com.nuvio.tv.ui.kino.KinoPlayerMetrics.belowTitle(uiState.showControls))
                    .then(playerControlsDim)"""),
        ("P6 top left notice", PLAYER,
         ".padding(start = NuvioTheme.spacing.xl, top = NuvioTheme.spacing.xl)",
         f".padding(start = {UI}.KinoSafeArea.Horizontal, top = {UI}.KinoPlayerMetrics.belowTitle(uiState.showControls))"),
        ("P7 skip button height", PLAYER,
         "targetValue = if (uiState.showControls) 122.dp else 30.dp,",
         f"targetValue = {UI}.KinoPlayerMetrics.floatingBottom(uiState.showControls),"),
        ("P8 skip button edge", PLAYER,
         "                .padding(start = NuvioTheme.spacing.xxl)\n                .offset { IntOffset(0, -skipButtonBottomPaddingState",
         f"                .padding(start = {UI}.KinoSafeArea.Horizontal)\n"
         "                .offset { IntOffset(0, -skipButtonBottomPaddingState"),
        ("P9 next episode card", PLAYER,
         ".padding(end = 26.dp, bottom = if (uiState.showControls) 122.dp else 30.dp)",
         f".padding(end = {UI}.KinoSafeArea.Horizontal, "
         f"bottom = {UI}.KinoPlayerMetrics.floatingBottom(uiState.showControls || seekOverlayVisible))"),
        ("P10 clock edge", PLAYER,
         ".padding(end = 28.dp, top = NuvioTheme.spacing.xl)",
         f".padding(end = {UI}.KinoSafeArea.Horizontal, top = {UI}.KinoSafeArea.Vertical)"),
        ("P11 clock", PLAYER,
         "            PlayerClockOverlayHost(\n                viewModel = viewModel,",
         f"            {UI}.KinoPlayerClockHost(\n                viewModel = viewModel,"),
        ("P12 controls", PLAYER,
         "            PlayerControlsOverlay(\n                uiState = uiState,",
         f"            {UI}.KinoPlayerControlsOverlay(\n                focusMemory = kinoFocus,\n                uiState = uiState,"),
        ("P13 seek overlay", PLAYER,
         "            SeekOverlayHost(\n                viewModel = viewModel,",
         f"            {UI}.KinoSeekOverlayHost(\n                viewModel = viewModel,"),
        ("P14 overlay button fill", PLAYER,
         """            containerColor = if (primary) Color.White else NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = if (primary) Color.White else NuvioTheme.colors.Secondary,""",
         f"""            containerColor = if (primary) {UI}.KinoPalette.ControlPrimary else {UI}.KinoPalette.Control,
            focusedContainerColor = {UI}.KinoPalette.Bone,"""),
        ("P15 overlay button text", PLAYER,
         """            contentColor = if (primary) Color.Black else NuvioTheme.colors.TextPrimary,
            focusedContentColor = if (primary) Color.Black else NuvioTheme.colors.OnSecondary""",
         f"""            contentColor = {UI}.KinoPalette.Bone,
            focusedContentColor = {UI}.KinoPalette.Ink"""),
        ("P16 parental guide", f"{APP}/ui/screens/player/ParentalGuideOverlay.kt",
         ".padding(start = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl),",
         f".padding(start = {UI}.KinoSafeArea.Horizontal, top = {UI}.KinoPlayerMetrics.BelowTitle),"),
        ("P17 display mode", f"{APP}/ui/screens/player/DisplayModeOverlay.kt",
         ".padding(end = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl),",
         f".padding(end = {UI}.KinoSafeArea.Horizontal, top = {UI}.KinoPlayerMetrics.BelowTitle),"),
        ("P18 torrent stats", PLAYER,
         ".padding(top = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.lg)",
         f".padding(top = {UI}.KinoPlayerMetrics.belowTitle(uiState.showControls), end = {UI}.KinoSafeArea.Horizontal)"),
        ("P19 subtitles over the seek row", PLAYER,
         "                .reportSubtitleClearance(subtitleClearanceGapPx) { seekClearancePx = it }",
         "                .reportSubtitleClearance(subtitleClearanceGapPx) {\n"
         f"                    seekClearancePx = {UI}.kinoSeekClearance(\n"
         "                        measuredPx = it,\n"
         "                        gapPx = subtitleClearanceGapPx,\n"
         "                        hasChapterTitle = uiState.showChapterTitle && uiState.chapters.isNotEmpty()\n"
         "                    )\n"
         "                }"),
    ],
    "rail": [
        ("rail imports", f"{APP}/MainActivity.kt",
         "import com.nuvio.tv.ui.components.RewatchPromptOverlay",
         """import com.nuvio.tv.ui.components.RewatchPromptOverlay
import com.nuvio.tv.ui.kino.KinoPalette
import com.nuvio.tv.ui.kino.KinoRail
import com.nuvio.tv.ui.kino.KinoRailButton
import com.nuvio.tv.ui.kino.KinoShape"""),
        ("rail layout", f"{APP}/MainActivity.kt",
         """import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioLayout
import com.nuvio.tv.ui.theme.NuvioMotion""",
         """import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioMotion"""),
        ("rail dimensions", f"{APP}/MainActivity.kt",
         """    val sidebarTokens = NuvioComponents.tokens.sidebar
    val closedDrawerWidth = if (sidebarCollapsed) NuvioTheme.spacing.none else sidebarTokens.legacyCollapsedWidth
    val openDrawerWidth = sidebarTokens.legacyExpandedWidth
    val openDrawerItemWidth = sidebarTokens.itemWidth""",
         """    val closedDrawerWidth = if (sidebarCollapsed) NuvioTheme.spacing.none else KinoRail.ClosedWidth
    val openDrawerWidth = KinoRail.OpenWidth
    val openDrawerItemWidth = KinoRail.OpenRowWidth"""),
        ("rail safe area", f"{APP}/MainActivity.kt",
         "                        .padding(NuvioTheme.spacing.card.outer)",
         "                        .padding(KinoRail.Padding)"),
        ("rail collapsed width", f"{APP}/MainActivity.kt",
         "                        targetValue = if (isExpanded) openDrawerItemWidth else NuvioTheme.sizes.avatars.md,",
         "                        targetValue = if (isExpanded) openDrawerItemWidth else KinoRail.ClosedRowWidth,"),
        ("rail top gap", f"{APP}/MainActivity.kt",
         "                            Spacer(modifier = Modifier.height(30.dp))",
         "                            // Keep the header above all six routes on a 450 dp screen."),
        ("rail profile shape", f"{APP}/MainActivity.kt",
         "                                val profileItemShape = NuvioTheme.shapes.navItem",
         "                                val profileItemShape = KinoShape.Control"),
        ("rail profile fill", f"{APP}/MainActivity.kt",
         "                                val profileBgColor = if (isProfileFocused) NuvioTheme.colors.FocusBackground else Color.Transparent",
         "                                val profileBgColor = if (isProfileFocused) KinoPalette.Bone else Color.Transparent"),
        ("rail profile height", f"{APP}/MainActivity.kt",
         "                                            .height(sidebarTokens.itemHeight)",
         "                                            .height(KinoRail.RowHeight)"),
        ("rail profile text", f"{APP}/MainActivity.kt",
         "                                            color = if (isProfileFocused) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,",
         "                                            color = if (isProfileFocused) KinoPalette.Ink else KinoPalette.TextSecondary,"),
        ("rail route", f"{APP}/MainActivity.kt",
         "                                LegacySidebarButton(",
         "                                KinoRailButton("),
        ("rail alignment", f"{APP}/MainActivity.kt",
         """                                        .width(itemWidth)
                                        .offset(x = NuvioTheme.spacing.md)
                                )""",
         """                                        .width(itemWidth)
                                )"""),
        ("rail content inset", f"{APP}/MainActivity.kt",
         "                NuvioLayout.tokens.sidebarContentOffset",
         "                KinoRail.ContentInset"),
    ],
    "panels": [
        ("AudioSelectionOverlay padding", f"{APP}/ui/screens/player/AudioSelectionOverlay.kt",
         "        contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 28.dp, bottom = 64.dp)",
         "        contentPadding = com.nuvio.tv.ui.kino.KinoPlayerMetrics.AudioPadding"),
        ("ChaptersSidePanel padding", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         "        Column(modifier = Modifier.padding(NuvioTheme.spacing.xl)) {",
         "        Column(modifier = Modifier.padding(com.nuvio.tv.ui.kino.KinoPlayerMetrics.PanelPadding)) {"),
        ("ChaptersSidePanel playing icon", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         "                            tint = NuvioTheme.colors.Primary,",
         "                            tint = NuvioTheme.colors.TextPrimary,"),
        ("ChaptersSidePanel number", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         "                            color = NuvioTheme.extendedColors.textTertiary",
         "                            color = NuvioTheme.colors.TextSecondary"),
        ("ChaptersSidePanel title", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         "                    color = if (isCurrent) NuvioTheme.colors.Primary else NuvioTheme.colors.TextPrimary,",
         "                    color = NuvioTheme.colors.TextPrimary,"),
        ("ChaptersSidePanel time", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         """                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.extendedColors.textSecondary""",
         """                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.colors.TextSecondary"""),
        ("ChaptersSidePanel progress", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         "                                .background(NuvioTheme.colors.Primary)",
         "                                .background(com.nuvio.tv.ui.kino.kinoProgressBrush())"),
        ("ChaptersSidePanel remaining time", f"{APP}/ui/screens/player/ChaptersSidePanel.kt",
         """                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.extendedColors.textTertiary""",
         """                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary"""),
        ("EpisodesSidePanel padding", f"{APP}/ui/screens/player/EpisodesSidePanel.kt",
         "        Column(modifier = Modifier.padding(NuvioTheme.spacing.xl)) {",
         "        Column(modifier = Modifier.padding(com.nuvio.tv.ui.kino.KinoPlayerMetrics.PanelPadding)) {"),
        ("StreamSourcesSidePanel padding", f"{APP}/ui/screens/player/StreamSourcesSidePanel.kt",
         "        Column(modifier = Modifier.padding(NuvioTheme.spacing.xl)) {",
         "        Column(modifier = Modifier.padding(com.nuvio.tv.ui.kino.KinoPlayerMetrics.PanelPadding)) {"),
        ("SubtitleStyleSidePanel padding", f"{APP}/ui/screens/player/SubtitleStyleSidePanel.kt",
         "            .padding(start = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.lg, top = 22.dp, bottom = 10.dp)",
         "            .padding(start = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.lg, top = com.nuvio.tv.ui.kino.KinoSafeArea.Vertical, bottom = 10.dp)"),
        ("SubtitleSyncSidePanel padding", f"{APP}/ui/screens/player/SubtitleSyncSidePanel.kt",
         "        Column(modifier = Modifier.padding(NuvioTheme.spacing.xl)) {",
         "        Column(modifier = Modifier.padding(com.nuvio.tv.ui.kino.KinoPlayerMetrics.PanelPadding)) {"),
    ],
}


def apply(groups: list[str], check: bool = False, root: Path = Path(".")) -> int:
    texts: dict[str, str] = {}
    problems, applied, skipped = [], [], []
    for group in groups:
        for name, file, old, new in HOOKS[group]:
            path = root / file
            if file not in texts:
                if not path.is_file():
                    problems.append(f"{name}: {file} does not exist")
                    continue
                texts[file] = path.read_text(encoding="utf-8")
            text = texts[file]
            # Some new texts keep the old one inside them, so look outside the ones already placed.
            count = text.replace(new, "").count(old)
            if new in text and count == 0:
                skipped.append(name)
                continue
            if count != 1:
                problems.append(f"{name}: expected the old text once in {file}, found it {count} times")
                continue
            if new in text:
                problems.append(f"{name}: {file} holds both the old and the new text")
                continue
            texts[file] = text.replace(old, new)
            applied.append((name, file))
    if problems:
        print("Nothing was written.\n" + "\n".join(problems), file=sys.stderr)
        return 1
    if not check:
        for file in {file for _, file in applied}:
            (root / file).write_text(texts[file], encoding="utf-8")
    verb = "to apply" if check else "applied"
    print(f"{len(applied)} {verb}, {len(skipped)} already in place")
    for name, file in applied:
        print(f"  {name}: {file}")
    return 0


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if a != "--check"]
    group = args[0] if args else "all"
    if len(args) > 1 or (group != "all" and group not in HOOKS):
        sys.exit(__doc__)
    sys.exit(apply(list(HOOKS) if group == "all" else [group], check="--check" in sys.argv[1:]))
