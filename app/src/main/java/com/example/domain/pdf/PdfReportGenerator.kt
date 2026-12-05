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

object PdfReportGenerator {

    fun generateAndShareReport(
        context: Context,
        calculationTitle: String,
        category: String,
        inputs: List<Pair<String, String>>,
        formulas: List<String>,
        steps: List<String>,
        results: List<Pair<String, String>>,
        technicalNotes: String
    ): File? {
        val file = createPdfFile(
            context = context,
            calculationTitle = calculationTitle,
            category = category,
            inputs = inputs,
            formulas = formulas,
            steps = steps,
            results = results,
            technicalNotes = technicalNotes
        ) ?: return null

        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - $calculationTitle Raporu")
                putExtra(Intent.EXTRA_TEXT, "KAPLAN MEKANİK PRO mühendislik hesaplama raporu ektedir.\nHesaplama: $calculationTitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Raporu Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return file
    }

    fun createPdfFile(
        context: Context,
        calculationTitle: String,
        category: String,
        inputs: List<Pair<String, String>>,
        formulas: List<String>,
        steps: List<String>,
        results: List<Pair<String, String>>,
        technicalNotes: String
    ): File? {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeName = calculationTitle.replace(Regex("[^a-zA-Z0-9_]"), "_").take(30)
        val file = File(reportsDir, "KaplanMekanik_${safeName}_${System.currentTimeMillis()}.pdf")

        val pdfDoc = PdfDocument()
        try {
            val pageWidth = 595 // A4 standard width (pt)
            val pageHeight = 842 // A4 standard height (pt)

            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

        // Paints (P12 Industrial Palette)
        val paintHeaderBg = Paint().apply {
            color = Color.rgb(8, 11, 16) // #080B10 Obsidian
            style = Paint.Style.FILL
        }

        val paintAccent = Paint().apply {
            color = Color.rgb(255, 138, 0) // #FF8A00 Orange
            style = Paint.Style.FILL
        }

        val paintSecondaryLine = Paint().apply {
            color = Color.rgb(0, 191, 255) // #00BFFF Electric Blue
            style = Paint.Style.FILL
        }

        val paintTitle = Paint().apply {
            color = Color.rgb(208, 216, 227) // Brushed silver
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintSubTitle = Paint().apply {
            color = Color.rgb(167, 181, 200) // Metallic gray
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }

        val paintOrangeSub = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintSectionHeader = Paint().apply {
            color = Color.rgb(17, 26, 39)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintBody = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }

        val paintBoldBody = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintResultBox = Paint().apply {
            color = Color.rgb(240, 249, 255)
            style = Paint.Style.FILL
        }

        val paintResultBorder = Paint().apply {
            color = Color.rgb(2, 132, 199)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }

        val paintLine = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        // 1. HEADER BANNER + FULL OFFICIAL LOGO
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 86f, paintHeaderBg)
        canvas.drawRect(0f, 86f, pageWidth.toFloat(), 89f, paintAccent)
        canvas.drawRect(0f, 89f, pageWidth.toFloat(), 90.5f, paintSecondaryLine)

        val logoBitmap = loadFullLogoBitmap(context)
        val textStartX = if (logoBitmap != null) {
            canvas.drawBitmap(logoBitmap, null, RectF(26f, 11f, 88f, 73f), null)
            logoBitmap.recycle()
            98f
        } else {
            36f
        }

        canvas.drawText("KAPLAN MEKANİK PRO", textStartX, 34f, paintTitle)
        canvas.drawText("PROFESYONEL MÜHENDİSLİK HESAPLAMA RAPORU", textStartX, 49f, paintOrangeSub)
        canvas.drawText("Developer: Sefikking", textStartX, 64f, paintSubTitle)

        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm:ss", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 385f, 34f, paintSubTitle)
        canvas.drawText("Kategori: ${category.take(26)}", 385f, 49f, paintSubTitle)
        canvas.drawText("Yazılım: Kaplan Mekanik Pro", 385f, 64f, paintSubTitle)

        var y = 115f

        // 2. RAPOR ADI
        canvas.drawText("HESAPLAMA KONUSU: $calculationTitle", 36f, y, paintSectionHeader)
        y += 18f
        canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, paintLine)
        y += 18f

        // 3. GİRİŞ PARAMETRELERİ (TABLO)
        canvas.drawText("1. KULLANICI GİRİŞ DEĞERLERİ", 36f, y, paintBoldBody)
        y += 16f

        inputs.chunked(2).forEach { row ->
            val first = row[0]
            canvas.drawText("• ${first.first}:", 46f, y, paintBody)
            canvas.drawText(first.second, 180f, y, paintBoldBody)

            if (row.size > 1) {
                val second = row[1]
                canvas.drawText("• ${second.first}:", 310f, y, paintBody)
                canvas.drawText(second.second, 440f, y, paintBoldBody)
            }
            y += 15f
        }

        y += 10f
        canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, paintLine)
        y += 18f

        // 4. KULLANILAN FORMÜLLER
        if (formulas.isNotEmpty()) {
            canvas.drawText("2. MÜHENDİSLİK FORMÜLLERİ VE STANDARTLAR", 36f, y, paintBoldBody)
            y += 16f
            formulas.forEach { form ->
                canvas.drawText("   $form", 46f, y, paintBody)
                y += 14f
            }
            y += 10f
            canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, paintLine)
            y += 18f
        }

