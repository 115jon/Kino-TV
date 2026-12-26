# Kino TV design

The details hero, player controls, navigation rail and chapter picker have been rendered in Robolectric.
Check the remote, playback and physical overscan on a TV before release.
Canvas 960x540 dp, seen from 3 m, driven by a D-pad. See the [screen brief](kino-tv-ui-brief.md) and [ten-foot audit](kino-tv-audit.md).

## Point of view: one lit thing

The Kino mark is bone-paper letters on black, crossed by a projector's green beam. The app follows it.

- **Bone is where you are.** One object on screen has a bone fill or a bone ring: the focused one.
- **Green is what is playing.** Progress, watched marks, live and loading. Never focus, never decoration.
- **Everything else is the dark room.** Artwork is the only other bright thing.
- Controls are square-cut with small rounding, like the K. Only player transport buttons are round, like the O.

Navigation, features, settings, home layouts and the user's theme, font and poster choices do not change.

## Colour

Contrast is WCAG 2, computed. Columns: on background / elevated / card / control.

| Role | Hex | Contrast | Use |
|---|---|---|---|
| background | #0C0C0C | | screen |
| elevated | #141914 | | panels, dialogs |
| card | #1D231A | | cards, rows |
| control | #262C23 | | button at rest |
| controlPrimary | #30372E | bone on it 10.51 | main button at rest |
| focusBackground | #3A4336 | bone on it 8.84 | upstream rows, always with the ring |
| textPrimary (bone) | #F1EDE6 | 16.76 / 15.27 / 13.76 / 12.27 | titles, body, labels |
| textSecondary | #C4C1B8 | 10.87 / 9.90 / 8.92 / 7.95 | supporting text |
| textTertiary | #9A9D93 | 7.10 / 6.46 / 5.83 / 5.19 | minor text; not on focusBackground (3.74) |
| disabled | #6B6E66 | 3.77 / 3.43 / 3.10 / not used | decoration only; disabled labels use textTertiary |
| focusFill | #F1EDE6 | ink on it 16.76 | focused control |
| ink | #0C0C0C | | content on focusFill |
| playing | #A5DC96 | 12.37 / 11.26 / 10.15 / 9.05 | progress, watched, live, loading |
| error | #F08A80 | 8.06 / 7.34 / 6.62 / 5.90 | error text, always with an icon or words |

**Themes.** These accents replace only the default "White" theme. The other themes keep their own accents and focus background. Text neutrals become warm in every theme, because upstream shares them. Focus fill is bone in every theme; upstream's Play and player focus are already white in every theme.

**Progress colour rule.** Use the theme accent. If the accent is one solid colour with luminance below 0.25, use that theme's `focusRing` instead. Violet, rose and crimson fail on the player scrim without this (1.79, 2.55, 2.99).

**Text over video or a backdrop.** Assume the frame behind is pure white.

| Black scrim | bone | secondary | green |
|---|---|---|---|
| .62 | 5.31 | 3.44, fails | not used |
| .70 | 7.24 | 4.70 | 5.34 |
| .78 | 10.05 | 6.51 | 7.41 |
| .86 | 13.30 | 8.62 | 9.81 |

Over video, all text is bone; build hierarchy with size and weight. On a page backdrop, whose scrim is #0C0C0C and not black, secondary is allowed only where the scrim is .74 or more.

## Type

The user's font stays. Sizes in sp, size/line.

| Role | Size | Weight | Use |
|---|---|---|---|
| display | 40/46 | bold | details title without a logo, max 2 lines |
| title | 28/36 | semibold | player title, panel title |
| section | 20/28 | semibold | row headings |
| bodyLarge | 18/24 | medium | episode line in the player |
| body | 16/24 | regular | synopsis |
| label | 16/22 | semibold | buttons, action name |
| meta | 16/22 | medium | year, runtime, times |
| caption | 14/20 | medium | poster titles, credits, helper text |
| badge | 12/16 | semibold | codes only: 4K, HDR, S1E4 |

- Anything a viewer must read is 14 or larger. 12 is for codes. Nothing is smaller.
- Times use `fontFeatureSettings = "tnum"` in a fixed-width slot, so digits do not shift.
- Sentence case. No all-caps labels, no small line above a heading.
- Upstream styles move up through one hook: labelSmall 10 to 12, labelMedium 12 to 14, bodySmall 12 to 14.

## Space and shape

- Steps: 4, 8, 12, 16, 24, 32, 48.
- Safe area: 48 left and right, 27 top and bottom. Text and resting controls stay inside it. A focus ring or focused scale may reach into the margin, but never past 34 at the sides or 19 at top and bottom (3.5%, where some TVs crop). Artwork and scrims may bleed.
- Gaps: 8 between icon controls, 12 between main actions, 24 between groups.
- Radius: control 10, chip 10, badge 4, panel 16 on the inner edge only, transport button a circle. Posters keep the user's radius.
- No cards inside cards, no shadows for depth, no live blur, no glass.

## Focus

Every state must still read in a greyscale screenshot. Colour never carries it alone.

