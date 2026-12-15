package com.blannonnetwork.monitorate.site.content

import com.blannonnetwork.monitorate.site.SiteProperties
import org.springframework.stereotype.Service
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File

/** Where the "Open ..." button on a route goes, and whether that link earns a referral. */
data class PartnerLink(val name: String, val url: String, val referral: Boolean)

/**
 * Referral links live in content/partners.yml so they can be changed in Pages CMS without touching code.
 * A route gets a button only if it has a provider website; the referral link replaces it once one is set.
 */
@Service
class Partners(private val site: SiteProperties) {
    private val names = mapOf("wise" to "Wise", "payoneer" to "Payoneer", "worldremit" to "WorldRemit", "paypal" to "PayPal", "airwallex" to "Airwallex")

    private fun referrals(): Map<String, String> {
        val file = File(site.contentDir, "partners.yml")
        if (!file.isFile) return emptyMap()
        val data = Yaml(SafeConstructor(LoaderOptions())).load<Any?>(file.readText()) as? Map<*, *> ?: return emptyMap()
        return data.entries.mapNotNull { (k, v) ->
            val url = v?.toString()?.trim().orEmpty()
            if (url.startsWith("https://")) k.toString() to url else null
        }.toMap()
    }

    /** Route id to link, for every money route and supplier-payment route that has a provider website. */
    fun links(): Map<String, PartnerLink> {
        val refs = referrals()
        return (RouteBook.catalog.routes + ImportCosts.supplierRoutes.routes).mapNotNull { route ->
            val site = route.partnerUrl ?: return@mapNotNull null
            val key = route.id.substringBefore('_')
            val ref = refs[key]
            route.id to PartnerLink(names[key] ?: key.replaceFirstChar(Char::uppercase), ref ?: site, ref != null)
        }.toMap()
    }
}
