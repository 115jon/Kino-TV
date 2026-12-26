# Build brief: player controls and details hero

Read `kino-tv-design.md` first. `P` is `app/src/main/java/com/nuvio/tv/`. Line numbers were read at commit c1d1a5140; they move after each edit, so search for the quoted text.

## Why these two screens

- **Player controls** hold the worst defects: controls outside the safe area, a title over bright video with too little scrim, white focus on a white Play button, and a row that overflows.
- **Details hero** is where every viewing decision is made, and its Play button has the same focus fault.
- Each is one composable called from one place, so each swaps with one line.
- Home improves through the token hooks alone.

## Applying the design after a sync

Run `python3 scripts/kino/ui-hooks.py --check` to see which hooks are missing. Review any upstream changes
to the affected functions first. Run the same command without `--check` to restore matching hooks.
The script accepts `tokens`, `details`, `player`, `rail` or `panels` to limit the edit.
Then run `node scripts/kino/check.mjs` to check the hooks and the upstream functions they replace.
Compare any changed function with its Kino counterpart before refreshing its hash.

## Order of work

1. Tokens and primitives (hooks T1 to T8). Compile, screenshot settings and home, fix clipping.
2. Details hero (D1, D2).
3. Player (P1 to P17).
4. Add every hook to `HOOKS` in `scripts/kino/check.mjs`, then run it.

## New files

All in `P/ui/kino/`, package `com.nuvio.tv.ui.kino`. Private upstream helpers (runtime format, badges, `reportSubtitleClearance`) are copied in, not made public.

```kotlin
// KinoPalette.kt
internal object KinoPalette {
    val Bone = Color(0xFFF1EDE6); val Ink = Color(0xFF0C0C0C)
    val TextSecondary = Color(0xFFC4C1B8); val TextTertiary = Color(0xFF9A9D93)
    val Disabled = Color(0xFF6B6E66); val Error = Color(0xFFF08A80)
    val Control = Color(0xFF262C23); val ControlPrimary = Color(0xFF30372E)
    val Playing = Color(0xFFA5DC96)
    val White: ThemeColorPalette   // hook T1
}
@Composable internal fun kinoProgressBrush(): Brush   // progress colour rule

// KinoTokens.kt
internal object KinoSafeArea { val Horizontal = 48.dp; val Vertical = 27.dp }
internal object KinoShape { val Control = RoundedCornerShape(10.dp); val Badge = RoundedCornerShape(4.dp) }
internal object KinoMotion {
    const val FocusInMs = 130; const val FocusOutMs = 100; const val PressMs = 80
    val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
internal object KinoPlayerMetrics {
    val FloatingBottomWithControls = 156.dp; val FloatingBottom = 36.dp
    val BelowTitle = 120.dp
}
internal data class KinoTextStyles(/* the nine roles in kino-tv-design.md */)
@Composable internal fun kinoTextStyles(): KinoTextStyles   // built on the user's font
internal fun Typography.kinoTenFoot(): Typography

// KinoFocus.kt
internal fun kinoRingWidth(width: Dp): Dp = if (width >= 2.dp) maxOf(width, 3.dp) else width
internal fun Modifier.kinoKeyline(focused: () -> Boolean, shape: Shape): Modifier

// KinoButton.kt
@Composable internal fun KinoButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Painter? = null,
    primary: Boolean = false, selected: Boolean = false, enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null, progress: (() -> Float)? = null, onFocused: () -> Unit = {})
@Composable internal fun KinoIconButton(
    icon: Painter, name: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 52.dp, shape: Shape = KinoShape.Control, selected: Boolean = false,
    enabled: Boolean = true, onLongClick: (() -> Unit)? = null, onFocused: () -> Unit = {})
@Composable internal fun KinoActionName(name: String?, modifier: Modifier = Modifier)

// KinoSeekBar.kt
@Composable internal fun KinoSeekBar(
    timeline: () -> PlaybackTimelineState, chapterStarts: List<Long>, focused: () -> Boolean,
    modifier: Modifier = Modifier)   // drawing only; keys are handled by the caller

// KinoPlayerControls.kt
@Composable internal fun KinoPlayerControlsOverlay(focusMemory: KinoPlayerFocusMemory, /* then exactly PlayerControlsOverlay, :2907 */)
@Composable internal fun KinoPlayerControls(/* stateless: state, timeline: () -> PlaybackTimelineState, callbacks */)
@Composable internal fun KinoSeekOverlayHost(viewModel: PlayerViewModel, chapters: List<PlayerChapter>, showChapterTitle: Boolean)
@Composable internal fun KinoPlayerClockHost(viewModel: PlayerViewModel, playbackSpeed: Float)
@Stable internal class KinoPlayerFocusMemory { fun remember(requester: FocusRequester); fun restore(fallback: FocusRequester); fun clear() }
@Composable internal fun rememberKinoPlayerFocusMemory(controlsVisible: Boolean): KinoPlayerFocusMemory
internal fun kinoPanelMediaKey(event: KeyEvent, panelOpen: Boolean, onEvent: (PlayerEvent) -> Unit): Boolean

// KinoDetailsHero.kt
@Composable internal fun KinoDetailsHero(/* exactly HeroContentSection, HeroSection.kt:111 */)
@Composable internal fun KinoPlayButton(/* exactly PlayButton in HeroSection.kt */)
```

