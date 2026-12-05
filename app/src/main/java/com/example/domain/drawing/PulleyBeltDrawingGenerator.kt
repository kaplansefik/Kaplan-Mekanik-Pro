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
import com.example.data.repository.BeltCategory
import com.example.data.repository.BeltProfileSpec
import com.example.data.repository.SynchronousToothFamily
import com.example.domain.calculations.BeltDriveLayout
import com.example.domain.visualization3d.MeshPart
import com.example.domain.visualization3d.PartCategory
import com.example.domain.visualization3d.Triangle3D
import com.example.domain.visualization3d.Vec3
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class PulleyBeltDrawingParams(
    val driverDiameterMm: Double,
    val drivenDiameterMm: Double,
    val centerDistanceMm: Double,
    val theoreticalLengthMm: Double,
    val standardLengthMm: Int?,
    val layout: BeltDriveLayout,
    val profile: BeltProfileSpec,
    val beltCountOrRibs: Int,
    val beltWidthMm: Double,
    val inputRpm: Double,
    val outputRpm: Double,
    val peripheralSpeedMps: Double,
    val wrapAngleDeg: Double
)

object PulleyBeltDrawingGenerator {

    fun createTechnicalDrawingBitmap(params: PulleyBeltDrawingParams): Bitmap {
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

        // Blueprint grid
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

        val paintContour = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            isAntiAlias = true
        }
        val paintPulleyFill = Paint().apply {
            color = Color.rgb(29, 32, 40)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val paintBelt = Paint().apply {
            color = Color.rgb(255, 138, 0)
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }
        val paintBeltCore = Paint().apply {
            color = Color.rgb(255, 190, 92)
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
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
            color = Color.rgb(156, 163, 175)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            isAntiAlias = true
        }
        val paintDimText = Paint().apply {
            color = Color.rgb(229, 231, 235)
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintHeader = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Top Header Text
        canvas.drawText("KAPLAN MEKANİK PRO — KASNAK & KAYIŞ 2D TEKNİK ÇİZİM", 44f, 60f, paintHeader)
        canvas.drawText(
            "${params.layout.label.uppercase()} | PROFİL: ${params.profile.code} (${params.profile.standardRef})",
            44f,
            84f,
            paintSub
        )

        // Left Viewport: Front Assembly View (x: 50..880, y: 110..690)
        val viewLeft = 50f
        val viewTop = 115f
        val viewRight = 890f
        val viewBottom = 710f
        canvas.drawRect(viewLeft, viewTop, viewRight, viewBottom, paintBorder)
        canvas.drawText("ÖN GÖRÜNÜŞ (MONTAJ VE KAYIŞ YOLU)", viewLeft + 16f, viewTop + 26f, paintSub)

        val d1 = params.driverDiameterMm.coerceAtLeast(10.0)
        val d2 = params.drivenDiameterMm.coerceAtLeast(10.0)
        val cMm = params.centerDistanceMm.coerceAtLeast((d1 + d2) / 2.0 + 10.0)

        val maxDia = max(d1, d2)
        val totalSpanWidth = (d1 / 2.0 + cMm + d2 / 2.0)
        val availW = (viewRight - viewLeft) - 140f
        val availH = (viewBottom - viewTop) - 160f
        val pxPerMm = min(availW / totalSpanWidth.toFloat(), availH / maxDia.toFloat()).coerceIn(0.15f, 4.0f)

        val r1Px = (d1 / 2.0 * pxPerMm).toFloat()
        val r2Px = (d2 / 2.0 * pxPerMm).toFloat()
        val cPx = (cMm * pxPerMm).toFloat()

        val startX = viewLeft + ((viewRight - viewLeft) - (r1Px + cPx + r2Px)) / 2f + r1Px
        val centerY = (viewTop + viewBottom) / 2f - 10f
        val cx1 = startX
        val cx2 = startX + cPx

        // Tangent points for belt spans
        if (params.layout == BeltDriveLayout.OPEN) {
            val sinA = ((r2Px - r1Px) / cPx).coerceIn(-0.95f, 0.95f)
            val a = asin(sinA.toDouble())
            // Upper & lower tangent points on circle 1 and circle 2
            val x1Top = cx1 - (r1Px * sin(a)).toFloat()
            val y1Top = centerY - (r1Px * cos(a)).toFloat()
            val x2Top = cx2 - (r2Px * sin(a)).toFloat()
            val y2Top = centerY - (r2Px * cos(a)).toFloat()

            val x1Bot = cx1 - (r1Px * sin(a)).toFloat()
            val y1Bot = centerY + (r1Px * cos(a)).toFloat()
            val x2Bot = cx2 - (r2Px * sin(a)).toFloat()
            val y2Bot = centerY + (r2Px * cos(a)).toFloat()

            canvas.drawLine(x1Top, y1Top, x2Top, y2Top, paintBelt)
            canvas.drawLine(x1Bot, y1Bot, x2Bot, y2Bot, paintBelt)
            canvas.drawLine(x1Top, y1Top, x2Top, y2Top, paintBeltCore)
            canvas.drawLine(x1Bot, y1Bot, x2Bot, y2Bot, paintBeltCore)
        } else {
            val sinA = ((r2Px + r1Px) / cPx).coerceIn(-0.95f, 0.95f)
            val a = asin(sinA.toDouble())
            // Crossed spans
            val x1Top = cx1 + (r1Px * sin(a)).toFloat()
            val y1Top = centerY - (r1Px * cos(a)).toFloat()
            val x2Bot = cx2 - (r2Px * sin(a)).toFloat()
            val y2Bot = centerY + (r2Px * cos(a)).toFloat()

            val x1Bot = cx1 + (r1Px * sin(a)).toFloat()
            val y1Bot = centerY + (r1Px * cos(a)).toFloat()
            val x2Top = cx2 - (r2Px * sin(a)).toFloat()
            val y2Top = centerY - (r2Px * cos(a)).toFloat()

            canvas.drawLine(x1Top, y1Top, x2Bot, y2Bot, paintBelt)
            canvas.drawLine(x1Bot, y1Bot, x2Top, y2Top, paintBelt)
            canvas.drawLine(x1Top, y1Top, x2Bot, y2Bot, paintBeltCore)
            canvas.drawLine(x1Bot, y1Bot, x2Top, y2Top, paintBeltCore)
        }

        // Draw Pulleys
        drawPulleyFront(canvas, cx1, centerY, r1Px, params.profile, paintPulleyFill, paintContour, paintCenterLine)
        drawPulleyFront(canvas, cx2, centerY, r2Px, params.profile, paintPulleyFill, paintContour, paintCenterLine)

        // Wrap angle highlight on small pulley
        val smallX = if (r1Px <= r2Px) cx1 else cx2
        val smallR = min(r1Px, r2Px)
        val arcRect = RectF(smallX - smallR * 0.72f, centerY - smallR * 0.72f, smallX + smallR * 0.72f, centerY + smallR * 0.72f)
        val paintArc = Paint().apply {
            color = Color.rgb(245, 158, 11)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            isAntiAlias = true
        }
        val sweep = params.wrapAngleDeg.toFloat().coerceIn(40f, 220f)
        val startAngle = if (r1Px <= r2Px) 180f - sweep / 2f else -sweep / 2f
        canvas.drawArc(arcRect, startAngle, sweep, false, paintArc)

        // Center-to-center horizontal centerline & dimension C
        canvas.drawLine(cx1 - r1Px - 20f, centerY, cx2 + r2Px + 20f, centerY, paintCenterLine)
        val dimCy = viewBottom - 52f
        canvas.drawLine(cx1, centerY + 12f, cx1, dimCy + 10f, paintDim)
        canvas.drawLine(cx2, centerY + 12f, cx2, dimCy + 10f, paintDim)
        drawDimensionArrow(canvas, cx1, dimCy, cx2, dimCy, paintDim)
        canvas.drawText(
            "C = ${fmt(cMm, 1)} mm",
            (cx1 + cx2) / 2f - 62f,
            dimCy - 10f,
            paintDimText
        )

        // Diameter callouts
        canvas.drawText("D1 = ${fmt(d1, 1)} mm", cx1 - 60f, centerY - r1Px - 18f, paintDimText)
        canvas.drawText("(${fmt(params.inputRpm, 0)} d/dk)", cx1 - 52f, centerY + r1Px + 26f, paintDimText)
        canvas.drawText("D2 = ${fmt(d2, 1)} mm", cx2 - 60f, centerY - r2Px - 18f, paintDimText)
        canvas.drawText("(${fmt(params.outputRpm, 0)} d/dk)", cx2 - 52f, centerY + r2Px + 26f, paintDimText)

        // Belt length callout badge
        val stdTxt = params.standardLengthMm?.let { "$it mm (Std)" } ?: "Özel / Ön Hesap"
        canvas.drawText(
            "L_teorik = ${fmt(params.theoreticalLengthMm, 1)} mm  |  L_katalog = $stdTxt  |  θ1 = ${fmt(params.wrapAngleDeg, 1)}°",
            viewLeft + 18f,
            viewBottom - 16f,
            paintDimText
        )

        // Right Viewport: Cross-Section of Groove/Tooth & Belt Profile (x: 910..1360, y: 115..710)
        val secLeft = 910f
        val secTop = 115f
        val secRight = 1360f
        val secBottom = 710f
        canvas.drawRect(secLeft, secTop, secRight, secBottom, paintBorder)
        canvas.drawText("KASNAK KANAL / DİŞ KESİTİ", secLeft + 16f, secTop + 26f, paintSub)

        drawProfileSectionDetail(
            canvas = canvas,
            area = RectF(secLeft + 24f, secTop + 55f, secRight - 24f, secBottom - 130f),
            profile = params.profile,
            countOrRibs = params.beltCountOrRibs,
            beltWidthMm = params.beltWidthMm,
            paintContour = paintContour,
            paintBelt = paintBelt,
            paintDimText = paintDimText,
            paintDim = paintDim
        )

        // Bottom Title Block (Antet): y: 730..910
        val titleTop = 730f
        val titleBottom = 915f
        canvas.drawRect(50f, titleTop, 1360f, titleBottom, paintBorder)
        canvas.drawLine(720f, titleTop, 720f, titleBottom, paintBorder)
        canvas.drawLine(1060f, titleTop, 1060f, titleBottom, paintBorder)

        canvas.drawText("KAYIŞ & KASNAK TEKNİK ÖZETİ", 70f, titleTop + 28f, paintSub)
        canvas.drawText("Profil / Tip: ${params.profile.displayName}", 70f, titleTop + 56f, paintDimText)
        canvas.drawText(
            "Kesit: ${fmt(params.profile.topWidthMm, 1)} × ${fmt(params.profile.heightMm, 1)} mm  |  Adet/Genişlik: ${formatCountLabel(params)}",
            70f,
            titleTop + 82f,
            paintDimText
        )
        canvas.drawText(
            "Oran i = ${fmt(d2 / d1, 3)}  |  Çevre Hızı v = ${fmt(params.peripheralSpeedMps, 2)} m/s",
            70f,
            titleTop + 108f,
            paintDimText
        )
        canvas.drawText(
            "Katalog Kaynağı: ${params.profile.manufacturer} (${params.profile.updateDate})",
            70f,
            titleTop + 136f,
            paintDimText
        )

        canvas.drawText("ÖLÇÜ TABLOSU", 740f, titleTop + 28f, paintSub)
        canvas.drawText("D1 = ${fmt(d1, 1)} mm", 740f, titleTop + 58f, paintDimText)
        canvas.drawText("D2 = ${fmt(d2, 1)} mm", 740f, titleTop + 84f, paintDimText)
        canvas.drawText("C  = ${fmt(cMm, 1)} mm", 740f, titleTop + 110f, paintDimText)
        canvas.drawText("L  = ${params.standardLengthMm ?: params.theoreticalLengthMm.toInt()} mm", 740f, titleTop + 136f, paintDimText)

        canvas.drawText("KAPLAN MEKANİK PRO", 1080f, titleTop + 42f, paintHeader)
        canvas.drawText("Parametrik CAD Çizimi", 1080f, titleTop + 72f, paintSub)
        canvas.drawText("Standart: ${params.profile.standardRef}", 1080f, titleTop + 102f, paintDimText)
        val dateStr = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 1080f, titleTop + 132f, paintDimText)

        return bitmap
    }

