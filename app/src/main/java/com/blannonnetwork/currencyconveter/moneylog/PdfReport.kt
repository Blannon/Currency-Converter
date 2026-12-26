package com.blannonnetwork.currencyconveter.moneylog

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.blannonnetwork.currencyconveter.domain.ConvertUseCase
import com.blannonnetwork.currencyconveter.truecost.money
import java.io.OutputStream

/** All words on the PDF, so the drawing code holds no text of its own. */
data class PdfTexts(
    val title: String,
    val created: String,
    val totals: String,
    val columns: List<String>,
    /** "%1$s lost on %2$s sent" style line for one currency. */
    val totalLine: (CurrencyTotal) -> String,
    val serviceLine: (ServiceTotal, String) -> String,
    val footnote: List<String>,
)

/** Draws the yearly report as an A4 PDF with Android's own PDF writer (no library, works offline). */
class PdfReport(private val texts: PdfTexts) {
    private val document = PdfDocument()
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    private var y = 0f

    private val title = paint(20f, bold = true)
    private val heading = paint(12f, bold = true)
    private val body = paint(9f)
    private val strong = paint(9f, bold = true)
    private val muted = paint(8f, color = MUTED)
    private val line =
        Paint().apply {
            color = LINE
            strokeWidth = 0.7f
        }

    fun write(
        entries: List<MoneyEntry>,
        out: OutputStream,
    ) {
        try {
            newPage()
            text(texts.title, title, LEFT, 26f)
            text(texts.created, muted, LEFT, 22f)
            text(texts.totals, heading, LEFT, 18f)
            MoneyLog.totals(entries).forEach { total ->
                room(ROW)
                text(texts.totalLine(total), strong, LEFT, 14f)
                total.services.forEach { service ->
                    room(ROW)
                    text(texts.serviceLine(service, total.code), body, LEFT + 10f, 13f)
                }
                y += 6f
            }
            y += 8f
            room(ROW * 2)
            row(texts.columns, strong)
            entries.sortedWith(compareBy({ it.day }, { it.id })).forEach { entry(it) }
            y += 10f
            texts.footnote.forEach {
                room(ROW)
                text(it, muted, LEFT, 11f)
            }
            finishPage()
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private fun entry(e: MoneyEntry) {
        if (room(ROW)) row(texts.columns, strong)
        row(
            listOf(
                e.day,
                e.service,
                "${money(e.sent)} ${e.sentCode}",
                "${money(e.received)} ${e.receivedCode}",
                e.marketRate?.let { ConvertUseCase.formatRate(it) } ?: "-",
                e.marketValue?.let { "${money(it)} ${e.receivedCode}" } ?: "-",
                e.cost?.let { "${money(it)} ${e.sentCode}" } ?: "-",
            ),
            body,
        )
        if (e.note.isNotEmpty()) {
            room(ROW)
            text(TextUtils.ellipsize(e.note, muted, RIGHT - COLUMNS[1], TextUtils.TruncateAt.END).toString(), muted, COLUMNS[1], 12f)
        }
    }

    private fun row(
        cells: List<String>,
        paint: TextPaint,
    ) {
        cells.forEachIndexed { i, cell ->
            val width = (COLUMNS.getOrNull(i + 1) ?: RIGHT) - COLUMNS[i] - 4f
            canvas().drawText(TextUtils.ellipsize(cell, paint, width, TextUtils.TruncateAt.END).toString(), COLUMNS[i], y, paint)
        }
        canvas().drawLine(LEFT, y + 4f, RIGHT, y + 4f, line)
        y += ROW
    }

    private fun text(
        value: String,
        paint: TextPaint,
        x: Float,
        advance: Float,
    ) {
        canvas().drawText(value, x, y, paint)
        y += advance
    }

    /** Starts a new page when [height] doesn't fit; true when it did. */
    private fun room(height: Float): Boolean {
        if (y + height <= BOTTOM) return false
        finishPage()
        newPage()
        return true
    }

    private fun newPage() {
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
        y = TOP
    }

    private fun finishPage() {
        canvas().drawText("$pageNumber", RIGHT - 8f, HEIGHT - 24f, muted)
        page?.let(document::finishPage)
        page = null
    }

    private fun canvas(): Canvas = checkNotNull(page).canvas

    private fun paint(
        size: Float,
        bold: Boolean = false,
        color: Int = INK,
    ) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private companion object {
        const val WIDTH = 595
        const val HEIGHT = 842
        const val LEFT = 36f
        const val RIGHT = 559f
        const val TOP = 52f
        const val BOTTOM = 796f
        const val ROW = 16f
        val COLUMNS = floatArrayOf(36f, 88f, 168f, 248f, 336f, 392f, 480f)
        val INK = Color.rgb(31, 20, 12)
        val MUTED = Color.rgb(107, 90, 78)
        val LINE = Color.rgb(240, 228, 218)
    }
}
