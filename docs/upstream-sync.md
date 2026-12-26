# Kino TV: syncing upstream Nuvio TV

Kino TV is a fork. `origin` is upstream (`NuvioMedia/NuvioTV`, fetch only, never push). `fork` is
`115jon/Kino-TV`, where `main`, sync branches, tags and releases live. Setup and releases are in
[operations/kino-tv.md](operations/kino-tv.md).

The rule: keep Kino's identity and Kino-only fixes, take upstream's behavior around them.

## Which upstream we follow

The newest upstream **release tag**, beta or stable: `node scripts/kino/upstream-tag.mjs`. Never a loose
commit on `dev`.

- Upstream tags betas on `dev`. A tag gives us a fixed revision with release notes and artifacts.
  Between tags, `dev` can contain incomplete changes. On 2026-12-24 the tip matched `1.2.0-beta.10`.
- At that point upstream `main` was on 1.1.1, a month old and 1,083 non-merge commits behind the beta.
  Waiting for stable releases would make each merge substantially larger.
- Kino TV started from `dev` during a beta, so our users are already on that line.

A beta can still have a bad regression. Before shipping a sync, read the notes of any tag newer than the one
merged. If they fix something serious in ours, merge that tag too. To hold a release on the stable line use
`upstream-tag.mjs --stable`; it only works while `main` has not taken a newer beta.

## Where we are

Tracking is plain git ancestry, nothing else:

- `git rev-list --count main..<tag>`: upstream commits not merged yet.
- `git log --no-merges <tag>..main`: Kino-only commits.
- `git merge-base main <tag>`: the last upstream commit absorbed.
- `git log kino/pre-sync-<date>..main`: what a given sync brought in.

## Merge

`.github/workflows/upstream-sync.yml` tries this every Monday and opens a pull request only after the
merge and Kino identity check both pass. Conflicts, a failed identity check or a checker crash leave the
branch unpublished and open or update the manual sync issue. By hand, with commits through the `commit` CLI only (no `git add`, `git commit`,
`git checkout` or `git restore`):

1. `git fetch origin --tags`, `git fetch fork`. Stop if `main` is dirty or an earlier `sync/upstream-*` branch
   on `fork` still waits for review. A branch whose upstream parent the new tag contains is superseded.
2. `git config rerere.enabled true`. `git tag kino/pre-sync-<YYYYMMDD> main`, then branch
   `sync/upstream-<YYYYMMDD>` from `main`. Never rebase `main`.
3. `git merge --no-ff --no-commit <tag>`.
4. `node scripts/kino/deleted-paths.mjs apply` drops the files Kino deleted.
5. `node scripts/kino/sync-strings.mjs` resolves translations. Our only change to them is the rebrand, so the
   result is upstream's file rebranded. It refuses a file that holds any other Kino edit.
6. Resolve the rest by reading both sides: `git diff <merge-base> main -- <path>` for ours,
   `git log -p <merge-base>..<tag> -- <path>` for upstream's reason. If upstream rewrote or moved the code, take
   upstream and port our hunk to where the code went. If the conflict is only branding, take upstream and brand
   it again.
7. `commit resolve --take <paths>`, `commit continue`.
8. Follow-ups, each its own commit: `node scripts/kino/rebrand.mjs` for strings that merged without a conflict,
   then whatever `node scripts/kino/check.mjs` reports, then compile and test fixes.

## What is ours

`scripts/kino/check.mjs` holds the exact list (`HOOKS`) and fails by name when a merge drops one. In short:

- **Identity**: the Kino block in `app/build.gradle.kts` (application ID, version from `release/versions/`,
  updater repository), `KinoBrand` for the name other services see, `FORK_NOTICE.md`, `README.md`.
- **Updater**: the `android-tv-` tag prefix in `VersionUtils`, the `Kino-TV-` asset choice in `AbiSelector`.
  Only production full builds offer these updates. Debug and benchmark use the separate `.debug` ID.
