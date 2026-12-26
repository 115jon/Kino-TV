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
  ["updates only on production builds", "app/src/full/java/com/nuvio/tv/core/build/AppFeaturePolicy.kt", "inAppUpdatesEnabled: Boolean = !BuildConfig.IS_DEBUG_BUILD"],
  ["manual updates respect build policy", "app/src/full/java/com/nuvio/tv/updater/UpdateViewModel.kt", "if (!AppFeaturePolicy.inAppUpdatesEnabled) return"],
  ["updater reads android-tv- tags", `${APP}/updater/VersionUtils.kt`, 'removePrefix("android-tv-")'],
  ["updater prefers the Kino APK", "app/src/full/java/com/nuvio/tv/updater/AbiSelector.kt", 'KINO_APK_PREFIX = "Kino-TV-"'],
  ["support pages off (full)", "app/src/full/java/com/nuvio/tv/core/build/AppFeaturePolicy.kt", "supportNuvioEnabled: Boolean = false"],
  ["support pages off (playstore)", "app/src/playstore/java/com/nuvio/tv/core/build/AppFeaturePolicy.kt", "supportNuvioEnabled: Boolean = false"],
  ["support route gated", `${APP}/ui/navigation/NuvioNavHost.kt`, "if (AppFeaturePolicy.supportNuvioEnabled)"],
  ["support entry gated", `${APP}/ui/screens/settings/AboutScreen.kt`, "if (AppFeaturePolicy.supportNuvioEnabled)"],
  ["privacy link hidden", `${APP}/ui/screens/settings/AboutScreen.kt`, "if (KinoFeaturePolicy.upstreamLegalLinksEnabled)"],
  ["terms link hidden", `${APP}/ui/screens/account/AuthQrSignInScreen.kt`, "if (!KinoFeaturePolicy.upstreamLegalLinksEnabled) return"],
  ["profile web panel notes hidden", `${APP}/ui/screens/profile/ProfileSelectionScreen.kt`, "if (KinoFeaturePolicy.upstreamWebPanelEnabled)", 3],
  ["web PIN reset hint hidden", `${APP}/ui/screens/profile/ProfileSelectionScreen.kt`, "if (KinoFeaturePolicy.upstreamWebPanelEnabled && verifyingPin)"],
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
  return hooks
    .filter(([, file, text, count = 1]) => (read(file) ?? "").split(text).length - 1 < count)
    .map(([name, file]) => `lost: ${name} (${file})`);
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