        // 5. HESAPLAMA ADIMLARI
        if (steps.isNotEmpty()) {
            canvas.drawText("3. İŞLEM ADIMLARI VE ARA DEĞERLER", 36f, y, paintBoldBody)
            y += 16f
            steps.forEach { step ->
                if (step.isNotBlank()) {
                    canvas.drawText(step, 46f, y, paintBody)
                    y += 14f
                }
            }
            y += 10f
            canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, paintLine)
            y += 18f
        }

        // 6. SONUÇLAR KUTUSU
        val resultBoxHeight = (results.size * 20f) + 24f
        canvas.drawRoundRect(36f, y, (pageWidth - 36).toFloat(), y + resultBoxHeight, 8f, 8f, paintResultBox)
        canvas.drawRoundRect(36f, y, (pageWidth - 36).toFloat(), y + resultBoxHeight, 8f, 8f, paintResultBorder)

        var ry = y + 20f
        canvas.drawText("4. HESAPLAMA ÇIKTI VE SONUÇLARI", 50f, ry, paintBoldBody)
        ry += 18f

        results.forEach { res ->
            canvas.drawText("${res.first}:", 50f, ry, paintBody)
            canvas.drawText(res.second, 260f, ry, paintBoldBody)
            ry += 17f
        }

        y += resultBoxHeight + 20f

        // 7. TEKNİK AÇIKLAMA VE NOTLAR
        if (technicalNotes.isNotBlank()) {
            canvas.drawText("5. TEKNİK DEĞERLENDİRME VE TAVSİYELER", 36f, y, paintBoldBody)
            y += 16f

            // Text wrap if needed
            val words = technicalNotes.split(" ")
            var currentLine = ""
            for (word in words) {
                if (paintBody.measureText("$currentLine $word") < (pageWidth - 90)) {
                    currentLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                } else {
                    canvas.drawText("   $currentLine", 46f, y, paintBody)
                    y += 14f
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) {
                canvas.drawText("   $currentLine", 46f, y, paintBody)
                y += 14f
            }
        }

        // FOOTER DISCLAIMER
        val footerY = pageHeight - 45f
        canvas.drawLine(36f, footerY, (pageWidth - 36).toFloat(), footerY, paintLine)
        val paintFooter = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7.5f
            isAntiAlias = true
        }
        canvas.drawText(
            "YASAL UYARI: Bu rapor KAPLAN MEKANİK PRO mobil uygulaması tarafından üretilmiştir. Mühendislik tasarımı ve emniyet",
            36f,
            footerY + 14f,
            paintFooter
        )
        canvas.drawText(
            "onayının yerine geçmez; ön hesaplama ve referans amaçlıdır. Nihai imalat ve montajda yetkili mühendis onayı şarttır.",
            36f,
            footerY + 25f,
            paintFooter
        )

            pdfDoc.finishPage(page)

            FileOutputStream(file).use { fos ->
                pdfDoc.writeTo(fos)
            }
            return file
        } catch (t: Throwable) {
            t.printStackTrace()
            return createFallbackPdfWithPdfBox(
                context = context,
                targetFile = file,
                calculationTitle = calculationTitle,
                category = category,
                inputs = inputs,
                formulas = formulas,
                steps = steps,
                results = results,
                technicalNotes = technicalNotes
            )
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    private fun createFallbackPdfWithPdfBox(
        context: Context,
        targetFile: File,
        calculationTitle: String,
        category: String,
        inputs: List<Pair<String, String>>,
        formulas: List<String>,
        steps: List<String>,
        results: List<Pair<String, String>>,
        technicalNotes: String
    ): File? {
        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                val lines = buildList {
                    add("KAPLAN MEKANIK PRO - MUHENDISLIK RAPORU")
                    add("Konu: $calculationTitle | Kategori: $category")
                    add("------------------------------------------------------------")
                    if (inputs.isNotEmpty()) {
                        add("1. GIRIS PARAMETRELERI:")
                        inputs.forEach { add(" - ${it.first}: ${it.second}") }
                    }
                    if (formulas.isNotEmpty()) {
                        add("2. FORMULLER VE STANDARTLAR:")
                        formulas.forEach { add(" - $it") }
                    }
                    if (steps.isNotEmpty()) {
                        add("3. ISLEM ADIMLARI:")
                        steps.take(15).forEach { add(" - $it") }
                    }
                    if (results.isNotEmpty()) {
                        add("4. SONUCLAR:")
                        results.forEach { add(" - ${it.first}: ${it.second}") }
                    }
                    if (technicalNotes.isNotBlank()) {
                        add("5. TEKNIK NOTLAR:")
                        add(" ${technicalNotes.take(220)}")
                    }
                }
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 10f)
                    cs.newLineAtOffset(36f, 800f)
                    lines.take(48).forEach { line ->
                        cs.showText(toPdfAscii(line).take(95))
                        cs.newLineAtOffset(0f, -15f)
                    }
                    cs.endText()
                }
                doc.save(targetFile)
            }
            targetFile
        } catch (fallbackErr: Throwable) {
            fallbackErr.printStackTrace()
            null
        }
    }

    internal fun toPdfAscii(raw: String): String {
        val mapped = raw
            .replace('ğ', 'g').replace('Ğ', 'G')
            .replace('ü', 'u').replace('Ü', 'U')
            .replace('ş', 's').replace('Ş', 'S')
            .replace('ı', 'i').replace('İ', 'I')
            .replace('ö', 'o').replace('Ö', 'O')
            .replace('ç', 'c').replace('Ç', 'C')
            .replace("Ø", "D=").replace("•", "-")
            .replace("–", "-").replace("—", "-").replace("−", "-")
            .replace("°", " deg").replace("²", "^2").replace("³", "^3").replace("⁴", "^4")
            .replace("×", "x").replace("·", "*").replace("±", "+/-")
            .replace("≥", ">=").replace("≤", "<=").replace("≠", "!=")
            .replace("π", "pi").replace("√", "sqrt")
            .replace("α", "alpha").replace("β", "beta").replace("Δ", "delta")
            .replace("σ", "sigma").replace("τ", "tau").replace("ρ", "rho")
            .replace("ε", "eps").replace("θ", "theta").replace("Ω", "Ohm").replace("µ", "u")
            .replace("̄", "")
        return mapped.filter { it.code in 32..126 }
    }

    fun createMultiCalculationBundlePdf(
        context: Context,
        bundleTitle: String,
        records: List<com.example.data.db.CalculationEntity>,
        share: Boolean = false
    ): File? {
        if (records.isEmpty()) return null
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val safeName = bundleTitle.replace(Regex("[^a-zA-Z0-9_]"), "_").take(28)
        val file = File(reportsDir, "KaplanProjePaketi_${safeName}_${System.currentTimeMillis()}.pdf")

        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            PDDocument().use { doc ->
                val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
                val lines = mutableListOf<String>()
                lines += "KAPLAN MEKANIK PRO - COK DISIPLINLI PROJE RAPOR PAKETI"
                lines += "Paket: $bundleTitle | Tarih: $dateStr | Kayit Sayisi: ${records.size}"
                lines += "==========================================================================="
                records.forEachIndexed { idx, rec ->
                    val recDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(rec.timestamp))
                    lines += "${idx + 1}. [${rec.category}] ${rec.title} ($recDate)"
                    if (rec.inputSummary.isNotBlank()) lines += "   Girisler : ${rec.inputSummary}"
                    if (rec.formulaUsed.isNotBlank()) lines += "   Formul   : ${rec.formulaUsed}"
                    if (rec.resultSummary.isNotBlank()) lines += "   Sonuc    : ${rec.resultSummary}"
                    lines += "---------------------------------------------------------------------------"
                }
                lines += "YASAL UYARI: Bu birlestirilmis rapor on hesaplama ve arsiv amaclidir."

                val linesPerPage = 44
                lines.chunked(linesPerPage).forEach { pageLines ->
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    PDPageContentStream(doc, page).use { cs ->
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 9.5f)
                        cs.newLineAtOffset(36f, 800f)
                        pageLines.forEach { rawLine ->
                            cs.showText(toPdfAscii(rawLine).take(96))
                            cs.newLineAtOffset(0f, -16f)
                        }
                        cs.endText()
                    }
                }
                doc.save(file)
            }
            if (share) {
                runCatching {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - $bundleTitle")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Proje Rapor Paketini Paylaş")
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }
            }
            file
        } catch (err: Throwable) {
            err.printStackTrace()
            null
        }
    }

    fun generateBearingComparisonPdf(
        context: Context,
        frKn: Double,
        faKn: Double,
        operatingRpm: Double,
        comparisonRows: List<List<String>>
    ): File? {
        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // Landscape A4
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas

        // Header (P12 Industrial Palette + Full Logo)
        val paintHeaderBg = Paint().apply { color = Color.rgb(8, 11, 16) }
        val paintAccent = Paint().apply { color = Color.rgb(255, 138, 0) }
        canvas.drawRect(0f, 0f, 842f, 68f, paintHeaderBg)
        canvas.drawRect(0f, 68f, 842f, 71f, paintAccent)

        val paintTitle = Paint().apply {
            color = Color.rgb(208, 216, 227)
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 9.5f
            isAntiAlias = true
        }
        val paintMetaRight = Paint().apply {
            color = Color.rgb(167, 181, 200)
            textSize = 9.5f
            isAntiAlias = true
        }

        val bearingLogo = loadFullLogoBitmap(context)
        val titleX = if (bearingLogo != null) {
            canvas.drawBitmap(bearingLogo, null, RectF(24f, 8f, 76f, 60f), null)
            bearingLogo.recycle()
            86f
        } else {
            30f
        }

        canvas.drawText("KAPLAN MEKANİK PRO – AKILLI RULMAN KARŞILAŞTIRMA VE SEÇİM RAPORU", titleX, 31f, paintTitle)
        canvas.drawText("ÜRETİCİ KATALOGLARI: SKF | FAG | NSK | NTN | TIMKEN • DEVELOPER: SEFIKKING", titleX, 47f, paintSub)

        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 690f, 31f, paintMetaRight)
        canvas.drawText("Standart: ISO 281 / ISO 76", 690f, 47f, paintMetaRight)

        var y = 92f
        val paintBoldBody = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintBody = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9f
            isAntiAlias = true
        }

        // Operating conditions banner
        canvas.drawText("ÇALIŞMA KOŞULLARI:  Radyal Yük (Fr): $frKn kN  |  Eksenel Yük (Fa): $faKn kN  |  Devir (n): ${operatingRpm.toInt()} RPM", 30f, y, paintBoldBody)
        y += 18f

        // Table Header
        val colWidths = floatArrayOf(130f, 130f, 80f, 60f, 60f, 75f, 85f, 65f, 95f)
        val headers = listOf("Üretici & Kod", "Rulman Türü", "d × D × B", "C (kN)", "C₀ (kN)", "Limit Devir", "L₁₀h Ömrü", "Statik s₀", "Değerlendirme")

        val paintThBg = Paint().apply { color = Color.rgb(30, 41, 59) }
        val paintThText = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        var x = 30f
        canvas.drawRect(30f, y - 12f, 812f, y + 8f, paintThBg)
        headers.forEachIndexed { i, h ->
            canvas.drawText(h, x + 4f, y, paintThText)
            x += colWidths[i]
        }
        y += 16f

        // Table Rows
        val paintRowBg1 = Paint().apply { color = Color.rgb(248, 250, 252) }
        val paintRowBg2 = Paint().apply { color = Color.WHITE }
        val paintLine = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 0.8f }

        comparisonRows.forEachIndexed { rowIdx, row ->
            canvas.drawRect(30f, y - 10f, 812f, y + 10f, if (rowIdx % 2 == 0) paintRowBg1 else paintRowBg2)
            canvas.drawLine(30f, y + 10f, 812f, y + 10f, paintLine)

            x = 30f
            row.forEachIndexed { colIdx, cellText ->
                val safeText = if (colIdx < colWidths.size) cellText.take(24) else cellText
                canvas.drawText(safeText, x + 4f, y + 3f, paintBody)
                x += colWidths[colIdx]
            }
            y += 20f
        }

        // Engineering Notes in Footer
        y = 520f
        val paintNotesHeader = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("MÜHENDİSLİK SEÇİM NOTLARI:", 30f, y, paintNotesHeader)
        y += 14f

        val paintNotes = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText("1. Ömür hesabı ISO 281 standartlarına göre %90 güvenilirlikteki L10 nominal ömrünü ifade eder.", 30f, y, paintNotes)
        y += 12f
        canvas.drawText("2. Seçilen rulmanın çalışma devri limit devrin üzerindeyse cebri yağlama veya özel kafesli model seçilmelidir.", 30f, y, paintNotes)
        y += 12f
        canvas.drawText("3. Aşırı şoklu yüklerde statik emniyet faktörü s0 ≥ 2.5 hedeflenmelidir. Yağlama, kirlilik ve montaj toleransları dikkate alınmalıdır.", 30f, y, paintNotes)

        pdfDoc.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val file = File(reportsDir, "Rulman_Karsilastirma_${System.currentTimeMillis()}.pdf")
        return try {
            try {
                FileOutputStream(file).use { fos ->
                    pdfDoc.writeTo(fos)
                }
            } finally {
                runCatching { pdfDoc.close() }
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - Akıllı Rulman Karşılaştırma Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Rulman Karşılaştırma PDF Raporunu Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    internal fun loadFullLogoBitmap(context: Context): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_kaplan_logo, opts)
    }.getOrNull()

    // =========================================================================
    // P4.7 BURULMA HESAPLAMA ÇOK SAYFALI A4 PDF MÜHENDİSLİK RAPORU
    // =========================================================================

    data class TorsionSectionSelection(
        val includeCover: Boolean = true,
        val includeInputs: Boolean = true,
        val includeDrawing: Boolean = true,
        val includeResults: Boolean = true,
        val includeFormulas: Boolean = true,
        val includeVerification: Boolean = true,
        val includeAssumptions: Boolean = true
    ) {
        fun anySelected(): Boolean =
            includeCover || includeInputs || includeDrawing ||
                includeResults || includeFormulas || includeVerification || includeAssumptions
    }

    data class TorsionEngineeringPdfConfig(
        val reportTitle: String = "Burulma Hesaplama Mühendislik Raporu",
        val reportNumber: String = generateTorsionReportNumber(),
        val dateTimeText: String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date()),
        val preparedBy: String = "Şefik Kaplan",
        val projectCompany: String = "Kaplan Mekanik Mühendislik",
        val description: String = "",
        val sections: TorsionSectionSelection = TorsionSectionSelection()
    )

    data class GeneratedEngineeringPdf(
        val file: File,
        val pageCount: Int,
        val sizeBytes: Long,
        val pageSectionTitles: List<List<String>>
    )

    fun generateTorsionReportNumber(sequence: Int = ((System.currentTimeMillis() / 1000L) % 900L + 100L).toInt()): String {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        return "KP-P4.7-$day-${sequence.toString().padStart(3, '0')}"
    }

    private sealed interface TorsionPdfBlock {
        val estimatedHeight: Float
        val sectionTitle: String?

        data class SectionHeader(val title: String) : TorsionPdfBlock {
            override val estimatedHeight: Float = 26f
            override val sectionTitle: String = title
        }

        data class CoverCard(
            val reportTitle: String,
            val reportNumber: String,
            val dateTimeText: String,
            val preparedBy: String,
            val projectCompany: String,
            val descriptionLines: List<String>,
            val isSuitable: Boolean,
            val suitabilityText: String,
            val shaftTypeLabel: String,
            val materialLabel: String
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = 138f + (descriptionLines.size.coerceAtLeast(1) * 13f)
            override val sectionTitle: String = "Kapak ve Rapor Künyesi"
        }

        data class KeyValueTable(
            val title: String?,
            val rows: List<Pair<String, String>>,
            val accentRgb: Triple<Int, Int, Int> = Triple(255, 138, 0),
            val highlightLastRow: Boolean = false,
            val lastRowOk: Boolean = true
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = (if (title != null) 22f else 6f) + (rows.size * 19f) + 12f
            override val sectionTitle: String? = title
        }

        data class TechnicalDrawingBlock(
            val sectionType: com.example.domain.calculations.MechanicsCalculator.TorsionSectionType,
            val outerDiameterMm: Double,
            val innerDiameterMm: Double,
            val lengthMm: Double,
            val torqueNm: Double,
            val twistAngleDeg: Double,
            val isSuitable: Boolean
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = 210f
            override val sectionTitle: String = "Teknik Çizim"
        }

        data class FormulaStepBox(
            val stepNumber: Int,
            val title: String,
            val formula: String,
            val substitutedLines: List<String>,
            val noteLines: List<String>
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float =
                46f + (substitutedLines.size * 13f) + (noteLines.size * 11.5f) + 12f
            override val sectionTitle: String = "5. FORMÜLLER VE HESAPLAMA ADIMLARI"
        }

        data class VerificationTableHeader(val title: String = "6. MÜHENDİSLİK DOĞRULAMA TABLOSU") : TorsionPdfBlock {
            override val estimatedHeight: Float = 44f
            override val sectionTitle: String = "Mühendislik Doğrulama"
        }

        data class VerificationTableRow(
            val index: Int,
            val criterion: String,
            val computed: String,
            val limit: String,
            val passed: Boolean,
            val isFinalRow: Boolean
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = 22f
            override val sectionTitle: String? = null
        }

        data class AlertBanner(
            val isSuitable: Boolean,
            val title: String,
            val bodyLines: List<String>
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = 30f + (bodyLines.size * 13f) + 10f
            override val sectionTitle: String? = null
        }

        data class BulletParagraphCard(
            val title: String,
            val lines: List<String>,
            val accentRgb: Triple<Int, Int, Int> = Triple(2, 132, 199)
        ) : TorsionPdfBlock {
            override val estimatedHeight: Float = 28f + (lines.size * 13f) + 12f
            override val sectionTitle: String = title
        }
    }

    fun createTorsionEngineeringPdf(
        context: Context,
        result: com.example.domain.calculations.MechanicsCalculator.TorsionDesignResult,
        config: TorsionEngineeringPdfConfig = TorsionEngineeringPdfConfig(),
        saveToPersistentFiles: Boolean = true
    ): GeneratedEngineeringPdf? {
        val baseDir = if (saveToPersistentFiles) context.filesDir else context.cacheDir
        val reportsDir = File(baseDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeNo = config.reportNumber.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(reportsDir, "Burulma_Rapor_${safeNo}_${System.currentTimeMillis()}.pdf")

        val pageWidth = 595
        val pageHeight = 842
        val marginLeft = 36f
        val marginRight = pageWidth - 36f
        val contentWidth = marginRight - marginLeft // 523 pt
        val footerTopY = 788f

        val paintMeasure = Paint().apply {
            textSize = 9.3f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val blocks = buildTorsionPdfBlocks(result, config, paintMeasure, contentWidth - 28f)
        val pages = paginateTorsionBlocks(
            blocks = blocks,
            firstPageStartY = 104f,
            nextPageStartY = 68f,
            maxContentBottomY = footerTopY - 10f
        )
        val totalPages = pages.size.coerceAtLeast(1)
        val pageSectionTitles = pages.map { pageBlocks ->
            pageBlocks.mapNotNull { it.sectionTitle }.distinct()
        }

        val pdfDoc = PdfDocument()
        try {
            val logoBitmap = loadFullLogoBitmap(context)
            try {
                pages.forEachIndexed { idx, pageBlocks ->
                    val pageNum = idx + 1
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas = page.canvas

                    var cursorY = drawTorsionPageHeader(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        isFirstPage = pageNum == 1,
                        logoBitmap = logoBitmap,
                        config = config
                    )

                    pageBlocks.forEach { block ->
                        cursorY = drawTorsionBlock(
                            canvas = canvas,
                            block = block,
                            startX = marginLeft,
                            endX = marginRight,
                            startY = cursorY
                        )
                    }

                    drawTorsionPageFooter(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        footerTopY = footerTopY,
                        pageNum = pageNum,
                        totalPages = totalPages,
                        reportNumber = config.reportNumber
                    )

                    pdfDoc.finishPage(page)
                }
            } finally {
                logoBitmap?.recycle()
            }

            FileOutputStream(file).use { fos ->
                pdfDoc.writeTo(fos)
            }
            return GeneratedEngineeringPdf(
                file = file,
                pageCount = totalPages,
                sizeBytes = file.length(),
                pageSectionTitles = pageSectionTitles
            )
        } catch (t: Throwable) {
            return createTorsionFallbackPdfWithPdfBox(
                context = context,
                targetFile = file,
                pages = pages,
                pageSectionTitles = pageSectionTitles,
                config = config
            )
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    fun sharePdfFile(
        context: Context,
        pdfFile: File,
        subject: String,
        bodyText: String
    ): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, bodyText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "PDF Raporunu Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun printPdfFile(
        context: Context,
        pdfFile: File,
        jobTitle: String
    ): Pair<Boolean, String> {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
            ?: return false to "Yazdırma servisi bu cihazda kullanılamıyor"
        val adapter = object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: android.print.PrintAttributes?,
                newAttributes: android.print.PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = android.print.PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(android.print.PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Hedef dosya açılamadı")
                    return
                }
                try {
                    java.io.FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onWriteCancelled()
                    } else {
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    }
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message ?: "PDF yazdırılamadı")
                }
            }
        }
        return runCatching {
            printManager.print("KAPLAN MEKANİK PRO - $jobTitle", adapter, null)
            true to "Yazdırma kuyruğuna gönderildi"
        }.getOrElse { err ->
            false to (err.localizedMessage ?: "Yazdırma başlatılamadı")
        }
    }

    internal fun wrapPdfText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        text.split("\n").forEach { paragraph ->
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) return@forEach
            val words = trimmed.split(Regex("\\s+"))
            var current = ""
            words.forEach { w ->
                val candidate = if (current.isEmpty()) w else "$current $w"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) result += current
                    current = w
                }
            }
            if (current.isNotEmpty()) result += current
        }
        return result
    }

    internal fun fmtPdfNum(v: Double, decimals: Int): String =
        String.format(Locale.US, "%.${decimals}f", v)

    internal fun fmtPdfClean(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    internal fun fmtPdfGrouped(v: Double): String =
        String.format(Locale("tr", "TR"), "%,.0f", v)

    // =========================================================================
    // P4.8 EĞİLME HESAPLAMA ÇOK SAYFALI A4 PDF MÜHENDİSLİK RAPORU
    // =========================================================================

    data class BendingSectionSelection(
        val includeCover: Boolean = true,
        val includeInputs: Boolean = true,
        val includeDrawing: Boolean = true,
        val includeResults: Boolean = true,
        val includeFormulas: Boolean = true,
        val includeVerification: Boolean = true,
        val includeAssumptions: Boolean = true
    ) {
        fun anySelected(): Boolean =
            includeCover || includeInputs || includeDrawing ||
                includeResults || includeFormulas || includeVerification || includeAssumptions
    }

    data class BendingEngineeringPdfConfig(
        val reportTitle: String = "Eğilme Hesaplama Mühendislik Raporu",
        val reportNumber: String = generateBendingReportNumber(),
        val dateTimeText: String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date()),
        val preparedBy: String = "Şefik Kaplan",
        val projectCompany: String = "Kaplan Mekanik Mühendislik",
        val description: String = "",
        val sections: BendingSectionSelection = BendingSectionSelection()
    )

    fun generateBendingReportNumber(sequence: Int = ((System.currentTimeMillis() / 1000L) % 900L + 100L).toInt()): String {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        return "KP-P4.8-$day-${sequence.toString().padStart(3, '0')}"
    }

    fun createBendingEngineeringPdf(
        context: Context,
        result: com.example.domain.calculations.MechanicsCalculator.BendingDesignResult,
        config: BendingEngineeringPdfConfig = BendingEngineeringPdfConfig(),
        saveToPersistentFiles: Boolean = true
    ): GeneratedEngineeringPdf? = BendingPdfReportBuilder.createBendingEngineeringPdf(
        context = context,
        result = result,
        config = config,
        saveToPersistentFiles = saveToPersistentFiles
    )

    private fun buildTorsionPdfBlocks(
        result: com.example.domain.calculations.MechanicsCalculator.TorsionDesignResult,
        config: TorsionEngineeringPdfConfig,
        measurePaint: Paint,
        textMaxWidth: Float
    ): List<TorsionPdfBlock> {
        val isHollow = result.sectionType == com.example.domain.calculations.MechanicsCalculator.TorsionSectionType.HOLLOW
        val blocks = mutableListOf<TorsionPdfBlock>()

        // 1. KAPAK / RAPOR KİMLİK BİLGİLERİ
        if (config.sections.includeCover) {
            val desc = config.description.ifBlank {
                "${result.sectionType.labelTr} (Ø${fmtPdfClean(result.outerDiameterMm)} mm, L=${fmtPdfClean(result.lengthMm)} mm) için ${result.materialName} malzemesi ile burulma kayma gerilmesi, burulma açısı ve emniyet doğrulama mühendislik raporu."
            }
            blocks += TorsionPdfBlock.CoverCard(
                reportTitle = config.reportTitle.ifBlank { "Burulma Hesaplama Mühendislik Raporu" },
                reportNumber = config.reportNumber,
                dateTimeText = config.dateTimeText,
                preparedBy = config.preparedBy.ifBlank { "Belirtilmedi" },
                projectCompany = config.projectCompany.ifBlank { "Kaplan Mekanik Pro" },
                descriptionLines = wrapPdfText(desc, measurePaint, textMaxWidth),
                isSuitable = result.isSuitable,
                suitabilityText = result.suitabilityText,
                shaftTypeLabel = result.sectionType.labelTr,
                materialLabel = "${result.materialName} (${result.materialNorm})"
            )
        }

        // 2. GİRİŞ VERİLERİ
        if (config.sections.includeInputs) {
            blocks += TorsionPdfBlock.SectionHeader("2. GİRİŞ VERİLERİ")
            val inputRows = buildList {
                add("Aktarılan Güç (P)" to "${fmtPdfNum(result.powerKw, 2)} kW")
                add("Devir Sayısı (n)" to "${fmtPdfClean(result.rpm)} d/d")
                add("Aktarılan Tork (T)" to "${fmtPdfNum(result.torqueNm, 2)} N·m (${if (result.autoTorqueFromPower) "9550·P/n" else "Manuel"})")
                add("Mil Tipi" to result.sectionType.labelTr)
                add(
                    (if (isHollow) "Dış Çap (D)" else "Mil Çapı (d)") to
                        "${fmtPdfClean(result.outerDiameterMm)} mm"
                )
                if (isHollow) {
                    add("İç Çap (d_iç)" to "${fmtPdfClean(result.innerDiameterMm)} mm")
                }
                add("Mil Uzunluğu (L)" to "${fmtPdfClean(result.lengthMm)} mm")
                add("Malzeme" to "${result.materialName} (${result.materialNorm})")
                add("Kayma Modülü (G)" to "${fmtPdfNum(result.shearModulusGpa, 1)} GPa (${fmtPdfGrouped(result.shearModulusGpa * 1000.0)} MPa)")
                add("Hedef Emniyet Katsayısı (S)" to fmtPdfNum(result.targetSafetyFactor, 2))
                add("İzin Verilen Kayma Gerilmesi (τ_em)" to "${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa")
            }
            blocks += TorsionPdfBlock.KeyValueTable(
                title = null,
                rows = inputRows,
                accentRgb = Triple(255, 138, 0)
            )
        }

        // 3. TEKNİK ÇİZİM
        if (config.sections.includeDrawing) {
            blocks += TorsionPdfBlock.SectionHeader("3. TEKNİK ÇİZİM VE KESİT GÖRÜNÜŞÜ")
            blocks += TorsionPdfBlock.TechnicalDrawingBlock(
                sectionType = result.sectionType,
                outerDiameterMm = result.outerDiameterMm,
                innerDiameterMm = result.innerDiameterMm,
                lengthMm = result.lengthMm,
                torqueNm = result.torqueNm,
                twistAngleDeg = result.twistAngleDeg,
                isSuitable = result.isSuitable
            )
        }

        // 4. HESAPLAMA SONUÇLARI
        if (config.sections.includeResults) {
            blocks += TorsionPdfBlock.SectionHeader("4. HESAPLAMA SONUÇLARI")
            val twistPerMm = result.twistAngleDeg / result.lengthMm.coerceAtLeast(1.0)
            val resultRows = listOf(
                "Aktarılan Tork (T)" to "${fmtPdfNum(result.torqueNm, 2)} N·m",
                "Kutupsal Atalet Momenti (J)" to "${fmtPdfGrouped(result.polarInertiaMm4)} mm⁴",
                "Burulma Kayma Gerilmesi (τ)" to "${fmtPdfNum(result.shearStressMpa, 2)} MPa",
                "Burulma Açısı (θ)" to "${fmtPdfNum(result.twistAngleDeg, 3)}° (${fmtPdfNum(result.twistAngleRad, 5)} rad)",
                "Birim Uzunluk Başına Açı (θ/L)" to "${fmtPdfNum(result.twistAngleDegPerMeter, 3)} °/m (${fmtPdfNum(twistPerMm, 6)} °/mm)",
                "Gerekli Minimum Mil Çapı (d_min)" to "${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm (Std. Ø${fmtPdfClean(result.recommendedStandardDiameterMm)} mm)",
                "Hesaplanan Emniyet Katsayısı (S)" to "${fmtPdfNum(result.calculatedSafetyFactor, 2)} (Hedef ≥ ${fmtPdfNum(result.targetSafetyFactor, 2)})",
                "Uygunluk Durumu" to result.suitabilityText
            )
            blocks += TorsionPdfBlock.KeyValueTable(
                title = null,
                rows = resultRows,
                accentRgb = Triple(2, 132, 199),
                highlightLastRow = true,
                lastRowOk = result.isSuitable
            )
        }

        // 5. FORMÜLLER VE HESAPLAMA ADIMLARI
        if (config.sections.includeFormulas) {
            blocks += TorsionPdfBlock.SectionHeader("5. FORMÜLLER VE HESAPLAMA ADIMLARI")
            val torqueNmm = result.torqueNm * 1000.0
            val twistPerMm = result.twistAngleDeg / result.lengthMm.coerceAtLeast(1.0)

            blocks += TorsionPdfBlock.FormulaStepBox(
                stepNumber = 1,
                title = "Aktarılan Tork (Güç ve Devirden)",
                formula = if (result.autoTorqueFromPower) "T = 9550 × P / n" else "T = Manuel Tanımlı Tork",
                substitutedLines = wrapPdfText(
                    if (result.autoTorqueFromPower) {
                        "T = 9550 × ${fmtPdfNum(result.powerKw, 2)} / ${fmtPdfClean(result.rpm)} = ${fmtPdfNum(result.torqueNm, 2)} N·m (${fmtPdfGrouped(torqueNmm)} N·mm)"
                    } else {
                        "T = ${fmtPdfNum(result.torqueNm, 2)} N·m (${fmtPdfGrouped(torqueNmm)} N·mm)"
                    },
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText("Birim: P [kW], n [d/d] → T [N·m]; 1 N·m = 1000 N·mm.", measurePaint, textMaxWidth)
            )

            blocks += TorsionPdfBlock.FormulaStepBox(
                stepNumber = 2,
                title = if (isHollow) "Kutupsal Atalet Momenti (İçi Boş Mil)" else "Kutupsal Atalet Momenti (Dolu Mil)",
                formula = if (isHollow) "J = π · (D⁴ − d_iç⁴) / 32" else "J = π · d⁴ / 32",
                substitutedLines = wrapPdfText(
                    if (isHollow) {
                        "J = π × (${fmtPdfClean(result.outerDiameterMm)}⁴ − ${fmtPdfClean(result.innerDiameterMm)}⁴) / 32 = ${fmtPdfGrouped(result.polarInertiaMm4)} mm⁴"
                    } else {
                        "J = π × ${fmtPdfClean(result.outerDiameterMm)}⁴ / 32 = ${fmtPdfGrouped(result.polarInertiaMm4)} mm⁴"
                    },
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    if (isHollow) {
                        "Koşul: d_iç (${fmtPdfClean(result.innerDiameterMm)} mm) < D (${fmtPdfClean(result.outerDiameterMm)} mm); Wp = ${fmtPdfGrouped(result.polarSectionModulusMm3)} mm³."
                    } else {
                        "Kesit Modülü Wp = π·d³/16 = ${fmtPdfGrouped(result.polarSectionModulusMm3)} mm³."
                    },
                    measurePaint,
                    textMaxWidth
                )
            )

            blocks += TorsionPdfBlock.FormulaStepBox(
                stepNumber = 3,
                title = if (isHollow) "Maksimum Kayma Gerilmesi (İçi Boş Mil Dış Yüzeyi)" else "Burulma Kayma Gerilmesi (Dolu Mil)",
                formula = if (isHollow) "τ_maks = T · (D / 2) / J = 16·T·D / (π·(D⁴ − d_iç⁴))" else "τ = 16 · T / (π · d³)",
                substitutedLines = wrapPdfText(
                    if (isHollow) {
                        "τ_maks = ${fmtPdfGrouped(torqueNmm)} × ${fmtPdfNum(result.outerDiameterMm / 2.0, 2)} / ${fmtPdfGrouped(result.polarInertiaMm4)} = ${fmtPdfNum(result.shearStressMpa, 2)} MPa"
                    } else {
                        "τ = 16 × ${fmtPdfGrouped(torqueNmm)} / (π × ${fmtPdfClean(result.outerDiameterMm)}³) = ${fmtPdfNum(result.shearStressMpa, 2)} MPa"
                    },
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    if (isHollow) {
                        "İçi boş milde maksimum kayma gerilmesi dış yüzeyde (r = D/2) hesaplanır; τ ≤ τ_em (${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa)."
                    } else {
                        "Birim kontrolü: T [N·mm], d [mm] → τ [N/mm² = MPa]; sınır τ_em = ${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa."
                    },
                    measurePaint,
                    textMaxWidth
                )
            )

            blocks += TorsionPdfBlock.FormulaStepBox(
                stepNumber = 4,
                title = "Burulma Açısı ve Birim Uzunluk Başına Açı",
                formula = "θ [rad] = (T · L) / (G · J)   |   θ [°] = θ [rad] × 180 / π",
                substitutedLines = wrapPdfText(
                    "θ = (${fmtPdfGrouped(torqueNmm)} × ${fmtPdfClean(result.lengthMm)}) / (${fmtPdfGrouped(result.shearModulusGpa * 1000.0)} × ${fmtPdfGrouped(result.polarInertiaMm4)}) = ${fmtPdfNum(result.twistAngleRad, 5)} rad = ${fmtPdfNum(result.twistAngleDeg, 3)}°",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    "Birim boy başına burulma: θ/L = ${fmtPdfNum(result.twistAngleDegPerMeter, 3)} °/m (${fmtPdfNum(twistPerMm, 6)} °/mm).",
                    measurePaint,
                    textMaxWidth
                )
            )

            blocks += TorsionPdfBlock.FormulaStepBox(
                stepNumber = 5,
                title = "Gerekli Minimum Çap ve Tasarım Emniyet Kriteri",
                formula = if (isHollow) {
                    "16·T·D / (π·(D⁴ − d_iç⁴)) ≤ τ_em   |   τ_em = ${if (result.useCustomAllowableShear) "Özel" else "(Re/√3)/S"}"
                } else {
                    "d_min = ∛(16 · T / (π · τ_em))   |   τ_em = ${if (result.useCustomAllowableShear) "Özel" else "(Re/√3)/S"}"
                },
                substitutedLines = wrapPdfText(
                    "τ_em = ${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa → d_min = ${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm (Seçilen Ø${fmtPdfClean(result.outerDiameterMm)} mm) | S_hesap = ${fmtPdfNum(result.calculatedSafetyFactor, 2)}",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    "Tasarım kriteri gereği τ_em değeri emniyet katsayısını içerdiğinden d_min hesabında emniyet katsayısı S iki kez uygulanmaz.",
                    measurePaint,
                    textMaxWidth
                )
            )
        }

        // 6. MÜHENDİSLİK DOĞRULAMA TABLOSU (9 SATIR)
        if (config.sections.includeVerification) {
            val twistPerMm = result.twistAngleDeg / result.lengthMm.coerceAtLeast(1.0)
            val isDiaSufficient = result.outerDiameterMm + 1e-6 >= result.requiredMinDiameterMm
            val isTwistOk = result.twistAngleDeg <= 0.25 + 0.01
            val selectedDiaLabel = if (isHollow) {
                "Ø${fmtPdfClean(result.outerDiameterMm)} / Ø${fmtPdfClean(result.innerDiameterMm)} mm"
            } else {
                "Ø${fmtPdfClean(result.outerDiameterMm)} mm"
            }
            val verifRows = listOf(
                Triple("Aktarılan Tork (T)", "${fmtPdfNum(result.torqueNm, 2)} N·m", if (result.autoTorqueFromPower) "9550·P/n" else "Manuel T") to (result.torqueNm > 0.0),
                Triple("Burulma Kayma Gerilmesi (τ)", "${fmtPdfNum(result.shearStressMpa, 2)} MPa", "≤ ${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa") to result.isStressSafe,
                Triple("İzin Verilen Gerilme (τ_em)", "${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa", if (result.useCustomAllowableShear) "Özel Kriter" else "Re/(√3·S)") to (result.allowableShearStressMpa > 0.0),
                Triple("Emniyet Katsayısı (S_hesap)", fmtPdfNum(result.calculatedSafetyFactor, 2), "≥ ${fmtPdfNum(result.targetSafetyFactor, 2)}") to result.isSafetyFactorSafe,
                Triple("Burulma Açısı (θ)", "${fmtPdfNum(result.twistAngleDeg, 3)}° (${fmtPdfNum(result.twistAngleRad, 5)} rad)", "≤ 0.25° (ref.)") to isTwistOk,
                Triple("Birim Boy Açı (θ/L)", "${fmtPdfNum(result.twistAngleDegPerMeter, 3)} °/m (${fmtPdfNum(twistPerMm, 6)} °/mm)", "≤ 1.00 °/m") to (result.twistAngleDegPerMeter <= 1.0 + 1e-6),
                Triple("Gerekli Minimum Çap (d_min)", "${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm", "≤ ${fmtPdfClean(result.outerDiameterMm)} mm") to isDiaSufficient,
                Triple("Seçilen Mil Çapı", selectedDiaLabel, "≥ ${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm") to isDiaSufficient,
                Triple("Uygunluk Durumu", result.suitabilityText, if (result.isSuitable) "Tüm Sınırlar Uygun" else "Yetersiz Tasarım") to result.isSuitable
            )
            blocks += TorsionPdfBlock.VerificationTableHeader()
            verifRows.forEachIndexed { idx, (triple, passed) ->
                blocks += TorsionPdfBlock.VerificationTableRow(
                    index = idx,
                    criterion = triple.first,
                    computed = triple.second,
                    limit = triple.third,
                    passed = passed,
                    isFinalRow = idx == verifRows.lastIndex
                )
            }
        }

        // 7. VARSAYIMLAR VE SONUÇ
        if (config.sections.includeAssumptions) {
            blocks += TorsionPdfBlock.SectionHeader("7. VARSAYIMLAR VE SONUÇ")

            if (!result.isSuitable) {
                val warnText = "DİKKAT — YETERSİZ TASARIM: ${result.suitabilityReason} Mevcut çap (Ø${fmtPdfClean(result.outerDiameterMm)} mm) veya malzeme sınırları çalışma torkunu güvenli biçimde taşımak için yetersizdir; minimum Ø${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm (önerilen Ø${fmtPdfClean(result.recommendedStandardDiameterMm)} mm) veya daha yüksek dayanımlı malzeme seçilmelidir."
                blocks += TorsionPdfBlock.AlertBanner(
                    isSuitable = false,
                    title = "UYGUNLUK UYARISI: YETERSİZ",
                    bodyLines = wrapPdfText(warnText, measurePaint, textMaxWidth)
                )
            } else {
                blocks += TorsionPdfBlock.AlertBanner(
                    isSuitable = true,
                    title = "TASARIM ONAYI: UYGUN",
                    bodyLines = wrapPdfText(result.suitabilityReason, measurePaint, textMaxWidth)
                )
            }

            val assumptionBullets = listOf(
                "• Malzeme Veri Kaynağı: MaterialRepository doğrulanmış malzeme kütüphanesi (${result.materialName}, ${result.materialNorm}; G = ${fmtPdfNum(result.shearModulusGpa, 1)} GPa, τ_em = ${fmtPdfNum(result.allowableShearStressMpa, 2)} MPa).",
                "• Kullanılan Birimler: P [kW], n [d/d], T [N·m / N·mm], d/D/d_iç/L [mm], G [GPa = 10³ MPa], J [mm⁴], τ [MPa], θ [rad / °].",
                "• Mühendislik Varsayımları: Malzeme homojen, izotropik ve doğrusal elastik (Hooke bölgesi, τ ≤ τ_akma) kabul edilmiştir; saf Saint-Venant burulması uygulanmıştır.",
                if (isHollow) {
                    "• İçi Boş Mil Koşulu: Maksimum kayma gerilmesi dış yüzeyde (r = D/2 = ${fmtPdfNum(result.outerDiameterMm / 2.0, 2)} mm) oluşur ve d_iç (${fmtPdfClean(result.innerDiameterMm)} mm) < D (${fmtPdfClean(result.outerDiameterMm)} mm) sağlanmıştır."
                } else {
                    "• Çentik ve Kama Etkisi: Kama kanalı veya fatura kaynaklı gerilme yığılmaları P4.2–P4.5 modüllerinde ayrıca dikkate alınmalıdır."
                },
                "• Emniyet Değerlendirmesi: Seçilen mil çapı Ø${fmtPdfClean(result.outerDiameterMm)} mm, minimum Ø${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm sınırına karşı S_hesap = ${fmtPdfNum(result.calculatedSafetyFactor, 2)} (hedef ${fmtPdfNum(result.targetSafetyFactor, 2)}) ile değerlendirilmiştir."
            )
            val wrappedAssumptionLines = assumptionBullets.flatMap { wrapPdfText(it, measurePaint, textMaxWidth) }
            blocks += TorsionPdfBlock.BulletParagraphCard(
                title = "Varsayımlar, Birim Zinciri ve Veri Kaynağı",
                lines = wrappedAssumptionLines,
                accentRgb = Triple(51, 65, 85)
            )
        }

        return blocks
    }

    private fun paginateTorsionBlocks(
        blocks: List<TorsionPdfBlock>,
        firstPageStartY: Float,
        nextPageStartY: Float,
        maxContentBottomY: Float
    ): List<List<TorsionPdfBlock>> {
        if (blocks.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<MutableList<TorsionPdfBlock>>()
        var currentPage = mutableListOf<TorsionPdfBlock>()
        var y = firstPageStartY

        fun startNewPage() {
            pages += currentPage
            currentPage = mutableListOf()
            y = nextPageStartY
        }

        var i = 0
        while (i < blocks.size) {
            val block = blocks[i]
            val nextBlockHeight = if (block is TorsionPdfBlock.SectionHeader && i + 1 < blocks.size) {
                block.estimatedHeight + blocks[i + 1].estimatedHeight.coerceAtMost(95f)
            } else {
                block.estimatedHeight
            }
            if (currentPage.isNotEmpty() && y + nextBlockHeight > maxContentBottomY) {
                startNewPage()
                if (block is TorsionPdfBlock.VerificationTableRow) {
                    val repeatedHeader = TorsionPdfBlock.VerificationTableHeader("6. MÜHENDİSLİK DOĞRULAMA TABLOSU (DEVAM)")
                    currentPage += repeatedHeader
                    y += repeatedHeader.estimatedHeight
                }
            }
            currentPage += block
            y += block.estimatedHeight
            i++
        }
        if (currentPage.isNotEmpty() || pages.isEmpty()) {
            pages += currentPage
        }
        return pages
    }

    private fun drawTorsionPageHeader(
        canvas: android.graphics.Canvas,
        pageWidth: Int,
        isFirstPage: Boolean,
        logoBitmap: Bitmap?,
        config: TorsionEngineeringPdfConfig
    ): Float {
        val paintHeaderBg = Paint().apply { color = Color.rgb(8, 11, 16) }
        val paintAccent = Paint().apply { color = Color.rgb(255, 138, 0) }
        val paintCyan = Paint().apply { color = Color.rgb(0, 191, 255) }
        val paintTitle = Paint().apply {
            color = Color.rgb(226, 232, 240)
            textSize = if (isFirstPage) 15.5f else 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintOrange = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = if (isFirstPage) 9.5f else 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintMeta = Paint().apply {
            color = Color.rgb(167, 181, 200)
            textSize = 8.5f
            isAntiAlias = true
        }
        val paintMetaRight = Paint(paintMeta).apply { textAlign = Paint.Align.RIGHT }

        if (isFirstPage) {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, paintHeaderBg)
            canvas.drawRect(0f, 84f, pageWidth.toFloat(), 87f, paintAccent)
            canvas.drawRect(0f, 87f, pageWidth.toFloat(), 88.5f, paintCyan)

            val textX = if (logoBitmap != null) {
                canvas.drawBitmap(logoBitmap, null, RectF(24f, 10f, 84f, 70f), null)
                94f
            } else {
                36f
            }
            canvas.drawText("KAPLAN MEKANİK PRO", textX, 32f, paintTitle)
            canvas.drawText("BURULMA HESAPLAMA MÜHENDİSLİK RAPORU (P4.7)", textX, 47f, paintOrange)
            canvas.drawText("Hazırlayan: ${config.preparedBy.take(28)}", textX, 63f, paintMeta)

            canvas.drawText("Rapor No: ${config.reportNumber}", pageWidth - 28f, 32f, paintMetaRight)
            canvas.drawText("Tarih: ${config.dateTimeText}", pageWidth - 28f, 47f, paintMetaRight)
            canvas.drawText("Standart: DIN 743 / von Mises", pageWidth - 28f, 63f, paintMetaRight)
            return 104f
        } else {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 48f, paintHeaderBg)
            canvas.drawRect(0f, 48f, pageWidth.toFloat(), 50.5f, paintAccent)

            val textX = if (logoBitmap != null) {
                canvas.drawBitmap(logoBitmap, null, RectF(24f, 7f, 58f, 41f), null)
                66f
            } else {
                36f
            }
            canvas.drawText("KAPLAN MEKANİK PRO — BURULMA HESAPLAMA RAPORU (P4.7)", textX, 23f, paintTitle)
            canvas.drawText(config.reportTitle.take(48), textX, 37f, paintOrange)
            canvas.drawText("${config.reportNumber}  |  ${config.dateTimeText}", pageWidth - 28f, 29f, paintMetaRight)
            return 68f
        }
    }

    private fun drawTorsionPageFooter(
        canvas: android.graphics.Canvas,
        pageWidth: Int,
        footerTopY: Float,
        pageNum: Int,
        totalPages: Int,
        reportNumber: String
    ) {
        val paintLine = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 0.9f
        }
        val paintFooter = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7.6f
            isAntiAlias = true
        }
        val paintPageNo = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawLine(36f, footerTopY, (pageWidth - 36).toFloat(), footerTopY, paintLine)
        canvas.drawText(
            "KAPLAN MEKANİK PRO • $reportNumber • Ön hesaplama ve teknik doğrulama raporu; imalatta yetkili mühendis onayı esastır.",
            36f,
            footerTopY + 14f,
            paintFooter
        )
        canvas.drawText(
            "Sayfa $pageNum / $totalPages",
            (pageWidth - 36).toFloat(),
            footerTopY + 26f,
            paintPageNo
        )
    }

    private fun drawTorsionBlock(
        canvas: android.graphics.Canvas,
        block: TorsionPdfBlock,
        startX: Float,
        endX: Float,
        startY: Float
    ): Float {
        val width = endX - startX
        val paintSectionBand = Paint().apply { color = Color.rgb(255, 138, 0) }
        val paintSectionText = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintCardFill = Paint().apply { color = Color.rgb(248, 250, 252) }
        val paintCardBorder = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val paintLabel = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.2f
            isAntiAlias = true
        }
        val paintValue = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintDivider = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.6f
        }

        return when (block) {
            is TorsionPdfBlock.SectionHeader -> {
                canvas.drawRect(startX, startY + 2f, startX + 4f, startY + 16f, paintSectionBand)
                canvas.drawText(block.title, startX + 10f, startY + 13f, paintSectionText)
                canvas.drawLine(startX, startY + 19f, endX, startY + 19f, paintDivider)
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.CoverCard -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                val bg = Paint().apply { color = Color.rgb(241, 245, 249) }
                val border = Paint().apply {
                    color = Color.rgb(255, 138, 0)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                }
                canvas.drawRoundRect(rect, 8f, 8f, bg)
                canvas.drawRoundRect(rect, 8f, 8f, border)

                val pTitle = Paint().apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 13.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                canvas.drawText("1. KAPAK VE RAPOR KİMLİĞİ", startX + 12f, startY + 18f, Paint().apply {
                    color = Color.rgb(217, 119, 6)
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                })
                canvas.drawText(block.reportTitle.take(54), startX + 12f, startY + 35f, pTitle)

                val badgeColor = if (block.isSuitable) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                val badgeBg = Paint().apply { color = badgeColor }
                canvas.drawRoundRect(RectF(endX - 96f, startY + 12f, endX - 10f, startY + 32f), 5f, 5f, badgeBg)
                canvas.drawText(block.suitabilityText, endX - 53f, startY + 25.5f, Paint().apply {
                    color = Color.WHITE
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                })

                var cy = startY + 52f
                val metaPairs = listOf(
                    "Rapor Numarası" to block.reportNumber,
                    "Tarih ve Saat" to block.dateTimeText,
                    "Hazırlayan" to block.preparedBy,
                    "Proje / Firma" to block.projectCompany,
                    "Mil Yapısı" to "${block.shaftTypeLabel} • ${block.materialLabel.take(36)}"
                )
                metaPairs.forEach { (k, v) ->
                    canvas.drawText("$k:", startX + 14f, cy, paintLabel)
                    canvas.drawText(v, startX + 138f, cy, paintValue)
                    cy += 15.5f
                }
                cy += 3f
                canvas.drawLine(startX + 12f, cy, endX - 12f, cy, paintDivider)
                cy += 13f
                block.descriptionLines.forEach { line ->
                    canvas.drawText(line, startX + 14f, cy, paintLabel)
                    cy += 13f
                }
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.KeyValueTable -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, paintCardFill)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(block.accentRgb.first, block.accentRgb.second, block.accentRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.0f
                })
                var cy = startY + 16f
                if (block.title != null) {
                    canvas.drawText(block.title, startX + 12f, cy, paintSectionText)
                    cy += 16f
                }
                block.rows.forEachIndexed { idx, (k, v) ->
                    val isLastHighlight = block.highlightLastRow && idx == block.rows.lastIndex
                    val valPaint = if (isLastHighlight) {
                        Paint(paintValue).apply {
                            color = if (block.lastRowOk) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                        }
                    } else {
                        paintValue
                    }
                    canvas.drawText(k, startX + 12f, cy, paintLabel)
                    canvas.drawText(v, startX + 215f, cy, valPaint)
                    if (idx < block.rows.lastIndex) {
                        canvas.drawLine(startX + 12f, cy + 5f, endX - 12f, cy + 5f, paintDivider)
                    }
                    cy += 19f
                }
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.TechnicalDrawingBlock -> {
                drawTorsionPdfVectorDrawing(
                    canvas = canvas,
                    block = block,
                    startX = startX,
                    endX = endX,
                    startY = startY
                )
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.FormulaStepBox -> {
                val h = block.estimatedHeight - 7f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 6f, 6f, paintCardFill)
                canvas.drawRoundRect(rect, 6f, 6f, paintCardBorder)

                // Step badge
                canvas.drawRoundRect(
                    RectF(startX + 8f, startY + 8f, startX + 26f, startY + 24f),
                    4f,
                    4f,
                    Paint().apply { color = Color.rgb(255, 138, 0) }
                )
                canvas.drawText(block.stepNumber.toString(), startX + 17f, startY + 19.5f, Paint().apply {
                    color = Color.rgb(8, 11, 16)
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                })
                canvas.drawText(block.title, startX + 34f, startY + 19.5f, paintValue)

                // Formula box
                canvas.drawRoundRect(
                    RectF(startX + 10f, startY + 28f, endX - 10f, startY + 46f),
                    4f,
                    4f,
                    Paint().apply { color = Color.rgb(15, 23, 42) }
                )
                canvas.drawText(block.formula, startX + 16f, startY + 40f, Paint().apply {
                    color = Color.rgb(56, 189, 248)
                    textSize = 9.2f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    isAntiAlias = true
                })

                var cy = startY + 59f
                block.substitutedLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintValue)
                    cy += 13f
                }
                block.noteLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintLabel)
                    cy += 11.5f
                }
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.VerificationTableHeader -> {
                canvas.drawRect(startX, startY + 2f, startX + 4f, startY + 15f, paintSectionBand)
                canvas.drawText(block.title, startX + 10f, startY + 12.5f, paintSectionText)

                val thTop = startY + 22f
                val thBot = startY + 42f
                canvas.drawRect(startX, thTop, endX, thBot, Paint().apply { color = Color.rgb(30, 41, 59) })
                val pTh = Paint().apply {
                    color = Color.WHITE
                    textSize = 8.6f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                canvas.drawText("Kontrol Kriteri", startX + 8f, thTop + 13.5f, pTh)
                canvas.drawText("Hesaplanan Değer", startX + width * 0.36f, thTop + 13.5f, pTh)
                canvas.drawText("Sınır / Kriter", startX + width * 0.68f, thTop + 13.5f, pTh)
                canvas.drawText("Durum", endX - 8f, thTop + 13.5f, Paint(pTh).apply { textAlign = Paint.Align.RIGHT })
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.VerificationTableRow -> {
                val rowBg = if (block.index % 2 == 0) Color.rgb(248, 250, 252) else Color.WHITE
                canvas.drawRect(startX, startY, endX, startY + 22f, Paint().apply { color = rowBg })
                canvas.drawLine(startX, startY + 22f, endX, startY + 22f, paintDivider)

                val pCell = Paint().apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, if (block.isFinalRow) Typeface.BOLD else Typeface.NORMAL)
                    isAntiAlias = true
                }
                val pVal = Paint().apply {
                    color = if (block.isFinalRow) {
                        if (block.passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                    } else {
                        Color.rgb(15, 23, 42)
                    }
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val pStatus = Paint().apply {
                    color = if (block.passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                }
                canvas.drawText(block.criterion.take(30), startX + 8f, startY + 14.5f, pCell)
                canvas.drawText(block.computed.take(28), startX + width * 0.36f, startY + 14.5f, pVal)
                canvas.drawText(block.limit.take(22), startX + width * 0.68f, startY + 14.5f, paintLabel)
                canvas.drawText(if (block.passed) "UYGUN" else "SINIR DIŞI", endX - 8f, startY + 14.5f, pStatus)
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.AlertBanner -> {
                val h = block.estimatedHeight - 7f
                val bgRgb = if (block.isSuitable) Triple(240, 253, 244) else Triple(254, 242, 242)
                val borderRgb = if (block.isSuitable) Triple(22, 163, 74) else Triple(220, 38, 38)
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply { color = Color.rgb(bgRgb.first, bgRgb.second, bgRgb.third) })
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(borderRgb.first, borderRgb.second, borderRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                })
                canvas.drawText(block.title, startX + 12f, startY + 17f, Paint().apply {
                    color = Color.rgb(borderRgb.first, borderRgb.second, borderRgb.third)
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                })
                var cy = startY + 32f
                block.bodyLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, Paint().apply {
                        color = Color.rgb(30, 41, 59)
                        textSize = 9.1f
                        isAntiAlias = true
                    })
                    cy += 13f
                }
                startY + block.estimatedHeight
            }

            is TorsionPdfBlock.BulletParagraphCard -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, paintCardFill)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(block.accentRgb.first, block.accentRgb.second, block.accentRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                })
                canvas.drawText(block.title, startX + 12f, startY + 16f, paintSectionText)
                var cy = startY + 32f
                block.lines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintLabel)
                    cy += 13f
                }
                startY + block.estimatedHeight
            }
        }
    }

    private fun drawTorsionPdfVectorDrawing(
        canvas: android.graphics.Canvas,
        block: TorsionPdfBlock.TechnicalDrawingBlock,
        startX: Float,
        endX: Float,
        startY: Float
    ) {
        val boxW = endX - startX
        val boxH = block.estimatedHeight - 8f
        val rect = RectF(startX, startY, endX, startY + boxH)

        // Dark technical blueprint panel for clear contrast
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply { color = Color.rgb(7, 12, 20) })
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply {
            color = Color.rgb(56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })

        val isHollow = block.sectionType == com.example.domain.calculations.MechanicsCalculator.TorsionSectionType.HOLLOW
        val safeOuter = block.outerDiameterMm.coerceAtLeast(1.0)
        val safeInner = if (isHollow) block.innerDiameterMm.coerceIn(0.5, safeOuter - 0.5) else 0.0
        val safeLen = block.lengthMm.coerceAtLeast(1.0)

        val elevLeft = startX + boxW * 0.10f
        val elevRight = startX + boxW * 0.64f
        val cy = startY + boxH * 0.48f
        val outerHalfH = ((safeOuter / 120.0).toFloat().coerceIn(0.38f, 1.0f)) * (boxH * 0.16f)
        val innerHalfH = if (isHollow) outerHalfH * (safeInner / safeOuter).toFloat().coerceIn(0.2f, 0.88f) else 0f

        // Subtle CAD grid
        val pGrid = Paint().apply { color = Color.rgb(22, 34, 52); strokeWidth = 0.6f }
        var gx = startX + 16f
        while (gx < endX - 10f) {
            canvas.drawLine(gx, startY + 6f, gx, startY + boxH - 6f, pGrid)
            gx += 24f
        }

        // Centerline
        val pCenter = Paint().apply {
            color = Color.rgb(255, 138, 0)
            strokeWidth = 1.1f
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 4f), 0f)
        }
        canvas.drawLine(elevLeft - 18f, cy, elevRight + 18f, cy, pCenter)

        // Metallic cylinder body
        val shaftShader = android.graphics.LinearGradient(
            0f, cy - outerHalfH, 0f, cy + outerHalfH,
            intArrayOf(
                Color.rgb(51, 65, 85),
                Color.rgb(203, 213, 225),
                Color.rgb(248, 250, 252),
                Color.rgb(100, 116, 139),
                Color.rgb(30, 41, 59)
            ),
            floatArrayOf(0f, 0.22f, 0.42f, 0.72f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(elevLeft, cy - outerHalfH, elevRight, cy + outerHalfH, Paint().apply { shader = shaftShader })
        canvas.drawRect(elevLeft, cy - outerHalfH, elevRight, cy + outerHalfH, Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })

        // Hollow internal dashed lines
        if (isHollow) {
            canvas.drawRect(
                elevLeft, cy - innerHalfH, elevRight, cy + innerHalfH,
                Paint().apply { color = Color.argb(150, 7, 12, 20) }
            )
            val pDash = Paint().apply {
                color = Color.rgb(56, 189, 248)
                strokeWidth = 1.2f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(7f, 4f), 0f)
            }
            canvas.drawLine(elevLeft, cy - innerHalfH, elevRight, cy - innerHalfH, pDash)
            canvas.drawLine(elevLeft, cy + innerHalfH, elevRight, cy + innerHalfH, pDash)
        }

        // Torque curved arrows at both shaft ends
        val pTorque = Paint().apply {
            color = Color.rgb(255, 138, 0)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }
        val arcR = outerHalfH * 1.45f
        val leftCx = elevLeft + 6f
        val rightCx = elevRight - 6f
        val leftRx = arcR * 0.4f
        val rightRx = arcR * 0.4f
        canvas.drawArc(RectF(leftCx - leftRx, cy - arcR, leftCx + leftRx, cy + arcR), 140f, 260f, false, pTorque)
        canvas.drawArc(RectF(rightCx - rightRx, cy - arcR, rightCx + rightRx, cy + arcR), 40f, -260f, false, pTorque)

        fun drawPdfArcArrowHead(cx: Float, cyCenter: Float, rx: Float, ry: Float, startDeg: Float, sweepDeg: Float) {
            val endRad = Math.toRadians((startDeg + sweepDeg).toDouble())
            val tipX = cx + rx * kotlin.math.cos(endRad).toFloat()
            val tipY = cyCenter + ry * kotlin.math.sin(endRad).toFloat()
            val sign = if (sweepDeg >= 0f) 1.0 else -1.0
            val tangent = endRad + sign * (Math.PI / 2.0)
            val headLen = 5.5f
            val w1 = tangent - 2.45
            val w2 = tangent + 2.45
            canvas.drawLine(tipX, tipY, tipX + headLen * kotlin.math.cos(w1).toFloat(), tipY + headLen * kotlin.math.sin(w1).toFloat(), pTorque)
            canvas.drawLine(tipX, tipY, tipX + headLen * kotlin.math.cos(w2).toFloat(), tipY + headLen * kotlin.math.sin(w2).toFloat(), pTorque)
        }
        drawPdfArcArrowHead(leftCx, cy, leftRx, arcR, 140f, 260f)
        drawPdfArcArrowHead(rightCx, cy, rightRx, arcR, 40f, -260f)

        val pOrangeText = Paint().apply {
            color = Color.rgb(255, 167, 38)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val pWhiteText = Paint().apply {
            color = Color.WHITE
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val pCyanText = Paint().apply {
            color = Color.rgb(56, 189, 248)
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        canvas.drawText("T", leftCx - 3f, cy - arcR - 5f, pOrangeText)
        canvas.drawText("T", rightCx + 3f, cy - arcR - 5f, pOrangeText)

        val midX = (elevLeft + elevRight) * 0.5f
        canvas.drawText("T = ${fmtPdfNum(block.torqueNm, 2)} N·m", midX, startY + 22f, pOrangeText)
        canvas.drawText(
            if (isHollow) "ØD = ${fmtPdfClean(safeOuter)} mm  |  Ød_iç = ${fmtPdfClean(safeInner)} mm" else "Ød = ${fmtPdfClean(safeOuter)} mm",
            midX,
            cy - outerHalfH - 10f,
            pWhiteText
        )

        // Length dimension line below shaft
        val dimY = startY + boxH - 28f
        val pDim = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }
        canvas.drawLine(elevLeft, cy + outerHalfH + 4f, elevLeft, dimY + 5f, pDim)
        canvas.drawLine(elevRight, cy + outerHalfH + 4f, elevRight, dimY + 5f, pDim)
        canvas.drawLine(elevLeft, dimY, elevRight, dimY, pDim)
        canvas.drawText("L = ${fmtPdfClean(safeLen)} mm   (θ = ${fmtPdfNum(block.twistAngleDeg, 3)}°)", midX, dimY + 14f, pWhiteText)

        // Cross section on the right
        val divX = startX + boxW * 0.72f
        canvas.drawLine(divX, startY + 14f, divX, startY + boxH - 14f, Paint().apply { color = Color.rgb(38, 52, 72); strokeWidth = 1f })

        val secCx = startX + boxW * 0.86f
        val secCy = cy
        val secR = minOf(boxW * 0.095f, boxH * 0.24f)
        canvas.drawCircle(secCx, secCy, secR, Paint().apply { color = Color.rgb(71, 85, 105) })
        // Hatch lines clipped inside outer circle
        canvas.save()
        val clipCircle = android.graphics.Path().apply { addCircle(secCx, secCy, secR, android.graphics.Path.Direction.CW) }
        canvas.clipPath(clipCircle)
        val pHatch = Paint().apply { color = Color.rgb(148, 163, 184); strokeWidth = 0.9f }
        var hd = -secR * 2f
        while (hd < secR * 2f) {
            canvas.drawLine(secCx + hd - secR, secCy + secR, secCx + hd + secR, secCy - secR, pHatch)
            hd += 5.5f
        }
        canvas.restore()
        canvas.drawCircle(secCx, secCy, secR, Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            isAntiAlias = true
        })

        if (isHollow) {
            val secInnerR = secR * (safeInner / safeOuter).toFloat().coerceIn(0.2f, 0.88f)
            canvas.drawCircle(secCx, secCy, secInnerR, Paint().apply { color = Color.rgb(7, 12, 20) })
            canvas.drawCircle(secCx, secCy, secInnerR, Paint().apply {
                color = Color.rgb(56, 189, 248)
                style = Paint.Style.STROKE
                strokeWidth = 1.3f
                isAntiAlias = true
            })
        }

        canvas.drawText(if (isHollow) "Kesit (İçi Boş)" else "Kesit (Dolu Mil)", secCx, secCy - secR - 10f, pWhiteText)
        canvas.drawText("Ø${fmtPdfClean(safeOuter)} mm", secCx, secCy + secR + 15f, pWhiteText)
        if (isHollow) {
            canvas.drawText("Ød_iç=${fmtPdfClean(safeInner)}", secCx, secCy + secR + 27f, pCyanText)
        }
    }

    private fun createTorsionFallbackPdfWithPdfBox(
        context: Context,
        targetFile: File,
        pages: List<List<TorsionPdfBlock>>,
        pageSectionTitles: List<List<String>>,
        config: TorsionEngineeringPdfConfig
    ): GeneratedEngineeringPdf? {
        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            val pageW = 595f
            val pageH = 842f
            val totalPages = pages.size.coerceAtLeast(1)
            PDDocument().use { doc ->
                pages.forEachIndexed { pageIdx, pageBlocks ->
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    val pageNum = pageIdx + 1
                    val isFirst = pageNum == 1
                    val headerH = if (isFirst) 84f else 48f

                    PDPageContentStream(doc, page).use { cs ->
                        fun py(topY: Float): Float = pageH - topY

                        // Dark header background
                        cs.setNonStrokingColor(8, 11, 16)
                        cs.addRect(0f, pageH - headerH, pageW, headerH)
                        cs.fill()
                        cs.setNonStrokingColor(255, 138, 0)
                        cs.addRect(0f, pageH - headerH - 3f, pageW, 3f)
                        cs.fill()

                        fun drawTxt(x: Float, topY: Float, size: Float, bold: Boolean, text: String, r: Int, g: Int, b: Int) {
                            cs.beginText()
                            cs.setFont(if (bold) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA, size)
                            cs.setNonStrokingColor(r, g, b)
                            cs.newLineAtOffset(x, py(topY))
                            cs.showText(toPdfAscii(text).take(102))
                            cs.endText()
                        }

                        if (isFirst) {
                            drawTxt(36f, 30f, 14f, true, "KAPLAN MEKANIK PRO", 226, 232, 240)
                            drawTxt(36f, 46f, 9.5f, true, "BURULMA HESAPLAMA MUHENDISLIK RAPORU (P4.7)", 255, 138, 0)
                            drawTxt(36f, 62f, 8.5f, false, "Hazirlayan: ${config.preparedBy}", 167, 181, 200)
                            drawTxt(400f, 30f, 8.5f, false, "Rapor No: ${config.reportNumber}", 167, 181, 200)
                            drawTxt(400f, 46f, 8.5f, false, "Tarih: ${config.dateTimeText}", 167, 181, 200)
                        } else {
                            drawTxt(36f, 22f, 11f, true, "KAPLAN MEKANIK PRO - BURULMA RAPORU (P4.7)", 226, 232, 240)
                            drawTxt(36f, 36f, 8.5f, true, config.reportTitle, 255, 138, 0)
                            drawTxt(400f, 28f, 8.5f, false, config.reportNumber, 167, 181, 200)
                        }

                        var cursorY = if (isFirst) 104f else 68f
                        val startX = 36f
                        val endX = pageW - 36f
                        val width = endX - startX

                        pageBlocks.forEach { block ->
                            when (block) {
                                is TorsionPdfBlock.SectionHeader -> {
                                    cs.setNonStrokingColor(255, 138, 0)
                                    cs.addRect(startX, py(cursorY + 15f), 4f, 13f)
                                    cs.fill()
                                    drawTxt(startX + 10f, cursorY + 13f, 10.5f, true, block.title, 15, 23, 42)
                                }

                                is TorsionPdfBlock.CoverCard -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(241, 245, 249)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 18f, 9f, true, "1. KAPAK VE RAPOR KIMLIGI", 217, 119, 6)
                                    drawTxt(startX + 12f, cursorY + 34f, 12.5f, true, block.reportTitle, 15, 23, 42)
                                    drawTxt(endX - 75f, cursorY + 24f, 9f, true, block.suitabilityText, if (block.isSuitable) 22 else 220, if (block.isSuitable) 163 else 38, if (block.isSuitable) 74 else 38)
                                    var cy = cursorY + 52f
                                    listOf(
                                        "Rapor No: ${block.reportNumber}",
                                        "Tarih / Saat: ${block.dateTimeText}",
                                        "Hazirlayan: ${block.preparedBy}",
                                        "Proje / Firma: ${block.projectCompany}",
                                        "Mil: ${block.shaftTypeLabel} | ${block.materialLabel}"
                                    ).forEach { line ->
                                        drawTxt(startX + 14f, cy, 9f, false, line, 15, 23, 42)
                                        cy += 15.5f
                                    }
                                    cy += 12f
                                    block.descriptionLines.forEach { line ->
                                        drawTxt(startX + 14f, cy, 8.8f, false, line, 71, 85, 105)
                                        cy += 13f
                                    }
                                }

                                is TorsionPdfBlock.KeyValueTable -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    var cy = cursorY + 16f
                                    if (block.title != null) {
                                        drawTxt(startX + 12f, cy, 10f, true, block.title, 15, 23, 42)
                                        cy += 16f
                                    }
                                    block.rows.forEach { (k, v) ->
                                        drawTxt(startX + 12f, cy, 9f, false, k, 71, 85, 105)
                                        drawTxt(startX + 215f, cy, 9f, true, v, 15, 23, 42)
                                        cy += 19f
                                    }
                                }

                                is TorsionPdfBlock.TechnicalDrawingBlock -> {
                                    val boxH = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(7, 12, 20)
                                    cs.addRect(startX, py(cursorY + boxH), width, boxH)
                                    cs.fill()

                                    val elevLeft = startX + width * 0.10f
                                    val elevRight = startX + width * 0.64f
                                    val cyMid = cursorY + boxH * 0.48f
                                    val halfH = 26f
                                    // Shaft rectangle vector outline
                                    cs.setStrokingColor(226, 232, 240)
                                    cs.setLineWidth(1.2f)
                                    cs.addRect(elevLeft, py(cyMid + halfH), elevRight - elevLeft, halfH * 2f)
                                    cs.stroke()
                                    // Torque direction indicator arcs/lines
                                    cs.setStrokingColor(255, 138, 0)
                                    cs.moveTo(elevLeft + 6f, py(cyMid - halfH - 12f))
                                    cs.lineTo(elevLeft + 6f, py(cyMid + halfH + 12f))
                                    cs.moveTo(elevRight - 6f, py(cyMid - halfH - 12f))
                                    cs.lineTo(elevRight - 6f, py(cyMid + halfH + 12f))
                                    cs.stroke()
                                    // Cross-section polygon approximation on right
                                    val secCx = startX + width * 0.86f
                                    val secR = 26f
                                    cs.setStrokingColor(255, 255, 255)
                                    cs.addRect(secCx - secR, py(cyMid + secR), secR * 2f, secR * 2f)
                                    cs.stroke()

                                    drawTxt((elevLeft + elevRight) * 0.5f - 45f, cursorY + 22f, 9f, true, "T = ${fmtPdfNum(block.torqueNm, 2)} N.m", 255, 167, 38)
                                    drawTxt((elevLeft + elevRight) * 0.5f - 50f, cursorY + boxH - 16f, 8.8f, true, "L = ${fmtPdfClean(block.lengthMm)} mm (theta=${fmtPdfNum(block.twistAngleDeg, 3)} deg)", 255, 255, 255)
                                }

                                is TorsionPdfBlock.FormulaStepBox -> {
                                    val h = block.estimatedHeight - 7f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 18f, 9.2f, true, "${block.stepNumber}. ${block.title}", 15, 23, 42)
                                    drawTxt(startX + 14f, cursorY + 38f, 9f, true, block.formula, 2, 132, 199)
                                    var cy = cursorY + 56f
                                    block.substitutedLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.8f, true, line, 15, 23, 42)
                                        cy += 13f
                                    }
                                    block.noteLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.4f, false, line, 71, 85, 105)
                                        cy += 11.5f
                                    }
                                }

                                is TorsionPdfBlock.VerificationTableHeader -> {
                                    drawTxt(startX + 10f, cursorY + 12f, 10.5f, true, block.title, 15, 23, 42)
                                    cs.setNonStrokingColor(30, 41, 59)
                                    cs.addRect(startX, py(cursorY + 42f), width, 20f)
                                    cs.fill()
                                    drawTxt(startX + 8f, cursorY + 35f, 8.5f, true, "Kontrol Kriteri", 255, 255, 255)
                                    drawTxt(startX + width * 0.36f, cursorY + 35f, 8.5f, true, "Hesaplanan", 255, 255, 255)
                                    drawTxt(startX + width * 0.68f, cursorY + 35f, 8.5f, true, "Sinir / Kriter", 255, 255, 255)
                                    drawTxt(endX - 48f, cursorY + 35f, 8.5f, true, "Durum", 255, 255, 255)
                                }

                                is TorsionPdfBlock.VerificationTableRow -> {
                                    drawTxt(startX + 8f, cursorY + 14f, 8.4f, block.isFinalRow, block.criterion, 30, 41, 59)
                                    drawTxt(startX + width * 0.36f, cursorY + 14f, 8.4f, true, block.computed, 15, 23, 42)
                                    drawTxt(startX + width * 0.68f, cursorY + 14f, 8.2f, false, block.limit, 71, 85, 105)
                                    drawTxt(endX - 48f, cursorY + 14f, 8.4f, true, if (block.passed) "UYGUN" else "SINIR DISI", if (block.passed) 22 else 220, if (block.passed) 163 else 38, if (block.passed) 74 else 38)
                                }

                                is TorsionPdfBlock.AlertBanner -> {
                                    val h = block.estimatedHeight - 7f
                                    cs.setNonStrokingColor(if (block.isSuitable) 240 else 254, if (block.isSuitable) 253 else 242, if (block.isSuitable) 244 else 242)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 17f, 9.8f, true, block.title, if (block.isSuitable) 22 else 220, if (block.isSuitable) 163 else 38, if (block.isSuitable) 74 else 38)
                                    var cy = cursorY + 32f
                                    block.bodyLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.8f, false, line, 30, 41, 59)
                                        cy += 13f
                                    }
                                }

                                is TorsionPdfBlock.BulletParagraphCard -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 16f, 9.8f, true, block.title, 15, 23, 42)
                                    var cy = cursorY + 32f
                                    block.lines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.5f, false, line, 71, 85, 105)
                                        cy += 13f
                                    }
                                }
                            }
                            cursorY += block.estimatedHeight
                        }

                        // Page footer with exact "Sayfa X / Y"
                        drawTxt(startX, 804f, 7.6f, false, "KAPLAN MEKANIK PRO - ${config.reportNumber} - Muhendislik dogrulama raporu.", 100, 116, 139)
                        drawTxt(endX - 75f, 814f, 8.8f, true, "Sayfa $pageNum / $totalPages", 15, 23, 42)
                    }
                }
                doc.save(targetFile)
            }
            GeneratedEngineeringPdf(
                file = targetFile,
                pageCount = totalPages,
                sizeBytes = targetFile.length(),
                pageSectionTitles = pageSectionTitles
            )
        } catch (err: Throwable) {
            err.printStackTrace()
            null
        }
    }
}
