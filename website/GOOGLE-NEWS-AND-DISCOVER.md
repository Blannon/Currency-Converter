# Getting MonitoRate into Google News and Discover

## The short version

There is no application any more. Google stopped letting sites add themselves in Publisher Center in April 2024, and
since late March 2025 every Google News publication page is generated automatically. Google's own words: content from
publishers that follow its content policies "is automatically eligible for consideration in Google News"
([Google, March 2025](https://support.google.com/news/publisher-center/answer/15898024)). RSS feeds submitted in
Publisher Center are no longer used.

Google Discover (the feed you see when you swipe right on many Android home screens, and in the Google app) has never
had an application. It picks pages from sites Google already indexes, based on what each person reads.

So the job is to be an obviously trustworthy, well-marked-up news source, publish timely stories regularly, and let
Google find them. That's what this change sets up.

## What the site now does for you

| What Google looks for | Where it is |
| --- | --- |
| Clear news section with dated articles | `/news/`, posts with `section: news` |
| `NewsArticle` structured data with exact publish time, author and publisher | every news post |
| Big images allowed in Discover (`max-image-preview:large`) and 1200 px covers | every page / every post |
| Author bylines linked to profile pages (`ProfilePage` schema) | `/authors/<id>/`, `content/authors.yml` |
| About page with editorial standards, corrections policy, AI use and contact | `/about/` |
| Disclaimer: education, not financial advice | `/disclaimer/`, plus a note under every news post |
| Google News sitemap (last two days only) | `/news-sitemap.xml`, listed in `robots.txt` |
| News RSS feed, linked from every page (used by Discover's Follow button) | `/news/feed.xml` |

## What you need to do

1. **Merge the PR**, then in **Search Console** submit `news-sitemap.xml` (same as you did for `sitemap.xml`: type the
   plain path, not `/news-sitemap.xml`).
2. **Put a real person on the byline.** This matters most for money news (Google treats money as "Your Money or Your
   Life"). In Pages CMS open **Writers**, add yourself as a *Person*: your real name, a bio that says why you know
   about money across borders (you build a currency app used worldwide), a photo link and LinkedIn/X links. Then set
   **Author** on news posts to your name. Until then posts show "MonitoRate Editorial Team".
3. **Add a contact email.** Set `site.contact-email=` in `src/main/resources/application.properties`. Google wants
   readers to be able to reach a publisher.
4. **Read every article before it's published.** The about page says a person checks every article; keep that true.
5. **Publish news regularly.** Two or three short explainers a week, within a day of the story (rate decisions,
   big currency moves, remittance rule changes, major scams). Set the **time** on the publish date. The weekly
   Trends task is a good source of topics.
6. **Optional:** a custom domain (for example monitorate.app) looks more like a publisher than a github.io address
   and makes your brand the site name. You can switch later with `site.origin` and `site.base-path`.

## Discover tips that matter

- Every news post needs a sharp, 16:9 photo at least 1200 px wide. Covers here are 1200 x 675.
- Titles should say exactly what the story is. Discover demotes clickbait and exaggeration.
- Stay timely: Discover favours fresh stories, and then evergreen guides that match a person's interests.
- Never fake freshness: only change the `updated` date when the facts change.

## How to tell it's working

- Search Console > **Performance > Discover** appears once Discover has shown your pages enough times.
- Search Console > **Performance > Google News** appears once you get traffic from news.google.com or the app.
- Search Console > **Sitemaps** shows whether the news sitemap is read without errors.

Nothing here guarantees inclusion. Google decides, and new sites usually need a steady record of accurate, timely
stories first.
