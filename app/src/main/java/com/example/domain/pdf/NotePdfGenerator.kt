package com.example.domain.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.db.NoteEntity
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    fun shareNoteAsText(context: Context, note: NoteEntity): Boolean {
        val displayTitle = note.title.ifBlank { "Başlıksız Not" }
        val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val tagsText = note.parsedTags().joinToString(", ") { "#$it" }
        val shareBody = buildString {
            appendLine("KAPLAN MEKANİK PRO – MÜHENDİSLİK NOTU")
            appendLine("Başlık: $displayTitle")
            appendLine("Kategori: ${note.category}")
            if (tagsText.isNotEmpty()) appendLine("Etiketler: $tagsText")
            appendLine("Oluşturma: ${fmt.format(Date(note.createdAt))}")
            appendLine("Son Düzenleme: ${fmt.format(Date(note.updatedAt))}")
            appendLine("----------------------------------------")
            append(note.content)
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - $displayTitle")
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }
            val chooser = Intent.createChooser(intent, "Notu Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun generateAndShareNotePdf(context: Context, note: NoteEntity): File? {
        val file = createNotePdfFile(context, note) ?: return null
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val displayTitle = note.title.ifBlank { "Başlıksız Not" }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - $displayTitle")
                putExtra(Intent.EXTRA_TEXT, "KAPLAN MEKANİK PRO kişisel mühendislik notu PDF olarak ektedir.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Not PDF'ini Paylaş").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
        return file
    }

    fun createNotePdfFile(context: Context, note: NoteEntity): File? {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val displayTitle = note.title.ifBlank { "Basliksiz_Not" }
        val safeName = displayTitle.replace(Regex("[^a-zA-Z0-9_]"), "_").take(28).ifEmpty { "Not" }
        val file = File(reportsDir, "KaplanNot_${safeName}_${System.currentTimeMillis()}.pdf")

        val pdfDoc = PdfDocument()
        try {
            val paintHeaderBg = Paint().apply {
                color = Color.rgb(8, 11, 16)
                style = Paint.Style.FILL
            }
            val paintAccent = Paint().apply {
                color = Color.rgb(255, 138, 0)
                style = Paint.Style.FILL
            }
            val paintSecondaryLine = Paint().apply {
                color = Color.rgb(0, 191, 255)
                style = Paint.Style.FILL
            }
            val paintTitle = Paint().apply {
                color = Color.rgb(208, 216, 227)
                textSize = 16.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val paintHeaderOrange = Paint().apply {
                color = Color.rgb(255, 138, 0)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val paintHeaderMeta = Paint().apply {
                color = Color.rgb(167, 181, 200)
                textSize = 9.5f
                isAntiAlias = true
            }
            val paintSectionTitle = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val paintMeta = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 9.5f
                isAntiAlias = true
            }
            val paintBody = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10.5f
                isAntiAlias = true
            }
            val paintLine = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            val paintFooter = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8f
                isAntiAlias = true
            }

            val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            val wrappedLines = wrapParagraphs(
                text = note.content.ifBlank { "(İçerik girilmedi)" },
                paint = paintBody,
                maxWidth = CONTENT_WIDTH
            )

            var pageNumber = 1
            var page = pdfDoc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            fun drawHeader(pNum: Int) {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, paintHeaderBg)
                canvas.drawRect(0f, 76f, PAGE_WIDTH.toFloat(), 79f, paintAccent)
                canvas.drawRect(0f, 79f, PAGE_WIDTH.toFloat(), 80.5f, paintSecondaryLine)
                val logoBmp = runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeResource(context.resources, R.drawable.ic_kaplan_logo, opts)
                }.getOrNull()
                val textX = if (logoBmp != null) {
                    canvas.drawBitmap(logoBmp, null, RectF(MARGIN_X - 4f, 10f, MARGIN_X + 52f, 66f), null)
                    logoBmp.recycle()
                    MARGIN_X + 62f
                } else {
                    MARGIN_X
                }
                canvas.drawText("KAPLAN MEKANİK PRO", textX, 30f, paintTitle)
                canvas.drawText("NOT DEFTERİM – KİŞİSEL MÜHENDİSLİK NOTU", textX, 46f, paintHeaderOrange)
                canvas.drawText("Sayfa $pNum", PAGE_WIDTH - 80f, 30f, paintHeaderMeta)
                canvas.drawText("Kategori: ${note.category}", textX, 61f, paintHeaderMeta)
            }

            fun drawFooter() {
                val footerY = PAGE_HEIGHT - 36f
                canvas.drawLine(MARGIN_X, footerY, PAGE_WIDTH - MARGIN_X, footerY, paintLine)
                canvas.drawText(
                    "KAPLAN MEKANİK PRO • Developer: Sefikking • Çevrimdışı Yerel Not Arşivi",
                    MARGIN_X,
                    footerY + 14f,
                    paintFooter
                )
            }

            drawHeader(pageNumber)
            var y = 104f

            val titleLines = wrapParagraphs(note.title.ifBlank { "Başlıksız Not" }, paintSectionTitle, CONTENT_WIDTH)
            titleLines.forEach { tLine ->
                canvas.drawText(tLine, MARGIN_X, y, paintSectionTitle)
                y += 18f
            }

            canvas.drawText(
                "Oluşturulma: ${fmt.format(Date(note.createdAt))}   •   Son Düzenleme: ${fmt.format(Date(note.updatedAt))}",
                MARGIN_X,
                y,
                paintMeta
            )
            y += 14f

            val tags = note.parsedTags()
            if (tags.isNotEmpty()) {
                canvas.drawText("Etiketler: ${tags.joinToString(", ") { "#$it" }}", MARGIN_X, y, paintMeta)
                y += 14f
            }

            y += 4f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, paintLine)
            y += 18f

            val bottomLimit = PAGE_HEIGHT - 54f
            wrappedLines.forEach { line ->
                if (y > bottomLimit) {
                    drawFooter()
                    pdfDoc.finishPage(page)
                    pageNumber += 1
                    page = pdfDoc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    drawHeader(pageNumber)
                    y = 104f
                }
                canvas.drawText(line, MARGIN_X, y, paintBody)
                y += 15f
            }

            drawFooter()
            pdfDoc.finishPage(page)

            FileOutputStream(file).use { out ->
                pdfDoc.writeTo(out)
            }
            return file
        } catch (_: Throwable) {
            return createFallbackNotePdfWithPdfBox(context, file, note)
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    private fun createFallbackNotePdfWithPdfBox(
        context: Context,
        targetFile: File,
        note: NoteEntity
    ): File? {
        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            val bodyLines = note.content
                .ifBlank { "(Icerik girilmedi)" }
                .replace("\r\n", "\n")
                .split("\n")
                .flatMap { raw ->
                    if (raw.length <= 88) listOf(raw) else raw.chunked(88)
                }
            val headerLines = buildList {
                add("KAPLAN MEKANIK PRO - NOT DEFTERIM")
                add("Baslik: ${note.title.ifBlank { "Basliksiz Not" }}")
                add("Kategori: ${note.category}")
                val tags = note.parsedTags()
                if (tags.isNotEmpty()) add("Etiketler: ${tags.joinToString(", ") { "#$it" }}")
                add("Olusturulma: ${fmt.format(Date(note.createdAt))} | Son Duzenleme: ${fmt.format(Date(note.updatedAt))}")
                add("----------------------------------------------------------------------")
            }
            val allLines = headerLines + bodyLines
            val linesPerPage = 46

            PDDocument().use { doc ->
                allLines.chunked(linesPerPage).forEach { chunk ->
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    PDPageContentStream(doc, page).use { cs ->
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 10f)
                        cs.newLineAtOffset(36f, 800f)
                        chunk.forEach { line ->
                            cs.showText(toPdfAscii(line).take(92))
                            cs.newLineAtOffset(0f, -15f)
                        }
                        cs.endText()
                    }
                }
                doc.save(targetFile)
            }
            targetFile
        } catch (_: Throwable) {
            null
        }
    }

    private fun toPdfAscii(raw: String): String {
        val mapped = raw
            .replace('ğ', 'g').replace('Ğ', 'G')
            .replace('ü', 'u').replace('Ü', 'U')
            .replace('ş', 's').replace('Ş', 'S')
            .replace('ı', 'i').replace('İ', 'I')
            .replace('ö', 'o').replace('Ö', 'O')
            .replace('ç', 'c').replace('Ç', 'C')
            .replace("Ø", "D=").replace("•", "-")
            .replace("–", "-").replace("—", "-")
            .replace("°", " deg").replace("²", "^2").replace("³", "^3")
        return mapped.filter { it.code in 32..126 }
    }

    private fun wrapParagraphs(text: String, paint: Paint, maxWidth: Float): List<String> {
        val output = mutableListOf<String>()
        text.replace("\r\n", "\n").split("\n").forEach { rawPara ->
            if (rawPara.isEmpty()) {
                output.add("")
            } else {
                val words = rawPara.split(" ")
                var currentLine = ""
                for (word in words) {
                    val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        currentLine = candidate
                    } else {
                        if (currentLine.isNotEmpty()) output.add(currentLine)
                        if (paint.measureText(word) <= maxWidth) {
                            currentLine = word
                        } else {
                            // Break long unbroken tokens safely
                            var chunk = ""
                            word.forEach { ch ->
                                if (paint.measureText(chunk + ch) <= maxWidth) {
                                    chunk += ch
                                } else {
                                    if (chunk.isNotEmpty()) output.add(chunk)
                                    chunk = ch.toString()
                                }
                            }
                            currentLine = chunk
                        }
                    }
                }
                if (currentLine.isNotEmpty()) output.add(currentLine)
            }
        }
        return output
    }
}
