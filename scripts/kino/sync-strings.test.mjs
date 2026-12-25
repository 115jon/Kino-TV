import assert from "node:assert/strict";
import test from "node:test";

import { resolveStrings } from "./sync-strings.mjs";

const base = '<string name="a">Nuvio</string>\n<string name="b">Old</string>\n';

test("takes upstream and rebrands it when ours is only the rebrand", () => {
  assert.equal(
    resolveStrings({
      base,
      ours: '<string name="a">Kino</string>\n<string name="b">Old</string>\n',
      theirs: '<string name="a">Nuvio app</string>\n<string name="b">New</string>\n<string name="c">Nuvio</string>\n',
    }),
    '<string name="a">Kino app</string>\n<string name="b">New</string>\n<string name="c">Kino</string>\n',
  );
});

test("ignores line endings and keeps upstream's", () => {
  assert.equal(
    resolveStrings({
      base: base.replace(/\n/g, "\r\n"),
      ours: '<string name="a">Kino</string>\n<string name="b">Old</string>\n',
      theirs: '<string name="a">Nuvio</string>\r\n',
    }),
    '<string name="a">Kino</string>\r\n',
  );
});

test("refuses a file with another Kino edit", () => {
  const ours = '<string name="a">Kino</string>\n<string name="b">Kino wording</string>\n';
  assert.equal(resolveStrings({ base, ours, theirs: base }), null);
});
