import assert from "node:assert/strict";
import test from "node:test";

import { brandLiterals, missingHooks, unreviewed } from "./check.mjs";

test("finds brand text and skips packages, comments and logs", () => {
  const source = [
    'const val PRODUCT = "Nuvio"',
    'val url = "https://nuvio.tv/terms"',
    '// "Nuvio" in a comment',
    'Log.d(TAG, "Nuvio started")',
    'val action = "com.nuvio.tv.ACTION"',
  ].join("\n");
  assert.deepEqual(brandLiterals(source), ['"Nuvio"', '"https://nuvio.tv/terms"']);
});

test("reports new text and new, changed and missing images", () => {
  const reviewed = { literals: { "A.kt": ['"nuvio"'] }, assets: { "logo.png": "1", "banner.png": "2" } };
  const now = { literals: { "A.kt": ['"Nuvio"', '"nuvio"'] }, assets: { "logo.png": "9", "splash.json": "3" } };
  assert.deepEqual(unreviewed(now, reviewed), [
    'new brand text: A.kt: "Nuvio"',
    "brand image changed: logo.png",
    "new brand image: splash.json",
    "brand image gone: banner.png",
  ]);
  assert.deepEqual(unreviewed(reviewed, reviewed), []);
});

test("reports a missing guard even when other instances remain", () => {
  const hooks = [["notes", "profile", "guard", 3]];
  assert.deepEqual(missingHooks(() => "guard guard guard", hooks), []);
  assert.deepEqual(missingHooks(() => "guard guard", hooks), ["lost: notes (profile)"]);
});

test("names a hook that a merge dropped, also when its file is gone", () => {
  const hooks = [["kept", "a", "x"], ["dropped", "a", "y"], ["moved", "b", "x"]];
  assert.deepEqual(missingHooks((file) => (file === "a" ? "x" : null), hooks), ["lost: dropped (a)", "lost: moved (b)"]);
});
