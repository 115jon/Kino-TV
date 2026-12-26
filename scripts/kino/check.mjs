#!/usr/bin/env node
// Checks that a tree is still Kino TV: identity, updater, release setup, fork-only fixes and branding.
// Run it after every upstream sync. `--review` records what is there now as reviewed.
import { execFileSync } from "node:child_process";
import { createHash } from "node:crypto";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

import { listTrackedDeleted } from "./deleted-paths.mjs";
import { STRING_FILES, rebrandXml } from "./rebrand.mjs";

const REVIEWED_FILE = join(dirname(fileURLToPath(import.meta.url)), "reviewed-brand.json");
const APP = "app/src/main/java/com/nuvio/tv";

/** What Kino changed inside upstream's files. A merge that drops one of these fails here, by name. */
export const HOOKS = [
  ["application id and version", "app/build.gradle.kts", 'val kinoApplicationId = "site.x115jon.kino.tv"'],
  ["application id is applied", "app/build.gradle.kts", "variant.applicationId.set(if (isTestBuild)"],
  ["version comes from release/versions", "app/build.gradle.kts", 'output.versionCode.set(kinoVersion.getProperty("versionCode")'],
  ["updater owner", "app/build.gradle.kts", 'put("GITHUB_OWNER", BuildConfigField("String", "\\"115jon\\""'],
  ["updater repository", "app/build.gradle.kts", 'put("GITHUB_REPO", BuildConfigField("String", "\\"Kino-TV\\""'],
  ["Kino resources overlay", "app/build.gradle.kts", 'res.srcDir("src/kino/res")'],
  ["updater reads android-tv- tags", `${APP}/updater/VersionUtils.kt`, 'removePrefix("android-tv-")'],
  ["updater prefers the Kino APK", "app/src/full/java/com/nuvio/tv/updater/AbiSelector.kt", 'KINO_APK_PREFIX = "Kino-TV-"'],
  ["support pages off (full)", "app/src/full/java/com/nuvio/tv/core/build/AppFeaturePolicy.kt", "supportNuvioEnabled: Boolean = false"],
  ["support pages off (playstore)", "app/src/playstore/java/com/nuvio/tv/core/build/AppFeaturePolicy.kt", "supportNuvioEnabled: Boolean = false"],
  ["support route gated", `${APP}/ui/navigation/NuvioNavHost.kt`, "if (AppFeaturePolicy.supportNuvioEnabled)"],
  ["support entry gated", `${APP}/ui/screens/settings/AboutScreen.kt`, "if (AppFeaturePolicy.supportNuvioEnabled)"],
  ["privacy link hidden", `${APP}/ui/screens/settings/AboutScreen.kt`, "if (KinoFeaturePolicy.upstreamLegalLinksEnabled)"],
  ["terms link hidden", `${APP}/ui/screens/account/AuthQrSignInScreen.kt`, "if (!KinoFeaturePolicy.upstreamLegalLinksEnabled) return"],
  ["web panel note hidden", `${APP}/ui/screens/profile/ProfileSelectionScreen.kt`, "if (KinoFeaturePolicy.upstreamWebPanelEnabled)"],
  ["member badge hidden", `${APP}/ui/components/MemberBrandWordmark.kt`, "takeIf { KinoFeaturePolicy.memberBadgeEnabled }"],
  ["launcher artwork picker hidden", `${APP}/ui/screens/settings/ThemeSettingsScreen.kt`, "if (KinoFeaturePolicy.launcherArtworkPickerEnabled)"],
  ["supporter themes open", `${APP}/MainActivity.kt`, "KinoMemberAccess.resolveTheme("],
  ["supporter themes selectable", `${APP}/ui/screens/settings/ThemeSettingsViewModel.kt`, "availableAppThemes(KinoMemberAccess.themes("],
  ["licenses link to our source", `${APP}/ui/screens/settings/LicensesAttributionsScreen.kt`, "https://github.com/115jon/Kino-TV"],
  ["session name", `${APP}/core/auth/DeviceSessionRegistration.kt`, "KinoBrand.TV_NAME"],
  ["party guest name", `${APP}/core/party/PartyRepository.kt`, "KinoBrand.NAME"],
  ["Plex client name", `${APP}/data/mediaserver/plex/PlexClient.kt`, "KinoBrand.NAME"],
  ["Jellyfin and Emby client name", `${APP}/data/mediaserver/mediabrowser/MediaBrowserClient.kt`, "KinoBrand.NAME"],
  ["Silo client name", `${APP}/data/mediaserver/silo/SiloClient.kt`, "KinoBrand.NAME"],
  ["TorBox client name", `${APP}/ui/screens/settings/DebridSettingsViewModel.kt`, "startDeviceAuthorization(KinoBrand.NAME)"],
  ["library account label", `${APP}/ui/screens/library/LibraryScreen.kt`, "KinoBrand.NAME.uppercase()"],
  ["libass margins applied once", `${APP}/ui/screens/player/PlayerScreen.kt`, "if (!libassMarginsNeedApplying("],
  ["libass margins tag", "app/src/main/res/values/ids.xml", "player_view_libass_applied_margins_tag"],
  ["our release workflow", ".github/workflows/android-release.yml", "KINO_RELEASE_KEYSTORE_BASE64"],
  ["fork notice", "FORK_NOTICE.md", "GNU General Public License v3.0"],
  ["license", "LICENSE", "GNU GENERAL PUBLIC LICENSE"],
  // Kino's interface, see app/src/main/java/com/nuvio/tv/ui/kino
  ["UI palette", `${APP}/ui/theme/ThemeColors.kt`, "val White = com.nuvio.tv.ui.kino.KinoPalette.White"],
  ["UI bone text", `${APP}/ui/theme/PrimitiveTokens.kt`, "val white = Color(0xFFF1EDE6)"],
  ["UI tertiary text", `${APP}/ui/theme/PrimitiveTokens.kt`, "val neutral600 = Color(0xFF9A9D93)"],
  ["UI secondary text", `${APP}/ui/theme/PrimitiveTokens.kt`, "val neutral400 = Color(0xFFC4C1B8)"],
  ["UI ten-foot type", `${APP}/ui/theme/Theme.kt`, "com.nuvio.tv.ui.kino.kinoTenFoot("],
  ["UI focus ring width", `${APP}/ui/theme/FocusRingStyle.kt`, "com.nuvio.tv.ui.kino.kinoRingWidth("],
  ["UI poster title size", `${APP}/ui/components/ContinueWatchingSection.kt`, "POSTER_TITLE_SCALE = 1f"],
  ["UI poster title room", `${APP}/ui/components/ContinueWatchingSection.kt`, "POSTER_TITLE_BLOCK_HEIGHT = 32.dp"],
  ["UI focus ring keyline", `${APP}/ui/components/LightweightCard.kt`, "com.nuvio.tv.ui.kino.kinoKeylineStroke("],
  ["UI details hero", `${APP}/ui/screens/detail/MetaDetailsScreen.kt`, "com.nuvio.tv.ui.kino.KinoDetailsHero("],
  ["UI shuffle play button", `${APP}/ui/screens/detail/EpisodeShufflePreview.kt`, "com.nuvio.tv.ui.kino.KinoPlayButton("],
  ["UI player focus memory", `${APP}/ui/screens/player/PlayerScreen.kt`, "com.nuvio.tv.ui.kino.rememberKinoPlayerFocusMemory("],
  ["UI player focus after a panel", `${APP}/ui/screens/player/PlayerScreen.kt`, "try {\n                kinoFocus.restore("],
  ["UI player More focus", `${APP}/ui/kino/KinoPlayerControls.kt`, "focusMemory.requester(if (secondPage) KinoPlayerAction.Speed else KinoPlayerAction.More)"],
  ["UI player no deferred Play focus", `${APP}/ui/screens/player/PlayerScreen.kt`, "restoreStreamInfoFocus = false\n        }\n    }\n    val transparentLetterbox"],
  ["UI player next card focus", `${APP}/ui/screens/player/PlayerScreen.kt`, "postPlayOverlayMode is PostPlayMode.AutoPlay -> nextEpisodeFocusRequester"],
  ["UI player party position", `${APP}/ui/screens/player/PlayerScreen.kt`, ".padding(top = com.nuvio.tv.ui.kino.KinoPlayerMetrics.belowTitle(uiState.showControls))"],
  ["UI player media keys", `${APP}/ui/screens/player/PlayerScreen.kt`, "kinoPanelMediaKey(keyEvent, kinoPanelOpen, viewModel::onEvent)) {\n                    return@onKeyEvent true\n                }\n\n                // KEY_UP confirm for Sync Line"],
  ["UI player controls", `${APP}/ui/screens/player/PlayerScreen.kt`, "com.nuvio.tv.ui.kino.KinoPlayerControlsOverlay("],
  ["UI player seek overlay", `${APP}/ui/screens/player/PlayerScreen.kt`, "com.nuvio.tv.ui.kino.KinoSeekOverlayHost("],
  ["UI player seek clearance", `${APP}/ui/screens/player/PlayerScreen.kt`, "com.nuvio.tv.ui.kino.kinoSeekClearance("],
  ["UI player clock", `${APP}/ui/screens/player/PlayerScreen.kt`, "com.nuvio.tv.ui.kino.KinoPlayerClockHost("],
  ["UI player clock edge", `${APP}/ui/screens/player/PlayerScreen.kt`, ".padding(end = com.nuvio.tv.ui.kino.KinoSafeArea.Horizontal, top = com.nuvio.tv.ui.kino.KinoSafeArea.Vertical)"],
  ["UI player notice position", `${APP}/ui/screens/player/PlayerScreen.kt`, ".padding(start = com.nuvio.tv.ui.kino.KinoSafeArea.Horizontal, top = com.nuvio.tv.ui.kino.KinoPlayerMetrics.belowTitle("],
  ["UI player torrent position", `${APP}/ui/screens/player/PlayerScreen.kt`, ".padding(top = com.nuvio.tv.ui.kino.KinoPlayerMetrics.belowTitle("],
  ["UI player skip button height", `${APP}/ui/screens/player/PlayerScreen.kt`, "targetValue = com.nuvio.tv.ui.kino.KinoPlayerMetrics.floatingBottom("],
  ["UI player skip button edge", `${APP}/ui/screens/player/PlayerScreen.kt`, ".padding(start = com.nuvio.tv.ui.kino.KinoSafeArea.Horizontal)"],
  ["UI player next episode card", `${APP}/ui/screens/player/PlayerScreen.kt`, "bottom = com.nuvio.tv.ui.kino.KinoPlayerMetrics.floatingBottom("],
  ["UI player overlay buttons", `${APP}/ui/screens/player/PlayerScreen.kt`, "focusedContainerColor = com.nuvio.tv.ui.kino.KinoPalette.Bone"],
  ["UI player overlay button text", `${APP}/ui/screens/player/PlayerScreen.kt`, "focusedContentColor = com.nuvio.tv.ui.kino.KinoPalette.Ink"],
  ["UI parental guide position", `${APP}/ui/screens/player/ParentalGuideOverlay.kt`, "com.nuvio.tv.ui.kino.KinoPlayerMetrics.BelowTitle"],
  ["UI display mode position", `${APP}/ui/screens/player/DisplayModeOverlay.kt`, "com.nuvio.tv.ui.kino.KinoPlayerMetrics.BelowTitle"],
  ["UI rail button", `${APP}/MainActivity.kt`, "KinoRailButton("],
  ["UI rail safe area", `${APP}/MainActivity.kt`, ".padding(KinoRail.Padding)"],
  ["UI rail content inset", `${APP}/MainActivity.kt`, "KinoRail.ContentInset"],
  ["UI profile focus", `${APP}/MainActivity.kt`, "if (isProfileFocused) KinoPalette.Bone"],
  ...["Chapters", "Episodes", "StreamSources", "SubtitleSync"].map((panel) => [
    `UI ${panel} safe area`, `${APP}/ui/screens/player/${panel}SidePanel.kt`, "com.nuvio.tv.ui.kino.KinoPlayerMetrics.PanelPadding",
  ]),
  ["UI audio safe area", `${APP}/ui/screens/player/AudioSelectionOverlay.kt`, "com.nuvio.tv.ui.kino.KinoPlayerMetrics.AudioPadding"],
  ["UI subtitle style top", `${APP}/ui/screens/player/SubtitleStyleSidePanel.kt`, "top = com.nuvio.tv.ui.kino.KinoSafeArea.Vertical"],
];