Copy parameter names, order and defaults exactly from upstream for the "exactly" entries, so the hook changes only the function name. Take the real chapter type from `SeekOverlayHost`. The one addition is `focusMemory`, first in `KinoPlayerControlsOverlay`, so P12 stays one line.

`KinoPalette.White`: secondary Bone, secondaryVariant TextSecondary, onSecondary and onSecondaryVariant Ink, focusRing Bone, focusBackground #3A4336, background #0C0C0C, elevated #141914, card #1D231A, accentGradient `listOf(Playing)`. Open `ThemeColorPalette` for the exact field names.

## Hooks: 27 in 11 upstream files

T8 is optional. P14 and P15 change two lines each; every other hook changes or adds one.

| Id | File:line | Change |
|---|---|---|
| T1 | `P/ui/theme/ThemeColors.kt:84` | `val White = KinoPalette.White` |
| T2 | `P/ui/theme/PrimitiveTokens.kt:8` | `white` to `Color(0xFFF1EDE6)` |
| T3 | `P/ui/theme/PrimitiveTokens.kt:21` | `neutral400` to `Color(0xFFC4C1B8)` |
| T4 | `P/ui/theme/PrimitiveTokens.kt:19` | `neutral600` to `Color(0xFF9A9D93)` |
| T5 | `P/ui/theme/Theme.kt:74` | append `.kinoTenFoot()` |
| T6 | `P/ui/theme/FocusRingStyle.kt:26` | `BorderStroke(kinoRingWidth(width), brush(alpha))` |
| T7 | `P/ui/components/ContinueWatchingSection.kt:108` | `POSTER_TITLE_SCALE = 1f` |
| T8 | `P/ui/components/LightweightCard.kt`, `LightweightCardVisualNode` | optional: 2 dp black keyline inside the ring |
| P1 | `P/ui/screens/player/PlayerScreen.kt:245`, line after | `val kinoFocus = rememberKinoPlayerFocusMemory(uiState.showControls)`; move below `uiState` if it is declared later |
| P2 | `PlayerScreen.kt:608` | `kinoFocus.restore(playPauseFocusRequester)` |
| P3–P5 | `PlayerScreen.kt`, Back from More | Remove the delayed focus request. The row restores More once. |
| P5a–b | `PlayerScreen.kt`, key handler | Handle media keys before subtitle delay. Leave error and end prompts alone. |
| P5c | `PlayerScreen.kt`, seek Up | Target the next card only while its overlay is visible. |
| P5d | `PlayerScreen.kt`, party status | Place messages below the title while controls are visible. |
| P6 | `PlayerScreen.kt:1373` | start 48; top 120 when controls show, else 27 |
| P7 | `PlayerScreen.kt:1436` | `122.dp` and `30.dp` to the two `KinoPlayerMetrics` values |
| P8 | `PlayerScreen.kt:1485` | start 48 |
| P9 | `PlayerScreen.kt:1503` | end 48; bottom from metrics; use 156 while the seek overlay shows too |
| P10 | `PlayerScreen.kt:1555` | end 48, top 27 |
| P11 | `PlayerScreen.kt:1559` | `KinoPlayerClockHost(` |
| P12 | `PlayerScreen.kt:1573` | `KinoPlayerControlsOverlay(focusMemory = kinoFocus,` |
| P13 | `PlayerScreen.kt:1789` | `KinoSeekOverlayHost(` |
| P14 | `PlayerScreen.kt:4449-4450` | container: `ControlPrimary` if primary, else `Control`; focused container `Bone` |
| P15 | `PlayerScreen.kt:4451-4452` | content `Bone`; focused content `Ink` |
| P16 | `P/ui/screens/player/ParentalGuideOverlay.kt:118` | start 48, top 120 |
| P17 | `P/ui/screens/player/DisplayModeOverlay.kt:109` | end 48, top 120 |
| D1 | `P/ui/screens/detail/MetaDetailsScreen.kt:2806` | `KinoDetailsHero(` |
| D2 | `P/ui/screens/detail/EpisodeShufflePreview.kt:156` | `KinoPlayButton(` |

