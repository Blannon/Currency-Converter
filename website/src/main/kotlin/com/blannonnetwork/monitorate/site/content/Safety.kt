package com.blannonnetwork.monitorate.site.content

/** A place to report a scam, or to check that a company is licensed. */
data class Channel(val name: String, val url: String?, val note: String)

/** Where people in one country report a scam, and where they check a broker or money service. */
data class Country(
    /** ISO country code, matched in the browser so each visitor sees their own country first. */
    val code: String,
    val name: String,
    val report: List<Channel>,
    val check: List<Channel>,
)

/**
 * Scam-awareness reference data for the /scams/ page. Official sources only (police, regulators, government
 * services). Checked December 2026: re-check the links and numbers every few months, because they do change
 * (the UK replaced Action Fraud with Report Fraud in late 2025, for example).
 */
object Safety {

    /** The scam types the hub explains. [post] is the slug of the guide that covers it in depth, when there is one. */
    data class ScamType(val title: String, val text: String, val post: String?)

    val types = listOf(
        ScamType(
            "Fake forex, crypto and trading platforms",
            "A slick app shows huge profits, then asks for a 'tax' or 'release fee' before you can withdraw. The broker isn't licensed, and the money is gone.",
            "fake-trading-platforms",
        ),
        ScamType(
            "Mobile money and payment app scams",
            "'I sent you money by mistake', fake confirmation texts, SIM swaps and fake agents. They target M-Pesa, MTN MoMo, GCash, UPI, Zelle, Venmo and Cash App users alike.",
            "mobile-money-scams",
        ),
        ScamType(
            "Romance and remittance scams",
            "Someone you met online, often abroad, needs money for a ticket, customs or a hospital bill. Or they ask you to receive and forward money: that makes you a money mule.",
            "romance-and-remittance-scams",
        ),
        ScamType(
            "Fake exchange bureaus and street changers",
            "Rates that look too good, 'zero commission' boards with hidden margins, short-counted notes, fake notes and fake currency-exchange websites.",
            "fake-exchange-bureaus",
        ),
        ScamType(
            "Impersonation and deepfake 'investment' ads",
            "Fake videos of famous investors, presidents or TV hosts promoting a platform. Real people don't promise guaranteed returns in ads.",
            "warren-buffett-money-lessons",
        ),
        ScamType(
            "Fake jobs, loans and 'recovery' services",
            "Upfront fees for a job abroad or a loan, and, after a scam, 'recovery agents' who promise to get your money back for a fee. They are usually the same people.",
            null,
        ),
    )

    /** Signs that apply to almost every money scam, everywhere. */
    val redFlags = listOf(
        "Guaranteed or very high returns, especially 'daily' profits.",
        "Pressure to act now: a deadline, a secret, a 'once only' chance.",
        "You must pay a fee, tax or deposit to get your own money out.",
        "Payment by crypto, gift cards, a personal mobile-money number or a wire to a person.",
        "Contact that started on social media, a dating app, WhatsApp or Telegram.",
        "A company you can't find on your regulator's register, or one with a name close to a real firm.",
        "Someone asks for a PIN, a one-time code or remote access to your phone.",
    )

    private const val BANK = "Call your bank or mobile-money provider first. The sooner they know, the better the chance of stopping a payment."