/** Upstream functions that Kino replaced: file, function, ours, hash of the text we last read. */
export const SHADOWED = [
  [`${APP}/MainActivity.kt`, "LegacySidebarButton", "KinoRailButton", "2621d76850a8450d"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "PlayerControlsOverlay", "KinoPlayerControls", "773a33cae7e22913"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "ControlButton", "KinoIconButton", "b2933e6975737405"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "ReportControlButton", "KinoPlayerControls", "f7a253f705cd3c49"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "ProgressBar", "KinoSeekBar", "53e1ab0e624161eb"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "ChapterTitle", "KinoSeekBar", "819122d521f1f941"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "SeekOverlay", "KinoSeekOverlay", "f4771c972df87354"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "SeekOverlayHost", "KinoSeekOverlayHost", "253f384f9de1a413"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "PlayerClockOverlay", "KinoPlayerClock", "92bf69659c2867d7"],
  [`${APP}/ui/screens/player/PlayerScreen.kt`, "PlayerClockOverlayHost", "KinoPlayerClockHost", "3eb09088e257d3af"],
  [`${APP}/ui/screens/detail/HeroSection.kt`, "HeroContentSection", "KinoDetailsHero", "0a968dc4cb710377"],
  [`${APP}/ui/screens/detail/HeroSection.kt`, "PlayButton", "KinoPlayButton", "05f1f9622bfd7caa"],
  [`${APP}/ui/screens/detail/HeroSection.kt`, "ActionIconButtonPainter", "KinoIconButton", "b470dd8a41e2293d"],
  [`${APP}/ui/screens/detail/HeroSection.kt`, "ActionIconButton", "KinoIconButton", "7e2777c696de946b"],
  [`${APP}/ui/screens/detail/HeroSection.kt`, "MetaInfoRow", "KinoDetailsHero", "1c0f5cce87d2834f"],
];

