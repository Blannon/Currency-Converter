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

## Custom domain later

Set `site.origin` to the domain and `site.base-path` to empty in `application.properties`.

Fonts: Inter and Space Grotesk, self-hosted, under the SIL Open Font License (`static/assets/fonts/OFL.txt`).
