package com.segugio.spike.diary

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.segugio.spike.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Esporta il diario in PDF (Segugio Plus: comodità, non sicurezza - il
 * diario stesso resta leggibile gratis nell'app senza limiti di formato,
 * cambia solo l'output). Pensato per chi ha bisogno di portare le voci
 * fuori dal telefono, ad esempio come materiale a supporto di una denuncia
 * per stalking o molestie.
 *
 * Nessuna libreria esterna: usa android.graphics.pdf.PdfDocument, già
 * incluso in Android, per non aggiungere una dipendenza solo per questo.
 */
object DiaryPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 a 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun export(context: Context, entries: List<DiaryEntry>): File {
        val document = PdfDocument()

        val titlePaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 18f
            isFakeBoldText = true
            color = 0xFF161C2A.toInt()
        }
        val metaPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 9f
            color = 0xFF9AA3B8.toInt()
        }
        val textPaint = TextPaint().apply {
            isAntiAlias = true
            textSize = 11f
            color = 0xFF212A3E.toInt()
        }

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val usableWidth = (PAGE_WIDTH - MARGIN * 2).toInt()

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        var y = MARGIN

        canvas.drawText(context.getString(R.string.diary_pdf_title), MARGIN, y + 18f, titlePaint)
        y += 34f
        canvas.drawText(
            context.getString(R.string.diary_pdf_generated_on, dateFormat.format(Date())),
            MARGIN, y, metaPaint
        )
        y += 26f

        fun startNewPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page.canvas
            y = MARGIN
        }

        for (entry in entries.sortedBy { it.timestampMillis }) {
            val toneLabel = when (entry.tone) {
                DiaryEntry.Tone.CALM -> "•"
                DiaryEntry.Tone.INFO -> "i"
                DiaryEntry.Tone.ALERT -> "!"
            }
            val headerText = "[$toneLabel] ${dateFormat.format(Date(entry.timestampMillis))}"

            // minSdk 29: possiamo usare direttamente il Builder moderno,
            // niente bisogno del costruttore deprecato di StaticLayout.
            val layout = StaticLayout.Builder
                .obtain(entry.text, 0, entry.text.length, textPaint, usableWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .setIncludePad(false)
                .build()

            val blockHeight = 16f + layout.height + 14f
            if (y + blockHeight > PAGE_HEIGHT - MARGIN) {
                startNewPage()
            }

            canvas.drawText(headerText, MARGIN, y + 10f, metaPaint)
            y += 16f

            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 14f
        }

        document.finishPage(page)

        val exportDir = File(context.cacheDir, "diary_export").apply { mkdirs() }
        val file = File(exportDir, "segugio_diario.pdf")
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }
}