const WORKFLOWS = ["android-release.yml", "platform-checks.yml", "release-please.yml", "upstream-sync.yml"];

const KOTLIN = /^app\/src\/(main|full|playstore)\/java\/.*\.kt$/;
const LITERAL = /"(?:[^"\\\n]|\\.)*"/g;
// Package names never reach a person.
const INTERNAL = /^"([\w.-]*\/)?com\.nuvio\./;

export function brandLiterals(source) {
  const found = new Set();
  for (const line of source.split("\n")) {
    if (/^\s*(\/\/|\*|\/\*|import |package )/.test(line) || /\bLog\.[vdiwe]\(|\bTAG\b/.test(line)) continue;
    for (const [literal] of line.matchAll(LITERAL)) {
      if (/nuvio|tapframe/i.test(literal) && !INTERNAL.test(literal)) found.add(literal);
    }
  }
  return [...found].sort();
}

const ASSET = /^app\/src\/[^/]+\/res\/(drawable|mipmap|raw)[^/]*\/[^/]*(logo|splash|banner|launcher|brand|nuvio)[^/]*$/;

function trackedFiles() {
  return execFileSync("git", ["ls-files", "-z"], { encoding: "utf8", maxBuffer: 1 << 28 })
    .split("\0")
    .filter((file) => file && existsSync(file));
}

function survey(files) {
  const literals = {};
  for (const file of files.filter((name) => KOTLIN.test(name))) {
    const found = brandLiterals(readFileSync(file, "utf8"));
    if (found.length > 0) literals[file] = found;
  }
  const assets = {};
  for (const file of files.filter((name) => ASSET.test(name))) {
    assets[file] = createHash("sha256").update(readFileSync(file)).digest("hex").slice(0, 16);
  }
  return { literals, assets };
}

/** Everything in `now` that a person has not reviewed yet. */
export function unreviewed(now, reviewed) {
  const problems = [];
  for (const [file, found] of Object.entries(now.literals)) {
    const known = new Set(reviewed.literals[file] ?? []);
    for (const literal of found) if (!known.has(literal)) problems.push(`new brand text: ${file}: ${literal}`);
  }
  for (const [file, hash] of Object.entries(now.assets)) {
    if (!(file in reviewed.assets)) problems.push(`new brand image: ${file}`);
    else if (reviewed.assets[file] !== hash) problems.push(`brand image changed: ${file}`);
  }
  for (const file of Object.keys(reviewed.assets)) {
    if (!(file in now.assets)) problems.push(`brand image gone: ${file}`);
  }
  return problems;
}

export function missingHooks(read, hooks = HOOKS) {
  return hooks.filter(([, file, text]) => !read(file)?.includes(text)).map(([name, file]) => `lost: ${name} (${file})`);
}

/** The text of a top-level Kotlin function, from `fun name(` to its closing brace. Null when it is gone. */
export function kotlinFunction(source, name) {
  const start = source.search(new RegExp(`\\bfun ${name}\\(`));
  if (start < 0) return null;
  // Comments, strings and characters can hold braces of their own.
  const tokens = /\/\/[^\n]*|\/\*[\s\S]*?\*\/|"""[\s\S]*?"""|"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)+'|[(){}]/g;
  tokens.lastIndex = start;
  let parens = 0;
  let braces = 0;
  for (let match = tokens.exec(source); match; match = tokens.exec(source)) {
    if (match[0] === "(") parens++;
    else if (match[0] === ")") parens--;
    // Braces inside the parameter list are default values.
    else if (match[0] === "{" && parens === 0) braces++;
    else if (match[0] === "}" && parens === 0 && --braces === 0) return source.slice(start, tokens.lastIndex);
  }
  return null;
}

export const shadowHash = (text) => createHash("sha256").update(text).digest("hex").slice(0, 16);

/** Upstream functions that Kino replaced and that have changed since we last read them. */
export function changedShadows(read, shadowed = SHADOWED) {
  return shadowed.flatMap(([file, name, ours, hash]) => {
    const text = kotlinFunction(read(file) ?? "", name);
    if (text === null) return [`upstream moved or removed ${name}, which ${ours} replaces (${file})`];
    const now = shadowHash(text);
    return now === hash ? [] : [`upstream changed ${name} (${file}): port it to ${ours}, then set its hash to ${now}`];
  });
}

function main() {
  const files = trackedFiles();
  const now = survey(files);
  if (process.argv.includes("--review")) {
    writeFileSync(REVIEWED_FILE, `${JSON.stringify(now, null, 2)}\n`);
    console.log("wrote scripts/kino/reviewed-brand.json; read its diff, every new line is a decision");
    return;
  }

  const problems = missingHooks((file) => (existsSync(file) ? readFileSync(file, "utf8") : null));
  problems.push(...changedShadows((file) => (existsSync(file) ? readFileSync(file, "utf8") : null)));
  problems.push(...unreviewed(now, JSON.parse(readFileSync(REVIEWED_FILE, "utf8"))));
  for (const file of listTrackedDeleted()) problems.push(`Kino deleted this path: ${file}`);
  for (const file of files) {
    const workflow = file.match(/^\.github\/workflows\/(.+)$/)?.[1];
    if (workflow && !WORKFLOWS.includes(workflow)) problems.push(`upstream workflow would run in our repository: ${file}`);
    if (STRING_FILES.test(file)) {
      const { hits } = rebrandXml(readFileSync(file, "utf8"));
      if (hits.length > 0) problems.push(`${hits.length} strings still say Nuvio: ${file}`);
    }
  }

  for (const problem of problems) console.log(problem);
  console.log(problems.length === 0 ? `Kino identity intact (${HOOKS.length} hooks)` : `${problems.length} problems`);
  if (problems.length > 0) process.exit(1);
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) main();
