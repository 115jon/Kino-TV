#!/usr/bin/env node
// Prints the newest upstream release tag, such as 1.2.0-beta.10. We sync release tags, never loose commits.
import { execFileSync } from "node:child_process";
import { pathToFileURL } from "node:url";

import { compareVersions } from "./versioning.mjs";

const RELEASE = /^\d+\.\d+\.\d+(-beta\.\d+)?$/;

export function newestRelease(tags, { stable = false } = {}) {
  return tags
    .filter((tag) => RELEASE.test(tag) && !(stable && tag.includes("-")))
    .reduce((newest, tag) => (!newest || compareVersions(tag, newest) > 0 ? tag : newest), null);
}

function main() {
  const remote = process.argv.slice(2).find((argument) => !argument.startsWith("--")) ?? "origin";
  const tags = execFileSync("git", ["ls-remote", "--tags", "--refs", remote], { encoding: "utf8" })
    .split("\n")
    .map((line) => line.split("refs/tags/")[1])
    .filter(Boolean);
  const tag = newestRelease(tags, { stable: process.argv.includes("--stable") });
  if (!tag) throw new Error(`no release tag found on ${remote}`);
  console.log(tag);
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) main();
