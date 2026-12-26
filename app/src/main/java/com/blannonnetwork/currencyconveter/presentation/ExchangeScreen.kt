package com.blannonnetwork.currencyconveter.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import com.blannonnetwork.currencyconveter.domain.Currency as AppCurrency

@Composable
fun exchangeScreenCore(viewModel: ExchangeViewModel = koinViewModel()) {
    convertScreen(
        state = viewModel.state,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun currencyPickerBottomSheet(
    currencies: List<AppCurrency>,
    favoriteCurrencies: List<String>,
    onCurrencySelected: (AppCurrency) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchText by remember { mutableStateOf("") }

    val filteredCurrencies by remember(searchText, currencies) {
        derivedStateOf {
            if (searchText.isEmpty()) {
                currencies
            } else {
                currencies.filter { currency ->
                    currency.name.contains(searchText, ignoreCase = true) ||
                        currency.code.contains(searchText, ignoreCase = true)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Brand.Cream,
        dragHandle = {
            Box(
                modifier =
                    Modifier
                        .padding(8.dp)
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brand.Line),
            )
        },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = "Select Currency",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search currencies...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Brand.Orange,
                        unfocusedBorderColor = Brand.Line,
                    ),
            )

            if (currencies.isEmpty()) {
                Text(
                    "No currencies available. Please check your connection.",
                    color = Brand.Down,
                    modifier = Modifier.padding(16.dp),
                )
            } else if (filteredCurrencies.isEmpty()) {
                Text(
                    "No matching currencies found",
                    modifier = Modifier.padding(16.dp),
                    color = Brand.Muted,
                )
            } else {
                LazyColumn {
                    // Show favorites first if no search
                    if (searchText.isEmpty()) {
                        item {
                            Text(
                                "Favorites",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }

                        items(currencies.filter { it.code in favoriteCurrencies }) { currency ->
                            currencyItem(
                                currency = currency,
                                isFavorite = true,
                                onToggleFavorite = { onToggleFavorite(currency.code) },
                                onClick = {
                                    onCurrencySelected(currency)
                                    onDismiss()
                                },
                            )
                        }

                        item {
                            Divider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                "All Currencies",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }

                    items(filteredCurrencies) { currency ->
                        currencyItem(
                            currency = currency,
                            isFavorite = favoriteCurrencies.contains(currency.code),
                            onToggleFavorite = { onToggleFavorite(currency.code) },
                            onClick = {
                                onCurrencySelected(currency)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun currencyItem(
    currency: AppCurrency,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(getCurrencyColor(currency.code)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = currencySymbol(currency.code),
                color = if (currency.code == "USD") Color.White else Brand.Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${currency.code} - ${currency.name}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Brand.Ink,
            )
        }

        IconButton(
            onClick = {
                onToggleFavorite()
                // Don't close the sheet when toggling favorite
            },
        ) {
            Icon(
                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (isFavorite) Brand.DeepOrange else Brand.Muted,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            Icons.Default.ArrowForward,
            contentDescription = "Select",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

// Helper Functions
fun formatRatesUpdated(epochSec: Long?): String {
    if (epochSec == null || epochSec <= 0) return "-"
    // Compatible with minSdk 24: use java.text.SimpleDateFormat
    val sdf = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(epochSec * 1000))
}

fun tryPinWidget(context: android.content.Context) {
    val appWidgetManager = android.appwidget.AppWidgetManager.getInstance(context)
    val provider = android.content.ComponentName(context, com.blannonnetwork.currencyconveter.widget.CurrencyWidgetReceiver::class.java)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            val successCallback = null as android.app.PendingIntent?
            appWidgetManager.requestPinAppWidget(provider, null, successCallback)
        } else {
            // Fallback: open widget picker
            val intent =
                android.content.Intent("android.intent.action.MAIN").apply {
                    addCategory("android.intent.category.HOME")
                }
            context.startActivity(intent)
        }
    } else {
        // Pre-O fallback
        val intent =
            android.content.Intent("android.intent.action.MAIN").apply {
                addCategory("android.intent.category.HOME")
            }
        context.startActivity(intent)
    }
}

fun getCurrencyColor(code: String): Color = if (code == "USD") Brand.Ink else Brand.Orange
