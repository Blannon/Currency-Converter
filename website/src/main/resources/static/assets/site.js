// MonitoRate website: makes the server-rendered calculators live and shows each visitor their own currency.
// Same formula as the app (TrueCost.kt). The currency guess uses only the device's time zone: no IP lookup,
// no cookies. A manual choice is remembered in this browser's localStorage.
(function () {
  "use strict";
  // Phone menu: the nav links fold behind a button under 760px.
  var menuBtn = document.querySelector(".menu-btn"), navBar = document.querySelector(".nav");
  if (menuBtn && navBar) {
    var setMenu = function (open) { navBar.classList.toggle("open", open); menuBtn.setAttribute("aria-expanded", String(open)); };
    menuBtn.hidden = false;
    menuBtn.addEventListener("click", function () { setMenu(!navBar.classList.contains("open")); });
    navBar.addEventListener("click", function (e) { if (e.target.closest && e.target.closest("nav a")) setMenu(false); });
    document.addEventListener("keydown", function (e) { if (e.key === "Escape" && navBar.classList.contains("open")) { setMenu(false); menuBtn.focus(); } });
  }
  var el = document.getElementById("mr-data");
  if (!el) return;
  var D = JSON.parse(el.textContent);
  var T = D.t || {};
  function tr(key, en) { return T[key] || en; }

  // Festive greeting. The head script already picked the holiday from this device's date and time zone; with no
  // holiday on, the bar stays hidden and the site looks normal.
  var seasonId = document.documentElement.getAttribute("data-season-id"), seasonBar = document.querySelector("[data-season-bar]");
  if (seasonId && seasonBar && T["season." + seasonId]) {
    seasonBar.textContent = T["season." + seasonId];
    seasonBar.hidden = false;
  }

  function rate(from, to) { return D.rates[to] / D.rates[from]; }
  // amount:start (website/src/test/js/amount.test.mjs runs the code between these two marks)
  // Money marks people copy along with a price, and the currencies each can mean, the usual one first. Currency codes
  // work too, and so do marks like "US$" and "CA$". Same table as CurrencySign.kt in the app.
  var SIGNS = {
    "$": "USD CAD AUD NZD SGD HKD MXN COP", "\u00a3": "GBP EGP", "\u20ac": "EUR", "\u00a5": "JPY CNY", "\u20b9": "INR", "\u20a6": "NGN",
    "\u20b5": "GHS", "\u20b1": "PHP", "\u20ab": "VND", "\u20a9": "KRW", "\u20ba": "TRY", "\u0e3f": "THB", "\u09f3": "BDT",
    "r$": "BRL", "s$": "SGD", "a$": "AUD", "c$": "CAD", "mex$": "MXN", "e\u00a3": "EGP", "gh\u20b5": "GHS",
    us: "USD", ksh: "KES", kshs: "KES", tsh: "TZS", tshs: "TZS", ush: "UGX", sh: "KES UGX TZS", shs: "KES UGX TZS",
    rs: "INR PKR NPR LKR", re: "INR PKR NPR LKR", kr: "SEK NOK DKK", "z\u0142": "PLN", fr: "CHF XOF XAF RWF", sfr: "CHF",
    rm: "MYR", rp: "IDR", cfa: "XOF XAF", fcfa: "XOF XAF", "f cfa": "XOF XAF", dh: "AED MAD", dhs: "AED MAD", sr: "SAR", qr: "QAR",
    br: "ETB", rmb: "CNY"
  };
  // One letter counts only in front ("R250", "N5000"): behind the number it can mean thousands or millions ("250K").
  var FRONT_SIGNS = { r: "ZAR", n: "NGN" };
  /** The currencies a mark can mean; none when it isn't money this site knows. */
  function meanings(mark, front) {
    var code = mark.toUpperCase();
    if (D.rates[code] != null) return [code];
    var list = SIGNS[mark] || (front && FRONT_SIGNS[mark]);
    var both = /^([a-z]{2,3})\s?(\p{Sc})$/u.exec(mark);
    // "US$", "CA$", "CAD$": the letters say which of the sign's currencies it is.
    if (!list && both && SIGNS[both[2]]) list = SIGNS[both[2]].split(" ").filter(function (c) { return c.indexOf(both[1].toUpperCase()) === 0; }).join(" ");
    return (typeof list === "string" ? list : "").split(" ").filter(function (c) { return D.rates[c] != null; });
  }
  /** What the text beside a number says about the currency: null for nothing, else the currencies it can mean. */
  function currenciesIn(text, front) {
    // NFKC turns look-alikes such as the full-width yen sign into the usual one.
    var t = text.normalize("NFKC").trim().toLowerCase().replace(/\.$/, "").replace(/\s+/g, " ");
    if (!t) return null;
    var found = meanings(t, front), words = t.split(" ");
    // "US$ 250 USD" style: a symbol and a code together.
    if (!found.length && words.length === 2) return agree(currenciesIn(words[0], front), currenciesIn(words[1], front));
    return found;
  }
  /** Marks that agree narrow each other down ("$250 CAD"); marks that don't ("$250 KES") leave nothing. */
  function agree(a, b) { return !a ? b : !b ? a : a.filter(function (c) { return b.indexOf(c) >= 0; }); }
  /** The typed text split into its number and the currencies named around it, or null when it isn't an amount. */
  function readMoney(s) {
    var typed = String(s == null ? "" : s).replace(/[\u200e\u200f\u061c\u202a-\u202e\u2066-\u2069]/g, "")
      .replace(/[\u0660-\u0669\u06f0-\u06f9]/g, function (c) { return String(c.charCodeAt(0) & 15); })
      .replace(/\u066b/g, ".").replace(/\u066c/g, ",").trim()
      .replace(/\s*\/\s*([-=]|mo|month|yr|year)\.?$/i, "");
    var parts = /^(\D*?)([.,]?\d(?:[\d.,\s'\u2019]*[\d.,])?)(\D*)$/.exec(typed);
    if (!parts) return null;
    // A dot straight after a letter belongs to the currency ("Rs.500"), not the number.
    if (/[a-z]$/i.test(parts[1]) && parts[2].charAt(0) === ".") parts[2] = parts[2].slice(1);
    var codes = agree(currenciesIn(parts[1], true), currenciesIn(parts[3], false));
    return codes && !codes.length ? null : { number: parts[2], codes: codes };
  }
  /**
   * The currency an amount is in: the one its sign or code names, else the one already selected. A sign several
   * currencies use keeps the selected one if it fits; "$", "\u00a3" and "\u00a5" otherwise mean USD, GBP and JPY, and marks
   * without one usual owner ("Rs", "kr") go to the first fitting currency in near.
   */
  function currencyOf(s, selected, near) {
    var m = readMoney(s);
    if (!m || !m.codes || m.codes.indexOf(selected) >= 0) return selected;
    var close = /[$\u00a3\u00a5\uff04\uffe1\uffe5]/.test(s) ? [] : (near || []).filter(function (c) { return m.codes.indexOf(c) >= 0; });
    return close[0] || m.codes[0];
  }
  /**
   * Reads an amount the way people type it or copy it from another site: "2,500.50", "2 500,50", "1.250", "$250.28",
   * "KSh 32,000", "250,28 €", "US$ 2.99/mo". Anything else, such as "1e9", "-50", "5k", "12abc" or a currency the site
   * has no rate for, gives NaN so the page can say so instead of quietly guessing.
   */
  function amountOf(s) {
    var money = readMoney(s);
    if (!money) return NaN;
    var t = money.number.replace(/[\s'\u2019]/g, "");
    if (!/^\d[\d.,]*$/.test(t) && !/^[.,]\d+$/.test(t)) return NaN;
    var dot = t.lastIndexOf("."), comma = t.lastIndexOf(",");
    var dec = -1;
    if (dot >= 0 && comma >= 0) dec = Math.max(dot, comma);
    else if (dot >= 0 || comma >= 0) {
      var at = Math.max(dot, comma), mark = t.charAt(at), count = t.split(mark).length - 1;
      // One mark followed by exactly three digits is a thousands separator ("1,250"); otherwise it's a decimal.
      if (count === 1 && (t.length - at - 1 !== 3 || /^0?$/.test(t.slice(0, at)))) dec = at;
      else if (count === 1 && mark === "." ) dec = at;
    }
    var whole = dec >= 0 ? t.slice(0, dec) : t, frac = dec >= 0 ? t.slice(dec + 1) : "";
    if (/[.,]/.test(frac)) return NaN;
    var groups = whole.split(/[.,]/);
    // Groups of three, or India's lakh style (1,00,000): the last group has three digits, the ones before it two.
    if (groups.length > 1) {
      var tail = groups.slice(1), western = tail.every(function (g) { return g.length === 3; });
      var lakh = tail[tail.length - 1].length === 3 && tail.slice(0, -1).every(function (g) { return g.length === 2; }) && groups[0].length <= 2;
      if (!groups[0].length || groups[0].length > 3 || !(western || lakh)) return NaN;
    }
    var n = parseFloat((groups.join("") || "0") + (frac ? "." + frac : ""));
    return isFinite(n) ? n : NaN;
  }
  // amount:end
  /** The amount, or 0 when it can't be read: for the simple converters that just show nothing then. */
  function num(s) { var n = amountOf(s); return n > 0 ? n : 0; }
  /** Typing "£72" while euros are selected means pounds: moves the currency list to what the amount says. */
  function followSign(input, select, near) {
    var code = currencyOf(input.value, select.value, near);
    if (code !== select.value && select.querySelector('option[value="' + code + '"]')) select.value = code;
  }
  /** After the visitor picks another currency by hand: a sign that no longer fits is dropped, the number stays. */
  function dropWrongSign(input, code) {
    if (currencyOf(input.value, code) !== code) input.value = readMoney(input.value).number.trim();
  }
  function routeName(x, to) { return (x.names && x.names[to]) || x.name; }
  function fmt(v, code) {
    var d = v >= 10000 ? 0 : (D.decimals[code] != null ? D.decimals[code] : 2);
    return v.toLocaleString("en-US", { minimumFractionDigits: d, maximumFractionDigits: d });
  }
  function money(v, code) {
    try { return v.toLocaleString("en-US", { style: "currency", currency: code, maximumFractionDigits: 0 }); }
    catch (e) { return code + " " + Math.round(v).toLocaleString("en-US"); }
  }
  function symbol(code) {
    try { return (0).toLocaleString("en-US", { style: "currency", currency: code }).replace(/[\d.,\s]/g, ""); }
    catch (e) { return code; }
  }
  function pct(v) { return v.toFixed(1) + "%"; }
  function h(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text != null) n.textContent = text;
    return n;
  }
  /** 3,672 -> 3,500; 750 -> 750; 155,000 -> 150,000 */
  function nice(x) {
    var mag = Math.pow(10, Math.floor(Math.log10(x))), step = mag / 2;
    return Math.max(step, Math.round(x / step) * step);
  }

  function compare(amount, from, to, scenario) {
    var r = rate(from, to), usdFrom = rate("USD", from), usdTo = rate("USD", to), ideal = amount * r;
    if (!(ideal > 0) || from === to) return [];
    return D.routes.filter(function (x) { return x.scenario === scenario; }).map(function (x) {
      var afterFees = (amount - (x.fixedFeeUsd || 0) * usdFrom) * (1 - (x.percentFee || 0) / 100);
      var converted = afterFees * r * (1 - (x.fxMarkupPercent || 0) / 100);
      var received = Math.max(0, converted - (x.lastMileFeeUsd || 0) * usdTo);
      var fixed = (x.fixedFeeUsd || 0) * usdFrom;
      return {
        id: x.id, name: routeName(x, to), received: received, lost: (ideal - received) / ideal * 100, out: !(received > 0),
        // The fixed fee, in the sender's currency, when it is most of what's lost: small amounts look alarming otherwise.
        fixedFee: fixed > 0 && fixed * r > (ideal - received) / 2 ? fixed : 0
      };
    }).sort(function (a, b) { return b.received - a.received; });
  }

  // ---------- Whose money is this? ----------

  var ZONES = {
    "Africa/Nairobi": "KES", "Africa/Kampala": "UGX", "Africa/Dar_es_Salaam": "TZS", "Africa/Kigali": "RWF",
    "Africa/Addis_Ababa": "ETB", "Africa/Lagos": "NGN", "Africa/Accra": "GHS", "Africa/Johannesburg": "ZAR",
    "Africa/Cairo": "EGP", "Africa/Casablanca": "MAD", "Africa/Dakar": "XOF", "Africa/Abidjan": "XOF",
    "Africa/Bamako": "XOF", "Africa/Ouagadougou": "XOF", "Africa/Lome": "XOF", "Africa/Porto-Novo": "XOF", "Africa/Niamey": "XOF",
    "Africa/Douala": "XAF", "Africa/Libreville": "XAF", "Africa/Brazzaville": "XAF", "Africa/Ndjamena": "XAF", "Africa/Bangui": "XAF", "Asia/Dubai": "AED", "Asia/Riyadh": "SAR", "Asia/Qatar": "QAR",
    "Asia/Kuwait": "KWD", "Asia/Muscat": "OMR", "Asia/Bahrain": "BHD", "Asia/Kolkata": "INR", "Asia/Calcutta": "INR", "Asia/Karachi": "PKR", "Asia/Dhaka": "BDT",
    "Asia/Kathmandu": "NPR", "Asia/Katmandu": "NPR", "Asia/Colombo": "LKR", "Asia/Manila": "PHP", "Asia/Jakarta": "IDR",
    "Asia/Kuala_Lumpur": "MYR", "Asia/Bangkok": "THB", "Asia/Ho_Chi_Minh": "VND", "Asia/Saigon": "VND",
    "Asia/Singapore": "SGD", "Asia/Hong_Kong": "HKD", "Asia/Shanghai": "CNY", "Asia/Tokyo": "JPY", "Asia/Seoul": "KRW",
    "Europe/London": "GBP", "Europe/Zurich": "CHF", "Europe/Stockholm": "SEK", "Europe/Oslo": "NOK",
    "Europe/Copenhagen": "DKK", "Europe/Warsaw": "PLN", "Europe/Istanbul": "TRY", "Pacific/Auckland": "NZD",
    "America/Mexico_City": "MXN", "America/Sao_Paulo": "BRL", "America/Bogota": "COP",
    "America/Toronto": "CAD", "America/Vancouver": "CAD", "America/Edmonton": "CAD", "America/Winnipeg": "CAD",
    "America/Halifax": "CAD", "America/St_Johns": "CAD", "America/Regina": "CAD"
  };
  // Browser language region, such as en-IN or fr-MA, when the time zone doesn't say.
  var REGIONS = {
    US: "USD", GB: "GBP", KE: "KES", UG: "UGX", TZ: "TZS", RW: "RWF", ET: "ETB", NG: "NGN", GH: "GHS", ZA: "ZAR",
    EG: "EGP", MA: "MAD", AE: "AED", SA: "SAR", QA: "QAR", KW: "KWD", OM: "OMR", BH: "BHD", IN: "INR", PK: "PKR", BD: "BDT", NP: "NPR",
    LK: "LKR", PH: "PHP", ID: "IDR", MY: "MYR", TH: "THB", VN: "VND", SG: "SGD", HK: "HKD", CN: "CNY", JP: "JPY",
    KR: "KRW", CA: "CAD", AU: "AUD", NZ: "NZD", CH: "CHF", SE: "SEK", NO: "NOK", DK: "DKK", PL: "PLN", TR: "TRY",
    MX: "MXN", BR: "BRL", CO: "COP", DE: "EUR", FR: "EUR", ES: "EUR", IT: "EUR", NL: "EUR", BE: "EUR", AT: "EUR",
    IE: "EUR", PT: "EUR", FI: "EUR", GR: "EUR", SN: "XOF", CI: "XOF", ML: "XOF", BF: "XOF", TG: "XOF", BJ: "XOF",
    NE: "XOF", CM: "XAF", GA: "XAF", CG: "XAF", TD: "XAF", CF: "XAF"
  };
  // Not in the euro: fall back to the dollar story rather than guess wrong.
  var NON_EURO = /^Europe\/(London|Zurich|Oslo|Stockholm|Copenhagen|Warsaw|Prague|Budapest|Bucharest|Sofia|Istanbul|Moscow|Kiev|Kyiv|Minsk|Belgrade|Sarajevo|Skopje|Tirane|Chisinau|Gibraltar|Guernsey|Jersey|Isle_of_Man)$/;
  // Currencies whose people mostly receive money from abroad: tell the freelancer story.
  var RECEIVERS = {
    KES: 1, UGX: 1, TZS: 1, RWF: 1, ETB: 1, NGN: 1, GHS: 1, ZAR: 1, EGP: 1, MAD: 1, INR: 1, PKR: 1, BDT: 1, NPR: 1,
    LKR: 1, PHP: 1, IDR: 1, VND: 1, MXN: 1, BRL: 1, COP: 1, XOF: 1, XAF: 1
  };

  function guessHome() {
    try {
      var saved = localStorage.getItem("mr-home");
      if (saved && D.rates[saved]) return saved;
    } catch (e) { /* storage blocked */ }
    var z = "";
    try { z = Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (e) { /* old browser */ }
    if (ZONES[z]) return ZONES[z];
    if (/^Europe\//.test(z) && !NON_EURO.test(z)) return "EUR";
    if (/^Australia\//.test(z)) return "AUD";
    if (/^(America|Pacific\/Honolulu)/.test(z)) return "USD";
    var langs = navigator.languages || [navigator.language || ""];
    for (var i = 0; i < langs.length; i++) {
      var m = /-([A-Z]{2})\b/.exec(langs[i] || "");
      if (m && REGIONS[m[1]] && D.rates[REGIONS[m[1]]]) return REGIONS[m[1]];
    }
    return null;
  }

  /** The example that fits this visitor: getting paid in dollars, or spending abroad. */
  function story(home) {
    if (RECEIVERS[home]) return { sc: "RECEIVE", from: "USD", to: home, amount: 500 };
    var dest = home === "EUR" ? "USD" : "EUR";
    return { sc: "TRAVEL", from: home, to: dest, amount: home === "USD" ? 1000 : nice(1000 * rate("USD", home)) };
  }

  function tabDefaults(home, sc) {
    if (sc === "RECEIVE") return ["USD", RECEIVERS[home] ? home : "KES", 500];
    if (sc === "SEND") {
      var from = RECEIVERS[home] ? "GBP" : home, to = RECEIVERS[home] ? home : "KES";
      if (from === to) from = "USD";
      return [from, to, from === "USD" ? 300 : nice(300 * rate("USD", from))];
    }
    var s = story(RECEIVERS[home] ? "USD" : home);
    if (RECEIVERS[home]) return ["USD", "EUR", 1000];
    return [s.from, s.to, s.amount];
  }

  // ---------- True-cost calculator ----------

  var calcs = [];
  document.querySelectorAll("[data-calc]").forEach(function (form) {
    var list = form.querySelector("[data-routes]"), mid = form.querySelector("[data-mid]");
    function scenario() { var c = form.querySelector("input[name=scenario]:checked"); return c ? c.value : "RECEIVE"; }
    function render() {
      var amount = amountOf(form.amount.value), from = form.from.value, to = form.to.value;
      var bad = !(amount > 0);
      form.amount.setAttribute("aria-invalid", bad ? "true" : "false");
      mid.textContent = "";
      list.textContent = "";
      result = null;
      if (bad) {
        mid.append(h("strong", null, tr("calc.badAmount", "Type an amount above zero, like 2,500.50.")));
        if (rcard) rcard.hidden = true;
        return;
      }
      if (from === to) {
        mid.append(h("strong", null, tr("calc.same", "Pick two different currencies to compare routes.")));
        if (rcard) rcard.hidden = true;
        return;
      }
      var ideal = amount * rate(from, to);
      mid.append(tr("calc.mid", "Mid-market: "), h("strong", null, to + " " + fmt(ideal, to)), tr("calc.most", ", the most anyone could ever get."));
      var rows = compare(amount, from, to, scenario());
      var most = rows.length ? rows[0].received : 0;
      rows.forEach(function (r, i) {
        // Routes that tie with the top one share the badge.
        var best = !r.out && Math.abs(r.received - most) <= most * 1e-9;
        var li = h("li", best ? "route best" : r.out ? "route route-out" : "route");
        var top = h("div", "r-top");
        top.append(h("span", "r-name", r.name));
        if (best) top.append(h("span", "badge", tr("calc.best", "Most arrives")));
        var bar = h("div", "bar"); bar.setAttribute("aria-hidden", "true");
        var fill = h("span"); fill.style.setProperty("--kept", Math.max(0, 100 - r.lost).toFixed(1) + "%"); bar.append(fill);
        li.append(top, h("div", "r-amt", r.out ? tr("calc.nothing", "Nothing arrives") : to + " " + fmt(r.received, to)), bar,
          h("div", "r-lost", r.out ? tr("calc.feeOver", "The fee is more than the amount.")
            : tr("calc.lose", "You lose") + " " + pct(r.lost) + " (" + to + " " + fmt(ideal - r.received, to) + ")" +
              (r.fixedFee ? " " + tr("calc.fixed", "Most of that is the fixed %s fee.").replace("%s", from + " " + fmt(r.fixedFee, from)) : "")));
        var link = D.links && D.links[r.id];
        if (best && link) {
          var go = h("div", "r-go"), btn = h("a", "btn btn-deep btn-sm", tr("calc.open", "Open") + " " + link.name);
          btn.href = link.url; btn.target = "_blank"; btn.rel = link.referral ? "sponsored noopener" : "noopener";
          go.append(btn);
          if (link.referral) go.append(h("span", "r-note", tr("calc.partner", "Partner link. We may earn a fee; the ranking is never paid.")));
          li.append(go);
        }
        list.append(li);
      });
      showCard(amount, from, to, ideal, rows);
    }

    // ---------- Shareable result card: "How much does PayPal take from you?" ----------
    // Compares the costliest route that still delivers something with the one where the most arrives. The shared
    // link reopens this exact result (?sc=&amount=&from=&to=) and keeps the UTM tags used for article shares.
    var rcard = form.querySelector("[data-rcard]"), result = null, cardText = {};
    function fill(tpl, v) { return tpl.replace(/\{(\w+)\}/g, function (m, k) { return v[k] != null ? v[k] : m; }); }
    function resultUrl(source) {
      var canon = document.querySelector("link[rel=canonical]");
      var base = canon ? canon.href : location.href.split(/[?#]/)[0];
      var anchor = form.closest("[id]");
      return base + "?sc=" + result.sc + "&amount=" + encodeURIComponent(String(result.amount)) + "&from=" + result.from +
        "&to=" + result.to + "&utm_source=" + source + "&utm_medium=social&utm_campaign=share" + (anchor ? "#" + anchor.id : "");
    }
    function shared(method) {
      track("share", { method: method, content_type: "calculator_result", item_id: result.sc + "_" + result.from + "_" + result.to });
    }
    if (rcard) {
      var cEye = h("p", "rc-eyebrow", tr("rcard.eyebrow", "Your result")), cHead = h("p", "rc-head"), cMore = h("p", "rc-more");
      var cNote = h("p", "rc-note", tr("rcard.note", "Estimates from providers' published fees and today's mid-market rate."));
      var cRow = h("div", "share-row"), cLabel = h("p", "rc-label", tr("rcard.label", "Share this result"));
      var cWa = h("a", "share-btn share-whatsapp", "WhatsApp"), cX = h("a", "share-btn share-x", "X");
      var cNative = h("button", "share-btn share-native", tr("share.native", "Share…"));
      var cCopy = h("button", "share-btn share-copy", tr("share.copy", "Copy link"));
      var cSave = h("button", "share-btn rc-save", tr("rcard.save", "Save image"));
      [cWa, cX].forEach(function (a) { a.target = "_blank"; a.rel = "noopener nofollow"; });
      cWa.setAttribute("aria-label", "WhatsApp"); cX.setAttribute("aria-label", "X");
      [cNative, cCopy, cSave].forEach(function (b) { b.type = "button"; });
      cNative.hidden = !navigator.share;
      cCopy.hidden = !navigator.clipboard;
      if (navigator.share) cRow.append(cNative);
      cRow.append(cWa, cX, cCopy, cSave);
      rcard.append(cEye, cHead, cMore, cNote, cLabel, cRow);
      // Links are built when tapped, so they always carry the numbers on screen.
      cWa.addEventListener("click", function () {
        cWa.href = "https://wa.me/?text=" + encodeURIComponent(cardText.text + " " + resultUrl("whatsapp")); shared("whatsapp");
      });
      cX.addEventListener("click", function () {
        cX.href = "https://x.com/intent/post?text=" + encodeURIComponent(cardText.text) + "&url=" + encodeURIComponent(resultUrl("x")); shared("x");
      });
      cCopy.addEventListener("click", function () {
        navigator.clipboard.writeText(cardText.text + " " + resultUrl("copy_link")).then(function () {
          cCopy.textContent = tr("share.copied", "Link copied");
          setTimeout(function () { cCopy.textContent = tr("share.copy", "Copy link"); }, 2000);
          shared("copy_link");
        });
      });
      cNative.addEventListener("click", function () {
        var data = { title: cardText.head, text: cardText.text, url: resultUrl("native_share") };
        cardImage().then(function (blob) {
          var file = blob && typeof File === "function" ? new File([blob], "monitorate-result.png", { type: "image/png" }) : null;
          // Apps like WhatsApp take the picture and the text together where the phone allows it.
          if (file && navigator.canShare && navigator.canShare({ files: [file] })) data.files = [file];
          return navigator.share(data);
        }).then(function () { shared("native"); }).catch(function () {});
      });
      cSave.addEventListener("click", function () {
        cardImage().then(function (blob) {
          if (!blob) return;
          var a = h("a"); a.href = URL.createObjectURL(blob); a.download = "monitorate-" + result.from + "-" + result.to + ".png";
          document.body.append(a); a.click(); a.remove();
          setTimeout(function () { URL.revokeObjectURL(a.href); }, 4000);
          shared("save_image");
        });
      });
    }
    function showCard(amount, from, to, ideal, rows) {
      if (!rcard) return;
      var ok = rows.filter(function (r) { return !r.out; });
      var best = ok[0], worst = ok[ok.length - 1];
      // Nothing to tell when only one route delivers, or the spread is under 0.1%.
      if (!best || best === worst || best.received - worst.received < ideal * 0.001) { rcard.hidden = true; return; }
      result = { sc: scenario(), amount: amount, from: from, to: to };
      var v = {
        route: worst.name, best: best.name, lost: to + " " + fmt(ideal - worst.received, to), pct: pct(worst.lost),
        amount: from + " " + fmt(amount, from).replace(/\.0+$/, ""), diff: to + " " + fmt(best.received - worst.received, to)
      };
      cardText = {
        head: fill(tr("rcard.head", "{route} takes about {lost} ({pct}) of {amount}."), v),
        more: fill(tr("rcard.more", "{best} leaves you {diff} more."), v),
        text: fill(tr("rcard.text", "{route} takes about {lost} ({pct}) of {amount}. {best} leaves {diff} more. How much is your route taking?"), v),
        worst: worst, best: best, v: v, ideal: ideal
      };
      cHead.textContent = cardText.head;
      cMore.textContent = cardText.more;
      rcard.hidden = false;
    }
    /** The result as a 1080×1080 picture in the brand colours, for WhatsApp status, Instagram and chats. */
    function cardImage() {
      var c = cardText, W = 1080, cv = document.createElement("canvas");
      cv.width = W; cv.height = W;
      var x = cv.getContext && cv.getContext("2d");
      if (!x || !cv.toBlob) return Promise.resolve(null);
      var fonts = document.fonts && document.fonts.load ? Promise.all([
        document.fonts.load("700 80px 'Space Grotesk'"), document.fonts.load("500 36px Inter")
      ]).catch(function () {}) : Promise.resolve();
      return fonts.then(function () {
        var rtl = document.documentElement.dir === "rtl", L = rtl ? W - 90 : 90;
        x.direction = rtl ? "rtl" : "ltr"; x.textAlign = rtl ? "right" : "left"; x.textBaseline = "top";
        function wrap(text, font, color, y, max, lh) {
          x.font = font; x.fillStyle = color;
          var words = text.split(" "), line = "";
          words.forEach(function (w) {
            var t = line ? line + " " + w : w;
            if (x.measureText(t).width > max && line) { x.fillText(line, L, y); y += lh; line = w; } else line = t;
          });
          if (line) { x.fillText(line, L, y); y += lh; }
          return y;
        }
        function rr(px, py, pw, ph, r, color) {
          x.fillStyle = color; x.beginPath();
          x.moveTo(px + r, py); x.arcTo(px + pw, py, px + pw, py + ph, r); x.arcTo(px + pw, py + ph, px, py + ph, r);
          x.arcTo(px, py + ph, px, py, r); x.arcTo(px, py, px + pw, py, r); x.closePath(); x.fill();
        }
        x.fillStyle = "#FFF8F3"; x.fillRect(0, 0, W, W);
        // Brand mark: orange tile with the white trend arrow, then the name.
        var mx = rtl ? W - 90 - 72 : 90;
        rr(mx, 80, 72, 72, 21, "#FF6D00");
        x.save(); x.translate(mx, 80); x.scale(72 / 34, 72 / 34);
        x.strokeStyle = "#fff"; x.lineWidth = 3; x.lineCap = "round"; x.lineJoin = "round";
        x.beginPath(); x.moveTo(7, 23); x.lineTo(14, 16); x.lineTo(19, 21); x.lineTo(27, 12); x.stroke();
        x.beginPath(); x.moveTo(21, 12); x.lineTo(27, 12); x.lineTo(27, 18); x.stroke();
        x.restore();
        x.font = "700 40px 'Space Grotesk', sans-serif"; x.fillStyle = "#1F140C";
        x.fillText("MonitoRate", rtl ? mx - 24 : mx + 96, 98);
        var y = wrap(c.head, "700 64px 'Space Grotesk', sans-serif", "#1F140C", 220, W - 180, 76);
        y = wrap(c.more, "500 38px Inter, sans-serif", "#C43600", y + 18, W - 180, 50);
        // Two bars: how much of the mid-market amount each route keeps.
        y = Math.max(y + 40, 560);
        [[c.best, "#FF6D00"], [c.worst, "#1F140C"]].forEach(function (pair) {
          var r = pair[0], kept = Math.max(0.02, r.received / c.ideal);
          x.font = "600 32px Inter, sans-serif"; x.fillStyle = "#1F140C";
          x.fillText(r.name + " · " + result.to + " " + fmt(r.received, result.to), L, y);
          rr(90, y + 48, W - 180, 28, 14, "#F0E4DA");
          rr(rtl ? 90 + (W - 180) * (1 - kept) : 90, y + 48, (W - 180) * kept, 28, 14, pair[1]);
          y += 120;
        });
        wrap(c.v.amount + " → " + result.to + " · " + tr("rcard.note", "Estimates from providers' published fees and today's mid-market rate."),
          "400 26px Inter, sans-serif", "#6B5A4E", Math.max(y + 10, 860), W - 180, 36);
        x.font = "600 30px Inter, sans-serif"; x.fillStyle = "#C43600";
        x.fillText("blannon.github.io/Currency-Converter", L, 990);
        return new Promise(function (res) { cv.toBlob(res, "image/png"); });
      });
    }
    // Once the visitor types an amount or picks a currency, switching tabs keeps their numbers.
    var touched = false, last = { from: form.from.value, to: form.to.value };
    function set(sc, from, to, amount) {
      var radio = form.querySelector("input[name=scenario][value=" + sc + "]");
      if (radio) radio.checked = true;
      form.from.value = from; form.to.value = to; form.amount.value = String(amount);
      last = { from: from, to: to };
      render();
    }
    form.addEventListener("input", function (e) {
      var name = e.target.name;
      if (name === "scenario") {
        if (!touched) {
          var d = tabDefaults(currentHome || "KES", e.target.value);
          form.from.value = d[0]; form.to.value = d[1]; form.amount.value = String(d[2]);
        }
      } else {
        touched = true;
        if (name === "amount") followSign(form.amount, form.from, [form.to.value, currentHome || visitor]);
        // Choosing the currency already on the other side swaps the two, like most converters do.
        if (name !== "to" && form.from.value === form.to.value) form.to.value = last.from;
        if (name === "to" && form.to.value === form.from.value) form.from.value = last.to;
        if (name !== "amount") dropWrongSign(form.amount, form.from.value);
      }
      last = { from: form.from.value, to: form.to.value };
      render();
      trackLater("calc", "true_cost", function () {
        return { scenario: scenario(), pair: form.from.value + "_" + form.to.value, amount: num(form.amount.value) };
      });
    });
    form.addEventListener("submit", function (e) { e.preventDefault(); });
    var swap = form.querySelector("[data-swap]");
    if (swap) swap.addEventListener("click", function () {
      var f = form.from.value; form.from.value = form.to.value; form.to.value = f;
      last = { from: form.from.value, to: form.to.value }; touched = true;
      dropWrongSign(form.amount, form.from.value);
      render();
    });
    calcs.push({
      personal: form.hasAttribute("data-personal"), localize: form.hasAttribute("data-localize"), form: form, set: set, scenario: scenario,
      lock: function () { touched = true; }
    });
    render();
  });

  // ---------- Card machine check ----------

  document.querySelectorAll("[data-card]").forEach(function (form) {
    var out = form.querySelector("[data-verdict]");
    var tLocal = form.querySelector("[data-t-local]"), tHome = form.querySelector("[data-t-home]");
    function render() {
      var bill = num(form.bill.value), offered = num(form.offered.value), local = form.local.value, home = form.home.value;
      tLocal.textContent = local + " " + fmt(bill, local);
      tHome.textContent = home + " " + fmt(offered, home);
      out.textContent = "";
      if (local === home) {
        out.append(h("strong", null, "Pick two different currencies"), "The bill's currency and yours are the same, so there's nothing to convert.");
        tLocal.className = tHome.className = "t-opt";
        return;
      }
      if (!(bill > 0) || !(offered > 0)) {
        out.append(h("strong", null, "Enter both prices"), "Type the bill amount and what the machine offers in your currency.");
        tLocal.className = tHome.className = "t-opt";
        return;
      }
      var fair = bill * rate(local, home), extra = offered - fair, markup = extra / fair * 100;
      var payLocal = extra > 0;
      tLocal.className = "t-opt" + (payLocal ? " win" : "");
      tHome.className = "t-opt" + (payLocal ? "" : " win");
      if (payLocal) {
        out.append(h("strong", null, "Pay in " + local + "."), "Paying in " + home + " costs " + home + " " + fmt(extra, home) +
          " more (" + pct(markup) + " above the real rate).");
      } else {
        out.append(h("strong", null, "Paying in " + home + " is fine here."), "The machine's offer is " +
          pct(-markup) + " better than the real rate, which is rare. Check the amount again before you tap.");
      }
    }
    form.addEventListener("input", function (e) {
      var name = e.target.name;
      if (name === "bill") followSign(form.bill, form.local, [currentHome || visitor]);
      if (name === "offered") followSign(form.offered, form.home, [currentHome || visitor]);
      if (name === "local") dropWrongSign(form.bill, form.local.value);
      if (name === "home") dropWrongSign(form.offered, form.home.value);
      render();
      trackLater("card", "card_check", function () { return {}; });
    });
    form.addEventListener("submit", function (e) { e.preventDefault(); });
    form.setHome = function (home) {
      var local = home === "EUR" ? "USD" : "EUR";
      if (form.home.value === home) return;
      var bill = 50, fair = bill * rate(local, home);
      form.local.value = local; form.home.value = home; form.bill.value = "50";
      form.offered.value = fmt(fair * 1.07, home).replace(/,/g, "");
      render();
    };
    render();
  });

  // ---------- Analytics (only when the site has an analytics id) ----------

  function track(name, params) { if (typeof window.gtag === "function") window.gtag("event", name, params || {}); }
  var timers = {};
  function trackLater(key, name, params) {
    clearTimeout(timers[key]);
    timers[key] = setTimeout(function () { track(name, params()); }, 1500);
  }
  var postEl = document.querySelector("[data-post]");
  var postSlug = postEl ? postEl.getAttribute("data-post") : null;
  document.addEventListener("click", function (e) {
    var a = e.target.closest && e.target.closest("a[href]");
    if (!a) return;
    if (/play\.google\.com/.test(a.href)) track("play_store_click", { link_text: a.textContent.trim(), post: postSlug || undefined });
    else if (a.closest(".r-go")) track("partner_click", { partner: a.textContent.replace(tr("calc.open", "Open") + " ", "").trim(), referral: /sponsored/.test(a.rel) });
    else if (a.closest("[data-share]")) track("share", { method: a.getAttribute("data-method"), content_type: "article", item_id: postSlug });
    else if (a.closest("[data-related]") || a.closest(".blog-sec")) {
      // "Keep reading" cards under a post, and the post list on the blog and home pages.
      var card = a.getAttribute("href").replace(/\/$/, "").split("/").pop();
      track("select_content", { content_type: postSlug ? "related_post" : "post_card", item_id: card, from_post: postSlug || undefined });
    } else if (postSlug && a.closest(".post-body") && a.host === location.host) {
      // Links inside an article: other guides, currency pages and the calculator.
      var path = a.pathname;
      var kind = /#true-cost/.test(a.href) ? "calculator" : /\/blog\//.test(path) ? "post" : /[a-z]{3}-to-[a-z]{3}/.test(path) ? "currency_page" : "other";
      track("article_link_click", { post: postSlug, link_type: kind, link_url: path + (a.hash || "") });
    }
  });

  // ---------- Share buttons: copy link and the phone's own share sheet ----------

  // The visitor's country, from the time zone or the browser language, only to order the share buttons.
  var SHARE_ZONES = {
    "Asia/Tokyo": "JP", "Asia/Bangkok": "TH", "Asia/Taipei": "TW", "Asia/Seoul": "KR", "Asia/Shanghai": "CN",
    "Europe/Moscow": "RU", "Europe/Minsk": "BY", "Asia/Almaty": "KZ", "Asia/Tashkent": "UZ", "Asia/Bishkek": "KG",
    "Asia/Yerevan": "AM", "America/New_York": "US", "America/Chicago": "US", "America/Denver": "US",
    "America/Los_Angeles": "US", "Europe/London": "GB", "Asia/Kolkata": "IN", "Asia/Calcutta": "IN"
  };
  // Favourite apps first, by country; everyone else gets WhatsApp first, the most used messenger worldwide.
  var SHARE_FIRST = {
    JP: ["line", "x"], TH: ["line", "facebook"], TW: ["line", "facebook"],
    RU: ["telegram", "vk"], BY: ["telegram", "vk"], KZ: ["telegram", "whatsapp"], UZ: ["telegram"], KG: ["telegram", "whatsapp"], AM: ["telegram", "facebook"],
    US: ["facebook", "x", "linkedin"], CA: ["facebook", "x", "linkedin"], GB: ["whatsapp", "facebook", "x"],
    KR: ["x", "facebook"], CN: ["email"], IR: ["telegram", "whatsapp"], UA: ["telegram", "facebook"]
  };
  function shareCountry() {
    var z = "";
    try { z = Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (e) { /* old browser */ }
    if (SHARE_ZONES[z]) return SHARE_ZONES[z];
    if (/^America\/(Toronto|Vancouver|Edmonton|Winnipeg|Halifax|Regina)/.test(z)) return "CA";
    var langs = navigator.languages || [navigator.language || ""];
    for (var i = 0; i < langs.length; i++) {
      var m = /-([A-Z]{2})\b/.exec(langs[i] || "");
      if (m) return m[1];
    }
    return "";
  }

  document.querySelectorAll("[data-share]").forEach(function (box) {
    var country = shareCountry(), row = box.querySelector(".share-row");
    box.querySelectorAll("[data-regions]").forEach(function (b) {
      if (b.getAttribute("data-regions").split(",").indexOf(country) < 0) b.hidden = true;
    });
    (SHARE_FIRST[country] || []).slice().reverse().forEach(function (m) {
      var b = row.querySelector('[data-method="' + m + '"]');
      if (b) row.insertBefore(b, row.querySelector(".share-native").nextSibling);
    });
    var slug = box.getAttribute("data-share"), title = box.getAttribute("data-share-title");
    var base = box.getAttribute("data-share-url");
    var tagged = function (source) { return base + "?utm_source=" + source + "&utm_medium=social&utm_campaign=share"; };
    var native = box.querySelector(".share-native"), copy = box.querySelector(".share-copy");
    if (navigator.share && native) {
      native.hidden = false;
      native.addEventListener("click", function () {
        navigator.share({ title: title, url: tagged("native_share") }).then(function () {
          track("share", { method: "native", content_type: "article", item_id: slug });
        }).catch(function () {});
      });
    }
    if (navigator.clipboard && copy) {
      copy.hidden = false;
      copy.addEventListener("click", function () {
        navigator.clipboard.writeText(tagged("copy_link")).then(function () {
          copy.textContent = tr("share.copied", "Link copied");
          setTimeout(function () { copy.textContent = tr("share.copy", "Copy link"); }, 2000);
          track("share", { method: "copy_link", content_type: "article", item_id: slug });
        });
      });
    }
  });

  // ---------- Blog reading: how far people read, and whether they finish ----------

  var post = document.querySelector("[data-post]");
  if (post) {
    var slug = post.getAttribute("data-post"), sent = {}, started = Date.now();
    var check = function () {
      var box = post.getBoundingClientRect();
      var seen = Math.min(1, Math.max(0, (window.innerHeight - box.top) / box.height));
      [25, 50, 75, 100].forEach(function (p) {
        if (seen * 100 >= p && !sent[p]) { sent[p] = 1; track("read_progress", { post: slug, percent: p }); }
      });
      // Counted as read: reached the end after at least 30 seconds on the page.
      if (seen >= 0.95 && !sent.done && Date.now() - started > 30000) {
        sent.done = 1;
        track("article_read", { post: slug, seconds: Math.round((Date.now() - started) / 1000) });
      }
    };
    window.addEventListener("scroll", function () { clearTimeout(timers.read); timers.read = setTimeout(check, 250); }, { passive: true });
  }

  // ---------- Quick converter on pair and amount pages ----------

  document.querySelectorAll("[data-quick]").forEach(function (form) {
    var from = form.getAttribute("data-from"), to = form.getAttribute("data-to");
    var input = form.querySelector("input"), out = form.querySelector("[data-quick-out]");
    input.addEventListener("input", function () {
      // The page is about one pair, so another currency's sign shows up in the answer: "GBP 72.00 = 11,990 KES".
      var a = amountOf(input.value), typed = currencyOf(input.value, from, [to]), into = typed === to ? from : to;
      out.textContent = a >= 0 ? (typed === from ? "" : typed + " " + fmt(a, typed) + " ") + "= " + fmt(a * rate(typed, into), into) + " " + into : "= …";
      trackLater("quick", "convert", function () { return { pair: typed + "_" + into, amount: num(input.value) }; });
    });
    form.addEventListener("submit", function (e) { e.preventDefault(); });
  });

  // ---------- Hero phone and the big statement ----------

  var heroIn = document.querySelector("[data-hero-in]"), heroOut = document.querySelector("[data-hero-out]");
  var hero = { from: "USD", to: "KES" };
  function q(sel) { return document.querySelector(sel); }
  function heroRender() {
    if (heroIn && heroOut) heroOut.textContent = fmt(num(heroIn.value) * rate(hero.from, hero.to), hero.to);
  }
  function heroPair(from, to) {
    var r = rate(from, to);
    hero = { from: from, to: to };
    q("[data-ph-from]").textContent = from; q("[data-ph-to]").textContent = to;
    q("[data-ph-sym-from]").textContent = symbol(from); q("[data-ph-sym-to]").textContent = symbol(to);
    q("[data-ph-rate]").textContent = "1 " + from + " = " + (r >= 100 ? r.toFixed(2) : r.toFixed(4)) + " " + to;
    var target = r >= 10 ? Math.ceil(r * 1.01) : (r * 1.01).toFixed(r >= 1 ? 2 : 4);
    q("[data-ph-alert]").textContent = "1 " + from + " hit " + target + " " + to;
  }
  if (heroIn) heroIn.addEventListener("input", function () {
    var typed = currencyOf(heroIn.value, hero.from, [hero.to]);
    if (typed !== hero.from) heroPair(typed, typed === hero.to ? hero.from : hero.to);
    heroRender();
  });

  var currentHome = null;
  function apply(home) {
    currentHome = home;
    var s = story(home);
    // Phone mockup
    if (heroIn) {
      heroPair(s.from, s.to);
      heroIn.value = String(s.amount);
      var favs = q("[data-ph-favs]");
      if (favs) {
        favs.textContent = "";
        ["EUR", "GBP", "USD", "AED", "KES", "CAD", "INR"].filter(function (c) { return c !== s.from && c !== s.to; })
          .slice(0, 4).forEach(function (c) {
            var f = h("div", "ph-fav"); f.append(h("span", null, c), h("strong", null, fmt(s.amount * rate(s.from, c), c)));
            favs.append(f);
          });
      }
      heroRender();
    }
    // Statement
    var stmt = q("[data-stmt]");
    if (stmt) {
      var rows = compare(s.amount, s.from, s.to, s.sc);
      // What the worst route loses against the mid-market rate: the same figure the calculator shows.
      var gap = rows.length ? s.amount * rate(s.from, s.to) - rows[rows.length - 1].received : 0;
      stmt.textContent = "";
      if (s.sc === "RECEIVE") {
        stmt.append("A client pays you " + money(s.amount, s.from) + ". Depending on the route, up to ",
          h("span", "hl", money(gap, s.to)), " (about " + money(gap * rate(s.to, s.from), s.from) + ") never reaches you. ");
      } else {
        stmt.append("You take " + money(s.amount, s.from) + " on a trip abroad. Depending on how you pay, up to ",
          h("span", "hl", money(gap * rate(s.to, s.from), s.from)), " of it quietly disappears in fees and bad rates. ");
      }
      stmt.append(h("span", "soft", "Nobody shows you that number. We do."));
    }
    calcs.forEach(function (c) { if (c.personal) c.set(s.sc, s.from, s.to, s.amount); });
    document.querySelectorAll("[data-card]").forEach(function (f) { if (f.setHome && home !== "USD") f.setHome(home); });
    var pick = q("[data-home]");
    if (pick) pick.value = home;
  }

  // ---------- Light personalisation on every page: never hides anything, only adds the visitor's currency ----------

  var visitor = guessHome();
  /** Two significant figures, so a converted example stays a round, readable amount: 17,241 -> 17,000. */
  function sig2(x) { var step = Math.pow(10, Math.floor(Math.log10(x)) - 1); return Math.round(x / step) * step; }

  // Blog examples: keep the post's story, but in the reader's money.
  if (visitor) calcs.forEach(function (c) {
    if (!c.localize) return;
    var f = c.form, sc = c.scenario(), from = f.from.value, to = f.to.value, amount = num(f.amount.value);
    if (visitor === from || visitor === to) return;
    if (sc === "TRAVEL" || (sc === "SEND" && !RECEIVERS[visitor])) {
      amount = sig2(amount * rate(from, visitor)); from = visitor;
      if (from === to) return;
    } else if (RECEIVERS[visitor]) {
      to = visitor;
    } else {
      from = visitor; amount = sig2(amount * rate(f.from.value, visitor));
    }
    c.set(sc, from, to, amount);
    var note = document.querySelector("[data-localize-note]");
    if (note) note.textContent = tr("try.local", "The example above, switched to your currency (%s) from your device's time zone. Change the amount or currencies any time.").replace("%s", visitor);
  });

  // Footer: rate pages for the visitor's currency, if the site has them.
  var forYou = q("[data-for-you]");
  if (forYou && visitor && D.pairs) {
    var root = document.querySelector("link[rel=manifest]").href.replace(/site\.webmanifest$/, "");
    var v = visitor.toLowerCase(), want = visitor === "USD" ? ["usd-to-eur", "usd-to-gbp", "eur-to-usd", "usd-to-mxn"]
      : ["usd-to-" + v, "eur-to-" + v, "gbp-to-" + v, v + "-to-usd", v + "-to-eur"];
    var have = want.filter(function (s) { return D.pairs.indexOf(s) >= 0; }).slice(0, 4);
    if (have.length) {
      forYou.append("Rates for you (" + visitor + "): ");
      have.forEach(function (s, i) {
        var a = h("a", null, s.slice(0, 3).toUpperCase() + " to " + s.slice(-3).toUpperCase()); a.href = root + s + "/";
        if (i) forYou.append(" · ");
        forYou.append(a);
      });
      forYou.hidden = false;
    }
  }

  // ---------- Scam page: the visitor's own country first ----------

  var reportGrid = q(".report-grid");
  if (reportGrid) {
    var REPORT_ZONES = {
      "Africa/Nairobi": "KE", "Africa/Lagos": "NG", "Africa/Johannesburg": "ZA", "Asia/Dubai": "AE",
      "Asia/Manila": "PH", "Asia/Singapore": "SG"
    };
    var reportZone = "";
    try { reportZone = Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (e) { /* old browser */ }
    var mine = REPORT_ZONES[reportZone] || (/^Australia\//.test(reportZone) ? "AU" : "") || shareCountry();
    var yourCard = mine && reportGrid.querySelector('[data-country="' + mine + '"]');
    if (yourCard) {
      yourCard.classList.add("is-yours");
      yourCard.querySelector("h3").setAttribute("data-yours", "Your country");
      reportGrid.insertBefore(yourCard, reportGrid.firstChild);
    }
  }

  var pick = q("[data-home]");
  if (pick) {
    var guessed = guessHome();
    if (guessed && guessed !== "KES") apply(guessed); else currentHome = guessed || "KES";
    pick.value = currentHome;
    pick.addEventListener("change", function () {
      try { localStorage.setItem("mr-home", pick.value); } catch (e) { /* storage blocked */ }
      track("choose_currency", { currency: pick.value });
      apply(pick.value);
    });
  }

  // ---------- A shared result link: ?sc=RECEIVE&amount=500&from=USD&to=KES reopens that exact result ----------
  // Runs after the visitor's own currency is applied, so the numbers in the shared link win.
  (function () {
    var p = new URLSearchParams(location.search), c = calcs[0];
    var sc = (p.get("sc") || "").toUpperCase(), from = (p.get("from") || "").toUpperCase(), to = (p.get("to") || "").toUpperCase();
    var amount = amountOf(p.get("amount"));
    if (!c || !/^(RECEIVE|SEND|TRAVEL)$/.test(sc) || !D.rates[from] || !D.rates[to] || from === to || !(amount > 0)) return;
    if (!c.form.querySelector('option[value="' + from + '"]') || !c.form.querySelector('option[value="' + to + '"]')) return;
    c.set(sc, from, to, Math.round(amount * 100) / 100);
    c.lock();
    track("shared_result_open", { scenario: sc, pair: from + "_" + to, source: p.get("utm_source") || undefined });
  })();

  // saved:start (website/src/test/js/saved.test.mjs runs the code between these two marks)
  // Shipments and rates the visitor asked to keep, in this browser's localStorage only. Each item has the number it had
  // when saved, so the next visit can show how it moved.
  var SAVED_KEY = "mr-saved", SAVED_MAX = 12;
  function savedDate(on) { return typeof on === "string" && /^\d{1,2} [A-Z][a-z]+ \d{4}$/.test(on); }
  /** Reads the store, dropping anything damaged or no longer known. */
  function parseSaved(text) {
    var d = null;
    try { d = JSON.parse(text || "null"); } catch (e) { /* damaged */ }
    var list = function (x, ok) { return Array.isArray(x) ? x.filter(function (i) { return i && savedDate(i.on) && ok(i); }).slice(0, SAVED_MAX) : []; };
    return {
      ships: list(d && d.ships, function (i) { return i.q && typeof i.q === "object" && i.total > 0 && D.rates[i.cur] != null && D.rates[i.q.currency] != null && i.q.goods > 0; }),
      rates: list(d && d.rates, function (i) { return i.rate > 0 && D.rates[i.from] != null && D.rates[i.to] != null; })
    };
  }
  /** How far a number moved, in percent. Under 0.05% counts as no change. */
  function movedBy(then, now) {
    var p = (now - then) / then * 100;
    return Math.abs(p) < 0.05 ? 0 : p;
  }
  /** Adds an item in front, replacing the same one saved before. */
  function putSaved(list, item, same) {
    return [item].concat(list.filter(function (i) { return !same(i); })).slice(0, SAVED_MAX);
  }
  // saved:end

  // ---------- Import cost calculator (same formula as ImportCosts.kt) ----------

  /** Set on importer pages: works out and reopens saved shipments. */
  var importTools = null;

  var impEl = document.getElementById("mr-import");
  if (impEl) (function () {
    var I = JSON.parse(impEl.textContent), B = I.book;
    var byCode = {};
    B.countries.forEach(function (c) { byCode[c.code] = c; });
    var originNames = {};
    B.countries.forEach(function (c) { originNames[c.code] = c.name; });
    B.origins.forEach(function (o) { originNames[o.code] = o.name; });
    var invoiceOf = {};
    B.origins.forEach(function (o) { invoiceOf[o.code] = o.currency; });
    B.countries.forEach(function (c) { if (!invoiceOf[c.code]) invoiceOf[c.code] = c.currency; });

    function pctText(v) { return (Math.round(v * 100) / 100) + "%"; }
    function matches(list, origin) {
      return list.some(function (o) {
        return o === "*" || o === origin || (o.charAt(0) === "@" && (B.groups[o.slice(1)] || []).indexOf(origin) >= 0);
      });
    }
    function preferenceFor(dest, origin) {
      if (origin === dest.code) return { name: "Bought in " + dest.name, internal: true, note: "" };
      for (var i = 0; i < dest.preferences.length; i++) if (matches(dest.preferences[i].origins, origin)) return dest.preferences[i];
      return null;
    }
    function surchargeFor(dest, origin) {
      for (var i = 0; i < dest.surcharges.length; i++) if (matches(dest.surcharges[i].origins, origin)) return dest.surcharges[i];
      return null;
    }
    function optNum(s) { var t = String(s || "").replace(/%\s*$/, "").trim(); if (!t) return null; var n = amountOf(t); return n >= 0 ? n : null; }

    function landed(o) {
      var dest = o.dest, fx = rate(o.currency, dest.currency);
      var g = o.goods * fx, s = o.shipping * fx, ins = o.insurance * fx;
      var cif = (dest.valuation || "CIF") === "CIF", value = cif ? g + s + ins : g;
      var pref = preferenceFor(dest, o.origin);
      var applied = pref && (pref.internal || pref.auto || o.claim) ? pref : null;
      var internal = !!(applied && applied.internal);
      var lines = [{ label: "Goods", amount: g, kind: "base" }, { label: "Shipping and insurance", amount: s + ins, kind: "base" }];
      var dutyRate = applied ? 0 : (o.duty != null ? o.duty : (dest.duty[o.cat] != null ? dest.duty[o.cat] : dest.duty.general));
      var duty = value * dutyRate / 100;
      if (!internal) lines.push({ label: "Import duty (" + pctText(dutyRate) + ")", amount: duty, kind: "duty" });
      var sur = applied && !applied.keepSurcharge ? null : surchargeFor(dest, o.origin);
      var surAmt = sur ? value * sur.percent / 100 : 0;
      if (sur) lines.push({ label: sur.name + " (" + pctText(sur.percent) + ")", amount: surAmt, kind: "duty" });
      var fees = 0;
      if (!internal) dest.fees.forEach(function (f) {
        var p = f.percent || 0, fixed = f.fixed || 0;
        var a = fixed + ((f.base || "VALUE") === "DUTY" ? duty : value) * p / 100;
        if (f.min != null) a = Math.max(a, f.min);
        if (f.max != null) a = Math.min(a, f.max);
        fees += a;
        lines.push({ label: f.name + (p > 0 && !fixed ? " (" + pctText(p) + ")" : ""), amount: a, kind: "fee" });
      });
      var taxes = 0, recoverable = 0;
      dest.taxes.forEach(function (t, n) {
        var r = n === 0 && o.vat != null ? o.vat : (t.byCategory && t.byCategory[o.cat] != null ? t.byCategory[o.cat] : t.percent);
        var base = t.base || "DUTY_PAID", b;
        if (base === "VALUE") b = value;
        else if (base === "DUTY") b = duty;
        else if (base === "LANDED") b = g + s + ins + duty + surAmt + fees + taxes;
        else b = value * (1 + (t.upliftPercent || 0) / 100) + duty + surAmt;
        var a = b * r / 100;
        taxes += a;
        if (t.recoverable !== false) recoverable += a;
        lines.push({ label: t.name + " (" + pctText(r) + ")", amount: a, kind: "tax" });
      });
      var charges = duty + surAmt + fees + taxes;
      return { lines: lines, total: g + s + ins + charges, charges: charges, recoverable: recoverable, pref: pref, applied: applied, sur: sur, goodsLocal: g };
    }

    function payments(target, from, to, country) {
      var r = rate(from, to), ideal = target / r, usdFrom = rate("USD", from), usdTo = rate("USD", to);
      if (!(ideal > 0) || from === to) return [];
      return I.routes.filter(function (x) { return !x.availableIn || x.availableIn.indexOf(country) >= 0; }).map(function (x) {
        var markup = from === to ? 0 : (x.fxMarkupPercent || 0);
        var needed = (target + (x.lastMileFeeUsd || 0) * usdTo) / (1 - markup / 100) / r;
        var pay = needed / (1 - (x.percentFee || 0) / 100) + (x.fixedFeeUsd || 0) * usdFrom;
        return { id: x.id, name: x.name, note: x.note || "", pay: pay, extra: pay - ideal, pct: (pay - ideal) / ideal * 100 };
      }).sort(function (a, b) { return a.pay - b.pay; });
    }

    // The visitor's country from the time zone, then the browser language. Only picks a default; every country stays listed.
    var TZ_COUNTRY = {
      "America/New_York": "US", "America/Chicago": "US", "America/Denver": "US", "America/Los_Angeles": "US", "America/Phoenix": "US",
      "America/Anchorage": "US", "Pacific/Honolulu": "US", "America/Detroit": "US",
      "America/Toronto": "CA", "America/Vancouver": "CA", "America/Edmonton": "CA", "America/Winnipeg": "CA", "America/Halifax": "CA",
      "America/St_Johns": "CA", "America/Regina": "CA", "America/Mexico_City": "MX", "America/Monterrey": "MX", "America/Tijuana": "MX",
      "America/Cancun": "MX", "America/Sao_Paulo": "BR", "America/Bogota": "CO",
      "Europe/London": "GB", "Europe/Berlin": "DE", "Europe/Paris": "FR", "Europe/Rome": "IT", "Europe/Madrid": "ES",
      "Europe/Amsterdam": "NL", "Europe/Brussels": "BE", "Europe/Dublin": "IE", "Europe/Lisbon": "PT", "Europe/Warsaw": "PL",
      "Europe/Stockholm": "SE", "Europe/Copenhagen": "DK", "Europe/Oslo": "NO", "Europe/Zurich": "CH", "Europe/Istanbul": "TR",
      "Asia/Dubai": "AE", "Asia/Riyadh": "SA", "Asia/Qatar": "QA", "Asia/Kuwait": "KW", "Asia/Muscat": "OM", "Asia/Bahrain": "BH", "Africa/Cairo": "EG",
      "Africa/Nairobi": "KE", "Africa/Kampala": "UG", "Africa/Dar_es_Salaam": "TZ", "Africa/Kigali": "RW", "Africa/Addis_Ababa": "ET",
      "Africa/Lagos": "NG", "Africa/Accra": "GH", "Africa/Dakar": "SN", "Africa/Abidjan": "CI", "Africa/Douala": "CM",
      "Africa/Johannesburg": "ZA", "Africa/Casablanca": "MA", "Asia/Kolkata": "IN", "Asia/Calcutta": "IN", "Asia/Karachi": "PK",
      "Asia/Dhaka": "BD", "Asia/Colombo": "LK", "Asia/Kathmandu": "NP", "Asia/Katmandu": "NP", "Asia/Manila": "PH",
      "Asia/Jakarta": "ID", "Asia/Makassar": "ID", "Asia/Kuala_Lumpur": "MY", "Asia/Bangkok": "TH", "Asia/Ho_Chi_Minh": "VN",
      "Asia/Saigon": "VN", "Asia/Singapore": "SG", "Asia/Hong_Kong": "HK", "Asia/Tokyo": "JP", "Asia/Seoul": "KR",
      "Pacific/Auckland": "NZ"
    };
    function visitorCountry() {
      try { var saved = localStorage.getItem("mr-import-to"); if (saved && byCode[saved]) return { code: saved, saved: true }; } catch (e) { /* storage blocked */ }
      var z = "";
      try { z = Intl.DateTimeFormat().resolvedOptions().timeZone || ""; } catch (e) { /* old browser */ }
      if (TZ_COUNTRY[z]) return { code: TZ_COUNTRY[z] };
      if (/^Australia\//.test(z)) return { code: "AU" };
      var langs = navigator.languages || [navigator.language || ""];
      for (var i = 0; i < langs.length; i++) {
        var m = /-([A-Z]{2})\b/.exec(langs[i] || "");
        if (m && byCode[m[1]]) return { code: m[1] };
      }
      return null;
    }

    var catNames = {};
    B.categories.forEach(function (c) { catNames[c.id] = c.name; });
    importTools = {
      forms: [],
      names: { cat: function (id) { return id === "general" ? "General goods" : catNames[id] || "Goods"; }, place: function (code) { return originNames[code] || code; } },
      currency: function (q) { return byCode[q.dest].currency; },
      /** Today's landed cost of a saved shipment, or null when that country or product is no longer listed. */
      total: function (q) {
        if (!byCode[q.dest] || !originNames[q.origin] || !catNames[q.cat]) return null;
        var t = landed({
          dest: byCode[q.dest], origin: q.origin, cat: q.cat, currency: q.currency, goods: num(q.goods), shipping: num(q.shipping),
          insurance: num(q.insurance), claim: !!q.claim, duty: optNum(q.duty), vat: optNum(q.vat)
        }).total;
        return isFinite(t) ? t : null;
      },
      open: function (q) { importTools.forms.forEach(function (f) { f.write(q); }); }
    };

    document.querySelectorAll("[data-import]").forEach(function (form) {
      var out = form.querySelector("[data-imp-out]"), notesBox = form.querySelector("[data-imp-notes]");
      var payHead = form.querySelector("[data-pay-head]"), payList = form.querySelector("[data-pay]");
      var hint = form.querySelector("[data-imp-hint]");

      function refreshPlaceholders() {
        var d = byCode[form.dest.value];
        form.duty.placeholder = String(d.duty[form.cat.value] != null ? d.duty[form.cat.value] : d.duty.general);
        var t = d.taxes[0];
        form.vat.placeholder = t ? String(t.byCategory && t.byCategory[form.cat.value] != null ? t.byCategory[form.cat.value] : t.percent) : "0";
        form.vat.disabled = !t;
        var lab = form.vat.closest("label").querySelector(".field-label");
        if (lab) lab.textContent = (t ? t.name : "VAT or GST") + " rate (%)";
      }

      // The invoice currency follows the goods price. Shipping or insurance quoted in another one is converted into it.
      function invoiced(input) {
        var cur = form.currency.value;
        return num(input.value) * rate(currencyOf(input.value, cur), cur);
      }

      function render() {
        var dest = byCode[form.dest.value], cur = dest.currency, origin = form.origin.value;
        var res = landed({
          dest: dest, origin: origin, cat: form.cat.value, currency: form.currency.value,
          goods: invoiced(form.goods), shipping: invoiced(form.shipping), insurance: invoiced(form.insurance),
          claim: form.claim.checked, duty: optNum(form.duty.value), vat: optNum(form.vat.value)
        });
        out.textContent = "";
        var table = h("table", "imp-lines"), thead = h("thead"), trh = h("tr");
        trh.append(h("th", null, "Cost"), h("th", null, cur)); thead.append(trh);
        var tbody = h("tbody");
        res.lines.forEach(function (l) {
          var tr = h("tr", l.kind === "base" ? "imp-base" : "imp-charge");
          tr.append(h("td", null, l.label), h("td", null, fmt(l.amount, cur)));
          tbody.append(tr);
        });
        var tfoot = h("tfoot"), trt = h("tr", "imp-total");
        trt.append(h("th", null, "Landed cost in " + dest.name), h("td", null, cur + " " + fmt(res.total, cur)));
        tfoot.append(trt);
        table.append(thead, tbody, tfoot);
        var sum = h("p", "imp-sum");
        sum.append(h("strong", null, "Duty, taxes and fees: " + cur + " " + fmt(res.charges, cur)),
          ", " + (res.goodsLocal > 0 ? (res.charges / res.goodsLocal * 100).toFixed(1) : "0.0") + "% on top of the goods price.");
        if (res.recoverable > 0) sum.append(" " + cur + " " + fmt(res.recoverable, cur) + " of it is VAT or tax that registered businesses can usually claim back.");
        var units = optNum(form.units.value);
        if (units && units > 0) sum.append(" ", h("strong", null, "Per unit: " + cur + " " + fmt(res.total / units, cur) + "."));
        out.append(table, sum);

        notesBox.textContent = "";
        var p = res.pref;
        if (p && (p.internal || p.auto)) {
          var n1 = h("p"); n1.append(h("strong", null, p.name + ": "), p.note || ("no import duty on goods from " + (originNames[origin] || origin) + "."));
          notesBox.append(n1);
        } else if (p) {
          var n2 = h("p"); n2.append(h("strong", null, p.name + ": "), (p.note || "") + (res.applied ? " Applied." : " Tick 'certificate of origin' under 'Adjust rates' to apply it."));
          notesBox.append(n2);
        }
        if (res.sur && res.sur.note) { var n3 = h("p"); n3.append(h("strong", null, "Extra tariff: "), res.sur.note); notesBox.append(n3); }
        dest.notes.forEach(function (t) { notesBox.append(h("p", null, t)); });
        var src = h("p"); src.append("Official source: ");
        var a = h("a", null, dest.authority.name); a.href = dest.authority.url; a.target = "_blank"; a.rel = "noopener"; src.append(a);
        if (dest.tariffUrl) { var a2 = h("a", null, "tariff lookup"); a2.href = dest.tariffUrl; a2.target = "_blank"; a2.rel = "noopener"; src.append(" · ", a2); }
        notesBox.append(src);

        // Paying the supplier: from the importer's currency to the invoice currency.
        var target = invoiced(form.goods), to = form.currency.value, rows = payments(target, cur, to, dest.code);
        payHead.textContent = "";
        payHead.append("To pay " + to + " " + fmt(target, to) + " from " + cur + ". The real rate makes it ",
          h("strong", null, cur + " " + fmt(target / rate(cur, to), cur)), "; here's what each way really costs.");
        payList.textContent = "";
        rows.forEach(function (r, i) {
          var li = h("li", i === 0 ? "route best" : "route"), top = h("div", "r-top");
          top.append(h("span", "r-name", r.name));
          if (i === 0) top.append(h("span", "badge", "Cheapest"));
          li.append(top, h("div", "r-amt", cur + " " + fmt(r.pay, cur)),
            h("div", "r-lost", "Costs " + cur + " " + fmt(r.extra, cur) + " more than the real rate (" + r.pct.toFixed(1) + "%). " + r.note));
          var link = D.links && D.links[r.id];
          if (link) {
            var go = h("div", "r-go"), btn = h("a", "btn btn-deep btn-sm", "Open " + link.name);
            btn.href = link.url; btn.target = "_blank"; btn.rel = link.referral ? "sponsored noopener" : "noopener";
            go.append(btn);
            if (link.referral) go.append(h("span", "r-note", "Partner link. We may earn a fee; the ranking is never paid."));
            li.append(go);
          }
          payList.append(li);
        });
      }

      form.addEventListener("input", function (e) {
        var name = e.target.name;
        if (name === "origin") form.currency.value = invoiceOf[form.origin.value] || "USD";
        if (name === "origin" || name === "goods") followSign(form.goods, form.currency, [invoiceOf[form.origin.value], byCode[form.dest.value].currency]);
        if (name === "currency") dropWrongSign(form.goods, form.currency.value);
        if (name === "dest" || name === "cat") { form.duty.value = ""; form.vat.value = ""; refreshPlaceholders(); }
        if (name === "dest" && form.hasAttribute("data-personal")) {
          try { localStorage.setItem("mr-import-to", form.dest.value); } catch (err) { /* storage blocked */ }
          if (hint) hint.hidden = true;
        }
        render();
        trackLater("import", "import_cost", function () {
          return { destination: form.dest.value, origin: form.origin.value, category: form.cat.value, amount: num(form.goods.value) };
        });
      });
      form.addEventListener("submit", function (e) { e.preventDefault(); });

      // Links from guides can preset the calculator: ?to=KE&from=CN&cat=clothing
      var params = new URLSearchParams(location.search);
      var to = (params.get("to") || "").toUpperCase(), from = (params.get("from") || "").toUpperCase(), cat = params.get("cat");
      if (from && originNames[from]) { form.origin.value = from; form.currency.value = invoiceOf[from] || "USD"; }
      if (cat && form.cat.querySelector('option[value="' + cat + '"]')) form.cat.value = cat;
      if (to && byCode[to]) form.dest.value = to;
      else if (form.hasAttribute("data-personal")) {
        var v = visitorCountry();
        if (v && byCode[v.code]) {
          form.dest.value = v.code;
          if (form.origin.value === v.code) { form.origin.value = v.code === "CN" ? "US" : "CN"; form.currency.value = invoiceOf[form.origin.value]; }
          if (hint && !v.saved) {
            hint.textContent = "Showing " + byCode[v.code].name + ", from your device's time zone. Every country is in the list.";
            hint.hidden = false;
          }
        }
      }
      refreshPlaceholders();
      render();

      importTools.forms.push({
        form: form,
        read: function () {
          var c = function (v) { return Math.round(v * 100) / 100; };
          return {
            dest: form.dest.value, origin: form.origin.value, cat: form.cat.value, currency: form.currency.value,
            goods: c(invoiced(form.goods)), shipping: c(invoiced(form.shipping)), insurance: c(invoiced(form.insurance)),
            claim: form.claim.checked, duty: form.duty.value.trim(), vat: form.vat.value.trim(), units: form.units.value.trim()
          };
        },
        write: function (q) {
          if (importTools.total(q) == null) return;
          ["dest", "origin", "cat", "currency", "goods", "shipping", "insurance", "duty", "vat", "units"].forEach(function (k) {
            form[k].value = q[k] == null ? "" : String(q[k]);
          });
          form.claim.checked = !!q.claim;
          if (hint) hint.hidden = true;
          refreshPlaceholders();
          render();
          form.scrollIntoView({ block: "start" });
        }
      });
    });
  })();

  // ---------- Saved shipments and followed rates: what changed since the last visit ----------

  (function () {
    var boxes = document.querySelectorAll("[data-saved]"), follow = document.querySelector("[data-follow]");
    var storage = null;
    try { storage = window.localStorage; } catch (e) { /* storage blocked */ }
    // Without today's real rates or somewhere to keep them there is nothing honest to compare, so nothing is offered.
    if (!storage || !savedDate(D.date) || !(boxes.length || follow)) return;
    var home = document.querySelector("link[rel=manifest]").href.replace(/site\.webmanifest$/, "");

    function load() { try { return parseSaved(storage.getItem(SAVED_KEY)); } catch (e) { return parseSaved(""); } }
    function store(s) {
      try {
        if (s.ships.length || s.rates.length) storage.setItem(SAVED_KEY, JSON.stringify(s)); else storage.removeItem(SAVED_KEY);
        return true;
      } catch (e) { return false; }
    }
    function rateText(v) { return v.toLocaleString("en-US", { minimumFractionDigits: v >= 100 ? 2 : 4, maximumFractionDigits: v >= 100 ? 2 : v >= 1 ? 4 : 6 }); }
    function shipName(q) {
      return I_NAMES ? (I_NAMES.cat(q.cat) + ": " + I_NAMES.place(q.origin) + " to " + I_NAMES.place(q.dest)) : q.label;
    }
    function button(cls, text, fn) { var b = h("button", cls, text); b.type = "button"; b.addEventListener("click", fn); return b; }
    var I_NAMES = importTools && importTools.names;

    function shipRow(item) {
      var li = h("li"), text = h("div", "saved-text"), q = item.q, now = importTools ? importTools.total(q) : null;
      text.append(h("strong", null, shipName(q) || "Saved shipment"));
      text.append(h("span", null, q.currency + " " + fmt(q.goods, q.currency) + " of goods. Landed cost " + item.cur + " " + fmt(item.total, item.cur) + " on " + item.on + "."));
      if (now != null) {
        var p = movedBy(item.total, now), diff = Math.abs(now - item.total);
        if (item.on === D.date) text.append(h("span", "saved-move", "Saved with today's rates. Come back another day to see what changed."));
        else if (!p) text.append(h("span", "saved-move", "Today it costs the same."));
        else text.append(h("span", "saved-move " + (p < 0 ? "is-less" : "is-more"),
          "Today: " + item.cur + " " + fmt(now, item.cur) + ", " + item.cur + " " + fmt(diff, item.cur) + (p < 0 ? " less." : " more.")));
      }
      var acts = h("div", "saved-acts");
      if (importTools) acts.append(button("btn btn-ghost btn-sm", "Open", function () { importTools.open(q); }));
      else { var a = h("a", "btn btn-ghost btn-sm", "See today's cost"); a.href = home + "import-cost-calculator/?saved=" + encodeURIComponent(item.id); acts.append(a); }
      acts.append(remover(shipName(q) || "saved shipment", function (s) { s.ships = s.ships.filter(function (i) { return i.id !== item.id; }); }));
      li.append(text, acts);
      return li;
    }
    function remover(name, cut) {
      var b = button("saved-x", "Remove", function () { var s = load(); cut(s); store(s); draw(); });
      b.setAttribute("aria-label", "Remove " + name);
      return b;
    }
    function moveText(item) {
      var now = rate(item.from, item.to), p = movedBy(item.rate, now);
      if (item.on === D.date) return "You're following this rate from today. Come back another day to see how it moved.";
      return (p ? (p > 0 ? "Up " : "Down ") + Math.abs(p).toFixed(1) + "%" : "No change") + " since " + item.on + ", when it was " + rateText(item.rate) + ".";
    }
    function rateRow(item) {
      var li = h("li"), text = h("div", "saved-text"), a = h("a", null, "1 " + item.from + " = " + rateText(rate(item.from, item.to)) + " " + item.to);
      a.href = home + item.from.toLowerCase() + "-to-" + item.to.toLowerCase() + "/";
      var st = h("strong"); st.append(a);
      text.append(st, h("span", "saved-move", moveText(item)));
      var acts = h("div", "saved-acts");
      acts.append(remover(item.from + " to " + item.to, function (s) { s.rates = s.rates.filter(function (i) { return i.from !== item.from || i.to !== item.to; }); }));
      li.append(text, acts);
      return li;
    }

    function draw() {
      var s = load();
      boxes.forEach(function (box) {
        // Importer pages list shipments only; the home page lists everything.
        var rows = s.ships.map(shipRow).concat(importTools ? [] : s.rates.map(rateRow));
        box.textContent = "";
        box.hidden = !rows.length;
        if (!rows.length) return;
        var ul = h("ul");
        rows.forEach(function (r) { ul.append(r); });
        box.append(h("h2", "h3", box.getAttribute("data-saved")), ul, h("p", "fine", "Kept only in this browser. Rates from " + D.date + "."));
      });
      if (follow) {
        var pair = follow.getAttribute("data-follow").toUpperCase().split("-TO-"), from = pair[0], to = pair[1];
        var mine = s.rates.filter(function (i) { return i.from === from && i.to === to; })[0];
        follow.textContent = "";
        follow.hidden = false;
        if (mine) {
          follow.append(h("p", null, moveText(mine)), remover(from + " to " + to, function (x) {
            x.rates = x.rates.filter(function (i) { return i.from !== from || i.to !== to; });
          }));
        } else {
          follow.append(button("btn btn-ghost btn-sm", "Follow this rate", function () {
            var x = load();
            x.rates = putSaved(x.rates, { from: from, to: to, rate: rate(from, to), on: D.date }, function (i) { return i.from === from && i.to === to; });
            if (store(x)) track("follow_rate", { pair: from + "_" + to });
            draw();
          }), h("p", null, "See how it moved when you come back. Kept in this browser, no sign-up."));
        }
      }
    }

    if (importTools) importTools.forms.forEach(function (f) {
      var slot = f.form.querySelector("[data-imp-save]"), note = h("p", null, "Come back any day to see if it got cheaper. Kept in this browser, no sign-up.");
      note.setAttribute("role", "status");
      slot.append(button("btn btn-ink btn-sm", "Save this shipment", function () {
        var q = f.read(), total = importTools.total(q);
        if (!(q.goods > 0) || !(total > 0)) { note.textContent = "Enter the price of the goods first."; return; }
        q.label = shipName(q);
        var s = load(), key = JSON.stringify(q);
        s.ships = putSaved(s.ships, { id: Date.now().toString(36), q: q, total: total, cur: importTools.currency(q), on: D.date },
          function (i) { return JSON.stringify(i.q) === key; });
        if (store(s)) { note.textContent = "Saved at the top of this page. Come back any day to see today's cost."; track("save_shipment", { destination: q.dest, origin: q.origin }); }
        else note.textContent = "Your browser didn't let us save this.";
        draw();
      }), note);
      slot.hidden = false;
    });

    draw();
    var s = load(), id = new URLSearchParams(location.search).get("saved");
    if (importTools && id) s.ships.forEach(function (i) { if (i.id === id) { importTools.open(i.q); boxes[0].scrollIntoView({ block: "center" }); } });
    // Did saving bring anyone back? Counts only, never amounts.
    if (boxes.length && s.ships.concat(importTools ? [] : s.rates).some(function (i) { return i.on !== D.date; })) {
      track("saved_return", { shipments: s.ships.length, rates: s.rates.length });
    }
  })();
})();

// Installable and offline: register the service worker that sits next to the home page.
if ("serviceWorker" in navigator && location.protocol === "https:") {
  window.addEventListener("load", function () {
    var home = document.querySelector("link[rel=manifest]").href.replace(/site\.webmanifest$/, "");
    navigator.serviceWorker.register(home + "sw.js", { scope: home });
  });
}

// Home hero: the italic words change every few seconds and the deck of result cards shuffles to match.
(function () {
  "use strict";
  var root = document.querySelector("[data-rhero]");
  if (!root) return;
  var words = root.querySelectorAll(".rh-rot span"), cards = root.querySelectorAll(".rh-card"),
    who = root.querySelectorAll("[data-rh]"), dots = root.querySelectorAll(".rh-dots span"),
    go = root.querySelector("[data-rh-go]"), n = cards.length, cur = 0, timer = null, held = false;
  var still = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
  function show(i) {
    if (i === cur) return;
    words[cur].className = "off"; words[i].className = "on";
    for (var k = 0; k < n; k++) {
      var pos = (k - i + n) % n;
      cards[k].setAttribute("data-pos", String(pos));
      if (pos === 0) cards[k].removeAttribute("aria-hidden"); else cards[k].setAttribute("aria-hidden", "true");
      who[k].classList.toggle("on", k === i);
      who[k].setAttribute("aria-pressed", String(k === i));
      dots[k].classList.toggle("on", k === i);
    }
    if (go) { go.firstElementChild.textContent = cards[i].getAttribute("data-cta"); go.href = cards[i].getAttribute("data-href"); }
    var old = cur; setTimeout(function () { if (words[old].className === "off") words[old].className = ""; }, 600);
    cur = i;
  }
  function stop() { clearInterval(timer); timer = null; }
  function start() { stop(); if (!still && !held && !document.hidden) timer = setInterval(function () { show((cur + 1) % n); }, 3500); }
  for (var k = 0; k < n; k++) who[k].setAttribute("aria-pressed", String(k === 0));
  root.addEventListener("click", function (e) {
    var b = e.target.closest && e.target.closest("[data-rh]");
    if (!b) return;
    show(+b.getAttribute("data-rh")); start();
  });
  // Pause while someone reads: pointer over the hero or keyboard focus inside it.
  root.addEventListener("mouseenter", function () { held = true; stop(); });
  root.addEventListener("mouseleave", function () { held = false; start(); });
  root.addEventListener("focusin", function () { held = true; stop(); });
  root.addEventListener("focusout", function (e) { if (!root.contains(e.relatedTarget)) { held = false; start(); } });
  document.addEventListener("visibilitychange", start);
  start();
})();
