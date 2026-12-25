# Kino TV: syncing upstream Nuvio TV

Kino TV is a fork. `origin` is upstream (`NuvioMedia/NuvioTV`, fetch only, never push). `fork` is
`115jon/Kino-TV`, where `main`, sync branches, tags and releases live. Setup and releases are in
[operations/kino-tv.md](operations/kino-tv.md).

The rule: keep Kino's identity and Kino-only fixes, take upstream's behavior around them.

## Which upstream we follow

The newest upstream **release tag**, beta or stable: `node scripts/kino/upstream-tag.mjs`. Never a loose
commit on `dev`.

- Upstream works on `dev` and tags a beta there every few days. Each beta runs on 25,000 to 40,000 devices
  and is mostly fixes for the one before it. A commit between two tags has had no such test.
- Upstream `main` only moves for a stable release or a hotfix, and `dev` contains it. On 2026-12-24 it was at
  1.1.1, a month old, without 1,083 of upstream's non-merge commits. Following it means large, rare merges.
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

`.github/workflows/upstream-sync.yml` tries this every Monday and opens a pull request, or an issue when a
person is needed. By hand, with commits through the `commit` CLI only (no `git add`, `git commit`,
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
- **Promo off**: `supportNuvioEnabled = false` in both `AppFeaturePolicy` files, `KinoFeaturePolicy` and
  `KinoMemberAccess`.
- **Fixes**: libass margins are applied only when they change (`libassMarginsNeedApplying`).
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
./gradlew :app:testFullDebugUnitTest :app:assembleFullDebug
```

Compare failing unit tests with a run on the bare upstream tag before calling one ours.

At 1.2.0-beta.10 the full suite has 8 failures, all upstream's: `TraktAuthServiceTest` (2),
`PlaybackAvailabilityViewModelTest` (2), one each in `SimklLibraryServiceTest`, `AutoSyncReliabilityAndEdgeCasesTest`
and `PlayerSettingsDiagnosticsIsolationTest`, and one in `ContinueWatchingAiringRulesTest` that fails only while the
UTC date is ahead of the local one (after 18:00 in US Central winter time). Three member-only theme tests are skipped,
because Kino opens those themes.

With a 4 GB Gradle heap, packaging the APKs can run out of memory after a long compile. Build them in their own run
with `--max-workers=1` and `-XX:+UseParallelGC` in `org.gradle.jvmargs`. If it still fails, stop the daemon and run it
again: only the packaging is left.

On a real TV, from the version users have now: the in-app update to the new build with its settings kept, sign-in,
Continue Watching, one stream with ASS subtitles (a line must vanish when it ends), Dolby Vision or HDR if the TV
has it, the launch splash. An emulator cannot show decoder, HDR, frame rate or updater behavior.

Then push the sync branch and the tag to `fork`. `main` does not move until the owner approves.

## Known traps

- **A clean merge is not a clean brand.** 1.2.0-beta.7 added an animated Nuvio splash and beta.3 sent "Nuvio"
  to Plex. Neither conflicted. That is why `check.mjs` lists what a person has reviewed.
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
