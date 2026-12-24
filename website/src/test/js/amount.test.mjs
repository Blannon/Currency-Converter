// Checks how the calculators read amounts. Run from website/: node --test src/test/js/amount.test.mjs
import { readFileSync } from "node:fs";
import { test } from "node:test";
import assert from "node:assert/strict";

const js = readFileSync(new URL("../../main/resources/static/assets/site.js", import.meta.url), "utf8");
const code = js.slice(js.indexOf("// amount:start"), js.indexOf("// amount:end"));
const D = { rates: { USD: 1, KES: 129, EUR: 0.9, CHF: 0.8, GBP: 0.8, INR: 90, PKR: 280, ZAR: 17, NGN: 1500, CAD: 1.4, EGP: 48, SEK: 9, NOK: 10, JPY: 150, CNY: 7 } };
const { amountOf, currencyOf } = new Function("D", code + "\nreturn { amountOf, currencyOf };")(D);

test("reads amounts typed or copied from other sites", () => {
  const good = {
    "$250.28": 250.28, "US$ 250.28": 250.28, "US$250.28": 250.28, "250.28 USD": 250.28, "USD 250.28": 250.28, "$250.28 USD": 250.28,
    "$2.99/mo": 2.99, "KSh 32,000": 32000, "Ksh. 32,000": 32000, "KES32,000.50": 32000.5, "KSh 2,500/=": 2500, "2,500/-": 2500,
    "Rs.500": 500, "Rs. 1,00,000.50": 100000.5, "\u20b91,00,000": 100000, "2.500,50 \u20ac": 2500.5, "2\u202f500,50\u00a0\u20ac": 2500.5,
    "CHF 1'250.00": 1250, "CHF 1\u2019250.00": 1250, "R250": 250, "\u20a65,000": 5000, "\u0662\u0665\u0660\u066b\u0662\u0668": 250.28,
    "2,500.50": 2500.5, "2 500,50": 2500.5, "1.250": 1.25, "1,250": 1250, "0,925": 0.925, "50": 50, ".5": 0.5, "250.": 250, "0": 0, " 250.28 ": 250.28,
  };
  for (const [text, want] of Object.entries(good)) assert.equal(amountOf(text), want, text);
});

test("refuses what it would have to guess", () => {
  for (const text of ["", "$", "abc", "-50", "-$50", "$-50", "1e9", "12abc", "5k", "250K", "5m", "$5 mil", "1.2,3.4", "12,34,5", "10-20", "$5 $6", "$250 KES", "USD 5 KES", "\u20b4500", "constructor 5"]) {
    assert.ok(Number.isNaN(amountOf(text)), text + " gave " + amountOf(text));
  }
  assert.ok(Number.isNaN(amountOf(null)));
});

test("the sign or code says which currency it is", () => {
  const cases = [
    // typed, selected, others in play, meant
    ["\u00a372", "EUR", ["KES"], "GBP"], ["72 GBP", "EUR", [], "GBP"], ["\u20ac250", "USD", [], "EUR"], ["KSh 5,000", "USD", ["KES"], "KES"],
    ["72", "EUR", [], "EUR"], ["\u00a3", "EUR", [], "EUR"], ["5k", "EUR", [], "EUR"], ["", "EUR", [], "EUR"],
    // Shared signs keep the selected currency when it uses them.
    ["$72", "CAD", [], "CAD"], ["$72", "USD", [], "USD"], ["$72", "EUR", ["CAD"], "USD"], ["\u00a572", "CNY", [], "CNY"], ["\u00a572", "EUR", [], "JPY"],
    ["\uffe572", "EUR", [], "JPY"], ["\u00a372", "EGP", [], "EGP"], ["\u00a372", "USD", ["EGP"], "GBP"],
    ["Rs 500", "PKR", [], "PKR"], ["Rs 500", "USD", ["PKR"], "PKR"], ["Rs 500", "USD", ["KES"], "INR"], ["kr 500", "EUR", ["NOK"], "NOK"],
    // Letters beside the sign settle it.
    ["US$72", "CAD", [], "USD"], ["CA$72", "USD", [], "CAD"], ["C$72", "USD", [], "CAD"], ["$72 CAD", "USD", [], "CAD"], ["E\u00a372", "GBP", [], "EGP"],
  ];
  for (const [text, selected, near, want] of cases) assert.equal(currencyOf(text, selected, near), want, text + " with " + selected);
});
