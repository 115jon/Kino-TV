#!/usr/bin/env node
// Resolves translation conflicts during an upstream merge. Kino's only change to these files is the
// rebrand, so the right result is always upstream's file with the rebrand applied again. A file that
// carries any other Kino edit is reported and left for a person.
import { execFileSync } from "node:child_process";
import { writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

import { STRING_FILES, rebrandXml } from "./rebrand.mjs";

const lines = (text) => text.split("\n").filter(Boolean);
const unix = (text) => text.replace(/\r\n/g, "\n");

/** Upstream's text rebranded, or null when ours holds something besides the rebrand. */
export function resolveStrings({ base, ours, theirs }) {
  if (unix(rebrandXml(base).output) !== unix(ours)) return null;
  return rebrandXml(theirs).output;
}

function git(...args) {
  return execFileSync("git", args, { encoding: "utf8", maxBuffer: 1 << 28 });
}

function main() {
  const stage = process.argv.includes("--stage");
  const conflicted = lines(git("diff", "--name-only", "--diff-filter=U")).filter((file) => STRING_FILES.test(file));
  if (conflicted.length === 0) {
    console.log("no conflicted string files");
    return;
  }
  let manual = 0;
  const resolved = [];
  for (const file of conflicted) {
    let output = null;
    try {
      output = resolveStrings({
        base: git("show", `:1:${file}`),
        ours: git("show", `:2:${file}`),
        theirs: git("show", `:3:${file}`),
      });
    } catch {
      // A side is missing: added or deleted on one side only.
    }
    if (output === null) {
      manual += 1;
      console.log(`needs a person: ${file}`);
      continue;
    }
    writeFileSync(file, output);
    resolved.push(file);
    console.log(`resolved: ${file}`);
  }
  if (stage && resolved.length > 0) git("add", "--", ...resolved);
  console.log(`resolved ${resolved.length} string files, ${manual} left`);
  if (manual > 0) process.exit(1);
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? "").href) main();