    private fun drawPulleyFront(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radiusPx: Float,
        profile: BeltProfileSpec,
        paintFill: Paint,
        paintContour: Paint,
        paintCenterLine: Paint
    ) {
        canvas.drawCircle(cx, cy, radiusPx, paintFill)
        canvas.drawCircle(cx, cy, radiusPx, paintContour)

        // Inner web rim
        if (radiusPx > 20f) {
            val innerPaint = Paint(paintContour).apply {
                color = Color.rgb(107, 114, 128)
                strokeWidth = 1.6f
            }
            canvas.drawCircle(cx, cy, radiusPx * 0.78f, innerPaint)
            // Hub & bore
            val hubR = (radiusPx * 0.28f).coerceAtLeast(8f)
            val boreR = (radiusPx * 0.14f).coerceAtLeast(4f)
            canvas.drawCircle(cx, cy, hubR, innerPaint)
            canvas.drawCircle(cx, cy, boreR, paintContour)

            // Synchronous tooth notches indicator around outer circumference
            if (profile.category == BeltCategory.SYNCHRONOUS && radiusPx > 22f) {
                val toothCount = (radiusPx * 0.85f).toInt().coerceIn(14, 42)
                val toothPaint = Paint().apply {
                    color = Color.rgb(156, 163, 175)
                    strokeWidth = 1.4f
                }
                for (i in 0 until toothCount) {
                    val ang = (2.0 * PI * i) / toothCount
                    val xOut = cx + radiusPx * cos(ang).toFloat()
                    val yOut = cy + radiusPx * sin(ang).toFloat()
                    val xIn = cx + (radiusPx - 4f) * cos(ang).toFloat()
                    val yIn = cy + (radiusPx - 4f) * sin(ang).toFloat()
                    canvas.drawLine(xIn, yIn, xOut, yOut, toothPaint)
                }
            }
        }
        canvas.drawLine(cx, cy - radiusPx - 12f, cx, cy + radiusPx + 12f, paintCenterLine)
    }