    val countries = listOf(
        Country(
            "US", "United States",
            report = listOf(
                Channel("FTC: ReportFraud.ftc.gov", "https://reportfraud.ftc.gov", "All frauds and scams, including fake investments and impostors."),
                Channel("FBI Internet Crime Complaint Center", "https://www.ic3.gov", "Online, crypto and investment fraud."),
            ),
            check = listOf(
                Channel("FINRA BrokerCheck", "https://brokercheck.finra.org", "Brokers and investment firms."),
                Channel("NFA BASIC", "https://www.nfa.futures.org/basicnet/", "Forex and futures firms."),
            ),
        ),
        Country(
            "GB", "United Kingdom",
            report = listOf(
                Channel("Report Fraud", "https://www.reportfraud.police.uk", "England, Wales and Northern Ireland. In Scotland, call Police Scotland on 101."),
                Channel("Text 7726", null, "Forward scam texts to 7726 for free, on any UK network."),
            ),
            check = listOf(
                Channel("FCA Financial Services Register", "https://register.fca.org.uk", "Check the firm, and the FCA Warning List for clones."),
            ),
        ),
        Country(
            "CA", "Canada",
            report = listOf(
                Channel("Canadian Anti-Fraud Centre", "https://antifraudcentre-centreantifraude.ca", "Report online, or call 1-888-495-8501. Also tell your local police."),
            ),
            check = listOf(
                Channel("CSA National Registration Search", "https://www.aretheyregistered.ca", "Anyone selling investments or trading services."),
            ),
        ),
        Country(
            "AU", "Australia",
            report = listOf(
                Channel("Scamwatch", "https://www.scamwatch.gov.au", "Report any scam."),
                Channel("ReportCyber", "https://www.cyber.gov.au/report-and-recover", "Online crime, with a police referral."),
            ),
            check = listOf(
                Channel("Moneysmart (ASIC)", "https://moneysmart.gov.au", "Check a company's licence and the investor alert list."),
            ),
        ),
        Country(
            "KE", "Kenya",
            report = listOf(
                Channel("Forward scam SMS to 333", null, "Safaricom blocks the sender. Then report to the nearest police station or the DCI."),
            ),
            check = listOf(
                Channel("Capital Markets Authority", "https://www.cma.or.ke", "Only CMA-licensed online forex brokers may offer trading to Kenyans."),
            ),
        ),
        Country(
            "NG", "Nigeria",
            report = listOf(
                Channel("EFCC", "https://www.efcc.gov.ng", "Economic and Financial Crimes Commission: fraud, Ponzi and investment schemes."),
            ),
            check = listOf(
                Channel("SEC Nigeria", "https://sec.gov.ng", "Registered capital market operators and warnings about illegal schemes."),
            ),
        ),
        Country(
            "ZA", "South Africa",
            report = listOf(
                Channel("South African Police Service", "https://www.saps.gov.za", "Open a case at a police station, or call 10111."),
            ),
            check = listOf(
                Channel("FSCA", "https://www.fsca.co.za", "Check a financial services provider, and the FSCA's warnings on unregistered firms."),
            ),
        ),
        Country(
            "IN", "India",
            report = listOf(
                Channel("Cyber crime helpline 1930", "https://cybercrime.gov.in", "Call 1930 at once for money lost online, or file at cybercrime.gov.in."),
                Channel("Chakshu (Sanchar Saathi)", "https://sancharsaathi.gov.in", "Report suspected fraud calls, SMS and WhatsApp messages."),
            ),
            check = listOf(
                Channel("RBI Alert List", "https://www.rbi.org.in", "Unauthorised forex trading platforms named by the Reserve Bank of India."),
                Channel("SEBI", "https://www.sebi.gov.in", "Registered brokers and investment advisers."),
            ),
        ),
        Country(
            "AE", "United Arab Emirates",
            report = listOf(
                Channel("eCrimes platform (MOI UAE app)", null, "The Ministry of Interior's federal service."),
                Channel("Dubai Police eCrime", "https://www.ecrime.ae", "Online fraud in Dubai. In Abu Dhabi, call Aman on 8002626."),
            ),
            check = listOf(
                Channel("Securities and Commodities Authority", "https://www.sca.gov.ae", "Onshore brokers. DIFC firms: the DFSA register at dfsa.ae."),
            ),
        ),
        Country(
            "PH", "Philippines",
            report = listOf(
                Channel("CICC hotline 1326", null, "The Cybercrime Investigation and Coordinating Center's anti-scam line."),
            ),
            check = listOf(
                Channel("SEC Philippines", "https://www.sec.gov.ph", "Advisories on unregistered investment schemes."),
            ),
        ),
        Country(
            "SG", "Singapore",
            report = listOf(
                Channel("ScamShield helpline 1799", "https://www.scamshield.gov.sg", "Check or report a scam, 24 hours a day."),
            ),
            check = listOf(
                Channel("MAS Investor Alert List", "https://www.mas.gov.sg", "Unregulated firms that may be wrongly seen as licensed."),
            ),
        ),
    )

    /** For everyone else: what works anywhere. */
    val everywhere = Country(
        "", "Anywhere else",
        report = listOf(
            Channel("Your bank or mobile-money provider", null, BANK),
            Channel("Your national police", null, "Ask for a report or case number: banks and insurers often need it."),
        ),
        check = listOf(
            Channel("IOSCO I-SCAN", "https://www.iosco.org/i-scan/", "Warnings from securities regulators worldwide, searchable by company name."),
        ),
    )

    const val FIRST_STEP = BANK
}
