package com.blannonnetwork.monitorate.site.content

/**
 * Which amount pages, such as /usd-to-kes/100/, search engines may list. The pages for one pair differ mostly in
 * the number, so only those with a sign of use (shown in Google, or visited) stay in the sitemap. The rest keep
 * working for visitors but carry a noindex tag.
 *
 * The list is resources/amount-pages-to-keep.txt. To bring a page back, add its line there. To bring them all
 * back, set site.hide-quiet-amount-pages=false.
 */
object AmountPages {
    /** Paths such as "usd-to-kes/100/". */
    val kept: Set<String> by lazy {
        requireNotNull(javaClass.getResource("/amount-pages-to-keep.txt")) { "amount-pages-to-keep.txt missing" }
            .readText().lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()
    }
}
