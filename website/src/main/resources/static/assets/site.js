// MonitoRate website: makes the server-rendered calculators live. Same formula as the app (TrueCost.kt).
(function () {
  "use strict";
  var el = document.getElementById("mr-data");
  if (!el) return;
  var D = JSON.parse(el.textContent);

  function rate(from, to) { return D.rates[to] / D.rates[from]; }
  function num(s) { var n = parseFloat(String(s).replace(/[^0-9.]/g, "")); return isFinite(n) ? n : 0; }
  function fmt(v, code) {
    var d = v >= 10000 ? 0 : (D.decimals[code] != null ? D.decimals[code] : 2);
    return v.toLocaleString("en-US", { minimumFractionDigits: d, maximumFractionDigits: d });
  }
  function pct(v) { return v.toFixed(1) + "%"; }
  function h(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text != null) n.textContent = text;
    return n;
  }

  function compare(amount, from, to, scenario) {
    var r = rate(from, to), usdFrom = rate("USD", from), usdTo = rate("USD", to), ideal = amount * r;
    if (!(ideal > 0)) return [];
    return D.routes.filter(function (x) { return x.scenario === scenario; }).map(function (x) {
      var afterFees = (amount - (x.fixedFeeUsd || 0) * usdFrom) * (1 - (x.percentFee || 0) / 100);
      var converted = afterFees * r * (1 - (x.fxMarkupPercent || 0) / 100);
      var received = Math.max(0, converted - (x.lastMileFeeUsd || 0) * usdTo);
      return { name: x.name, received: received, lost: (ideal - received) / ideal * 100 };
    }).sort(function (a, b) { return b.received - a.received; });
  }

  // Sensible starting pair for each scenario, used when the visitor switches tabs.
  var DEFAULTS = { RECEIVE: ["USD", "KES", 500], SEND: ["GBP", "KES", 300], TRAVEL: ["USD", "EUR", 1000] };

  document.querySelectorAll("[data-calc]").forEach(function (form) {
    var list = form.querySelector("[data-routes]"), mid = form.querySelector("[data-mid]");
    function scenario() { var c = form.querySelector("input[name=scenario]:checked"); return c ? c.value : "RECEIVE"; }
    function render() {
      var amount = num(form.amount.value), from = form.from.value, to = form.to.value;
      var ideal = amount * rate(from, to);
      mid.textContent = "";
      mid.append("Mid-market: ", h("strong", null, to + " " + fmt(ideal, to)), ", the most anyone could ever get.");
      var rows = compare(amount, from, to, scenario());
      list.textContent = "";
      rows.forEach(function (r, i) {
        var li = h("li", i === 0 ? "route best" : "route");
        var top = h("div", "r-top");
        top.append(h("span", "r-name", r.name));
        if (i === 0) top.append(h("span", "badge", "Most arrives"));
        var bar = h("div", "bar"); bar.setAttribute("aria-hidden", "true");
        var fill = h("span"); fill.style.setProperty("--kept", Math.max(0, 100 - r.lost).toFixed(1) + "%"); bar.append(fill);
        li.append(top, h("div", "r-amt", to + " " + fmt(r.received, to)), bar,
          h("div", "r-lost", "You lose " + pct(r.lost) + " (" + to + " " + fmt(ideal - r.received, to) + ")"));
        list.append(li);
      });
    }
    form.addEventListener("input", function (e) {
      if (e.target.name === "scenario") {
        var d = DEFAULTS[e.target.value];
        form.from.value = d[0]; form.to.value = d[1]; form.amount.value = d[2];
      }
      render();
    });
    form.addEventListener("submit", function (e) { e.preventDefault(); });
    var swap = form.querySelector("[data-swap]");
    if (swap) swap.addEventListener("click", function () {
      var f = form.from.value; form.from.value = form.to.value; form.to.value = f; render();
    });
  });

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
    form.addEventListener("input", render);
    form.addEventListener("submit", function (e) { e.preventDefault(); });
    render();
  });

  var heroIn = document.querySelector("[data-hero-in]"), heroOut = document.querySelector("[data-hero-out]");
  if (heroIn && heroOut) {
    var r = parseFloat(heroIn.getAttribute("data-rate"));
    heroIn.addEventListener("input", function () { heroOut.textContent = fmt(num(heroIn.value) * r, "KES"); });
  }
})();

// Installable and offline: register the service worker that sits next to the home page.
if ("serviceWorker" in navigator && location.protocol === "https:") {
  window.addEventListener("load", function () {
    var home = document.querySelector("link[rel=manifest]").href.replace(/site\.webmanifest$/, "");
    navigator.serviceWorker.register(home + "sw.js", { scope: home });
  });
}
