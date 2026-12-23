package com.blannonnetwork.currencyconveter.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blannonnetwork.currencyconveter.R

private val tabs =
    listOf(
        Icons.Filled.CurrencyExchange to R.string.tab_convert,
        Icons.Filled.CompareArrows to R.string.tab_true_cost,
        Icons.Filled.CreditCard to R.string.tab_check,
        Icons.Filled.Notifications to R.string.tab_alerts,
        Icons.Filled.ReceiptLong to R.string.tab_log,
    )

/** Cream page with the white bottom tab bar from the design concepts. */
@Composable
fun appScaffold(
    tab: Int,
    onTab: (Int) -> Unit,
    aboveTabs: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Brand.Cream,
        bottomBar = {
            Column {
                aboveTabs()
                HorizontalDivider(color = Brand.Line)
                NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                    tabs.forEachIndexed { index, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { onTab(index) },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(stringResource(label), fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1) },
                            colors =
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor = Brand.DeepOrange,
                                    selectedTextColor = Brand.DeepOrange,
                                    indicatorColor = Brand.PeachSoft,
                                    unselectedIconColor = Brand.Muted,
                                    unselectedTextColor = Brand.Muted,
                                ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) { content() }
    }
}
