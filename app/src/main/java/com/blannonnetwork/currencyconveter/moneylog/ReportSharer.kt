package com.blannonnetwork.currencyconveter.moneylog

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.blannonnetwork.currencyconveter.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class ReportKind(
    val extension: String,
    val mime: String,
) {
    PDF("pdf", "application/pdf"),
    SPREADSHEET("csv", "text/csv"),
}

/** Makes the year's report and opens the phone's share sheet, to save it, email it or print it. */
object ReportSharer {
    /** Returns false when the file couldn't be made or nothing on the phone can take it. */
    suspend fun share(
        context: Context,
        kind: ReportKind,
        year: String,
        entries: List<MoneyEntry>,
    ): Boolean =
        try {
            val file = withContext(Dispatchers.IO) { create(context, kind, year, entries) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType(kind.mime)
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.report_title, year))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // The clip lets the share sheet's own preview read the file too.
            send.clipData = android.content.ClipData.newRawUri(file.name, uri)
            context.startActivity(Intent.createChooser(send, null))
            true
        } catch (ignored: IOException) {
            false
        } catch (ignored: ActivityNotFoundException) {
            false
        }

    private fun create(
        context: Context,
        kind: ReportKind,
        year: String,
        entries: List<MoneyEntry>,
    ): File {
        val folder = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(folder, "MonitoRate-money-log-$year.${kind.extension}")
        when (kind) {
            ReportKind.SPREADSHEET -> file.writeText(MoneyReport.csv(entries))
            ReportKind.PDF -> file.outputStream().use { PdfReport(texts(context, year)).write(entries, it) }
        }
        return file
    }

    fun texts(
        context: Context,
        year: String,
    ) = PdfTexts(
        title = context.getString(R.string.report_title, year),
        created = context.getString(R.string.report_created, Day.today()),
        totals = context.getString(R.string.report_totals),
        columns = context.resources.getStringArray(R.array.report_columns).toList(),
        totalLine = { context.getString(R.string.log_total_line, signed(it.cost, it.code), signed(it.sent, it.code)) },
        serviceLine = { service, code -> "${service.service}: " + context.getString(R.string.log_total_line, signed(service.cost, code), signed(service.sent, code)) },
        footnote = context.resources.getStringArray(R.array.report_footnote).toList(),
    )

    private fun signed(
        value: Double,
        code: String,
    ) = "${com.blannonnetwork.currencyconveter.truecost.money(value)} $code"
}
