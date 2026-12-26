package com.blannonnetwork.currencyconveter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.blannonnetwork.currencyconveter.domain.Currency
import com.blannonnetwork.currencyconveter.domain.RateAlert
import com.blannonnetwork.currencyconveter.domain.RateCheckResult
import com.blannonnetwork.currencyconveter.domain.Route
import com.blannonnetwork.currencyconveter.domain.RouteResult
import com.blannonnetwork.currencyconveter.domain.Scenario
import com.blannonnetwork.currencyconveter.moneylog.Day
import com.blannonnetwork.currencyconveter.moneylog.DayRate
import com.blannonnetwork.currencyconveter.moneylog.LogForm
import com.blannonnetwork.currencyconveter.moneylog.MoneyEntry
import com.blannonnetwork.currencyconveter.moneylog.MoneyLogState
import com.blannonnetwork.currencyconveter.moneylog.logFormScreen
import com.blannonnetwork.currencyconveter.moneylog.moneyLogContent
import com.blannonnetwork.currencyconveter.moneylog.yearChartContent
import com.blannonnetwork.currencyconveter.presentation.ExchangeState
import com.blannonnetwork.currencyconveter.presentation.TAB_ALERTS
import com.blannonnetwork.currencyconveter.presentation.TAB_CHECK
import com.blannonnetwork.currencyconveter.presentation.TAB_CONVERT
import com.blannonnetwork.currencyconveter.presentation.TAB_LOG
import com.blannonnetwork.currencyconveter.presentation.TAB_TRUE_COST
import com.blannonnetwork.currencyconveter.presentation.alertsContent
import com.blannonnetwork.currencyconveter.presentation.appScaffold
import com.blannonnetwork.currencyconveter.presentation.convertScreen
import com.blannonnetwork.currencyconveter.presentation.ui.theme.CurrencyConverterTheme
import com.blannonnetwork.currencyconveter.pro.LocalOpenPro
import com.blannonnetwork.currencyconveter.pro.PlanKind
import com.blannonnetwork.currencyconveter.pro.PlanOption
import com.blannonnetwork.currencyconveter.pro.proContent
import com.blannonnetwork.currencyconveter.truecost.ToolsState
import com.blannonnetwork.currencyconveter.truecost.rateCheckContent
import com.blannonnetwork.currencyconveter.truecost.trueCostContent
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders each screen with sample data to app/build/screenshots/ so the design can be reviewed
 * without installing the app. CI uploads the folder as the "app-screenshots" artifact.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xhdpi", application = android.app.Application::class)
class ScreenshotTest {
    private val usd = Currency("US Dollar", "USD")
    private val kes = Currency("Kenyan Shilling", "KES")

    private val exchange =
        ExchangeState(
            allCurrencies = listOf(usd, kes, Currency("Euro", "EUR"), Currency("British Pound", "GBP")),
            favoriteCurrencies = listOf("EUR", "GBP", "AED", "UGX"),
            quickAccessRates = mapOf("EUR" to "430.15", "GBP" to "372.90", "AED" to "1,836.25", "UGX" to "1,840,500"),
            quickAccessChanges = mapOf("EUR" to -0.12, "GBP" to 0.08, "AED" to 0.0, "UGX" to 0.21),
            from = usd,
            to = kes,
            amount = "500",
            result = "64,700.00",
            rate = 129.40,
            changePercent = 0.31,
            ratesUpdatedAtEpochSec = 1_796_720_400,
            alerts =
                listOf(
                    RateAlert(1, "USD", "KES", 131.0, above = true),
                    RateAlert(2, "GBP", "KES", 160.0, above = false),
                ),
            dailyEnabledForPair = true,
        )

    private fun route(
        name: String,
        url: String? = null,
    ) = Route(id = name, name = name, scenario = Scenario.RECEIVE, partnerUrl = url)

