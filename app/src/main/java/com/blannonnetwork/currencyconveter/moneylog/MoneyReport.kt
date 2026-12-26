package com.blannonnetwork.currencyconveter.moneylog

import com.blannonnetwork.currencyconveter.domain.ConvertUseCase

/** The spreadsheet version of the log. Numbers use a dot, so every spreadsheet app reads them. */
object MoneyReport {
    private val HEADER =
        listOf(
            "Date", "Service", "Sent", "Sent currency", "Received", "Received currency", "Market rate", "Market rate date",
            "Value at market rate", "Cost in sent currency", "Cost %", "Note",
        )

    fun csv(entries: List<MoneyEntry>): String {
        val rows =
            entries.sortedWith(compareBy({ it.day }, { it.id })).map { e ->
                listOf(
                    e.day,
                    text(e.service),
                    amount(e.sent),
                    e.sentCode,
                    amount(e.received),
                    e.receivedCode,
                    e.marketRate?.let { ConvertUseCase.formatRate(it) }.orEmpty(),
                    e.rateDay.orEmpty(),
                    e.marketValue?.let { amount(it) }.orEmpty(),
                    e.cost?.let { amount(it) }.orEmpty(),
                    e.costPercent?.let { ConvertUseCase.formatPercent(it) }.orEmpty(),
                    text(e.note),
                )
            }
        // The mark at the start makes Excel read names with accents correctly.
        return "\uFEFF" + (listOf(HEADER) + rows).joinToString("\r\n", postfix = "\r\n") { it.joinToString(",") }
    }

    private fun amount(value: Double) = ConvertUseCase.formatAmount(value)

    /** Quotes text, and stops a spreadsheet from running it as a formula. */
    private fun text(value: String): String {
        val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
