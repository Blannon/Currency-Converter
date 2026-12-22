# MonitoRate website

The marketing site for the MonitoRate Android app, written in Kotlin.

- **Spring Boot** serves every page while you work on it. Pages are type-safe Kotlin (kotlinx.html), with
  one inlined stylesheet and one small script, so there's no frontend build step.
- **Ktor client** downloads the day's mid-market rates while building, then crawls the running site and
  writes every page to static files. Any broken internal link fails the build.
- **GitHub Pages** hosts the static files for free. `.github/workflows/website.yml` tests, renders and
  deploys on every push to `master` that touches `website/`, and again every night to refresh the rates.

It's also a PWA: installable from the browser and readable offline (`sw.js`, `site.webmanifest`).

## Run it

Needs JDK 21. The Android SDK isn't needed.

```sh
cd website
./gradlew bootRun        # http://localhost:8080/Currency-Converter/
./gradlew test           # SEO, accessibility and link checks, and the true-cost formula
./gradlew exportSite     # static site in build/site
```

## Where things live

| What | Where |
| --- | --- |
| Pages and sections | `src/main/kotlin/.../views/Pages.kt` |
| Calculators | `views/Widgets.kt` (server render) and `resources/static/assets/site.js` (live) |
| Currency pages (USD to KES and so on) | `content/Pairs.kt`. Add a `Pair` and it's built, linked and added to the sitemap |
| Fees | `resources/routes.json`, a copy of the app's `app/src/main/assets/routes.json`. Keep them in step |
| Pro prices | `Pro` in `views/Pages.kt`. Match them to Play Console |
| Styles | `resources/site.css` (brand orange `#FF6D00`, deep orange `#C43600`) |
| Privacy policy | `views/Privacy.kt`, published at `/privacy.html` for the Play Store listing |
| Money news, scam alerts | Posts with `section: news` or `section: scams`, listed at `/news/` and `/scams/` |
| Audience pages | Every post has `topics: [travel]` (one or two of travel, sending-money, business, scams, markets). Each topic has a page (`/travel-money/`, `/send-money-home/`, `/business/`, `/scams/`, `/markets/`), an RSS feed (`feed.xml` under it) and its tools; posts suggest more for the same audience. A test fails if a post has no topic |
| Where to report a scam, by country | `content/Safety.kt` (re-check the links every few months) |
| Writers and author pages | `content/authors.yml` (Pages CMS: **Writers**), pages at `/authors/<id>/` |
| About, disclaimer | `about()` and `disclaimer()` in `views/Pages.kt` |
| Google News and Discover | [GOOGLE-NEWS-AND-DISCOVER.md](GOOGLE-NEWS-AND-DISCOVER.md) |

## Writing a blog post (no code)

Posts are Markdown files in `website/content/blog/`. The easiest way is **MonitoRate Studio** (below). **Pages CMS**, a free outside editor, also still works:

1. Go to https://app.pagescms.org and sign in with GitHub.
2. Open this repository and allow Pages CMS access when GitHub asks.
3. Choose **Blog posts**, then **Add an entry**. Fill in the title, a short description and the date, write the post, and **Save**.

Saving commits to `master`, and the Website workflow publishes the post in about two minutes. Tick **Draft** to save
without publishing. A post with a future date waits until that day's nightly rebuild.

## MonitoRate Studio (your own editor)

Studio is the site's own private writing room at `/admin/`, built in, with no outside service: a post list
(drafts, scheduled, published), a Substack-style editor (title, subtitle, cover, headings, bold, links, quotes, lists,
images, dividers, typing shortcuts like `## ` and `- `), autosaved drafts, a preview that looks exactly like the live
post, scheduling and one-click publishing. Posts stay plain Markdown files in `content/blog/`, so nothing is locked in.

It is **off** unless switched on, needs your password, and is never part of the static export.

**On your computer (now)**

```sh
cd website
./gradlew studioPassword   # once: choose a password (saved as a hash in the git-ignored studio.properties)
./gradlew studio           # open http://localhost:8080/Currency-Converter/admin/
```

Drafts stay on your computer. **Publish** commits the post (and its images) and pushes to `master`, and the Website
workflow puts it live in about two minutes. The folder must be on `master`. Set `studio.git-push-drafts=true` in
`studio.properties` to also back up drafts to GitHub (the repo is private, and drafts never appear on the site).

**On your own server (later)**

Run the same app on the VPS behind HTTPS (for example Caddy or Nginx) with these environment variables:
`STUDIO_ENABLED=true`, `STUDIO_PASSWORD_HASH=<the line from studio.properties>`, `STUDIO_GIT_PUBLISH=true`,
`SERVER_FORWARD_HEADERS_STRATEGY=framework`, plus `SITE_ORIGIN=https://your-domain` and `SITE_BASE_PATH=` (empty)
for a custom domain. Studio is then at `https://your-domain/admin/`. Wrong passwords are slowed down and locked out
for 15 minutes after five tries.

## Referral links (how the site earns)

The cheapest route in every calculator shows an **Open Wise** / **Open Payoneer** button. Paste your referral
or affiliate links in Pages CMS under **Referral links** (or in `website/content/partners.yml`). Until a link is set,
the button opens the provider's normal site. Referral buttons are marked `rel="sponsored"` and disclosed next to
the button. They never change the ranking.

## Ads (Google AdSense, off until approved)

Blog posts have room for two quiet ads: one between sections near the middle and one at the end. No other page loads
the ad script. Ads are off until these are set in `src/main/resources/application.properties`:

1. `site.adsense-client=ca-pub-...`: proves to Google who owns the site. Shows nothing to visitors.
2. `site.adsense-mid-slot` and `site.adsense-end-slot`: the `data-ad-slot` numbers of two display ad units. Set them
   only once AdSense says the site is **Ready** and the European consent message (Privacy & messaging) is published.

AdSense treats `blannon.github.io` as the site, without the `/Currency-Converter` part. So its `ads.txt` and home page
live in the separate `blannon.github.io` repository. Keep **Auto ads** off in AdSense, or Google adds pop-over ads.
When ads go live, also update the "Last updated" date in `views/Privacy.kt`.

## Search pages (how the site ranks)

Every pair in `content/Markets.kt` gets a page such as `/usd-to-kes/`, plus one page per common amount, such as
`/usd-to-kes/100/`, so searches like "100 usd to ksh" or "500 aed to inr" land on a page that answers them in the
title, the heading and the first line. About 3,000 pages are built daily with fresh rates and listed in
`sitemap.xml`. Add a pair to `Markets.kt` to get its pages; amounts depend on the currency's size.

## Analytics and Google Search Console (free)

Set these in `src/main/resources/application.properties` (they are public values, safe to commit):

- `site.analytics-id=G-XXXXXXX`: Google Analytics 4. Tracks page views plus `true_cost`, `convert`,
  `choose_currency`, `card_check`, `play_store_click` and `partner_click` events. Consent Mode keeps analytics
  cookies off in the EEA, UK and Switzerland, and advertising signals off everywhere. The footer and privacy
  policy update themselves when an id is set.
- `site.google-verification=...`: the code from Search Console's "HTML tag" method.
- `site.bing-verification=...`: the code from Bing Webmaster Tools.

After deploying, submit `https://blannon.github.io/Currency-Converter/sitemap.xml` in Search Console.

## Custom domain later

Set `site.origin` to the domain and `site.base-path` to empty in `application.properties`.

Fonts: Inter and Space Grotesk, self-hosted, under the SIL Open Font License (`static/assets/fonts/OFL.txt`).
