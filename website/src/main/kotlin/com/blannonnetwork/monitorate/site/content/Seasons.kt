package com.blannonnetwork.monitorate.site.content

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Festive looks (Christmas, Eid, Diwali, Jamhuri Day...), the same file as the app's assets/seasons.json.
 *
 * The page does not bake a look in: a tiny script in the head picks it from the visitor's own date and time zone
 * each time a page opens, so the site goes back to its normal look the day a holiday ends, with no rebuild and
 * nothing to switch off. [at] is the same rule in Kotlin, for the tests.
 */
@Serializable
data class Season(val id: String, val look: String, val regions: List<String>, val dates: List<List<String>>)

@Serializable
data class SeasonBook(val checked: String, val regions: Map<String, List<String>>, val seasons: List<Season>)

object Seasons {
    /** Looks site.css knows how to draw. */
    val looks = setOf("christmas", "newyear", "lunar", "ramadan", "eid", "diwali", "kenya")

    val raw: String by lazy { requireNotNull(javaClass.getResource("/seasons.json")) { "seasons.json missing" }.readText() }

    private val json = Json { ignoreUnknownKeys = true }

    val book: SeasonBook by lazy { json.decodeFromString(SeasonBook.serializer(), raw) }

    /** The look for a visitor on [date] in time zone [zone], or null for the normal look. */
    fun at(date: LocalDate, zone: String?): Season? {
        val ymd = date.toString()
        val md = ymd.substring(5)
        return book.seasons.firstOrNull { s ->
            val here = s.regions.any { it == "*" || zone != null && zone in book.regions[it].orEmpty() }
            here && s.dates.any { (from, to) ->
                when {
                    from.length == 5 && from <= to -> md in from..to
                    from.length == 5 -> md >= from || md <= to
                    else -> ymd in from..to
                }
            }
        }
    }

    /**
     * The head script: sets data-season (the look, for site.css) and data-season-id (the holiday, for the greeting
     * in site.js) on <html> before the page paints. "?season=christmas" previews a look; "?season=off" turns it off.
     */
    fun headScript(): String {
        val data = json.encodeToString(SeasonBook.serializer(), book).replace("</", "<\\/")
        return "(function(){try{var B=$data,d=new Date(),p=function(n){return(n<10?'0':'')+n}," +
            "md=p(d.getMonth()+1)+'-'+p(d.getDate()),ymd=d.getFullYear()+'-'+md,z='';" +
            "try{z=Intl.DateTimeFormat().resolvedOptions().timeZone||''}catch(e){}" +
            "var q=(location.search.match(/[?&]season=([a-z-]+)/)||[])[1],hit=null;" +
            "for(var i=0;i<B.seasons.length&&!hit;i++){var s=B.seasons[i];" +
            "if(q){if(s.id===q||s.look===q)hit=s;continue}" +
            "var here=s.regions.some(function(r){return r==='*'||(B.regions[r]||[]).indexOf(z)>=0});" +
            "var now=s.dates.some(function(r){return r[0].length===5?(r[0]<=r[1]?md>=r[0]&&md<=r[1]:md>=r[0]||md<=r[1])" +
            ":ymd>=r[0]&&ymd<=r[1]});if(here&&now)hit=s}" +
            "if(hit){var h=document.documentElement;h.setAttribute('data-season',hit.look);h.setAttribute('data-season-id',hit.id)}" +
            "}catch(e){}})();"
    }
}