P18 moves torrent stats inside the safe area and below the title. P19 reserves room for subtitles above the seek bar and chapter title.

**Upstream drift.** `PlayerControlsOverlay` (:2907), `SeekOverlay` and its host (:3748, :3791), the clock (:3808, :3860) and `HeroContentSection` stay in place, unused. Store a hash of each function body in `check.mjs` and fail when one changes, so a new upstream button is never missed silently. Suppress unused warnings only if the build treats them as errors.

---

## Screen 1: player controls

### Layout, 960x540

Distances from the bottom edge unless noted.

| Element | Position | Spec |
|---|---|---|
| Top scrim | y 0 to 200 | black .80 at 0, .64 at .60, .30 at .80, 0 at 1 |
| Title block | x 48, y 27, ends by y 115 | title 28/36, 4, episode line 18/24, 4, badges and year 14/20; one line each. Width 600, or 300 when a party is active |
| Clock | end 48, y 27 | time 16 sp tabular, "Ends at" 14 sp, end aligned |
| Bottom scrim | 220 high | 0 at top, .62 at .33, .86 at bottom |
| Skip or next | 156 up | at x 48, or end 48 for next |
| Chapter title | 119 to 139 | 14/20 bone, one line |
| Seek row | 87 to 119 | elapsed 72, gap 12, bar 696, gap 12, total 72 |
| Button row | 27 to 75 | 48 circles, gap 8 |
| Action name | after last button, 16 gap, to x 912 | label role, one line |

Scrims are static brushes with no animation of their own. All text on them is bone. The seek-only overlay draws the bottom scrim and seek row at the same position, so the bar does not jump when controls appear.

Report `titleRightPx = 0` for subtitles, because the title is no longer at the bottom. Clearance is the top of the seek block plus 8 dp. The title stays visible during skip intro.

**Page A,** shown when it applies, in this order: Play/Pause, Next episode, Subtitles, Audio, Chapters, Sources, Disc titles, Episodes, Party, More. Ten buttons take 552, leaving a name slot of about 296.

**Page B** replaces page A when More opens: Play/Pause at the same x, Speed, Aspect ratio, Switch engine, Open externally, Stream info, Report, Close. Eight take 440.

Active states: party on shows an 8 dp green dot at the icon's top end; subtitles on uses the filled glyph. Next to the Report button, the report code uses the action name slot.

### Focus map

| From | Up | Down | Left/Right | OK | Back |
|---|---|---|---|---|---|
| Any button | seek bar | hide controls | next button, stops at ends | act | page B: page A with More focused. Page A: hide |
| Seek bar | skip or next if visible, else hide | last button used | preview seek; release commits | play/pause | hide |
| Skip or next | hide | seek bar | none | act | hide |

