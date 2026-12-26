// Checks what the site keeps for a returning visitor. Run from website/: node --test src/test/js/saved.test.mjs
import { readFileSync } from "node:fs";
import { test } from "node:test";
import assert from "node:assert/strict";

const js = readFileSync(new URL("../../main/resources/static/assets/site.js", import.meta.url), "utf8");
const code = js.slice(js.indexOf("// saved:start"), js.indexOf("// saved:end"));
const D = { rates: { USD: 1, KES: 129, AED: 3.6725 } };
const { parseSaved, movedBy, putSaved } = new Function("D", code + "\nreturn { parseSaved, movedBy, putSaved };")(D);

const ship = { id: "a", q: { dest: "KE", currency: "USD", goods: 5000 }, total: 900000, cur: "KES", on: "26 December 2026" };
const usdKes = { from: "USD", to: "KES", rate: 129, on: "26 December 2026" };

test("keeps good items and drops damaged ones", () => {
  assert.deepEqual(parseSaved(JSON.stringify({ ships: [ship], rates: [usdKes] })), { ships: [ship], rates: [usdKes] });
  for (const text of [null, "", "{", "[]", "5", '{"ships":5,"rates":{}}']) assert.deepEqual(parseSaved(text), { ships: [], rates: [] }, String(text));
  const bad = { ships: [null, { ...ship, total: 0 }, { ...ship, cur: "XXX" }, { ...ship, q: null }, { ...ship, on: "<b>" }], rates: [{ ...usdKes, to: "XXX" }, { ...usdKes, rate: "x" }] };
  assert.deepEqual(parseSaved(JSON.stringify(bad)), { ships: [], rates: [] });
});

test("tiny moves count as no change", () => {
  assert.equal(movedBy(100, 100.04), 0);
  assert.ok(Math.abs(movedBy(100, 98) + 2) < 1e-9);
});

test("saving the same thing twice keeps one, and the list has a limit", () => {
  const same = (i) => i.from === "USD" && i.to === "KES";
  const list = putSaved([usdKes], { ...usdKes, rate: 130 }, same);
  assert.equal(list.length, 1);
  assert.equal(list[0].rate, 130);
  assert.equal(putSaved(Array(20).fill({ from: "AED", to: "KES" }), usdKes, same).length, 12);
});
