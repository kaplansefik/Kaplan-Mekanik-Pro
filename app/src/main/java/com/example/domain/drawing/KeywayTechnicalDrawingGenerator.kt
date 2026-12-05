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
import com.example.domain.calculations.KeywayCalculationResult
import com.example.domain.calculations.KeywayType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.sqrt

object KeywayTechnicalDrawingGenerator {

    private fun fmtClean(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v)

    private fun fmtDec(v: Double, digits: Int = 2): String =
        String.format(Locale.US, "%.${digits}f", v)

    /**
     * Renders a parametric 2D mechanical drawing of Shaft + Parallel Key + Hub
     * (Left: Cross-Section View A-A showing d, b, h, t1, t2; Right: Longitudinal & Top View showing L, L_etkin, Form A/B/C).
     */
    fun createKeywayDrawingBitmap(result: KeywayCalculationResult): Bitmap {
        val width = 1400
        val height = 900
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Industrial Blueprint Dark Navy Background
        canvas.drawColor(Color.rgb(10, 15, 28))

        val paintBorder = Paint().apply {
            color = Color.rgb(51, 65, 85)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(20f, 20f, (width - 20).toFloat(), (height - 20).toFloat(), paintBorder)

        val paintGrid = Paint().apply {
            color = Color.argb(24, 255, 138, 0)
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

        val paintContour = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            isAntiAlias = true
        }
        val paintHub = Paint().apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            isAntiAlias = true
        }
        val paintKeyFill = Paint().apply {
            color = Color.argb(115, 255, 138, 0)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val paintKeyEdge = Paint().apply {
            color = Color.rgb(255, 179, 71)
            style = Paint.Style.STROKE
            strokeWidth = 3.0f
            isAntiAlias = true
        }
        val paintShaftFill = Paint().apply {
            color = Color.argb(38, 59, 130, 246)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val paintCenterLine = Paint().apply {
            color = Color.rgb(239, 68, 68)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(18f, 6f, 4f, 6f), 0f)
            isAntiAlias = true
        }
        val paintDim = Paint().apply {
            color = Color.rgb(250, 204, 21)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            isAntiAlias = true
        }
        val paintDimText = Paint().apply {
            color = Color.rgb(250, 204, 21)
            textSize = 19f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintLabel = Paint().apply {
            color = Color.rgb(241, 245, 249)
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintSubLabel = Paint().apply {
            color = Color.rgb(56, 189, 248)
            textSize = 17.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            isAntiAlias = true
        }

        // Header Banner inside Blueprint
        canvas.drawText(
            "KAPLAN MEKANİK PRO – ${result.keyType.shortCode} / ISO 773 KAMA & MİL-GÖBEK TEKNİK ÇİZİMİ",
            45f,
            58f,
            paintLabel
        )
        val lengthLabel = result.recommendedStandardLengthMm?.let { "${fmtClean(it)} mm" } ?: "Taslak"
        val effLenLabel = result.effectiveContactLengthMm?.let { " | L_etkin = ${fmtDec(it, 1)} mm" } ?: ""
        canvas.drawText(
            "Mil Ød = ${fmtClean(result.shaftDiameterMm)} mm | Kama (b×h) = ${fmtClean(result.keyWidthB_Mm)}×${fmtClean(result.keyHeightH_Mm)} mm | L = $lengthLabel$effLenLabel",
            45f,
            88f,
            paintSubLabel
        )

        val d = result.shaftDiameterMm.coerceIn(6.0, 200.0)
        val b = result.keyWidthB_Mm.coerceAtLeast(2.0)
        val h = result.keyHeightH_Mm.coerceAtLeast(2.0)
        val t1 = result.shaftDepthT1_Mm.coerceAtLeast(1.0)
        val t2 = result.hubDepthT2_Mm.coerceAtLeast(1.0)
        val lDisplay = (result.recommendedStandardLengthMm ?: (d * 1.4).coerceAtLeast(20.0))

        // ============================================================
        // LEFT VIEW: CROSS-SECTION (KESİT GÖRÜNÜŞ A-A)
        // ============================================================
        val cx = 335f
        val cy = 425f
        val maxRadiusPx = 148f
        val scaleSec = (maxRadiusPx * 2f) / d.toFloat()
        val rShaft = (d.toFloat() / 2f) * scaleSec
        val rHubOuter = (rShaft * 1.46f).coerceAtMost(220f)
        val bPx = max(18f, b.toFloat() * scaleSec)
        val t1Px = max(12f, t1.toFloat() * scaleSec)
        val t2Px = max(10f, t2.toFloat() * scaleSec)
        val hPx = t1Px + t2Px

        canvas.drawText("KESİT GÖRÜNÜŞ (A–A)", cx - 115f, 140f, paintLabel)

        // Hub Outer Circle
        canvas.drawCircle(cx, cy, rHubOuter, paintHub)

        // Shaft Fill + Contour
        canvas.drawCircle(cx, cy, rShaft, paintShaftFill)
        canvas.drawCircle(cx, cy, rShaft, paintContour)

        // Clear shaft rim across keyway notch before drawing keyway slot & key
        val halfB = bPx / 2f
        val dyIntersect = sqrt(max(1f, rShaft * rShaft - halfB * halfB))
        val keywayBottomY = cy - rShaft + t1Px
        val shaftRimTopY = cy - dyIntersect
        val paintNotchClear = Paint().apply {
            color = Color.rgb(10, 15, 28)
            style = Paint.Style.FILL
        }
        val hubSlotTopY = cy - rShaft - t2Px
        canvas.drawRect(cx - halfB, hubSlotTopY, cx + halfB, keywayBottomY, paintNotchClear)

        // Shaft keyway slot sides & bottom
        canvas.drawLine(cx - halfB, shaftRimTopY, cx - halfB, keywayBottomY, paintContour)
        canvas.drawLine(cx - halfB, keywayBottomY, cx + halfB, keywayBottomY, paintContour)
        canvas.drawLine(cx + halfB, keywayBottomY, cx + halfB, shaftRimTopY, paintContour)

        // Hub inner bore top keyway slot
        val hubPath = Path().apply {
            moveTo(cx - halfB, shaftRimTopY)
            lineTo(cx - halfB, hubSlotTopY)
            lineTo(cx + halfB, hubSlotTopY)
            lineTo(cx + halfB, shaftRimTopY)
        }
        canvas.drawPath(hubPath, paintHub)

        // Key Rectangle
        val keyTopY = keywayBottomY - hPx
        val keyRect = RectF(cx - halfB, keyTopY, cx + halfB, keywayBottomY)
        canvas.drawRect(keyRect, paintKeyFill)
        canvas.drawRect(keyRect, paintKeyEdge)

        // Centerlines
        canvas.drawLine(cx - rHubOuter - 24f, cy, cx + rHubOuter + 24f, cy, paintCenterLine)
        canvas.drawLine(cx, cy - rHubOuter - 28f, cx, cy + rHubOuter + 28f, paintCenterLine)

        // Dimension lines: d (shaft diameter)
        val dimY = cy + rHubOuter + 32f
        canvas.drawLine(cx - rShaft, cy, cx - rShaft, dimY + 8f, paintDim)
        canvas.drawLine(cx + rShaft, cy, cx + rShaft, dimY + 8f, paintDim)
        drawDimensionArrow(canvas, cx - rShaft, dimY, cx + rShaft, dimY, paintDim)
        canvas.drawText("Ød = ${fmtClean(d)} mm", cx - 72f, dimY + 26f, paintDimText)

        // Dimension: b (key width) at top
        val bDimY = keyTopY - 28f
        canvas.drawLine(cx - halfB, keyTopY, cx - halfB, bDimY - 8f, paintDim)
        canvas.drawLine(cx + halfB, keyTopY, cx + halfB, bDimY - 8f, paintDim)
        drawDimensionArrow(canvas, cx - halfB, bDimY, cx + halfB, bDimY, paintDim)
        canvas.drawText("b = ${fmtClean(b)} mm", cx - 55f, bDimY - 12f, paintDimText)

        // Dimension callouts for h, t1, t2 on the right side of section
        val noteX = cx + rHubOuter + 14f
        canvas.drawLine(cx + halfB, keyTopY, noteX - 6f, keyTopY, paintDim)
        canvas.drawLine(cx + halfB, keywayBottomY, noteX - 6f, keywayBottomY, paintDim)
        canvas.drawText("h = ${fmtClean(h)} mm", noteX, keyTopY + 12f, paintDimText)
        canvas.drawText("t₁ = ${fmtClean(t1)} mm", noteX, cy - rShaft + 18f, paintDimText)
        canvas.drawText("t₂ = ${fmtClean(t2)} mm", noteX, hubSlotTopY - 4f, paintDimText)

        // ============================================================
        // RIGHT VIEW: LONGITUDINAL / AXIAL VIEW (BOYLAMASINA GÖRÜNÜŞ)
        // ============================================================
        val rxStart = 765f
        val rxWidth = 560f
        val ryCenter = 385f
        val shaftHalfH = 88f

        canvas.drawText("BOYLAMASINA MİL, KAMA & GÖBEK GÖRÜNÜŞÜ", rxStart + 15f, 140f, paintLabel)

        // Shaft Body
        val shaftRect = RectF(rxStart, ryCenter - shaftHalfH, rxStart + rxWidth, ryCenter + shaftHalfH)
        canvas.drawRect(shaftRect, paintShaftFill)
        canvas.drawRect(shaftRect, paintContour)
        canvas.drawLine(rxStart - 22f, ryCenter, rxStart + rxWidth + 22f, ryCenter, paintCenterLine)

        // Hub Envelope & Key Length L scaled inside shaft
        val maxDrawSpan = rxWidth * 0.78f
        val hubLenActual = result.hubLengthMm?.takeIf { it > 0.0 }
        val refMaxLen = max(lDisplay, hubLenActual ?: lDisplay)
        val pxPerMmLong = (maxDrawSpan / refMaxLen.toFloat()).coerceIn(1.2f, 12f)
        val keyDrawW = (lDisplay.toFloat() * pxPerMmLong).coerceIn(72f, maxDrawSpan)
        val keyStartX = rxStart + (rxWidth - keyDrawW) / 2f
        val keyEndX = keyStartX + keyDrawW
        val keyViewH = 34f
        val keySideRect = RectF(
            keyStartX,
            ryCenter - shaftHalfH - keyViewH * 0.45f,
            keyEndX,
            ryCenter - shaftHalfH + keyViewH * 0.55f
        )

        // Draw Hub outline around shaft when hubLengthMm is entered
        if (hubLenActual != null) {
            val hubDrawW = (hubLenActual.toFloat() * pxPerMmLong).coerceIn(keyDrawW, rxWidth * 0.92f)
            val hubStartX = rxStart + (rxWidth - hubDrawW) / 2f
            val hubEndX = hubStartX + hubDrawW
            val hubOuterTop = ryCenter - shaftHalfH - 44f
            val hubOuterBot = ryCenter + shaftHalfH + 44f
            val paintHubDash = Paint(paintHub).apply {
                pathEffect = DashPathEffect(floatArrayOf(12f, 6f), 0f)
            }
            canvas.drawRect(RectF(hubStartX, hubOuterTop, hubEndX, ryCenter - shaftHalfH), paintHubDash)
            canvas.drawRect(RectF(hubStartX, ryCenter + shaftHalfH, hubEndX, hubOuterBot), paintHubDash)

            // Hub length dimension line above L
            val hubDimY = ryCenter - shaftHalfH - 108f
            canvas.drawLine(hubStartX, hubOuterTop, hubStartX, hubDimY - 6f, paintDim)
            canvas.drawLine(hubEndX, hubOuterTop, hubEndX, hubDimY - 6f, paintDim)
            drawDimensionArrow(canvas, hubStartX, hubDimY, hubEndX, hubDimY, paintDim)
            canvas.drawText("L_göbek = ${fmtClean(hubLenActual)} mm", hubStartX + 16f, hubDimY - 12f, paintSubLabel)
        }

        // Draw Form A (both rounded), Form B (square), or Form C (left rounded, right square)
        val sidePath = buildKeyEndShapePath(keySideRect, result.keyType)
        canvas.drawPath(sidePath, paintKeyFill)
        canvas.drawPath(sidePath, paintKeyEdge)

        // Top view inset below shaft showing exact end geometry + effective length L_etkin
        val topViewY = ryCenter + shaftHalfH + 80f
        val topViewB = 34f
        val topViewRect = RectF(keyStartX, topViewY, keyEndX, topViewY + topViewB)
        canvas.drawText(
            "Üst Görünüş (${result.keyType.shortCode})",
            rxStart + 15f,
            topViewY - 14f,
            paintSubLabel
        )
        val topPath = buildKeyEndShapePath(topViewRect, result.keyType)
        canvas.drawPath(topPath, paintKeyFill)
        canvas.drawPath(topPath, paintKeyEdge)

        // Effective length (L_etkin) bracket under Top View
        val effLen = result.effectiveContactLengthMm
        if (effLen != null) {
            val endFactor = if (effLen < lDisplay - 0.01) result.keyType.endDeductionFactorB else 0.0
            val totalRadiusPx = if (endFactor > 0.0) (topViewB / 2f) else 0f
            val effStartX = when (result.keyType) {
                KeywayType.PARALLEL_FORM_A, KeywayType.PARALLEL_FORM_C -> if (endFactor > 0.0) keyStartX + totalRadiusPx else keyStartX
                KeywayType.PARALLEL_FORM_B -> keyStartX
            }
            val effEndX = when (result.keyType) {
                KeywayType.PARALLEL_FORM_A -> if (endFactor > 0.0) keyEndX - totalRadiusPx else keyEndX
                KeywayType.PARALLEL_FORM_B, KeywayType.PARALLEL_FORM_C -> keyEndX
            }
            val effDimY = topViewY + topViewB + 26f
            canvas.drawLine(effStartX, topViewY + topViewB, effStartX, effDimY + 6f, paintDim)
            canvas.drawLine(effEndX, topViewY + topViewB, effEndX, effDimY + 6f, paintDim)
            drawDimensionArrow(canvas, effStartX, effDimY, effEndX, effDimY, paintDim)
            canvas.drawText("L_etkin = ${fmtDec(effLen, 1)} mm", effStartX + 10f, effDimY + 24f, paintDimText)
        }

        // Dimension L above shaft
        val lDimY = ryCenter - shaftHalfH - 64f
        canvas.drawLine(keyStartX, keySideRect.top, keyStartX, lDimY - 8f, paintDim)
        canvas.drawLine(keyEndX, keySideRect.top, keyEndX, lDimY - 8f, paintDim)
        drawDimensionArrow(canvas, keyStartX, lDimY, keyEndX, lDimY, paintDim)
        canvas.drawText("L = $lengthLabel", keyStartX + 18f, lDimY - 12f, paintDimText)

        // Title Block / Tolerances Footer Box
        val boxTop = 682f
        val infoRect = RectF(40f, boxTop, (width - 40).toFloat(), 862f)
        val paintBoxBg = Paint().apply {
            color = Color.rgb(15, 23, 42)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(infoRect, 12f, 12f, paintBoxBg)
        canvas.drawRoundRect(infoRect, 12f, 12f, paintContour)

        canvas.drawText("STANDART ÖLÇÜ VE MUKAVEMET ÖZETİ (${result.standardName})", 64f, boxTop + 34f, paintLabel)
        canvas.drawText(
            "• b = ${fmtClean(result.keyWidthB_Mm)} mm [${result.matchedStandard?.widthToleranceB ?: "h9/N9/JS9"}]  |  h = ${fmtClean(result.keyHeightH_Mm)} mm [${result.matchedStandard?.heightToleranceH ?: "h11"}]",
            64f,
            boxTop + 68f,
            paintSubLabel
        )
        canvas.drawText(
            "• t₁ = ${fmtClean(result.shaftDepthT1_Mm)} mm (${result.matchedStandard?.depthToleranceT1 ?: "+0.2/0"})  |  t₂ = ${fmtClean(result.hubDepthT2_Mm)} mm (${result.matchedStandard?.depthToleranceT2 ?: "+0.2/0"})  |  K_A = ${fmtDec(result.applicationFactorKa, 2)} (${result.operatingCondition.shortLabel})",
            64f,
            boxTop + 102f,
            paintSubLabel
        )
        val stressText = if (result.isLengthFinalized) {
            "• T=${fmtClean(result.torqueNm ?: 0.0)} N·m | p=${fmtDec(result.actualCrushingStressMpa ?: 0.0)}/${fmtDec(result.allowableCrushingMpa ?: 0.0, 1)} MPa | τ=${fmtDec(result.actualShearStressMpa ?: 0.0)}/${fmtDec(result.allowableShearMpa ?: 0.0, 1)} MPa | S=${fmtDec(result.overallSafetyFactor ?: 0.0)} | ${result.safetyStatusLabel}"
        } else {
            "• Tork, göbek uzunluğu ve malzeme gerilme sınırları girildiğinde p, τ ve S kontrolü güncellenir."
        }
        canvas.drawText(stressText, 64f, boxTop + 138f, paintDimText)
        canvas.drawText("KAPLAN MEKANİK PRO", width - 295f, boxTop + 34f, paintDimText)

        return bitmap
    }

    private fun buildKeyEndShapePath(rect: RectF, keyType: KeywayType): Path {
        val path = Path()
        val r = rect.height() / 2f
        when (keyType) {
            KeywayType.PARALLEL_FORM_B -> {
                path.addRect(rect, Path.Direction.CW)
            }
            KeywayType.PARALLEL_FORM_A -> {
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            KeywayType.PARALLEL_FORM_C -> {
                val rr = floatArrayOf(
                    r, r,   // top-left rounded
                    0f, 0f, // top-right square
                    0f, 0f, // bottom-right square
                    r, r    // bottom-left rounded
                )
                path.addRoundRect(rect, rr, Path.Direction.CW)
            }
        }
        return path
    }

    private fun drawDimensionArrow(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint) {
        canvas.drawLine(x1, y1, x2, y2, paint)
        val arrowLen = 10f
        val arrowH = 5f
        canvas.drawLine(x1, y1, x1 + arrowLen, y1 - arrowH, paint)
        canvas.drawLine(x1, y1, x1 + arrowLen, y1 + arrowH, paint)
        canvas.drawLine(x2, y2, x2 - arrowLen, y2 - arrowH, paint)
        canvas.drawLine(x2, y2, x2 - arrowLen, y2 + arrowH, paint)
    }

    fun buildKeywayShareText(result: KeywayCalculationResult): String = buildString {
        appendLine("KAPLAN MEKANİK PRO — Kama Hesaplama Raporu (${result.keyType.shortCode})")
        appendLine("------------------------------------------------")
        appendLine("Mil Çapı (d): ${fmtClean(result.shaftDiameterMm)} mm")
        appendLine("Kama Tipi: ${result.keyType.label}")
        appendLine("Kama Ölçüsü (b × h × L): ${fmtClean(result.keyWidthB_Mm)} × ${fmtClean(result.keyHeightH_Mm)} × ${result.recommendedStandardLengthMm?.let { "${fmtClean(it)} mm" } ?: "-"}")
        result.effectiveContactLengthMm?.let { appendLine("Etkin Temas Boyu (L_etkin): ${fmtDec(it, 2)} mm") }
        appendLine("Kanal Derinlikleri: t₁ = ${fmtClean(result.shaftDepthT1_Mm)} mm | t₂ = ${fmtClean(result.hubDepthT2_Mm)} mm")
        result.torqueNm?.let { appendLine("Tork (T): ${fmtClean(it)} N·m (K_A = ${fmtDec(result.applicationFactorKa, 2)} -> T_tasarım = ${fmtDec(result.designTorqueNm ?: it, 2)} N·m)") }
        result.hubLengthMm?.let { appendLine("Göbek Uzunluğu (L_göbek): ${fmtClean(it)} mm") }
        if (!result.shaftMaterialNote.isNullOrBlank()) appendLine("Mil Malzemesi: ${result.shaftMaterialNote}")
        if (!result.hubMaterialNote.isNullOrBlank()) appendLine("Göbek Malzemesi: ${result.hubMaterialNote}")
        result.actualCrushingStressMpa?.let { appendLine("Yüzey Basıncı (p): ${fmtDec(it)} MPa (p_em = ${fmtDec(result.allowableCrushingMpa ?: 0.0)} MPa)") }
        result.actualShearStressMpa?.let { appendLine("Kesme Gerilmesi (τ): ${fmtDec(it)} MPa (τ_em = ${fmtDec(result.allowableShearMpa ?: 0.0)} MPa)") }
        result.overallSafetyFactor?.let { appendLine("Minimum Emniyet Katsayısı (S): ${fmtDec(it)} (S_τ=${fmtDec(result.shearSafetyFactor ?: 0.0)}, S_c=${fmtDec(result.crushingSafetyFactor ?: 0.0)})") }
        appendLine("Uygunluk Durumu: ${result.safetyStatusLabel}")
        appendLine("Referans: ${result.designMethodSource}")
    }

    fun exportDrawingPng(context: Context, result: KeywayCalculationResult): File? {
        val bitmap = createKeywayDrawingBitmap(result)
        val dir = File(context.cacheDir, "drawings")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "Kama_Teknik_Cizim_d${result.shaftDiameterMm.toInt()}.png")
        return try {
            FileOutputStream(file).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - DIN 6885 Kama Teknik Çizimi")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Kama Teknik Çizimini Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generates a 2-page PDF engineering report (Page 1: inputs, standards, method/formulas, stresses, suitability;
     * Page 2: 2D CAD technical drawing) without launching an Intent chooser.
     */
    fun createKeywayPdfFile(context: Context, result: KeywayCalculationResult): File? {
        val bitmap = createKeywayDrawingBitmap(result)
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val file = File(reportsDir, "Kama_Secim_Raporu_${System.currentTimeMillis()}.pdf")
        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.getDefault()).format(Date())
        val pdfDoc = PdfDocument()

        return try {
            // ============================================================
            // PAGE 1: STRUCTURED CALCULATION & STRESS REPORT (Portrait A4)
            // ============================================================
            val page1Info = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page1 = pdfDoc.startPage(page1Info)
            val c1 = page1.canvas

            val headerBg = Paint().apply { color = Color.rgb(10, 20, 36) }
            c1.drawRect(0f, 0f, 595f, 78f, headerBg)
            val orangeStrip = Paint().apply { color = Color.rgb(255, 138, 0) }
            c1.drawRect(0f, 76f, 595f, 79f, orangeStrip)

            val pTitle = Paint().apply {
                color = Color.WHITE
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val pSub = Paint().apply {
                color = Color.rgb(255, 179, 71)
                textSize = 9.5f
                isAntiAlias = true
            }
            val pSecHead = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val pRowLabel = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 9.5f
                isAntiAlias = true
            }
            val pRowVal = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val pLine = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }

            c1.drawText("KAPLAN MEKANİK PRO", 28f, 29f, pTitle)
            c1.drawText("KAMA VE MİL–GÖBEK BAĞLANTISI MÜHENDİSLİK RAPORU (${result.keyType.shortCode})", 28f, 47f, pSub)
            c1.drawText("Tarih: $dateStr  |  Yöntem: DIN 6885-1 (Ölçü) + Roloff/Matek & DIN 6892-1 (Mukavemet)", 28f, 64f, pSub)

            var y = 102f
            fun drawRow(label: String, value: String) {
                c1.drawText(label, 30f, y, pRowLabel)
                c1.drawText(value.take(56), 255f, y, pRowVal)
                c1.drawLine(28f, y + 5f, 567f, y + 5f, pLine)
                y += 19f
            }

            c1.drawText("1. GİRİŞ VERİLERİ, MALZEME & STANDART ÖLÇÜLERİ", 28f, y, pSecHead)
            y += 16f
            drawRow("Standart Durumu", result.standardName)
            drawRow("Kama Tipi", result.keyType.label)
            drawRow("Mil Çapı (d)", "${fmtClean(result.shaftDiameterMm)} mm (${if (result.standardVerification.isDiameterInStandardRange) "Standart" else "Aralık Dışı"})")
            val sizeStr = "${fmtClean(result.keyWidthB_Mm)} × ${fmtClean(result.keyHeightH_Mm)} × " +
                (result.recommendedStandardLengthMm?.let { "${fmtClean(it)} mm" } ?: "Belirlenmedi")
            drawRow("Kama Ölçüsü (b × h × L)", sizeStr)
            drawRow("Etkin Temas Boyu (L_etkin) / h_temas", "${result.effectiveContactLengthMm?.let { "${fmtDec(it)} mm" } ?: "-"} / ${fmtDec(result.contactHeightMm)} mm")
            drawRow("Mil / Göbek Kanal Derinliği (t₁ / t₂)", "${fmtClean(result.shaftDepthT1_Mm)} mm / ${fmtClean(result.hubDepthT2_Mm)} mm")
            drawRow("Mil / Göbek Malzemesi", "${result.shaftMaterialNote ?: "-"} | ${result.hubMaterialNote ?: "-"}")
            drawRow("Çalışma Koşulu (K_A)", result.operatingCondition.label)
            drawRow("Ölçü Toleransları", result.tolerancesText)

            y += 10f
            c1.drawText("2. MUKAVEMET HESABI VE EMNİYET KONTROLÜ", 28f, y, pSecHead)
            y += 16f
            drawRow("Nominal / Tasarım Torku (T / T·K_A)", "${result.torqueNm?.let { "${fmtClean(it)} N·m" } ?: "-"} / ${result.designTorqueNm?.let { "${fmtDec(it)} N·m" } ?: "-"}")
            drawRow("Çevresel Kuvvet (F_t = 2T/d)", result.tangentialForceN?.let { "${fmtDec(it, 1)} N" } ?: "-")
            drawRow("Göbek Uzunluğu & Montaj Payı", "${result.hubLengthMm?.let { "${fmtClean(it)} mm" } ?: "-"} | ${result.assemblyClearanceMm?.let { "Pay: ${fmtDec(it, 1)} mm" } ?: "-"}")
            drawRow("Gerekli Boylar (L_kesme / L_ezilme)", "${result.requiredLengthShearMm?.let { "${fmtDec(it)} mm" } ?: "-"} / ${result.requiredLengthCrushingMm?.let { "${fmtDec(it)} mm" } ?: "-"}")
            drawRow("Yüzey Basıncı (p / p_em)", "${result.actualCrushingStressMpa?.let { fmtDec(it) } ?: "-"} / ${result.allowableCrushingMpa?.let { fmtDec(it) } ?: "-"} MPa")
            drawRow("Kesme Gerilmesi (τ / τ_em)", "${result.actualShearStressMpa?.let { fmtDec(it) } ?: "-"} / ${result.allowableShearMpa?.let { fmtDec(it) } ?: "-"} MPa")
            drawRow("Emniyet Katsayıları (S_τ / S_c / S_min)", "${result.shearSafetyFactor?.let { fmtDec(it) } ?: "-"} / ${result.crushingSafetyFactor?.let { fmtDec(it) } ?: "-"} / ${result.overallSafetyFactor?.let { fmtDec(it) } ?: "-"}")
            drawRow("Genel Uygunluk Değerlendirmesi", result.safetyStatusLabel)

            if (result.failedChecks.isNotEmpty()) {
                y += 6f
                val pErr = Paint().apply {
                    color = Color.rgb(185, 28, 28)
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                c1.drawText("UYARILAR / BAŞARISIZ KONTROLLER:", 28f, y, pErr)
                y += 13f
                for (fail in result.failedChecks) {
                    if (y > 760f) break
                    c1.drawText("• ${fail.take(96)}", 32f, y, pErr)
                    y += 12f
                }
            }

            y += 8f
            c1.drawText("3. FORMÜLLER, VARSAYIMLAR VE İŞLEM ADIMLARI", 28f, y, pSecHead)
            y += 14f
            for (line in result.formulaSteps.lines()) {
                if (y > 802f) break
                c1.drawText(line.take(102), 30f, y, pRowLabel)
                y += 12f
            }

            val paintFooter1 = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8f
                isAntiAlias = true
            }
            c1.drawText(
                "KAPLAN MEKANİK PRO | Sayfa 1/2 (Hesaplama Özeti) | 2D Teknik Çizim Sayfa 2'dedir.",
                28f,
                824f,
                paintFooter1
            )
            pdfDoc.finishPage(page1)

            // ============================================================
            // PAGE 2: 2D TECHNICAL DRAWING (Landscape A4)
            // ============================================================
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 2).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas

            val paintHeaderBg = Paint().apply { color = Color.rgb(10, 20, 36) }
            canvas.drawRect(0f, 0f, 842f, 55f, paintHeaderBg)

            canvas.drawText("KAPLAN MEKANİK PRO – ${result.keyType.shortCode} / ISO 773 2D KAMA & MİL TEKNİK ÇİZİMİ", 30f, 27f, pTitle)
            canvas.drawText("KESİT VE BOYLAMASINA GÖRÜNÜŞ | MÜHENDİSLİK ÇİZİMİ", 30f, 44f, pSub)
            canvas.drawText("Tarih: $dateStr", 690f, 27f, pSub)

            val destRect = RectF(30f, 65f, 812f, 545f)
            canvas.drawBitmap(bitmap, null, destRect, null)

            val paintFooter = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8f
                isAntiAlias = true
            }
            canvas.drawText(
                "KAPLAN MEKANİK PRO: Boyut/Tolerans DIN 6885-1 | Mukavemet Roloff/Matek & DIN 6892-1 esaslıdır.",
                30f,
                575f,
                paintFooter
            )

            pdfDoc.finishPage(page)

            FileOutputStream(file).use { fos ->
                pdfDoc.writeTo(fos)
            }
            file
        } catch (t: Throwable) {
            t.printStackTrace()
            createFallbackKeywayPdfWithPdfBox(
                context = context,
                targetFile = file,
                result = result,
                bitmap = bitmap,
                dateStr = dateStr
            )
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    private fun createFallbackKeywayPdfWithPdfBox(
        context: Context,
        targetFile: File,
        result: KeywayCalculationResult,
        bitmap: Bitmap,
        dateStr: String
    ): File? {
        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            PDDocument().use { doc ->
                // Page 1: Portrait A4 Engineering Report
                val page1 = PDPage(PDRectangle.A4)
                doc.addPage(page1)

                val sizeStr = "${fmtClean(result.keyWidthB_Mm)} x ${fmtClean(result.keyHeightH_Mm)} x " +
                    (result.recommendedStandardLengthMm?.let { "${fmtClean(it)} mm" } ?: "Belirlenmedi")
                val reportLines = mutableListOf(
                    "KAPLAN MEKANIK PRO - KAMA & MIL-GOBEK MUHENDISLIK RAPORU (${result.keyType.shortCode})",
                    "Tarih: $dateStr | Yontem: DIN 6885-1 (Olcu) + Roloff/Matek & DIN 6892-1 (Mukavemet)",
                    "------------------------------------------------------------------------------------------",
                    "1. GIRIS VERILERI, MALZEME & STANDART OLCULERI",
                    " - Standart Durumu: ${result.standardName}",
                    " - Kama Tipi: ${result.keyType.label}",
                    " - Mil Capi (d): ${fmtClean(result.shaftDiameterMm)} mm (${if (result.standardVerification.isDiameterInStandardRange) "Standart" else "Aralik Disi"})",
                    " - Kama Olcusu (b x h x L): $sizeStr",
                    " - Etkin Temas Boyu (L_etkin) / h_temas: ${result.effectiveContactLengthMm?.let { "${fmtDec(it)} mm" } ?: "-"} / ${fmtDec(result.contactHeightMm)} mm",
                    " - Kanal Derinlikleri (t1 / t2): ${fmtClean(result.shaftDepthT1_Mm)} mm / ${fmtClean(result.hubDepthT2_Mm)} mm",
                    " - Mil / Gobek Malzemesi: ${result.shaftMaterialNote ?: "-"} | ${result.hubMaterialNote ?: "-"}",
                    " - Calisma Kosulu (K_A): ${result.operatingCondition.label}",
                    " - Olcu Toleranslari: ${result.tolerancesText}",
                    "",
                    "2. MUKAVEMET HESABI VE EMNIYET KONTROLU",
                    " - Nominal / Tasarim Torku (T / T*K_A): ${result.torqueNm?.let { "${fmtClean(it)} N*m" } ?: "-"} / ${result.designTorqueNm?.let { "${fmtDec(it)} N*m" } ?: "-"}",
                    " - Cevresel Kuvvet (F_t = 2T/d): ${result.tangentialForceN?.let { "${fmtDec(it, 1)} N" } ?: "-"}",
                    " - Gobek Uzunlugu & Montaj Payi: ${result.hubLengthMm?.let { "${fmtClean(it)} mm" } ?: "-"} | ${result.assemblyClearanceMm?.let { "Pay: ${fmtDec(it, 1)} mm" } ?: "-"}",
                    " - Gerekli Boylar (L_kesme / L_ezilme): ${result.requiredLengthShearMm?.let { "${fmtDec(it)} mm" } ?: "-"} / ${result.requiredLengthCrushingMm?.let { "${fmtDec(it)} mm" } ?: "-"}",
                    " - Yuzey Basinci (p / p_em): ${result.actualCrushingStressMpa?.let { fmtDec(it) } ?: "-"} / ${result.allowableCrushingMpa?.let { fmtDec(it) } ?: "-"} MPa",
                    " - Kesme Gerilmesi (tau / tau_em): ${result.actualShearStressMpa?.let { fmtDec(it) } ?: "-"} / ${result.allowableShearMpa?.let { fmtDec(it) } ?: "-"} MPa",
                    " - Emniyet Katsayilari (S_tau / S_c / S_min): ${result.shearSafetyFactor?.let { fmtDec(it) } ?: "-"} / ${result.crushingSafetyFactor?.let { fmtDec(it) } ?: "-"} / ${result.overallSafetyFactor?.let { fmtDec(it) } ?: "-"}",
                    " - Genel Uygunluk Degerlendirmesi: ${result.safetyStatusLabel}"
                )
                if (result.failedChecks.isNotEmpty()) {
                    reportLines += ""
                    reportLines += "UYARILAR / BASARISIZ KONTROLLER:"
                    result.failedChecks.forEach { reportLines += " * $it" }
                }
                reportLines += ""
                reportLines += "3. FORMULLER, VARSAYIMLAR VE ISLEM ADIMLARI"
                result.formulaSteps.lines().forEach { reportLines += " $it" }

                PDPageContentStream(doc, page1).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 9.5f)
                    cs.newLineAtOffset(32f, 804f)
                    reportLines.take(50).forEach { line ->
                        cs.showText(toPdfAscii(line).take(98))
                        cs.newLineAtOffset(0f, -14.5f)
                    }
                    cs.endText()
                }

                // Page 2: Landscape A4 2D Technical Drawing
                val landscapeRect = PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width)
                val page2 = PDPage(landscapeRect)
                doc.addPage(page2)

                PDPageContentStream(doc, page2).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 12f)
                    cs.newLineAtOffset(30f, landscapeRect.height - 28f)
                    cs.showText(toPdfAscii("KAPLAN MEKANIK PRO - ${result.keyType.shortCode} / ISO 773 2D KAMA & MIL TEKNIK CIZIMI"))
                    cs.endText()

                    val embedded = runCatching { LosslessFactory.createFromImage(doc, bitmap) }.getOrNull()
                    if (embedded != null) {
                        cs.drawImage(embedded, 30f, 38f, landscapeRect.width - 60f, landscapeRect.height - 82f)
                    } else {
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 10f)
                        cs.newLineAtOffset(30f, landscapeRect.height - 64f)
                        cs.showText(toPdfAscii("Kesit ve Boylamasina Gorunus: d=${fmtClean(result.shaftDiameterMm)} mm, b x h x L=$sizeStr"))
                        cs.newLineAtOffset(0f, -16f)
                        cs.showText(toPdfAscii("t1=${fmtClean(result.shaftDepthT1_Mm)} mm, t2=${fmtClean(result.hubDepthT2_Mm)} mm, L_etkin=${result.effectiveContactLengthMm?.let { fmtDec(it) } ?: "-"} mm"))
                        cs.endText()
                    }
                }

                doc.save(targetFile)
            }
            targetFile
        } catch (fallbackErr: Throwable) {
            fallbackErr.printStackTrace()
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
            .replace("–", "-").replace("—", "-").replace("−", "-")
            .replace("°", " deg").replace("²", "^2").replace("³", "^3").replace("⁴", "^4")
            .replace("₁", "1").replace("₂", "2")
            .replace("×", "x").replace("·", "*").replace("±", "+/-")
            .replace("≥", ">=").replace("≤", "<=").replace("≠", "!=")
            .replace("π", "pi").replace("√", "sqrt")
            .replace("α", "alpha").replace("β", "beta").replace("Δ", "delta")
            .replace("σ", "sigma").replace("τ", "tau").replace("ρ", "rho")
            .replace("ε", "eps").replace("θ", "theta").replace("Ω", "Ohm").replace("µ", "u")
            .replace("̄", "")
        return mapped.filter { it.code in 32..126 }
    }

    fun generateKeywayPdf(context: Context, result: KeywayCalculationResult): File? {
        val file = createKeywayPdfFile(context, result) ?: return null
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - DIN 6885 Kama Seçimi PDF Raporu")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Kama PDF Raporunu Kaydet / Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            file
        }
    }
}