- Controls open on Play/Pause. Page B opens on Speed.
- Closing a panel focuses the button that opened it. Memory clears when controls hide.
- Opening Speed or another panel from page B sets `showMoreDialog` to false, so page A is back when it closes. The memory then focuses More. If the remembered button is no longer in the row, use Play/Pause.
- Play, pause, rewind and forward keys work while a panel is open (P5). Do not intercept D-pad keys there.
- Live: up from a button goes to skip or next if visible, else stays.
- Every key press resets the hide timer, as upstream does.

Keep from upstream: long press on Subtitles toggles them; `PlayerScrubRates.deltaMsForKeyRepeat`, `OnPreviewSeekBy`, `OnCommitPreviewSeek`; the engine confirm dialog; the show rules for next episode, disc titles, chapters and report; `localizeEpisodeTitle` and `contentTextDirection`; transport rows always LTR.

### States

| State | Result |
|---|---|
| Loading or buffering | Same layout; upstream spinner; bar shows last known values |
| Long title | Ellipsis at 600; episode line the same |
| No episode, year or badges | Line removed; block stays top aligned |
| Unknown length | Elapsed only; total slot empty; no "/ 0:00"; plain track |
| Live | No bar. Seek row holds an 8 dp green dot and `player_live_watched`; not focusable |
| Error | Upstream overlay, with P14 and P15 fixing its buttons |
| Artwork | Not used here |

### Performance

Read the timeline only in the seek row, time text and clock. The button row must not recompose as time passes; check with a recomposition counter in the screenshot test.

---

## Screen 2: details hero

### Layout, 540-high list item, bottom aligned

Content starts at x 48 and ends 27 from the bottom. Worst case, with everything present:

| Element | y | Spec |
|---|---|---|
| Logo, or title text | 95 to 191 | logo max 96 high and 384 wide, start aligned; text is display, max 2 lines |
| Meta, 1 or 2 lines | 207 to 255 | 16/24: year, runtime, age rating, genres, status |
| Credit line | 267 to 289 | 14/20 secondary, one line, width 472 so it stays on the .74 scrim |
| Ratings | 297 to 321 | upstream `MDBListRatingsRow` |
| Synopsis | 333 to 441 | 16/24 bone, 3 lines, width 544, Read more below |
| Actions | 461 to 513 | 52 high, gap 12 |

Missing elements close up; the action row never moves. Do not give rows fixed heights, so larger font scales grow upward. If content exceeds 513, reduce the synopsis to 2 lines, then the logo to 72.

**Actions, in upstream order:** Play, then Library, Watched, Rate, Trailer, Random episode as 52 icon buttons when available, then the action name slot 16 after the last one, ending at x 912.

**Play.** At least 140 wide, ControlPrimary at rest, bone fill when focused. When `nextToWatch.isResume`, draw a 3 dp progress line 6 dp above the bottom edge, inset 24. Use the progress colour at rest and ink when focused.

**Scrims, own layer behind the text, background colour:**
- Horizontal: .74 from 0 to x 520, .62 at 608, 0 at 860. Mirror in RTL.
- Vertical: 0 at y 400, .78 from y 450 to 540, so the action name stays readable past x 608.
- Both hidden while the trailer plays.

### Focus map

| From | Up | Down | Left/Right | OK |
|---|---|---|---|---|
| Any action | Read more if the text is cut, else nothing | season tabs or next section | next action, stops at ends | act |
| Read more | nothing | Play | none | full synopsis |
| Section below | Play | | | |

- Opens on Play. If Play is disabled it still takes focus, showing the 3 dp ring.
- Keep upstream's long press and MENU key on Play and Library, including the swallowed key-up, `FocusRequester.Cancel` on up, and the `restorePlayFocusToken` effect with `requestFocusAfterFrames()`.

### States