- **Promo off**: `supportNuvioEnabled = false` in both `AppFeaturePolicy` files, `KinoFeaturePolicy` and
  `KinoMemberAccess`.
- **Fixes**: libass margins are applied only when they change (`libassMarginsNeedApplying`). The subtitle retimer also
  preserves uniform cue offsets between activity bins (`activitySearchPreservesExactCueOffsetsBetweenBins`).
- **Images**: launcher icons, banners, wordmarks in `src/main/res`; everything in `app/src/kino/res`.
- **Release**: our four workflows, `.github/release-please/`, `release/versions/`, `scripts/kino/`.
- **Deleted**: `scripts/kino/deleted-paths.txt`.

To replace an upstream resource, put a file of the same name in `app/src/kino/res`. It wins over
`src/main/res` and can never conflict. Put new Kino code in new files and call it from upstream's with one
line. Add that line to `HOOKS`.

`check.mjs` also fails on any brand text in Kotlin and any logo, splash, banner or launcher image that is not in
`scripts/kino/reviewed-brand.json`. For each: brand it, or keep it because it is an internal name. Then run
`check.mjs --review` and read the diff of that file.

## Verify

```
node --test scripts/kino/*.test.mjs
node scripts/kino/check.mjs
node scripts/kino/release-version.mjs verify --baseline-ref=main
python3 -m unittest discover -s tests -p 'usenet_prebuilts_test.py'
./gradlew --no-daemon --max-workers=6 -Dorg.gradle.jvmargs="-Xmx4g -XX:+UseParallelGC" -Pkotlin.compiler.execution.strategy=in-process :app:testFullDebugUnitTest
./gradlew --no-daemon --max-workers=1 -Dorg.gradle.jvmargs="-Xmx4g -XX:+UseParallelGC" :app:assembleFullDebug
```

Compare failing unit tests with a run on the bare upstream tag before calling one ours.

On bare `1.2.0-beta.10`, 7 of 41 comparison tests failed. Six were stale fixtures in
`TraktAuthServiceTest`, `PlaybackAvailabilityViewModelTest`, `SimklLibraryServiceTest` and
`PlayerSettingsDiagnosticsIsolationTest`. The seventh was a 50 ms timing error in
`AutoSyncReliabilityAndEdgeCasesTest`. Kino preserves exact offsets between activity bins when every
cue agrees and the match is confident. Keep the original timing tolerance when comparing future tags.

The airing-date fixture now uses UTC, matching the production date boundary. The three gradient tests
that used to require membership now exercise editing and saving with Kino's open theme policy.

Three integration checks require external inputs. The frame-rate probe is explicitly ignored upstream
and requires a live debrid session. The Matroska corpus test reads `MKV_CUES_DIR`. The library contract
test requires a disposable PostgREST endpoint and its test credentials. Skips here leave those paths
unverified. Do not use a production library for the contract test.

The 2,500-entry playback test measures wall time against a 20 ms limit. It can fail under concurrent
load. Rerun the suite with one worker and no parallel test overrides, and report both results.

With a 4 GB Gradle heap, packaging the APKs can run out of memory after a long compile. Build them in their own run
with `--max-workers=1` and `-XX:+UseParallelGC` in `org.gradle.jvmargs`. If it still fails, stop the daemon and run it
again: only the packaging is left.

On a real TV, from the version users have now: the in-app update to the new build with its settings kept, sign-in,
Continue Watching, one stream with ASS subtitles (a line must vanish when it ends), Dolby Vision or HDR if the TV
has it, the launch splash. An emulator cannot show decoder, HDR, frame rate or updater behavior.

Keep the sync branch and tag local until the owner authorizes publication to `fork`. Get explicit approval
before merging to `main`. A debug APK cannot test a production upgrade. That check needs a newer build
signed with the existing release key.

## Known traps

