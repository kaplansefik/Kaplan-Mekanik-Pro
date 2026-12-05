package com.example.domain.drawing

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GearDrawingParams(
    val isHelical: Boolean,
    val moduleMm: Double,
    val z1: Int,
    val z2: Int,
    val pressureAngleDeg: Double,
    val helixAngleDeg: Double = 0.0,
    val faceWidthMm: Double,
    val pitchDiameter1Mm: Double,
    val pitchDiameter2Mm: Double,
    val tipDiameter1Mm: Double,
    val tipDiameter2Mm: Double,
    val rootDiameter1Mm: Double,
    val rootDiameter2Mm: Double,
    val centerDistanceMm: Double,
    val boreDiameter1Mm: Double = (pitchDiameter1Mm * 0.38).coerceIn(10.0, 80.0),
    val boreDiameter2Mm: Double = (pitchDiameter2Mm * 0.38).coerceIn(12.0, 120.0),
    val gearRatio: Double = z2.toDouble() / z1.toDouble()
)

object GearTechnicalDrawingGenerator {

    /**
     * Renders a complete high-resolution 2D technical drawing bitmap (1400 x 900)
     * adhering to standard mechanical engineering drawing conventions (DIN / ISO).
     */
    fun createTechnicalDrawingBitmap(params: GearDrawingParams): Bitmap {
        val width = 1400
        val height = 950
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Industrial Carbon Background
        canvas.drawColor(Color.rgb(8, 10, 14))

        val paintBorder = Paint().apply {
            color = Color.rgb(60, 65, 77)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(20f, 20f, (width - 20).toFloat(), (height - 20).toFloat(), paintBorder)

        // Grid lines (subtle)
        val paintGrid = Paint().apply {
            color = Color.argb(24, 156, 163, 175)
            strokeWidth = 1f
        }
        var gx = 40f
        while (gx < width - 20) {
            canvas.drawLine(gx, 20f, gx, (height - 20).toFloat(), paintGrid)
            gx += 40f
        }
        var gy = 40f
        while (gy < height - 20) {
            canvas.drawLine(20f, gy, (width - 20).toFloat(), gy, paintGrid)
            gy += 40f
        }

        // Paints
        val paintContour = Paint().apply {
            color = Color.rgb(255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            isAntiAlias = true
        }

        val paintPitch = Paint().apply {
            color = Color.rgb(255, 138, 0) // Neon Orange
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            pathEffect = DashPathEffect(floatArrayOf(14f, 6f, 4f, 6f), 0f)
            isAntiAlias = true
        }

        val paintCenterLine = Paint().apply {
            color = Color.rgb(239, 68, 68) // Red Centerline
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(16f, 6f, 4f, 6f), 0f)
            isAntiAlias = true
        }

        val paintDim = Paint().apply {
            color = Color.rgb(156, 163, 175)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        val paintDimText = Paint().apply {
            color = Color.rgb(229, 231, 235)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintTitle = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val paintSubtitle = Paint().apply {
            color = Color.rgb(156, 163, 175)
            textSize = 12f
            isAntiAlias = true
        }

        // Title Header Block
        canvas.drawText("KAPLAN MEKANİK PRO – PARAMETRİK DİŞLİ TEKNİK ÇİZİMİ", 40f, 55f, paintTitle)
        val gearTypeStr = if (params.isHelical) "HELİSEL DİŞLİ ÇİFTİ KAVRAMA PLANI" else "DÜZ DİŞLİ ÇİFTİ KAVRAMA PLANI"
        canvas.drawText("TİP: $gearTypeStr | ISO 53 / DIN 867 STANDARDI", 40f, 75f, paintSubtitle)

        // 1. FRONT VIEW (ÖN GÖRÜNÜŞ - KAVRAMA VE DİŞ GEOMETRİSİ)
        val frontCenterX = 450f
        val frontCenterY = 460f

        val totalSpanMm = params.centerDistanceMm + (params.tipDiameter1Mm + params.tipDiameter2Mm) / 2.0
        val scale = (620f / totalSpanMm.toFloat()).coerceIn(1.2f, 4.5f)

        val r1Pitch = (params.pitchDiameter1Mm / 2.0 * scale).toFloat()
        val r2Pitch = (params.pitchDiameter2Mm / 2.0 * scale).toFloat()
        val r1Tip = (params.tipDiameter1Mm / 2.0 * scale).toFloat()
        val r2Tip = (params.tipDiameter2Mm / 2.0 * scale).toFloat()
        val r1Root = (params.rootDiameter1Mm / 2.0 * scale).toFloat().coerceAtLeast(10f)
        val r2Root = (params.rootDiameter2Mm / 2.0 * scale).toFloat().coerceAtLeast(10f)
        val r1Bore = (params.boreDiameter1Mm / 2.0 * scale).toFloat()
        val r2Bore = (params.boreDiameter2Mm / 2.0 * scale).toFloat()

        // Pinyon (Sol) ve Çark (Sağ) Merkezleri
        val meshPointX = frontCenterX
        val c1X = meshPointX - r1Pitch
        val c2X = meshPointX + r2Pitch
        val cY = frontCenterY

        // Pinyon Çizimi (Diş profili ve daireler)
        drawGearFront(canvas, c1X, cY, r1Root, r1Pitch, r1Tip, r1Bore, params.z1, paintContour, paintPitch, paintCenterLine)
        // Çark Çizimi
        drawGearFront(canvas, c2X, cY, r2Root, r2Pitch, r2Tip, r2Bore, params.z2, paintContour, paintPitch, paintCenterLine)

        // Merkez Çizgisi (İki eksen arası)
        canvas.drawLine(c1X - 30f, cY, c2X + 30f, cY, paintCenterLine)

        // Merkez Mesafesi Ölçülendirmesi
        val dimY = cY + r2Tip + 50f
        drawDimensionLine(canvas, c1X, c2X, dimY, "a = ${String.format("%.2f", params.centerDistanceMm)} mm", paintDim, paintDimText)

        // Pinyon & Çark Çap Ölçülendirmeleri
        drawVerticalDimension(canvas, c1X - r1Tip - 25f, cY - r1Tip, cY + r1Tip, "da₁ = ${String.format("%.1f", params.tipDiameter1Mm)}", paintDim, paintDimText)
        drawVerticalDimension(canvas, c2X + r2Tip + 25f, cY - r2Tip, cY + r2Tip, "da₂ = ${String.format("%.1f", params.tipDiameter2Mm)}", paintDim, paintDimText)

        // 2. SIDE VIEW (YAN KESİT GÖRÜNÜŞÜ)
        val sideX = 1000f
        val sideY = cY
        val faceW = (params.faceWidthMm * scale * 0.8f).toFloat().coerceIn(30f, 120f)

        // Pinyon Yan Kesiti (Üstte veya solda)
        val p1Top = sideY - r1Tip
        val p1Bottom = sideY + r1Tip
        canvas.drawRect(sideX, p1Top, sideX + faceW, p1Bottom, paintContour)
        // Mil deliği ve kama kesit çizgileri
        canvas.drawLine(sideX, sideY - r1Bore, sideX + faceW, sideY - r1Bore, paintPitch)
        canvas.drawLine(sideX, sideY + r1Bore, sideX + faceW, sideY + r1Bore, paintPitch)
        // Eksen çizgisi
        canvas.drawLine(sideX - 20f, sideY, sideX + faceW + 20f, sideY, paintCenterLine)

        // Yan görünüş genişlik ölçülendirmesi
        drawDimensionLine(canvas, sideX, sideX + faceW, p1Top - 30f, "b = ${params.faceWidthMm.toInt()} mm", paintDim, paintDimText)

        // Helis Açısı Göstergesi (Eğer helis dişli ise diş çizgisi eğimi)
        if (params.isHelical) {
            val paintHelixLine = Paint().apply {
                color = Color.rgb(251, 191, 36)
                strokeWidth = 2f
            }
            val stepY = (p1Bottom - p1Top) / 8f
            for (idx in 0..7) {
                val yLine = p1Top + idx * stepY
                canvas.drawLine(sideX + 5f, yLine, sideX + faceW - 5f, yLine + 12f, paintHelixLine)
            }
            canvas.drawText("β = ${params.helixAngleDeg}° (Helis Yönü)", sideX, p1Bottom + 25f, paintDimText)
        }

        // 3. PARAMETRELER VE BİLGİ TABLOSU (SAĞ ALT KÖŞE)
        val tableLeft = 900f
        val tableTop = 640f
        val tableRight = width - 40f
        val tableBottom = height - 40f

        val paintTableBg = Paint().apply {
            color = Color.rgb(17, 19, 23)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(tableLeft, tableTop, tableRight, tableBottom), 10f, 10f, paintTableBg)
        canvas.drawRoundRect(RectF(tableLeft, tableTop, tableRight, tableBottom), 10f, 10f, paintBorder)

        val paintTableText = Paint().apply {
            color = Color.rgb(212, 216, 223)
            textSize = 12.5f
            isAntiAlias = true
        }
        val paintTableBold = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        var ty = tableTop + 24f
        canvas.drawText("TEKNİK DİŞLİ PARAMETRELERİ", tableLeft + 16f, ty, paintTableBold)
        ty += 18f
        canvas.drawLine(tableLeft + 10f, ty, tableRight - 10f, ty, paintGrid)
        ty += 18f

        val specs = listOf(
            "Modül (m / mn)" to "${params.moduleMm} mm",
            "Diş Sayıları (Z1 / Z2)" to "${params.z1} / ${params.z2}",
            "Çevrim Oranı (i)" to String.format("%.3f", params.gearRatio),
            "Basınç Açısı (α)" to "${params.pressureAngleDeg}°",
            "Helis Açısı (β)" to "${params.helixAngleDeg}°",
            "Merkez Mesafesi (a)" to "${String.format("%.2f", params.centerDistanceMm)} mm",
            "Hatve Çapları (d1 / d2)" to "${String.format("%.1f", params.pitchDiameter1Mm)} / ${String.format("%.1f", params.pitchDiameter2Mm)} mm",
            "Dış Çaplar (da1 / da2)" to "${String.format("%.1f", params.tipDiameter1Mm)} / ${String.format("%.1f", params.tipDiameter2Mm)} mm",
            "Diş Genişliği (b)" to "${params.faceWidthMm} mm",
            "Çizen / Tasarım" to "Sefikking (KAPLAN MEKANİK)"
        )

        specs.forEach { (label, value) ->
            canvas.drawText("• $label:", tableLeft + 16f, ty, paintTableText)
            canvas.drawText(value, tableLeft + 250f, ty, paintTableBold)
            ty += 17f
        }

        // Disclaimer Note in Footer
        val paintDisclaimer = Paint().apply {
            color = Color.rgb(156, 163, 175)
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawText(
            "MÜHENDİSLİK NOTU: Bu çizim hesaplanan gerçek parametrelere dayalı 2D şematik teknik çizimdir. İmalat için ISO 1328 kalite sınıfı ve tolerans detayları eklenmelidir.",
            40f,
            (height - 35).toFloat(),
            paintDisclaimer
        )

        return bitmap
    }

    private fun drawGearFront(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rRoot: Float,
        rPitch: Float,
        rTip: Float,
        rBore: Float,
        teethCount: Int,
        paintContour: Paint,
        paintPitch: Paint,
        paintCenterLine: Paint
    ) {
        // Dış diş profilini parametrik diş formunda çiz
        val path = Path()
        val numTeeth = teethCount.coerceIn(8, 60)
        val angleStep = (2.0 * PI / numTeeth).toFloat()

        for (i in 0 until numTeeth) {
            val a0 = i * angleStep
            val a1 = a0 + angleStep * 0.25f
            val a2 = a0 + angleStep * 0.50f
            val a3 = a0 + angleStep * 0.75f
            val a4 = a0 + angleStep

            val x0 = cx + rRoot * cos(a0)
            val y0 = cy + rRoot * sin(a0)
            val x1 = cx + rTip * cos(a1)
            val y1 = cy + rTip * sin(a1)
            val x2 = cx + rTip * cos(a2)
            val y2 = cy + rTip * sin(a2)
            val x3 = cx + rRoot * cos(a3)
            val y3 = cy + rRoot * sin(a3)
            val x4 = cx + rRoot * cos(a4)
            val y4 = cy + rRoot * sin(a4)

            if (i == 0) path.moveTo(x0, y0)
            path.lineTo(x1, y1)
            path.lineTo(x2, y2)
            path.lineTo(x3, y3)
            path.lineTo(x4, y4)
        }
        path.close()
        canvas.drawPath(path, paintContour)

        // Hatve Dairesi (Kesikli Çizgi)
        canvas.drawCircle(cx, cy, rPitch, paintPitch)

        // Diş Dibi Dairesi
        val paintRoot = Paint(paintContour).apply { strokeWidth = 1f; color = Color.rgb(82, 88, 102) }
        canvas.drawCircle(cx, cy, rRoot, paintRoot)

        // Mil Deliği (Bore)
        canvas.drawCircle(cx, cy, rBore, paintContour)

        // Kama Kanalı (Keyway)
        val kwW = rBore * 0.35f
        val kwH = rBore * 0.20f
        canvas.drawRect(cx - kwW / 2f, cy - rBore - kwH, cx + kwW / 2f, cy - rBore, paintContour)

        // Merkez Artı Çizgisi
        canvas.drawLine(cx - rTip - 15f, cy, cx + rTip + 15f, cy, paintCenterLine)
        canvas.drawLine(cx, cy - rTip - 15f, cx, cy + rTip + 15f, paintCenterLine)
    }

    private fun drawDimensionLine(
        canvas: Canvas,
        x1: Float,
        x2: Float,
        y: Float,
        text: String,
        paintLine: Paint,
        paintText: Paint
    ) {
        // Ana ölçü çizgisi
        canvas.drawLine(x1, y, x2, y, paintLine)
        // Bağlantı uzatma çizgileri
        canvas.drawLine(x1, y - 10f, x1, y + 10f, paintLine)
        canvas.drawLine(x2, y - 10f, x2, y + 10f, paintLine)

        // Ok başları
        val arrowSize = 6f
        canvas.drawLine(x1, y, x1 + arrowSize, y - arrowSize / 2f, paintLine)
        canvas.drawLine(x1, y, x1 + arrowSize, y + arrowSize / 2f, paintLine)
        canvas.drawLine(x2, y, x2 - arrowSize, y - arrowSize / 2f, paintLine)
        canvas.drawLine(x2, y, x2 - arrowSize, y + arrowSize / 2f, paintLine)

        // Metin
        val textWidth = paintText.measureText(text)
        val textX = (x1 + x2) / 2f - textWidth / 2f
        canvas.drawText(text, textX, y - 6f, paintText)
    }

    private fun drawVerticalDimension(
        canvas: Canvas,
        x: Float,
        y1: Float,
        y2: Float,
        text: String,
        paintLine: Paint,
        paintText: Paint
    ) {
        canvas.drawLine(x, y1, x, y2, paintLine)
        canvas.drawLine(x - 8f, y1, x + 8f, y1, paintLine)
        canvas.drawLine(x - 8f, y2, x + 8f, y2, paintLine)

        val arrowSize = 6f
        canvas.drawLine(x, y1, x - arrowSize / 2f, y1 + arrowSize, paintLine)
        canvas.drawLine(x, y1, x + arrowSize / 2f, y1 + arrowSize, paintLine)
        canvas.drawLine(x, y2, x - arrowSize / 2f, y2 - arrowSize, paintLine)
        canvas.drawLine(x, y2, x + arrowSize / 2f, y2 - arrowSize, paintLine)

        canvas.save()
        canvas.rotate(-90f, x, (y1 + y2) / 2f)
        val textWidth = paintText.measureText(text)
        canvas.drawText(text, x - textWidth / 2f, (y1 + y2) / 2f - 6f, paintText)
        canvas.restore()
    }

    /**
     * Saves the 2D technical drawing as a PNG image and triggers Android share intent.
     */
    fun saveAndSharePng(context: Context, params: GearDrawingParams): File? {
        val bitmap = createTechnicalDrawingBitmap(params)
        val drawingsDir = File(context.cacheDir, "technical_drawings")
        if (!drawingsDir.exists()) drawingsDir.mkdirs()

        val fileName = "Dişli_Teknik_Cizim_${params.z1}x${params.z2}_m${params.moduleMm}.png"
        val file = File(drawingsDir, fileName)

        try {
            FileOutputStream(file).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - 2D Dişli Teknik Çizimi")
                putExtra(Intent.EXTRA_TEXT, "KAPLAN MEKANİK PRO 2D Dişli Teknik Çizimi ektedir.\nDeveloper: Sefikking")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Teknik Çizimi Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            return file
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Generates a complete PDF report embedding the 2D technical drawing alongside engineering parameters.
     */
    fun generateTechnicalDrawingPdf(context: Context, params: GearDrawingParams): File? {
        val bitmap = createTechnicalDrawingBitmap(params)

        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // Landscape A4 (842 x 595)
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas

        // Draw Header
        val paintHeaderBg = Paint().apply { color = Color.rgb(11, 13, 17) }
        canvas.drawRect(0f, 0f, 842f, 55f, paintHeaderBg)

        val paintTitle = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 9.5f
            isAntiAlias = true
        }

        canvas.drawText("KAPLAN MEKANİK PRO – 2D DİŞLİ TEKNİK ÇİZİM RAPORU", 30f, 28f, paintTitle)
        canvas.drawText("STANDART DİŞLİ GEOMETRİSİ & KAVRAMA PLANI | DEVELOPER: SEFIKKING", 30f, 44f, paintSub)

        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 680f, 28f, paintSub)
        canvas.drawText("Ölçek: Parametrik (CAD)", 680f, 44f, paintSub)

        // Draw Bitmap centered on page
        val destRect = RectF(30f, 65f, 812f, 545f)
        canvas.drawBitmap(bitmap, null, destRect, null)

        // Footer note
        val paintFooter = Paint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 8f
            isAntiAlias = true
        }
        canvas.drawText(
            "YASAL UYARI: Bu teknik çizim KAPLAN MEKANİK PRO mobil uygulaması tarafından hesaplama verileri esas alınarak üretilmiştir. Nihai imalat toleransları (DIN 3962 / ISO 1328) uygulanmalıdır.",
            30f,
            575f,
            paintFooter
        )

        pdfDoc.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val file = File(reportsDir, "Disli_Teknik_Cizim_${System.currentTimeMillis()}.pdf")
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
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - Dişli Teknik Çizim PDF Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Teknik Çizim PDF Raporunu Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