    private val tools =
        ToolsState(
            from = "USD",
            to = "KES",
            amount = "500",
            idealAmount = 64_700.0,
            feesChecked = "1 Dec 2026",
            results =
                listOf(
                    RouteResult(route("Wise account to bank, then PesaLink", "https://wise.com"), 64_243.0, 0.71),
                    RouteResult(route("Payoneer to bank or M-Pesa"), 63_357.0, 2.08),
                    RouteResult(route("Direct bank wire (SWIFT)"), 61_143.0, 5.50),
                    RouteResult(route("PayPal to bank"), 59_606.0, 7.87),
                ),
            cardLocal = "84.00",
            cardOffered = "97.85",
            cardResult = RateCheckResult(fair = 92.48, extra = 5.37, markupPercent = 5.81),
            boardRate = "124.50",
            boardResult = RateCheckResult(fair = 129.40, extra = 4.90, markupPercent = 3.79),
        )

    private fun shot(
        name: String,
        content: @Composable () -> Unit,
    ) = captureRoboImage("build/screenshots/$name.png") {
        CurrencyConverterTheme { CompositionLocalProvider(LocalOpenPro provides {}) { content() } }
    }

    @Test
    fun convert() =
        shot("1-convert") {
            appScaffold(tab = TAB_CONVERT, onTab = {}) { convertScreen(exchange) {} }
        }

    @Test
    fun trueCost() =
        shot("2-true-cost") {
            appScaffold(tab = TAB_TRUE_COST, onTab = {}) { trueCostContent(tools, {}, {}, {}, {}) }
        }

    @Test
    fun cardCheck() =
        shot("3-card-check") {
            appScaffold(tab = TAB_CHECK, onTab = {}) { rateCheckContent(tools, {}, {}, {}, {}) }
        }

    @Test
    fun alerts() =
        shot("4-alerts") {
            appScaffold(tab = TAB_ALERTS, onTab = {}) { alertsContent(exchange, false, {}, {}) }
        }

    private fun logged(
        day: String,
        service: String,
        sent: Double,
        received: Double,
        rate: Double?,
    ) = MoneyEntry(Day.number(day)!!, day, service, sent, "USD", received, "KES", marketRate = rate, rateDay = rate?.let { day })

    private val log =
        listOf(
            logged("2026-12-18", "PayPal", 500.0, 59_606.0, 129.40).copy(note = "Invoice 118"),
            logged("2026-12-02", "Wise", 800.0, 102_790.0, 129.31),
            logged("2026-11-20", "PayPal", 420.0, 50_070.0, 129.35).copy(note = "Invoice 112"),
            logged("2026-11-03", "Bank", 1_000.0, 122_300.0, 129.20),
            logged("2026-10-14", "Wise", 350.0, 44_950.0, null),
        )

    @Test
    fun moneyLogFree() =
        shot("6-money-log-free") {
            appScaffold(tab = TAB_LOG, onTab = {}) { moneyLogContent(MoneyLogState(log, year = "2026"), {}, {}, {}, {}) }
        }

    @Test
    fun moneyLogPro() =
        shot("7-money-log-pro") {
            appScaffold(tab = TAB_LOG, onTab = {}) { moneyLogContent(MoneyLogState(log, year = "2026", isPro = true), {}, {}, {}, {}) }
        }

    @Test
    fun moneyLogForm() =
        shot("8-money-log-form") {
            val form = LogForm(log[0], "2026-12-18", "PayPal", "500", "USD", "59606", "KES", "Invoice 118")
            appScaffold(tab = TAB_LOG, onTab = {}) {
                logFormScreen(form, MoneyLogState(log).suggestions, false, exchange.allCurrencies, emptyList(), {}, {}, {}, {}, {})
            }
        }

    @Test
    fun yearChart() =
        shot("9-year-chart") {
            val points = (0..52).map { DayRate(129.0 + kotlin.math.sin(it / 6.0) * 1.8 + it % 3 * 0.2, Day.of(20_440L + it * 7)) }
            yearChartContent("USD", "KES", points) {}
        }

    @Test
    fun pro() =
        shot("5-pro") {
            proContent(
                isPro = false,
                plans =
                    listOf(
                        PlanOption(PlanKind.YEARLY, "$14.99", 7, "token"),
                        PlanOption(PlanKind.LIFETIME, "$29.99", 0, null),
                        PlanOption(PlanKind.MONTHLY, "$2.99", 0, "token"),
                    ),
                onBuy = {},
                onRestore = {},
                onClose = {},
            )
        }
}