| State | Result |
|---|---|
| Loading | Upstream backdrop and skeleton |
| Long title, no logo | Display, 2 lines, ellipsis; also when the logo fails to load |
| No artwork | Plain background, no filler; layout the same |
| Not playable | Disabled Play with the upstream text |
| Library, watched or rated | Filled glyph, check and 60% outline; name says the action that will happen |
| Watched pending | Disabled, same width |
| Live or upcoming | Upstream Play text; no resume line |
| Trailer | As upstream: logo to 60 and the Back hint, or the block slides 140 and fades when `hideLogoDuringTrailer`; the rest leaves composition |
| Error | Upstream `ErrorState` |

---

## Screenshots that prove it

Roborazzi, 960x540 dp at density 2 (1920x1080). Name them `area_state.png`. Compose previews of the stateless composables are enough; no emulator.

**Tokens (6):** button and icon button in all seven states; the same in greyscale; chip and card focus; settings; modern home; grid home. Check the last three for clipped text.

**Player (18):** rest over a white frame; rest over a dark frame; focus on Play, on Audio, on the seek bar; those three in greyscale on one sheet; page B; live; unknown length; long German title; Arabic; skip with controls; seek only; party with a long title; Violet theme; Crimson theme; font scale 1.3; party, guide and clock together at the top.

**Details (14):** movie; series with resume; text title on 2 lines; pure white backdrop; no artwork; all ratings and both meta lines; focus on Play, on Watched, on Read more; watched selected beside selected and focused; not playable; trailer; Arabic; German at font scale 1.3.

**Accept when:**
- With a 48/27 overlay, no text or resting control crosses the line; focus rings and scale stay inside 34/19.
- Focus can be found in under a second in every greyscale image.
- Text measured on the white-frame images is 4.5:1 or better.
- No clipped or overlapping text; no text under 12 sp; nothing but codes at 12.
- Focus tests drive both maps with key events, including panel close and Back from page B.
- `node scripts/kino/check.mjs`, the unit tests and `assembleFullDebug` pass.

If bodySmall at 14 clips rows, set it to 13 in `kinoTenFoot()` for the whole app and report which rows. Do not patch rows one by one.

---

## Later briefs, one builder each

Each uses `kino-tv-design.md`, adds hooks to `check.mjs`, and ends with rest, focused, selected, German and Arabic screenshots.

1. **Navigation rail.** `KinoRailButton` replaces the legacy drawer row. The selected route keeps its leading mark when focus moves. Test six destinations and the profile at both 540 and 450 dp high.
2. **Player side panels.** Chapters, episodes, sources and subtitle sync use 48 dp at the screen edge and 27 dp vertically. Audio and subtitle style have separate insets. The chapter test opens on the active item and selects the next one. Verify each other panel and its return path with a remote.
3. **Home.** 48/27 in modern, grid (`GridHome` :235) and classic (`ClassicHome` :592); `GridContinueWatchingSection.kt:136` titles to 14 sp. Layout choice, order and poster settings stay.
4. **Settings.** `SettingsDesignSystem.kt:231`, `SettingsScreen.kt:427-431`, and the add-on manager at :457 to 48/27. Rows min 56.
5. **Filter chips.** `P/ui/components/SourceStatusFilterChip.kt:102`: apply the chip states.
6. **Pause overlay and next-episode card.** Text to 14 sp or more; make the cast row reachable or not focusable (`PauseOverlay.kt:82, :269`).
7. **Synopsis overlay and profile stats.** `Synopsis.kt:134, :339` padding; 8 and 9 sp labels to 12 or more.
8. **Search, library, empty and error states.** Screenshots first; change only what breaks a rule in `kino-tv-design.md`.

## Owner decisions

Build with the default unless told otherwise.

1. Synopsis goes from 8 lines to 3 plus Read more. Default: yes.
2. The player title moves from bottom to top. Default: yes.
3. Small text grows by 2 sp across the app. Default: yes, with the 13 sp fallback.
4. Rename the "White" theme to "Kino", as in the phone app. Default: no, keep the name.