- **A clean merge is not a clean brand.** 1.2.0-beta.7 added an animated Nuvio splash and beta.3 sent "Nuvio"
  to Plex. Neither conflicted. That is why `check.mjs` lists what a person has reviewed.
- Android strings may live anywhere under `res/values*`, including `usenet_sources.xml`. Keep the launcher
  label consistent across translations and check the profile editor for new references to upstream's web panel.
- Upstream adds workflows. In our repository they would run with our token; `check.mjs` allows only our four.
- The app and the sync backend move apart. Compare the RPC names and fields in `data/remote/supabase` and
  `core/sync` with the previous tag. beta.10 sends `status` and `status_updated_at` with every library item; a
  server that rejects them would stop all library pushes. Save one title on a TV and check it on the phone app.
- Upstream bumps `versionCode` and `versionName` in `defaultConfig`. The Kino block overrides both, so take theirs.
- User-Agent strings stay `NuvioTV/<version>`: add-ons match on them. The deep link scheme stays `nuvio://`.
- Our edits change what upstream's tests assert (client names). Update the assertion in the same commit.
- `values-bg/strings.xml` is CRLF upstream. Keep it, or the whole file conflicts next time.
- A build downloads `sherpa-onnx` and the Usenet engine from GitHub, checked by SHA-256. Offline builds need them
  cached in `app/build` and `native/usenet/prebuilt`.
- The SDK needs platform 36 and build-tools 35.0.0. If the shared SDK lacks them, link it into a user folder and
  install them there, then point `sdk.dir` at it.

## Audit of the 2026-12-24 sync

Merge `743426181` joins `kino/pre-sync-20261224` (`407b6c479`) and `1.2.0-beta.10` (`29184842c`).
Use `git log --no-merges 29184842c..407b6c479` to enumerate the original fork commits and
`git diff 29184842c..sync/upstream-20261224 -- <path>` to inspect the surviving changes.

| Fork commit | Evidence after the merge |
| --- | --- |
| `5f8b62980` | Kino's PR template remains. The deleted-paths check guards the removed upstream contribution files and workflows. |
| `ca12c2e13` | The version files and manifest generator still live outside upstream Gradle configuration. |
| `7963a893d` | All four Kino workflows remain. Release now checks the Usenet sidecars and weekly sync checks identity. |
| `fef0e71af` | The GPL fork notice remains and the rebrand script now covers all Android values XML. |
| `f6e7273e6` | Kino README, launcher, banner, wordmarks and strings remain. A flavor overlay replaces the new splash. |
| `1c4770d74` | The production application ID and updater owner and repository are set in the Kino variant block. |
| `5a5c566bf` | Both flavors hide support. The profile, legal, membership and artwork controls use Kino policy. |
| `cede4cd4e` | `KinoMemberAccessTest` and `ThemeSettingsViewModelTest` cover theme access and saving gradients without membership. |
| `eb332ca8d` | The setup and release guide remains in `operations/kino-tv.md` and links here for sync steps. |
| `7be858671` | The 0.1.0 entry remains in the changelog. The later 0.1.1 release supersedes its version. |
| `ea7b402f4` | Build 2 belonged to 0.1.0. The later release raised it to 3. |
| `dd54b8a95` | `AbiSelector` still prefers the Kino APK. `KinoUpdateRepositoryTest` uses upstream's current API. |
| `6ddf0c9d1` | `KinoReleaseTagTest` covers the Android TV tag prefix and channel selection. |
| `42241af6c` | The updated libass library still reapplies margins. The player guard and `LibassOverlayGeometryTest` remain. |
| `fe770f944` | The release manifest, changelog and canonical version still identify 0.1.1. |
| `b6f265a42` | The release verification script checks 0.1.1 build 3 against the pre-sync baseline. |

The old sync's upstream parent `1b6982960` is an ancestor of the new tag. Only the old merge commit
`0a72b53f4` is unique to that branch. The separate subtitle fix `42241af6c` was already in the pre-sync
baseline. Neither old branch needs merging.