| State | Control | Artwork | Upstream row |
|---|---|---|---|
| rest | control fill, bone content | none | upstream fill |
| focused | bone fill, ink content, scale 1.06 but never more than 2 dp wider per side, name shown | 3 dp bone ring outside a 2 dp black keyline, plus the current scale | focusBackground, 3 dp ring |
| pressed | as focused, scale .98 | scale .98 | upstream |
| selected | rest fill, 2 dp outline in bone 60%, check or filled glyph | check badge | check |
| selected and focused | bone fill, ink check or filled glyph, no outline | ring and check | ring and check |
| disabled | control fill, textTertiary content at full strength (the label can carry the reason) | not used | textTertiary content |
| disabled and focused | the same, plus 3 dp ring, no scale | not used | ring |

- Selected never uses a bone fill. That is what keeps "you are here" apart from "this is on".
- Never draw a white or bone ring around a bone fill; it cannot be seen.
- **Action name.** Rows of icon-only buttons show the focused button's name in one fixed slot at the end of the row. The row never shifts and long translations have room.
- Something focusable is always focused. Closing a panel returns to the button that opened it.

## Motion

| What | Time | Easing |
|---|---|---|
| focus in | 130 ms | CubicBezier(.2, 0, 0, 1) |
| focus out | 100 ms | same |
| press | 80 ms | same |
| overlay fade | 200 ms | linear alpha |
| side panel | 220 ms slide and fade | same as focus |

- Nothing loops except loading. No entrance animation on lists.
- Read animated values inside `graphicsLayer` or draw lambdas only, so a frame never recomposes.
- **Reduced motion:** when the system animator scale is 0, everything snaps. Compose `tween` already does this. Kino code must not use `FixedMotionDurationScale` or time visuals with `delay()`. Fill, ring and name still change.

## Components

**Button.** Height 52, min width 52, horizontal padding 24, icon 24, icon gap 10, radius 10, label role. One line, ellipsis at 280 max. Main button uses controlPrimary at rest and is first in its row.

**Icon button.** 52x52 radius 10 on pages, 48 circle in the player. Glyph 24. Always has a content description, which is also its action name.

**Poster card.** The user's size and radius. Title caption 14, one line, full title on focus only if the layout already does that. Focus ring 3 with keyline 2. Progress line 4 high, green on black .6. Watched check top end. With no artwork, card fill and the title centred, up to 3 lines.

**Rail and row.** Heading in the section role, 12 above the cards, first card at 48. Card gap 12. Leave 8 above and below for scale and ring. Focus keeps its column when a row is re-entered.

**Navigation rail.** Selected is a bone glyph with a 3x20 bone mark at the start edge. Focused is a bone fill with ink. Open rows are 48 high. The legacy rail starts at 48 and measures 96 closed or 240 open. Keep the profile inside the top margin without an extra spacer so six destinations fit at 450 dp high.

**Chip.** Height 40, padding 16, radius 10, 14 sp. Selected shows a check and the 60% outline. Focused shows the bone fill.

**Side panel.** Full height, 520 wide, elevated fill, scrim black .45. Padding 27 top and bottom, 24 inner side, 48 screen-edge side. Title role heading. Rows min 56, 16 sp first line, 14 sp second. Opens on the current choice.

**Seek bar.** Focus band 32 high. Track 6 at rest, 10 focused, radius half. Thumb is a 20 bone circle with a 3 black ring, only when focused. Played is the progress colour, buffered white .16 over the track, track white .24, chapter gaps 3. Elapsed and total sit either side in 72-wide slots, 16 sp tabular. The bar never carries text on top of it.

## Copy

- Reuse upstream strings, so all translations keep working. Add a string only when none exists, in `app/src/kino/res/values/strings.xml`, prefixed `kino_`.
- Name the action: "Add to library", not "Library". Errors say what happened and what to press next.
- Allow 40% more length for translation. Ellipsis goes at the end; never shrink text to fit.
- Mirror layouts in RTL. Player transport, seek bar and times stay left to right.

## Do and don't

| Do | Don't |
|---|---|
| Invert the focused button from dark to bone | Put a white ring on a white button |
| Use green for the resume line inside Play | Make the Play button green |
| Dim behind text with a static gradient | Blur the video or backdrop |
| Show one name slot for icon buttons | Add a label under every icon |
| Replace a full row with a second page | Let a row run off screen |
| Leave a missing backdrop plain | Fill it with a pattern or gradient art |
| Put new UI in `com.nuvio.tv.ui.kino` with a one-line hook | Rewrite an upstream composable in place |

## Remaining screens

In build order, after the two in `kino-tv-ui-brief.md`. Briefs are at the end of that file.

| Screen | Needs |
|---|---|
| Player side panels | Confirm initial focus and return to the opener on a TV, including audio and subtitle dialogs |
| Home, all three layouts | Safe area, title sizes, ring and keyline |
| Settings | 48/27 padding, row height after the type lift |
| Filter chips | Selected and focused look the same now |
| Pause overlay, next-episode card | 11 sp text; cast row cannot be reached |
| Synopsis overlay, profile stats | Safe area; 8 and 9 sp labels |
| Search, library, empty and error states | Tokens only, then check |
