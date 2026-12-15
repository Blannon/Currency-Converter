// MonitoRate website: makes the server-rendered calculators live and shows each visitor their own currency.
// Same formula as the app (TrueCost.kt). The currency guess uses only the device's time zone: no IP lookup,
// no cookies. A manual choice is remembered in this browser's localStorage.
(function () {
  "use strict";
  var el = document.getElementById("mr-data");
  if (!el) return;
  var D = JSON.parse(el.textContent);
  var T = D.t || {};
  function tr(key, en) { return T[key] || en; }

  function rate(from, to) { return D.rates[to] / D.rates[from]; }
  function num(s) { var n = parseFloat(String(s).replace(/[^0-9.]/g, "")); return isFinite(n) ? n : 0; }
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
    if (!(ideal > 0)) return [];
    return D.routes.filter(function (x) { return x.scenario === scenario; }).map(function (x) {
      var afterFees = (amount - (x.fixedFeeUsd || 0) * usdFrom) * (1 - (x.percentFee || 0) / 100);
      var converted = afterFees * r * (1 - (x.fxMarkupPercent || 0) / 100);
      var received = Math.max(0, converted - (x.lastMileFeeUsd || 0) * usdTo);
      return { id: x.id, name: x.name, received: received, lost: (ideal - received) / ideal * 100 };
    }).sort(function (a, b) { return b.received - a.received; });
  }

  // ---------- Whose money is this? ----------

  var ZONES = {
    "Africa/Nairobi": "KES", "Africa/Kampala": "UGX", "Africa/Dar_es_Salaam": "TZS", "Africa/Kigali": "RWF",
    "Africa/Addis_Ababa": "ETB", "Africa/Lagos": "NGN", "Africa/Accra": "GHS", "Africa/Johannesburg": "ZAR",
    "Africa/Cairo": "EGP", "Africa/Casablanca": "MAD", "Africa/Dakar": "XOF", "Africa/Abidjan": "XOF",
    "Africa/Bamako": "XOF", "Africa/Ouagadougou": "XOF", "Africa/Lome": "XOF", "Africa/Porto-Novo": "XOF", "Africa/Niamey": "XOF",
    "Africa/Douala": "XAF", "Africa/Libreville": "XAF", "Africa/Brazzaville": "XAF", "Africa/Ndjamena": "XAF", "Africa/Bangui": "XAF", "Asia/Dubai": "AED", "Asia/Riyadh": "SAR", "Asia/Qatar": "QAR",
    "Asia/Kuwait": "KWD", "Asia/Kolkata": "INR", "Asia/Calcutta": "INR", "Asia/Karachi": "PKR", "Asia/Dhaka": "BDT",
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
    EG: "EGP", MA: "MAD", AE: "AED", SA: "SAR", QA: "QAR", KW: "KWD", IN: "INR", PK: "PKR", BD: "BDT", NP: "NPR",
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
      var amount = num(form.amount.value), from = form.from.value, to = form.to.value;
      var ideal = amount * rate(from, to);
      mid.textContent = "";
      mid.append(tr("calc.mid", "Mid-market: "), h("strong", null, to + " " + fmt(ideal, to)), tr("calc.most", ", the most anyone could ever get."));
      var rows = compare(amount, from, to, scenario());
      list.textContent = "";
      rows.forEach(function (r, i) {
        var li = h("li", i === 0 ? "route best" : "route");
        var top = h("div", "r-top");
        top.append(h("span", "r-name", r.name));
        if (i === 0) top.append(h("span", "badge", tr("calc.best", "Most arrives")));
        var bar = h("div", "bar"); bar.setAttribute("aria-hidden", "true");
        var fill = h("span"); fill.style.setProperty("--kept", Math.max(0, 100 - r.lost).toFixed(1) + "%"); bar.append(fill);
        li.append(top, h("div", "r-amt", to + " " + fmt(r.received, to)), bar,
          h("div", "r-lost", tr("calc.lose", "You lose") + " " + pct(r.lost) + " (" + to + " " + fmt(ideal - r.received, to) + ")"));
        var link = D.links && D.links[r.id];
        if (i === 0 && link) {
          var go = h("div", "r-go"), btn = h("a", "btn btn-deep btn-sm", tr("calc.open", "Open") + " " + link.name);
          btn.href = link.url; btn.target = "_blank"; btn.rel = link.referral ? "sponsored noopener" : "noopener";
          go.append(btn);
          if (link.referral) go.append(h("span", "r-note", tr("calc.partner", "Partner link. We may earn a fee; the ranking is never paid.")));
          li.append(go);
        }
        list.append(li);
      });
    }
    function set(sc, from, to, amount) {
      var radio = form.querySelector("input[name=scenario][value=" + sc + "]");
      if (radio) radio.checked = true;
      form.from.value = from; form.to.value = to; form.amount.value = String(amount);
      render();
    }
    form.addEventListener("input", function (e) {
      if (e.target.name === "scenario") {
        var d = tabDefaults(currentHome || "KES", e.target.value);
        form.from.value = d[0]; form.to.value = d[1]; form.amount.value = String(d[2]);
      }
      render();
      trackLater("calc", "true_cost", function () {
        return { scenario: scenario(), pair: form.from.value + "_" + form.to.value, amount: num(form.amount.value) };
      });
    });
    form.addEventListener("submit", function (e) { e.preventDefault(); });
    var swap = form.querySelector("[data-swap]");
    if (swap) swap.addEventListener("click", function () {
      var f = form.from.value; form.from.value = form.to.value; form.to.value = f; render();
    });
    calcs.push({ personal: form.hasAttribute("data-personal"), localize: form.hasAttribute("data-localize"), form: form, set: set, scenario: scenario });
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
      if (!(bill > 0) || !(offered > 0) || local === home) {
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
    form.addEventListener("input", function () { render(); trackLater("card", "card_check", function () { return {}; }); });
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
      out.textContent = "= " + fmt(num(input.value) * rate(from, to), to) + " " + to;
      trackLater("quick", "convert", function () { return { pair: from + "_" + to, amount: num(input.value) }; });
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
  if (heroIn) heroIn.addEventListener("input", heroRender);

  var currentHome = null;
  function apply(home) {
    currentHome = home;
    var s = story(home), r = rate(s.from, s.to);
    // Phone mockup
    if (heroIn) {
      hero = { from: s.from, to: s.to };
      q("[data-ph-from]").textContent = s.from; q("[data-ph-to]").textContent = s.to;
      q("[data-ph-sym-from]").textContent = symbol(s.from); q("[data-ph-sym-to]").textContent = symbol(s.to);
      heroIn.value = String(s.amount);
      q("[data-ph-rate]").textContent = "1 " + s.from + " = " + (r >= 100 ? r.toFixed(2) : r.toFixed(4)) + " " + s.to;
      var target = r >= 10 ? Math.ceil(r * 1.01) : (r * 1.01).toFixed(r >= 1 ? 2 : 4);
      q("[data-ph-alert]").textContent = "1 " + s.from + " hit " + target + " " + s.to;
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
      var gap = rows[0].received - rows[rows.length - 1].received;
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
})();

// Installable and offline: register the service worker that sits next to the home page.
if ("serviceWorker" in navigator && location.protocol === "https:") {
  window.addEventListener("load", function () {
    var home = document.querySelector("link[rel=manifest]").href.replace(/site\.webmanifest$/, "");
    navigator.serviceWorker.register(home + "sw.js", { scope: home });
  });
}
