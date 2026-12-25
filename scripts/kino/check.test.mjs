import assert from "node:assert/strict";
import test from "node:test";

import { brandLiterals, changedShadows, kotlinFunction, missingHooks, shadowHash, unreviewed } from "./check.mjs";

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

test("names a hook that a merge dropped, also when its file is gone", () => {
  const hooks = [["kept", "a", "x"], ["dropped", "a", "y"], ["moved", "b", "x"]];
  assert.deepEqual(missingHooks((file) => (file === "a" ? "x" : null), hooks), ["lost: dropped (a)", "lost: moved (b)"]);
});

test("finds a replaced upstream function and notices when it changes", () => {
  const source = [
    "private fun SeekOverlayHost() { host() }",
    "private fun SeekOverlay(onDone: () -> Unit = {}) {",
    '    text("a } in a string ${if (x) "{" else "}"}") // and } here',
    "    if (x) { draw() }",
    "}",
    "private fun Other() {}",
  ].join("\n");
  const found = kotlinFunction(source, "SeekOverlay");
  assert.ok(found.startsWith("fun SeekOverlay(") && found.endsWith("draw() }\n}"));
  assert.equal(kotlinFunction(source, "Gone"), null);

  const shadowed = [["a.kt", "SeekOverlay", "KinoSeekOverlay", shadowHash(found)]];
  assert.deepEqual(changedShadows(() => source, shadowed), []);
  assert.deepEqual(changedShadows(() => source.replace("draw()", "drawAll()"), shadowed).length, 1);
  assert.deepEqual(changedShadows(() => source.replace("fun Other", "fun Another"), shadowed), []);
  assert.match(changedShadows(() => null, shadowed)[0], /moved or removed SeekOverlay/);
});
