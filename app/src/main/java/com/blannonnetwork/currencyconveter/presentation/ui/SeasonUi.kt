package com.blannonnetwork.currencyconveter.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R
import com.blannonnetwork.currencyconveter.domain.Season

/** How each festive look draws in the app: the same colours as the website's greeting bar (site.css). */
object SeasonStyle {
    /** A small emoji on the corner of the orange mark. Kept to emoji every Android version since 7 shows. */
    fun badge(look: String): String? =
        when (look) {
            "christmas" -> "\uD83C\uDF84" // Christmas tree
            "newyear" -> "\uD83C\uDF86" // Fireworks
            "lunar" -> "\uD83C\uDFEE" // Red lantern
            "ramadan", "eid" -> "\uD83C\uDF19" // Crescent moon
            "diwali" -> "\u2728" // Sparkles
            "kenya" -> "\uD83C\uDDF0\uD83C\uDDEA" // Kenyan flag
            else -> null
        }

    fun colors(look: String): List<Color> =
        when (look) {
            "christmas" -> listOf(Color(0xFF1B5E20), Color(0xFFB3261E), Color(0xFF1B5E20))
            "newyear" -> listOf(Color(0xFF1F140C), Color(0xFF4A2A12), Color(0xFF1F140C))
            "lunar" -> listOf(Color(0xFFB71C1C), Color(0xFFD50000), Color(0xFFB71C1C))
            "ramadan" -> listOf(Color(0xFF0D2B45), Color(0xFF1B4565), Color(0xFF0D2B45))
            "eid" -> listOf(Color(0xFF0B5D3B), Color(0xFF11804F), Color(0xFF0B5D3B))
            "diwali" -> listOf(Color(0xFF4A148C), Color(0xFF7B1FA2), Color(0xFF4A148C))
            "kenya" -> listOf(Color(0xFF000000), Color(0xFFBB0000), Color(0xFF006600))
            else -> listOf(Color(0xFFC43600), Color(0xFFC43600))
        }

    fun greeting(id: String): Int? =
        when (id) {
            "christmas" -> R.string.season_christmas
            "new-year" -> R.string.season_new_year
            "lunar-new-year" -> R.string.season_lunar_new_year
            "ramadan" -> R.string.season_ramadan
            "eid-al-fitr" -> R.string.season_eid_al_fitr
            "eid-al-adha" -> R.string.season_eid_al_adha
            "diwali" -> R.string.season_diwali
            "jamhuri" -> R.string.season_jamhuri
            "madaraka" -> R.string.season_madaraka
            "mashujaa" -> R.string.season_mashujaa
            else -> null
        }
}

/** The festive greeting under the header. Shows nothing outside a holiday. */
@Composable
fun seasonBanner(
    season: Season?,
    modifier: Modifier = Modifier,
) {
    val text = season?.let { SeasonStyle.greeting(it.id) } ?: return
    val badge = SeasonStyle.badge(season.look).orEmpty()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(SeasonStyle.colors(season.look)))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (badge.isEmpty()) stringResource(text) else "$badge  ${stringResource(text)}",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}
