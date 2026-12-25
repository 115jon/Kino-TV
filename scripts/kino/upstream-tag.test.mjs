import assert from "node:assert/strict";
import test from "node:test";

import { newestRelease } from "./upstream-tag.mjs";

const tags = ["1.1.1", "1.2.0-beta.9", "1.2.0-beta.10", "nightly", "android-tv-v9.0.0", "0.6.13-beta"];

test("picks the newest beta by number, not by text", () => {
  assert.equal(newestRelease(tags), "1.2.0-beta.10");
});

test("a stable release beats its own betas", () => {
  assert.equal(newestRelease([...tags, "1.2.0"]), "1.2.0");
});

test("can be limited to stable releases", () => {
  assert.equal(newestRelease(tags, { stable: true }), "1.1.1");
});
