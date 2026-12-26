package com.blannonnetwork.monitorate.site.views

import kotlinx.html.FlowContent
import kotlinx.html.a
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.p

/** The app's privacy policy. Play Console links to /privacy.html, so the path must not change. */
object Privacy {
    fun render(c: FlowContent, analytics: Boolean = false, clarity: Boolean = false, donations: Boolean = false, ads: Boolean = false) = with(c) {
        h1 { +"MonitoRate privacy policy" }
        p("muted") { +"Last updated: 6 December 2026" }
        p { +"MonitoRate is a currency converter for Android made by Blannon Network. This policy explains what data the app uses and why." }
        h2 { +"Data kept on your phone" }
        p {
            +("Your currency choices, favourites, rate alerts, saved exchange rates and Pro status are stored only on " +
                "your phone. We have no server and no accounts, so we never receive this data.")
        }
        h2 { +"Exchange rates" }
        p {
            +("The app downloads exchange rates from ExchangeRate-API (open.er-api.com) and fee estimates from GitHub " +
                "(raw.githubusercontent.com). Like any website, these services see your IP address when the app " +
                "downloads from them. No personal data is sent.")
        }
        h2 { +"Ads (free version)" }
        p {
            +("The free version shows one banner ad from Google AdMob. AdMob may collect your device's advertising ID, " +
                "IP address and information about ad interactions to show and measure ads. In the EEA, UK, " +
                "Switzerland and other places where the law requires it, the app asks for your consent first through " +
                "Google's consent tool, and you can change your choice at any time under \"Ad privacy choices\" on the " +
                "Pro screen. Read ")
            a(href = "https://policies.google.com/technologies/partner-sites") { +"how Google uses data from apps that use its services" }
            +". Pro users see no ads."
        }
        h2 { +"Purchases" }
        p {
            +("MonitoRate Pro is bought through Google Play. Google handles payment details, and we only learn whether " +
                "your Google account owns Pro. See the ")
            a(href = "https://policies.google.com/privacy") { +"Google Privacy Policy" }
            +"."
        }
        if (donations) {
            h2 { +"Supporting MonitoRate" }
            p {
                +("If you choose to support MonitoRate on this website, you pay on PayPal's own page. Your card and bank " +
                    "details go to PayPal, never to us. PayPal tells us your name, email address and the amount, as it " +
                    "does for any payment. See the ")
                a(href = "https://www.paypal.com/privacy") { +"PayPal Privacy Statement" }
                +"."
            }
        }
        h2 { +"Links to other services" }
        p {
            +("The true-cost calculator can open a provider's website, such as Wise. Some of these links are referral " +
                "links, which may earn us a fee if you sign up. They never change the ranking. Those sites have their " +
                "own privacy policies.")
        }
        h2 { +"Notifications" }
        p {
            +("If you set a rate alert or the daily rate, the app checks rates in the background on your phone and " +
                "shows a notification. Nothing is sent to us.")
        }
        h2 { +"This website" }
        if (analytics) {
            p {
                +("This website uses Google Analytics to count visits and see which pages and tools are used, so we " +
                    "can make them better. Your currency choice stays in your browser and is never sent with it. " +
                    "In the EEA, UK and Switzerland, analytics cookies are not set. Its advertising features are off. " +
                    "The site is hosted on GitHub Pages, which keeps standard server logs. See ")
                a(href = "https://policies.google.com/technologies/partner-sites") { +"how Google uses data from sites that use its services" }
                +"."
            }
            if (clarity) {
                p {
                    +("We also use Microsoft Clarity to see how pages are used, through heatmaps and anonymised " +
                        "session recordings. Clarity masks text you type into forms. In European time zones it runs " +
                        "without cookies. See ")
                    a(href = "https://privacy.microsoft.com/privacystatement") { +"Microsoft's privacy statement" }
                    +"."
                }
            }
        } else {
            p { +"This website uses no cookies, no analytics and no trackers. It is hosted on GitHub Pages, which keeps standard server logs." }
        }
        p {
            +("If you save a shipment or follow a rate, it is kept in your browser on this device, not sent to us. " +
                "Remove it with the button next to it, or by clearing this site's data in your browser.")
        }
        if (ads) {
            h2 { +"Ads on this website" }
            p {
                +("Our blog posts show ads from Google AdSense. The calculators and rate pages have none. Google and other " +
                    "ad companies it works with use cookies to show ads based on your visits to this and other websites, " +
                    "and to measure them. In the EEA, UK and Switzerland, Google's consent message asks you first, and " +
                    "lets you refuse. You can turn off personalised ads in ")
                a(href = "https://myadcenter.google.com/") { +"Google's ad settings" }
                +" or, for many other companies, at "
                a(href = "https://www.aboutads.info/") { +"aboutads.info" }
                +". Read "
                a(href = "https://policies.google.com/technologies/partner-sites") { +"how Google uses data from sites that use its services" }
                +"."
            }
        }
        h2 { +"Children" }
        p { +"MonitoRate is not directed at children under 13." }
        h2 { +"Contact" }
        p { +"Questions about privacy: use the developer contact email on the app's Google Play page." }
    }
}