    private fun drawProfileSectionDetail(
        canvas: Canvas,
        area: RectF,
        profile: BeltProfileSpec,
        countOrRibs: Int,
        beltWidthMm: Double,
        paintContour: Paint,
        paintBelt: Paint,
        paintDimText: Paint,
        paintDim: Paint
    ) {
        val midX = area.centerX()
        val topY = area.top + 35f
        val rimFill = Paint().apply {
            color = Color.rgb(35, 38, 46)
            style = Paint.Style.FILL
        }
        val beltFill = Paint().apply {
            color = Color.argb(170, 255, 138, 0)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val beltOutline = Paint().apply {
            color = Color.rgb(255, 179, 71)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            isAntiAlias = true
        }

        when (profile.category) {
            BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V -> {
                val channels = countOrRibs.coerceIn(1, 5)
                val pitchPx = min(68f, (area.width() - 40f) / channels)
                val totalW = channels * pitchPx + 24f
                val startX = midX - totalW / 2f + 12f
                val grooveW = pitchPx * 0.72f
                val grooveBottomW = grooveW * 0.42f
                val grooveDepth = 52f
                val rimBaseY = topY + 125f

                // Draw pulley grooved rim polygon
                val rimPath = Path()
                rimPath.moveTo(startX - 16f, topY + 45f)
                for (i in 0 until channels) {
                    val cx = startX + i * pitchPx + pitchPx / 2f
                    rimPath.lineTo(cx - grooveW / 2f, topY + 45f)
                    rimPath.lineTo(cx - grooveBottomW / 2f, topY + 45f + grooveDepth)
                    rimPath.lineTo(cx + grooveBottomW / 2f, topY + 45f + grooveDepth)
                    rimPath.lineTo(cx + grooveW / 2f, topY + 45f)
                }
                rimPath.lineTo(startX + channels * pitchPx + 16f, topY + 45f)
                rimPath.lineTo(startX + channels * pitchPx + 16f, rimBaseY)
                rimPath.lineTo(startX - 16f, rimBaseY)
                rimPath.close()
                canvas.drawPath(rimPath, rimFill)
                canvas.drawPath(rimPath, paintContour)

                // Draw V-belts seated inside grooves
                for (i in 0 until channels) {
                    val cx = startX + i * pitchPx + pitchPx / 2f
                    val bPath = Path().apply {
                        moveTo(cx - grooveW * 0.49f, topY + 32f)
                        lineTo(cx + grooveW * 0.49f, topY + 32f)
                        lineTo(cx + grooveBottomW * 0.48f, topY + 32f + grooveDepth * 0.85f)
                        lineTo(cx - grooveBottomW * 0.48f, topY + 32f + grooveDepth * 0.85f)
                        close()
                    }
                    canvas.drawPath(bPath, beltFill)
                    canvas.drawPath(bPath, beltOutline)
                }

                canvas.drawText("V-Kanal Açısı β = ${fmt(profile.grooveAngleDeg, 0)}°", area.left + 12f, rimBaseY + 36f, paintDimText)
                canvas.drawText("Kanal Adımı e = ${fmt(profile.groovePitchMm ?: 15.0, 1)} mm", area.left + 12f, rimBaseY + 62f, paintDimText)
                canvas.drawText("Kanal Sayısı z = $countOrRibs", area.left + 12f, rimBaseY + 88f, paintDimText)
            }
            BeltCategory.POLY_V -> {
                val ribs = countOrRibs.coerceIn(4, 12)
                val ribW = min(28f, (area.width() - 40f) / ribs)
                val startX = midX - (ribs * ribW) / 2f
                val rimBaseY = topY + 125f

                val rimPath = Path()
                rimPath.moveTo(startX - 16f, topY + 48f)
                for (i in 0 until ribs) {
                    val x0 = startX + i * ribW
                    rimPath.lineTo(x0, topY + 48f)
                    rimPath.lineTo(x0 + ribW / 2f, topY + 76f)
                    rimPath.lineTo(x0 + ribW, topY + 48f)
                }
                rimPath.lineTo(startX + ribs * ribW + 16f, topY + 48f)
                rimPath.lineTo(startX + ribs * ribW + 16f, rimBaseY)
                rimPath.lineTo(startX - 16f, rimBaseY)
                rimPath.close()
                canvas.drawPath(rimPath, rimFill)
                canvas.drawPath(rimPath, paintContour)

                // Poly-V continuous belt backing + ribs
                val beltPath = Path().apply {
                    moveTo(startX, topY + 26f)
                    lineTo(startX + ribs * ribW, topY + 26f)
                    lineTo(startX + ribs * ribW, topY + 46f)
                    for (i in (ribs - 1) downTo 0) {
                        val x0 = startX + i * ribW
                        lineTo(x0 + ribW / 2f, topY + 72f)
                        lineTo(x0, topY + 46f)
                    }
                    close()
                }
                canvas.drawPath(beltPath, beltFill)
                canvas.drawPath(beltPath, beltOutline)

                canvas.drawText("Poly-V Yiv Açısı = 40°", area.left + 12f, rimBaseY + 36f, paintDimText)
                canvas.drawText("Yiv Adımı = ${fmt(profile.groovePitchMm ?: 3.56, 2)} mm • $countOrRibs Yiv", area.left + 12f, rimBaseY + 62f, paintDimText)
                canvas.drawText("Toplam Genişlik = ${fmt(beltWidthMm, 1)} mm", area.left + 12f, rimBaseY + 88f, paintDimText)
            }
            BeltCategory.SYNCHRONOUS -> {
                val teeth = 6
                val step = (area.width() - 60f) / teeth
                val startX = area.left + 30f
                val baseY = topY + 115f

                // Toothed pulley linear pitch representation + synchronous belt teeth
                val pPath = Path()
                pPath.moveTo(startX, baseY)
                val bPath = Path()
                bPath.moveTo(startX, topY + 18f)
                bPath.lineTo(startX + teeth * step, topY + 18f)
                bPath.lineTo(startX + teeth * step, topY + 46f)

                val isTrap = profile.syncFamily == SynchronousToothFamily.TRAPEZOIDAL
                for (i in 0 until teeth) {
                    val x0 = startX + i * step
                    pPath.lineTo(x0 + step * 0.22f, baseY)
                    if (isTrap) {
                        pPath.lineTo(x0 + step * 0.32f, topY + 56f)
                        pPath.lineTo(x0 + step * 0.68f, topY + 56f)
                        pPath.lineTo(x0 + step * 0.78f, baseY)
                    } else {
                        pPath.quadTo(x0 + step * 0.50f, topY + 46f, x0 + step * 0.78f, baseY)
                    }
                }
                pPath.lineTo(startX + teeth * step, baseY)
                pPath.lineTo(startX + teeth * step, baseY + 32f)
                pPath.lineTo(startX, baseY + 32f)
                pPath.close()
                canvas.drawPath(pPath, rimFill)
                canvas.drawPath(pPath, paintContour)

                // Belt body across teeth
                val beltRect = RectF(startX, topY + 18f, startX + teeth * step, topY + 52f)
                canvas.drawRect(beltRect, beltFill)
                canvas.drawRect(beltRect, beltOutline)

                canvas.drawText("Diş Adımı p = ${fmt(profile.toothPitchMm ?: 8.0, 2)} mm", area.left + 12f, baseY + 62f, paintDimText)
                canvas.drawText("Profil Ailesi: ${profile.syncFamily?.label ?: "Senkron"}", area.left + 12f, baseY + 88f, paintDimText)
                canvas.drawText("Kayış Genişliği = ${fmt(beltWidthMm, 1)} mm", area.left + 12f, baseY + 114f, paintDimText)
            }
            BeltCategory.FLAT -> {
                val rimW = area.width() - 80f
                val startX = midX - rimW / 2f
                val rimTop = topY + 65f
                val rimBot = topY + 130f

                // Crowned flat pulley profile
                val crownPath = Path().apply {
                    moveTo(startX, rimTop + 8f)
                    quadTo(midX, rimTop - 6f, startX + rimW, rimTop + 8f)
                    lineTo(startX + rimW, rimBot)
                    lineTo(startX, rimBot)
                    close()
                }
                canvas.drawPath(crownPath, rimFill)
                canvas.drawPath(crownPath, paintContour)

                // Flat belt sitting over crown
                val beltPath = Path().apply {
                    moveTo(startX + 14f, rimTop - 10f)
                    quadTo(midX, rimTop - 20f, startX + rimW - 14f, rimTop - 10f)
                    lineTo(startX + rimW - 14f, rimTop + 4f)
                    quadTo(midX, rimTop - 6f, startX + 14f, rimTop + 4f)
                    close()
                }
                canvas.drawPath(beltPath, beltFill)
                canvas.drawPath(beltPath, beltOutline)

                canvas.drawText("Bombeli (Crowned) Düz Kasnak", area.left + 12f, rimBot + 36f, paintDimText)
                canvas.drawText("Kayış Kalınlığı = ${fmt(profile.heightMm, 1)} mm", area.left + 12f, rimBot + 62f, paintDimText)
                canvas.drawText("Kayış Genişliği = ${fmt(beltWidthMm, 0)} mm", area.left + 12f, rimBot + 88f, paintDimText)
            }
        }
        drawDimensionArrow(canvas, area.left + 20f, area.bottom - 12f, area.right - 20f, area.bottom - 12f, paintDim)
    }

    private fun drawDimensionArrow(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint) {
        canvas.drawLine(x1, y1, x2, y2, paint)
        canvas.drawLine(x1, y1, x1 + 10f, y1 - 5f, paint)
        canvas.drawLine(x1, y1, x1 + 10f, y1 + 5f, paint)
        canvas.drawLine(x2, y2, x2 - 10f, y2 - 5f, paint)
        canvas.drawLine(x2, y2, x2 - 10f, y2 + 5f, paint)
    }

    /**
     * Builds a closed 3D assembly mesh (Pulley 1, Pulley 2, Belt Loop, Shafts)
     * compatible with Scene3DRenderer so Tab 6 provides an interactive 3D view.
     */
    fun buildPulleyBelt3DParts(params: PulleyBeltDrawingParams): List<MeshPart> {
        val rawC = params.centerDistanceMm.toFloat().coerceAtLeast(80f)
        val rawD1 = params.driverDiameterMm.toFloat().coerceAtLeast(30f)
        val rawD2 = params.drivenDiameterMm.toFloat().coerceAtLeast(30f)

        // Normalize into comfortable 3D viewport units (~120 unit total width)
        val totalSpan = rawD1 / 2f + rawC + rawD2 / 2f
        val scale = 110f / max(totalSpan, 80f)
        val r1 = (rawD1 / 2f * scale).coerceAtLeast(10f)
        val r2 = (rawD2 / 2f * scale).coerceAtLeast(10f)
        val c = rawC * scale

        val x1 = -c / 2f
        val x2 = c / 2f
        val faceWidth = (params.beltWidthMm.toFloat() * scale * 1.4f).coerceIn(14f, 36f)
        val grooveCount = if (params.profile.category == BeltCategory.FLAT) 0 else params.beltCountOrRibs.coerceIn(1, 5)

        val p1Tris = buildPulleyWheel3DMesh(
            center = Vec3(x1, 0f, 0f),
            radius = r1,
            width = faceWidth,
            grooves = grooveCount,
            isSynchronous = params.profile.category == BeltCategory.SYNCHRONOUS,
            rimColor = 0xFF525866.toInt(),
            grooveColor = 0xFF1D2028.toInt()
        )
        val p2Tris = buildPulleyWheel3DMesh(
            center = Vec3(x2, 0f, 0f),
            radius = r2,
            width = faceWidth,
            grooves = grooveCount,
            isSynchronous = params.profile.category == BeltCategory.SYNCHRONOUS,
            rimColor = 0xFF7D8594.toInt(),
            grooveColor = 0xFF2D3139.toInt()
        )
        val shaft1Tris = buildCylinderZ(Vec3(x1, 0f, 0f), (r1 * 0.28f).coerceAtLeast(3.5f), faceWidth * 2.1f, 18, 0xFFD4D8DF.toInt())
        val shaft2Tris = buildCylinderZ(Vec3(x2, 0f, 0f), (r2 * 0.28f).coerceAtLeast(3.5f), faceWidth * 2.1f, 18, 0xFFD4D8DF.toInt())
        val beltTris = buildBeltLoop3DMesh(
            x1 = x1, r1 = r1,
            x2 = x2, r2 = r2,
            beltWidth = faceWidth * 0.72f,
            beltThickness = (params.profile.heightMm.toFloat() * scale * 1.5f).coerceIn(2.2f, 6.0f),
            crossed = params.layout == BeltDriveLayout.CROSSED,
            colorArgb = 0xFFFF8A00.toInt()
        )

        return listOf(
            MeshPart(
                id = "pulley_1",
                name = "Sürücü Kasnak D1 (${fmt(params.driverDiameterMm, 0)} mm)",
                category = PartCategory.GEAR,
                description = "Giriş kasnağı — ${fmt(params.inputRpm, 0)} d/dk",
                triangles = p1Tris,
                explodeOffset = Vec3(-12f, 0f, -24f)
            ),
            MeshPart(
                id = "pulley_2",
                name = "Sürülen Kasnak D2 (${fmt(params.drivenDiameterMm, 0)} mm)",
                category = PartCategory.COVER,
                description = "Çıkış kasnağı — ${fmt(params.outputRpm, 0)} d/dk",
                triangles = p2Tris,
                explodeOffset = Vec3(12f, 0f, -24f)
            ),
            MeshPart(
                id = "belt",
                name = "Kayış (${params.profile.code})",
                category = PartCategory.FASTENER,
                description = "${params.layout.label} • L=${params.standardLengthMm ?: params.theoreticalLengthMm.toInt()} mm",
                triangles = beltTris,
                explodeOffset = Vec3(0f, 16f, 26f)
            ),
            MeshPart(
                id = "shafts",
                name = "Tahrik & Tahrik Edilen Miller",
                category = PartCategory.SHAFT,
                description = "Eksenler arası mesafe C = ${fmt(params.centerDistanceMm, 1)} mm",
                triangles = shaft1Tris + shaft2Tris,
                explodeOffset = Vec3(0f, 0f, -38f)
            )
        )
    }

    private fun buildPulleyWheel3DMesh(
        center: Vec3,
        radius: Float,
        width: Float,
        grooves: Int,
        isSynchronous: Boolean,
        rimColor: Int,
        grooveColor: Int
    ): List<Triangle3D> {
        val tris = mutableListOf<Triangle3D>()
        val segs = if (isSynchronous) 36 else 32
        val halfW = width / 2f

        // Outer cylinder segments (with tooth relief if synchronous or V groove rings)
        val bandCount = if (grooves > 0 && !isSynchronous) (grooves * 2 + 1) else 1
        val bandW = width / bandCount

        for (b in 0 until bandCount) {
            val z0 = -halfW + b * bandW
            val z1 = z0 + bandW
            val isGrooveBand = (grooves > 0 && !isSynchronous && b % 2 == 1)
            val rBand = if (isGrooveBand) radius * 0.91f else radius
            val cBand = if (isGrooveBand) grooveColor else rimColor

            for (i in 0 until segs) {
                val a0 = (2.0 * PI * i / segs).toFloat()
                val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
                val r0 = if (isSynchronous && i % 2 == 0) radius * 0.94f else rBand
                val r1 = if (isSynchronous && (i + 1) % 2 == 0) radius * 0.94f else rBand

                val p00 = center + Vec3(r0 * cos(a0), r0 * sin(a0), z0)
                val p10 = center + Vec3(r1 * cos(a1), r1 * sin(a1), z0)
                val p11 = center + Vec3(r1 * cos(a1), r1 * sin(a1), z1)
                val p01 = center + Vec3(r0 * cos(a0), r0 * sin(a0), z1)

                tris.add(Triangle3D(p00, p10, p11, cBand))
                tris.add(Triangle3D(p00, p11, p01, cBand))
            }
        }

        // Front and back discs
        val boreR = radius * 0.28f
        for (i in 0 until segs) {
            val a0 = (2.0 * PI * i / segs).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
            val cos0 = cos(a0); val sin0 = sin(a0)
            val cos1 = cos(a1); val sin1 = sin(a1)

            // Front face (+halfW)
            val fIn0 = center + Vec3(boreR * cos0, boreR * sin0, halfW)
            val fOut0 = center + Vec3(radius * cos0, radius * sin0, halfW)
            val fOut1 = center + Vec3(radius * cos1, radius * sin1, halfW)
            val fIn1 = center + Vec3(boreR * cos1, boreR * sin1, halfW)
            tris.add(Triangle3D(fIn0, fOut0, fOut1, rimColor))
            tris.add(Triangle3D(fIn0, fOut1, fIn1, rimColor))

            // Back face (-halfW)
            val bIn0 = center + Vec3(boreR * cos0, boreR * sin0, -halfW)
            val bOut0 = center + Vec3(radius * cos0, radius * sin0, -halfW)
            val bOut1 = center + Vec3(radius * cos1, radius * sin1, -halfW)
            val bIn1 = center + Vec3(boreR * cos1, boreR * sin1, -halfW)
            tris.add(Triangle3D(bIn0, bOut1, bOut0, rimColor))
            tris.add(Triangle3D(bIn0, bIn1, bOut1, rimColor))
        }
        return tris
    }

    private fun buildCylinderZ(center: Vec3, radius: Float, length: Float, segs: Int, colorArgb: Int): List<Triangle3D> {
        val tris = mutableListOf<Triangle3D>()
        val halfL = length / 2f
        val zFront = center.z + halfL
        val zBack = center.z - halfL
        for (i in 0 until segs) {
            val a0 = (2.0 * PI * i / segs).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
            val x0 = center.x + radius * cos(a0); val y0 = center.y + radius * sin(a0)
            val x1 = center.x + radius * cos(a1); val y1 = center.y + radius * sin(a1)

            tris.add(Triangle3D(Vec3(x0, y0, zBack), Vec3(x1, y1, zBack), Vec3(x1, y1, zFront), colorArgb))
            tris.add(Triangle3D(Vec3(x0, y0, zBack), Vec3(x1, y1, zFront), Vec3(x0, y0, zFront), colorArgb))
            tris.add(Triangle3D(Vec3(center.x, center.y, zFront), Vec3(x0, y0, zFront), Vec3(x1, y1, zFront), colorArgb))
            tris.add(Triangle3D(Vec3(center.x, center.y, zBack), Vec3(x1, y1, zBack), Vec3(x0, y0, zBack), colorArgb))
        }
        return tris
    }

    private fun buildBeltLoop3DMesh(
        x1: Float,
        r1: Float,
        x2: Float,
        r2: Float,
        beltWidth: Float,
        beltThickness: Float,
        crossed: Boolean,
        colorArgb: Int
    ): List<Triangle3D> {
        val tris = mutableListOf<Triangle3D>()
        val halfW = beltWidth / 2f
        val points = mutableListOf<Pair<Float, Float>>()

        fun addArc(cx: Float, cy: Float, r: Float, startDeg: Float, endDeg: Float, steps: Int = 12) {
            for (i in 0..steps) {
                val deg = startDeg + (endDeg - startDeg) * (i.toFloat() / steps)
                val rad = Math.toRadians(deg.toDouble()).toFloat()
                points.add((cx + r * cos(rad)) to (cy + r * sin(rad)))
            }
        }

        val cDist = (x2 - x1).coerceAtLeast(10f)
        if (!crossed) {
            val sinA = ((r2 - r1) / cDist).coerceIn(-0.85f, 0.85f)
            val aDeg = Math.toDegrees(asin(sinA.toDouble())).toFloat()
            addArc(x1, 0f, r1 + 0.8f, 90f + aDeg, 270f - aDeg)
            addArc(x2, 0f, r2 + 0.8f, 270f - aDeg, 450f + aDeg)
        } else {
            val sinA = ((r2 + r1) / cDist).coerceIn(-0.85f, 0.85f)
            val aDeg = Math.toDegrees(asin(sinA.toDouble())).toFloat()
            addArc(x1, 0f, r1 + 0.8f, 90f - aDeg, 270f + aDeg)
            addArc(x2, 0f, r2 + 0.8f, 90f - aDeg, -90f + aDeg)
        }

        val outerOffset = beltThickness
        for (i in points.indices) {
            val (px0, py0) = points[i]
            val (px1, py1) = points[(i + 1) % points.size]
            val dx = px1 - px0
            val dy = py1 - py0
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
            // Outward normal in XY plane
            val nx = dy / len
            val ny = -dx / len

            val in0F = Vec3(px0, py0, halfW)
            val in0B = Vec3(px0, py0, -halfW)
            val in1F = Vec3(px1, py1, halfW)
            val in1B = Vec3(px1, py1, -halfW)

            val out0F = Vec3(px0 + nx * outerOffset, py0 + ny * outerOffset, halfW)
            val out0B = Vec3(px0 + nx * outerOffset, py0 + ny * outerOffset, -halfW)
            val out1F = Vec3(px1 + nx * outerOffset, py1 + ny * outerOffset, halfW)
            val out1B = Vec3(px1 + nx * outerOffset, py1 + ny * outerOffset, -halfW)

            // Outer belt face + front/back edge strips
            tris.add(Triangle3D(out0B, out1B, out1F, colorArgb))
            tris.add(Triangle3D(out0B, out1F, out0F, colorArgb))
            tris.add(Triangle3D(in0F, out0F, out1F, colorArgb))
            tris.add(Triangle3D(in0F, out1F, in1F, colorArgb))
            tris.add(Triangle3D(in0B, in1B, out1B, colorArgb))
            tris.add(Triangle3D(in0B, out1B, out0B, colorArgb))
        }
        return tris
    }

    fun saveAndSharePng(context: Context, params: PulleyBeltDrawingParams): File? {
        val bitmap = createTechnicalDrawingBitmap(params)
        val drawingsDir = File(context.cacheDir, "technical_drawings")
        if (!drawingsDir.exists()) drawingsDir.mkdirs()

        val safeCode = params.profile.code.replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val fileName = "Kasnak_Kayis_${safeCode}_${params.driverDiameterMm.toInt()}x${params.drivenDiameterMm.toInt()}.png"
        val file = File(drawingsDir, fileName)

        return try {
            FileOutputStream(file).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - Kasnak & Kayış Teknik Çizimi")
                putExtra(Intent.EXTRA_TEXT, "KAPLAN MEKANİK PRO Kasnak ve Kayış 2D teknik çizimi ektedir (${params.profile.code}).")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "PNG Teknik Çizimi Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generateTechnicalDrawingPdf(context: Context, params: PulleyBeltDrawingParams): File? {
        val bitmap = createTechnicalDrawingBitmap(params)
        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // Landscape A4
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas

        val paintHeaderBg = Paint().apply { color = Color.rgb(11, 13, 17) }
        canvas.drawRect(0f, 0f, 842f, 56f, paintHeaderBg)

        val paintTitle = Paint().apply {
            color = Color.WHITE
            textSize = 15.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintSub = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = 9.5f
            isAntiAlias = true
        }

        canvas.drawText("KAPLAN MEKANİK PRO – KASNAK & KAYIŞ TEKNİK ÇİZİM RAPORU", 28f, 27f, paintTitle)
        canvas.drawText(
            "PROFİL: ${params.profile.code} (${params.profile.standardRef}) | ${params.layout.label.uppercase()}",
            28f,
            43f,
            paintSub
        )

        val dateStr = SimpleDateFormat("dd.MM.yyyy - HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Tarih: $dateStr", 685f, 27f, paintSub)
        canvas.drawText("D1=${fmt(params.driverDiameterMm, 0)} / D2=${fmt(params.drivenDiameterMm, 0)} mm", 685f, 43f, paintSub)

        val destRect = RectF(28f, 66f, 814f, 550f)
        canvas.drawBitmap(bitmap, null, destRect, null)

        val paintFooter = Paint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 8f
            isAntiAlias = true
        }
        canvas.drawText(
            "Kaynak: ${params.profile.manufacturer} — ${params.profile.catalogDocument} (${params.profile.updateDate})",
            28f,
            574f,
            paintFooter
        )

        pdfDoc.finishPage(page)

        val docsDir = File(context.cacheDir, "reports")
        if (!docsDir.exists()) docsDir.mkdirs()
        val safeCode = params.profile.code.replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(docsDir, "Kasnak_Kayis_Cizim_${safeCode}.pdf")

        return try {
            FileOutputStream(file).use { fos ->
                pdfDoc.writeTo(fos)
            }
            pdfDoc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "KAPLAN MEKANİK PRO - Kasnak & Kayış Teknik Çizim PDF")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "PDF Teknik Çizimi Paylaş")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDoc.close()
            null
        }
    }

    private fun formatCountLabel(params: PulleyBeltDrawingParams): String {
        return when (params.profile.category) {
            BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V -> "${params.beltCountOrRibs} Adet"
            BeltCategory.POLY_V -> "${params.beltCountOrRibs} Yiv (${fmt(params.beltWidthMm, 1)} mm)"
            BeltCategory.SYNCHRONOUS, BeltCategory.FLAT -> "${fmt(params.beltWidthMm, 1)} mm genişlik"
        }
    }

    private fun fmt(value: Double, decimals: Int): String = String.format("%.${decimals}f", value)
}
