# Kino TV at ten feet

This audit compares the Android TV source at `1a5dbddc1` with the revamp. It covers the default
theme, legacy navigation rail, details, playback and selected panels. Reference dimensions are
960 × 540 dp. Fixtures also exercise an 800 × 450 dp screen, Arabic layout and German at 130% type.
The snapshots use fake media and a simulated D-pad. No physical TV or accessibility service was attached.

## Findings on the branch

| Area | Score out of 4 | Evidence |
| --- | --- | --- |
| Accessibility | 2 | Focus and selection are distinct in the new rows. Small profile labels and an unreachable cast row remain. TalkBack still needs a device pass. |
| Performance | 3 | Playback ticks leave the button row alone in the fixture. Measure startup and frame pacing on a low-end TV. |
| Theming | 3 | Kino controls use shared roles. Focused chapter title and time contrast measured 8.84 and 5.73 to one in the default theme. Some upstream dialogs still use literal colors. |
| Android TV navigation | 3 | The new controls handle D-pad, Back and media keys. Check hardware key delivery and focus transfers to real panels. |
| Adaptivity | 2 | Play stays visible at 450 dp high. Settings and two home layouts still have narrow edge margins. |

The combined score is 13 out of 20. It reflects source and fixture coverage only.

## Fixed in this round

| Original issue | Change | Regression coverage |
| --- | --- | --- |
| Play was white before and after focus. A 540 dp hero also pushed Play below short viewports. | Invert focused controls and cap the hero at screen height. | `KinoDetailsFocusTest`, `KinoDetailsScreenshotTest` |
| The player title and seek display could disappear over bright frames. More could overflow one row. | Put the title over the top scrim, give seeking its own scrim and split actions into two pages. Place party notices below the title. | `KinoPlayerScreenshotTest` covers the controls. Try a long party message on a TV. |
| Closing a panel returned to Play. A delayed request after More could steal focus from the next button. | Restore the opener once. Up from seek falls back to hiding controls when the next card is absent. | `KinoPlayerFocusTest` covers the row and a missing requester. Test Back through the complete player on a TV. |
| Subtitle delay consumed media keys. | Dispatch media keys before the delay handler while preserving error and end prompts. | Helper tests and the player hook check. Verify physical keys in the overlay. |
| Poster captions were about 12 sp. Selection was brighter than focus in the legacy rail. | Remove the caption multiplier. Reserve a solid fill for focus and mark the active route separately. | `KinoTokensScreenshotTest`, `KinoRailTest` |
| Player panels reached into the overscan margin. The current chapter label was hard to read on focus. | Use shared insets and contrast-tested text. Keep the playing icon and progress bar. | `KinoPanelTest` opens at chapter nine, moves down and selects ten in three locales. |

## Remaining work in priority order

Source positions refer to the original branch point. Search by symbol after a sync.

| Priority | Location and impact | Next check or fix |
| --- | --- | --- |
| P1 | `SettingsScreen.kt` 427–431 and `SettingsDesignSystem.kt` 231 use 32/24 dp edges. `GridContinueWatchingSection.kt` 136 and classic home also risk cropping. | Use 48/27 dp for resting controls and exercise each home layout with overscan enabled. |
| P1 | `AccountSettingsContent.kt` 263 and 346 use 8–9 sp for profile statistics. | Raise descriptive text to 14 sp and check the longest translations. |
| P2 | `PauseOverlay.kt` 82 and 269 expose a cast row with no clear D-pad path. | Make the row reachable or remove its focus targets. Verify return to playback. |
| P2 | `SourceStatusFilterChip.kt` 102 gives focus and selection similar emphasis. `Synopsis.kt` 134 has a faint focus treatment. | Apply distinct selected and focused states. Check in greyscale. |
| P2 | `MotionFocusTokens.kt` 48 defines a reduced-motion value with no clear consumer. | Test system animation scale zero during panel and focus transitions. |
| P3 | The three-second player timeout leaves little time to find infrequent actions. | Time a trip from Play through More to speed settings with a real remote. |

## Reproduce

Run `./gradlew :app:testFullDebugUnitTest --tests 'com.nuvio.tv.ui.kino.*'` with the shared build
limits in the sync guide. Inspect `app/build/outputs/roborazzi`. These tests record images and assert
focus and geometry. They do not compare every pixel against golden images.

On a TV, move from content into the rail and back, open details, start playback and try both pages.
Close each panel with Back, then press Left immediately. Verify party messages, Skip and next episode
together, subtitle delay, seek commit on release, live streams and hardware media keys. Repeat over
a bright frame with overscan, large text and animations disabled. Check TalkBack announcements for
the route, focused action and selected item. Test HDR and subtitle clearance with real playback.
