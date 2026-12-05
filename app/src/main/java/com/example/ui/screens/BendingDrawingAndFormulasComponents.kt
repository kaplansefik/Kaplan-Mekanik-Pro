package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.domain.calculations.MechanicsCalculator.BendingCurveSample
import com.example.domain.calculations.MechanicsCalculator.BendingDesignInput
import com.example.domain.calculations.MechanicsCalculator.BendingDesignResult
import com.example.domain.calculations.MechanicsCalculator.BendingLoadType
import com.example.domain.calculations.MechanicsCalculator.BendingSupportType
import com.example.domain.calculations.MechanicsCalculator.BendingValidationResult
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale
import kotlin.math.abs

internal fun p48Fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
internal fun p48Fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
internal fun p48Fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
internal fun p48Fmt4(v: Double): String = String.format(Locale.US, "%.4f", v)
internal fun p48Fmt5(v: Double): String = String.format(Locale.US, "%.5f", v)
internal fun p48FmtGrouped(v: Double): String = String.format(Locale("tr", "TR"), "%,.0f", v)
internal fun p48FmtClean(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

@Composable
fun BendingShaftTechnicalCanvas(
    draftInput: BendingDesignInput,
    result: BendingDesignResult?,
    showDiagrams: Boolean = true,
    modifier: Modifier = Modifier
) {
    val activeSections = draftInput.activeSections()
    val totalL = activeSections.sumOf { it.lengthMm.coerceAtLeast(1.0) }.coerceAtLeast(10.0)
    val maxDia = activeSections.maxOfOrNull { it.diameterMm.coerceAtLeast(1.0) } ?: 50.0
    val samples: List<BendingCurveSample> = result?.curveSamples ?: emptyList()

    val semanticSummary = buildString {
        append("Eğilme mil teknik çizimi: ")
        append(if (draftInput.isStepped) "Kademeli mil (${activeSections.size} bölüm)" else "Sabit çap Ø${p48FmtClean(draftInput.uniformDiameterMm)} mm")
        append(", L=${p48FmtClean(totalL)} mm, ")
        append(draftInput.supportType.labelTr)
        append(", ")
        append(draftInput.loadType.labelTr)
        append(", F=${p48FmtClean(draftInput.forceN)} N")
        if (draftInput.loadType == BendingLoadType.POINT) {
            append(", xF=${p48FmtClean(draftInput.loadPositionMm)} mm")
        }
        if (result != null) {
            append(", Mmax=${p48FmtGrouped(result.maxMomentNmm)} N·mm, δmaks=${p48Fmt3(result.maxDeflectionMm)} mm (${result.suitabilityText})")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = semanticSummary }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showDiagrams) 318.dp else 188.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF060709))
                .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
        ) {
            val w = size.width
            val h = size.height

            val gridColor = Color(0xFF2D3139).copy(alpha = 0.28f)
            var gx = 20f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 0.7f)
                gx += 28f
            }
            var gy = 20f
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 0.7f)
                gy += 28f
            }

            val spanLeft = w * 0.10f
            val spanRight = w * 0.90f
            val spanW = (spanRight - spanLeft).coerceAtLeast(36f)
            fun xPx(mm: Double): Float = spanLeft + ((mm / totalL).toFloat().coerceIn(0f, 1f)) * spanW

            val shaftCy = if (showDiagrams) h * 0.23f else h * 0.48f
            val maxHalfH = if (showDiagrams) h * 0.068f else h * 0.135f

            val whitePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val orangePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 167, 38)
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val cyanLeftPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(212, 216, 223)
                textSize = 9.sp.toPx()
                textAlign = android.graphics.Paint.Align.LEFT
                isAntiAlias = true
                isFakeBoldText = true
            }
            val cyanCenterPaint = android.graphics.Paint(cyanLeftPaint).apply {
                textAlign = android.graphics.Paint.Align.CENTER
            }

            // Centerline
            drawLine(
                color = KaplanOrangePrimary.copy(alpha = 0.65f),
                start = Offset(spanLeft - 14.dp.toPx(), shaftCy),
                end = Offset(spanRight + 14.dp.toPx(), shaftCy),
                strokeWidth = 1.1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f), 0f)
            )

            // Shaft body (uniform or stepped)
            var cursorMm = 0.0
            activeSections.forEach { sec ->
                val safeSecL = sec.lengthMm.coerceAtLeast(1.0)
                val safeSecD = sec.diameterMm.coerceAtLeast(1.0)
                val x0 = xPx(cursorMm)
                val x1 = xPx(cursorMm + safeSecL)
                val halfH = ((safeSecD / maxDia).toFloat().coerceIn(0.42f, 1.0f)) * maxHalfH
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color(0xFF23262E),
                        0.22f to Color(0xFFA1A7B3),
                        0.40f to Color(0xFFFAFAFA),
                        0.68f to Color(0xFF7D8594),
                        1.0f to Color(0xFF111317),
                        startY = shaftCy - halfH,
                        endY = shaftCy + halfH
                    ),
                    topLeft = Offset(x0, shaftCy - halfH),
                    size = Size((x1 - x0).coerceAtLeast(2f), halfH * 2f)
                )
                drawRect(
                    color = Color(0xFFE5E7EB).copy(alpha = 0.85f),
                    topLeft = Offset(x0, shaftCy - halfH),
                    size = Size((x1 - x0).coerceAtLeast(2f), halfH * 2f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                if (x1 - x0 > 34.dp.toPx()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "Ø${p48FmtClean(safeSecD)}",
                        (x0 + x1) * 0.5f,
                        shaftCy + 3.5.dp.toPx(),
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.rgb(17, 19, 23)
                            textSize = 8.5.sp.toPx()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                            isAntiAlias = true
                        }
                    )
                }
                cursorMm += safeSecL
            }

            // Bearing Supports A & B
            fun drawSupportSymbol(xCenter: Float, label: String, isFixed: Boolean) {
                if (isFixed) {
                    val clampW = 7.dp.toPx()
                    val clampH = maxHalfH * 1.45f
                    drawRect(
                        color = Color(0xFFA1A7B3).copy(alpha = 0.32f),
                        topLeft = Offset(xCenter - clampW * 0.5f, shaftCy - clampH),
                        size = Size(clampW, clampH * 2f)
                    )
                    drawRect(
                        color = Color(0xFFD4D8DF),
                        topLeft = Offset(xCenter - clampW * 0.5f, shaftCy - clampH),
                        size = Size(clampW, clampH * 2f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "$label (Ank.)",
                        xCenter,
                        shaftCy + clampH + 12.dp.toPx(),
                        cyanCenterPaint
                    )
                } else {
                    val topY = shaftCy + maxHalfH + 1.dp.toPx()
                    val triH = 12.dp.toPx()
                    val triHalfW = 7.5.dp.toPx()
                    val path = Path().apply {
                        moveTo(xCenter, topY)
                        lineTo(xCenter - triHalfW, topY + triH)
                        lineTo(xCenter + triHalfW, topY + triH)
                        close()
                    }
                    drawPath(path, color = Color(0xFFA1A7B3).copy(alpha = 0.30f))
                    drawPath(path, color = Color(0xFFD4D8DF), style = Stroke(width = 1.4.dp.toPx()))
                    drawLine(
                        color = Color(0xFFD4D8DF),
                        start = Offset(xCenter - triHalfW - 3.dp.toPx(), topY + triH + 3.dp.toPx()),
                        end = Offset(xCenter + triHalfW + 3.dp.toPx(), topY + triH + 3.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        xCenter,
                        topY + triH + 14.dp.toPx(),
                        cyanCenterPaint
                    )
                }
            }

            val xA = xPx(draftInput.bearingAPosMm)
            drawSupportSymbol(
                xCenter = xA,
                label = "A",
                isFixed = draftInput.supportType != BendingSupportType.SIMPLY_SUPPORTED
            )
            if (draftInput.supportType.requiresTwoBearings) {
                val xB = xPx(draftInput.bearingBPosMm)
                drawSupportSymbol(
                    xCenter = xB,
                    label = "B",
                    isFixed = draftInput.supportType == BendingSupportType.FIXED_FIXED
                )
            }

            // Force Arrow(s)
            val arrowTipY = shaftCy - maxHalfH - 2.dp.toPx()
            val arrowTopY = (shaftCy - maxHalfH - 26.dp.toPx()).coerceAtLeast(16.dp.toPx())
            if (draftInput.loadType == BendingLoadType.POINT) {
                val fx = xPx(draftInput.loadPositionMm)
                drawDownwardArrow(fx, arrowTopY, arrowTipY, KaplanOrangePrimary, headLen = 5.5.dp.toPx())
                drawContext.canvas.nativeCanvas.drawText(
                    "F = ${p48FmtClean(draftInput.forceN)} N (x=${p48FmtClean(draftInput.loadPositionMm)} mm)",
                    fx.coerceIn(spanLeft + 52.dp.toPx(), spanRight - 52.dp.toPx()),
                    (arrowTopY - 4.dp.toPx()).coerceAtLeast(11.dp.toPx()),
                    orangePaint
                )
            } else {
                val u0 = xPx(draftInput.bearingAPosMm)
                val u1 = xPx(if (draftInput.supportType.requiresTwoBearings) draftInput.bearingBPosMm else totalL)
                val distTopY = (shaftCy - maxHalfH - 22.dp.toPx()).coerceAtLeast(16.dp.toPx())
                drawLine(KaplanOrangePrimary, Offset(u0, distTopY), Offset(u1, distTopY), strokeWidth = 2.dp.toPx())
                val count = 7
                for (i in 0..count) {
                    val ax = u0 + (u1 - u0) * (i.toFloat() / count)
                    drawDownwardArrow(ax, distTopY, arrowTipY, KaplanOrangePrimary, headLen = 4.dp.toPx())
                }
                val qPerMm = draftInput.forceN / ((if (draftInput.supportType.requiresTwoBearings) draftInput.bearingBPosMm else totalL) - draftInput.bearingAPosMm).coerceAtLeast(1.0)
                drawContext.canvas.nativeCanvas.drawText(
                    "q = ${p48Fmt2(qPerMm)} N/mm (F=${p48FmtClean(draftInput.forceN)} N)",
                    (u0 + u1) * 0.5f,
                    (distTopY - 4.dp.toPx()).coerceAtLeast(11.dp.toPx()),
                    orangePaint
                )
            }

            // Total length dimension line below supports
            val dimY = if (showDiagrams) h * 0.425f else h * 0.84f
            drawLine(Color(0xFFA1A7B3), Offset(spanLeft, shaftCy + maxHalfH + 4.dp.toPx()), Offset(spanLeft, dimY + 4.dp.toPx()), strokeWidth = 0.8f)
            drawLine(Color(0xFFA1A7B3), Offset(spanRight, shaftCy + maxHalfH + 4.dp.toPx()), Offset(spanRight, dimY + 4.dp.toPx()), strokeWidth = 0.8f)
            drawBendingDimArrow(spanLeft, spanRight, dimY, Color(0xFFE5E7EB))
            val spanInfo = if (draftInput.supportType.requiresTwoBearings) {
                "L = ${p48FmtClean(totalL)} mm  |  L_mesnet = ${p48FmtClean((draftInput.bearingBPosMm - draftInput.bearingAPosMm).coerceAtLeast(0.0))} mm"
            } else {
                "L = ${p48FmtClean(totalL)} mm  |  L_konsol = ${p48FmtClean((totalL - draftInput.bearingAPosMm).coerceAtLeast(0.0))} mm"
            }
            drawContext.canvas.nativeCanvas.drawText(spanInfo, (spanLeft + spanRight) * 0.5f, dimY + 12.dp.toPx(), whitePaint)

            // Embedded Diagrams: M(x) and δ(x)
            if (showDiagrams) {
                val mBoxTop = h * 0.50f
                val mBaseY = h * 0.625f
                val dBoxTop = h * 0.74f
                val dBaseY = h * 0.825f

                // Moment diagram header + baseline
                val mLabel = if (result != null) {
                    "Eğilme Momenti M(x)  •  M_max = ${p48FmtGrouped(result.maxMomentNmm)} N·mm"
                } else {
                    "Eğilme Momenti M(x)  •  Hesap bekleniyor"
                }
                drawContext.canvas.nativeCanvas.drawText(mLabel, spanLeft, mBoxTop, cyanLeftPaint)
                drawLine(Color(0xFF525866), Offset(spanLeft, mBaseY), Offset(spanRight, mBaseY), strokeWidth = 1.dp.toPx())

                if (samples.size >= 2) {
                    val mMaxAbs = samples.maxOfOrNull { abs(it.momentNmm) }?.coerceAtLeast(1.0) ?: 1.0
                    val ampM = h * 0.085f
                    val fillPath = Path().apply {
                        moveTo(spanLeft, mBaseY)
                        samples.forEach { s ->
                            lineTo(xPx(s.xMm), mBaseY - ((s.momentNmm / mMaxAbs).toFloat() * ampM))
                        }
                        lineTo(spanRight, mBaseY)
                        close()
                    }
                    drawPath(fillPath, color = KaplanOrangePrimary.copy(alpha = 0.24f))
                    val strokePath = Path().apply {
                        samples.forEachIndexed { idx, s ->
                            val px = xPx(s.xMm)
                            val py = mBaseY - ((s.momentNmm / mMaxAbs).toFloat() * ampM)
                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(strokePath, color = KaplanOrangePrimary, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }

                // Deflection curve header + baseline
                val deflColor = when {
                    result == null -> Color(0xFFD4D8DF)
                    result.isDeflectionSafe -> KaplanSuccessGreen
                    else -> KaplanErrorRed
                }
                val deflPaint = android.graphics.Paint(cyanLeftPaint).apply {
                    color = when {
                        result == null -> android.graphics.Color.rgb(212, 216, 223)
                        result.isDeflectionSafe -> android.graphics.Color.rgb(34, 197, 94)
                        else -> android.graphics.Color.rgb(239, 68, 68)
                    }
                }
                val dLabel = if (result != null) {
                    "Sehim Eğrisi δ(x)  •  δ_maks = ${p48Fmt4(result.maxDeflectionMm)} mm (Sınır L/500 = ${p48Fmt3(result.allowableDeflectionMm)} mm)"
                } else {
                    "Sehim Eğrisi δ(x)  •  Hesap bekleniyor"
                }
                drawContext.canvas.nativeCanvas.drawText(dLabel, spanLeft, dBoxTop, deflPaint)
                drawLine(
                    color = Color(0xFF7D8594),
                    start = Offset(spanLeft, dBaseY),
                    end = Offset(spanRight, dBaseY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                )

                if (samples.size >= 2) {
                    val dMaxAbs = samples.maxOfOrNull { abs(it.deflectionMm) }?.coerceAtLeast(1e-6) ?: 1.0
                    val ampD = h * 0.115f
                    val deflPath = Path().apply {
                        samples.forEachIndexed { idx, s ->
                            val px = xPx(s.xMm)
                            val py = dBaseY + ((s.deflectionMm / dMaxAbs).toFloat() * ampD)
                            if (idx == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(deflPath, color = deflColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}

private fun DrawScope.drawDownwardArrow(x: Float, yTop: Float, yTip: Float, color: Color, headLen: Float) {
    drawLine(color, Offset(x, yTop), Offset(x, yTip), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(color, Offset(x, yTip), Offset(x - headLen * 0.65f, yTip - headLen), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(color, Offset(x, yTip), Offset(x + headLen * 0.65f, yTip - headLen), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawBendingDimArrow(x0: Float, x1: Float, y: Float, color: Color) {
    drawLine(color, Offset(x0, y), Offset(x1, y), strokeWidth = 1.1.dp.toPx())
    val a = 4.5.dp.toPx()
    drawLine(color, Offset(x0, y), Offset(x0 + a, y - a * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x0, y), Offset(x0 + a, y + a * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - a, y - a * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - a, y + a * 0.55f), strokeWidth = 1.1.dp.toPx())
}

@Composable
fun BendingStaleWarningCard(
    onRecalculateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KaplanMetallicCard(
        accentColor = KaplanWarningAmber,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_p48_stale_warning")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(18.dp))
                Text(
                    text = "Yeniden Hesaplama Gerekli",
                    color = KaplanWarningAmber,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = "Giriş verileri veya mil geometrisi değiştirildi. Önceki eğilme sonuçları geçersiz kılındı; güncel moment, gerilme ve sehim analizi için 'Hesapla' butonuna dokunun.",
                color = Color(0xFFE5E7EB),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
            KaplanOrangeActionButton(
                text = "Hesapla ve Doğrula",
                icon = Icons.Default.Calculate,
                onClick = onRecalculateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_p48_recalculate")
            )
        }
    }
}

@Composable
fun BendingEngineeringVerificationTableCard(
    result: BendingDesignResult,
    modifier: Modifier = Modifier
) {
    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed

    data class VerifRow(
        val param: String,
        val computed: String,
        val criterion: String,
        val passed: Boolean,
        val tag: String
    )

    val rows = listOf(
        VerifRow(
            param = "Maks. Eğilme Momenti (M_max)",
            computed = "${p48FmtGrouped(result.maxMomentNmm)} N·mm",
            criterion = "${p48Fmt2(result.maxMomentNm)} N·m",
            passed = result.maxMomentNmm > 0.0,
            tag = "verif_p48_moment"
        ),
        VerifRow(
            param = "Maks. Eğilme Gerilmesi (σ)",
            computed = "${p48Fmt2(result.maxBendingStressMpa)} MPa",
            criterion = "≤ ${p48Fmt2(result.allowableBendingStressMpa)} MPa",
            passed = result.isStressSafe,
            tag = "verif_p48_stress"
        ),
        VerifRow(
            param = "İzin Verilen Gerilme (σ_em)",
            computed = "${p48Fmt2(result.allowableBendingStressMpa)} MPa",
            criterion = if (result.useCustomAllowableBending) "Özel Kriter" else "Re / S",
            passed = result.allowableBendingStressMpa > 0.0,
            tag = "verif_p48_allowable"
        ),
        VerifRow(
            param = "Maksimum Sehim (δ_maks)",
            computed = "${p48Fmt4(result.maxDeflectionMm)} mm",
            criterion = "≤ ${p48Fmt3(result.allowableDeflectionMm)} mm (L/500)",
            passed = result.isDeflectionSafe,
            tag = "verif_p48_deflection"
        ),
        VerifRow(
            param = "Eğilme Açısı (θ_maks)",
            computed = "${p48Fmt4(result.maxSlopeDeg)}° (${p48Fmt5(result.maxSlopeRad)} rad)",
            criterion = "Bilgi / Eğim",
            passed = result.maxSlopeDeg <= 0.5,
            tag = "verif_p48_slope"
        ),
        VerifRow(
            param = "Kesit Modülü (W) / I",
            computed = "${p48FmtGrouped(result.sectionModulusMm3)} mm³",
            criterion = "I=${p48FmtGrouped(result.momentOfInertiaMm4)} mm⁴",
            passed = result.sectionModulusMm3 > 0.0,
            tag = "verif_p48_section"
        ),
        VerifRow(
            param = "Hesaplanan Emniyet (S_hesap)",
            computed = p48Fmt2(result.calculatedSafetyFactor),
            criterion = "≥ ${p48Fmt2(result.targetSafetyFactor)}",
            passed = result.isSafetyFactorSafe,
            tag = "verif_p48_safety"
        ),
        VerifRow(
            param = "Gerekli Min. Çap (d_min)",
            computed = "${p48Fmt2(result.requiredMinDiameterMm)} mm",
            criterion = "≤ Ø${p48FmtClean(result.governingDiameterMm)} mm",
            passed = result.isDiameterSafe,
            tag = "verif_p48_min_dia"
        ),
        VerifRow(
            param = "Uygunluk Durumu",
            computed = result.suitabilityText,
            criterion = if (result.isSuitable) "Tüm Sınırlar Uygun" else "Gerilme/Sehim/Çap Dışı",
            passed = result.isSuitable,
            tag = "verif_p48_status"
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = modifier
                .fillMaxWidth()
                .testTag("card_p48_verification_table")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Mühendislik Doğrulama Tablosu", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0A0B0E))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kontrol Kriteri", color = Color(0xFFA1A7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.15f))
                    Text("Hesaplanan", color = Color(0xFFA1A7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.0f))
                    Text("Sınır / Kriter", color = Color(0xFFA1A7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.85f))
                    Text("Durum", color = Color(0xFFA1A7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
                }

                rows.forEachIndexed { idx, row ->
                    if (idx > 0) {
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .testTag(row.tag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(row.param, color = Color(0xFFE5E7EB), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.15f))
                        Text(
                            text = row.computed,
                            color = if (row.tag == "verif_p48_status") statusColor else Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.0f)
                        )
                        Text(row.criterion, color = Color(0xFFA1A7B3), fontSize = 10.sp, modifier = Modifier.weight(0.85f))
                        Box(modifier = Modifier.width(36.dp), contentAlignment = Alignment.CenterEnd) {
                            Icon(
                                imageVector = if (row.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = if (row.passed) "Uygun" else "Sınır Dışı",
                                tint = if (row.passed) KaplanSuccessGreen else KaplanErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Evaluation notes + Verdict
        KaplanMetallicCard(
            accentColor = statusColor,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_eval_summary")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Hesap Özeti ve Değerlendirme", color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                val checks = listOf(
                    result.isStressSafe to result.evaluationNotes.getOrElse(0) { "" },
                    result.isDeflectionSafe to result.evaluationNotes.getOrElse(1) { "" },
                    result.isSafetyFactorSafe to result.evaluationNotes.getOrElse(2) { "" },
                    result.isDiameterSafe to result.evaluationNotes.getOrElse(3) { "" }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.08f))
                        .border(0.9.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    checks.forEach { (ok, msg) ->
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (ok) KaplanSuccessGreen else KaplanErrorRed,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(15.dp)
                            )
                            Text(msg, color = Color(0xFFE5E7EB), fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(1.1.dp, statusColor, RoundedCornerShape(10.dp))
                        .padding(11.dp)
                        .testTag("card_p48_verdict_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sonuç (${result.suitabilityText}): ${result.suitabilityReason}",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("text_p48_verdict_summary")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BendingFormulasTabContent(
    draftInput: BendingDesignInput,
    result: BendingDesignResult?,
    validation: BendingValidationResult,
    isCalculationStale: Boolean,
    onRecalculateClick: () -> Unit,
    onBackToInputs: () -> Unit
) {
    if (!validation.isValid) {
        KaplanMetallicCard(accentColor = KaplanWarningAmber, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Geçerli Hesap Verisi Bekleniyor", color = KaplanWarningAmber, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    validation.errors.firstOrNull() ?: "Formülleri canlı değerlerle incelemek için geçerli giriş parametreleri giriniz.",
                    color = Color(0xFFE5E7EB),
                    fontSize = 12.sp
                )
                KaplanOrangeActionButton(
                    text = "Giriş Verilerine Dön",
                    icon = Icons.Default.Info,
                    onClick = onBackToInputs
                )
            }
        }
        return
    }

    if (isCalculationStale || result == null) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BendingStaleWarningCard(onRecalculateClick = onRecalculateClick)
            KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Straighten, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Text("Teknik Çizim (Canlı Giriş)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                    BendingShaftTechnicalCanvas(
                        draftInput = draftInput,
                        result = null,
                        showDiagrams = false,
                        modifier = Modifier.testTag("canvas_p48_formula_drawing")
                    )
                }
            }
        }
        return
    }

    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    val inp = result.input

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Atalet Momenti & Kesit Modülü
        BendingFormulaBlockCard(
            badge = "1. KESİT ATALET MOMENTİ (I) VE KESİT MODÜLÜ (W)",
            formulaLine = "I = π · d⁴ / 64    |    W = π · d³ / 32",
            substitutedLine = "Kritik kesit Ø${p48FmtClean(result.governingDiameterMm)} mm → I = π × ${p48FmtClean(result.governingDiameterMm)}⁴ / 64 = ${p48FmtGrouped(result.momentOfInertiaMm4)} mm⁴  |  W = π × ${p48FmtClean(result.governingDiameterMm)}³ / 32 = ${p48FmtGrouped(result.sectionModulusMm3)} mm³",
            unitNote = "Birimler: d [mm] → I [mm⁴], W [mm³]. Dolu dairesel kesit kabulü.",
            testTag = "card_p48_formula_section"
        )

        // 2. Eğilme Momenti (Yük & Mesnet Koşuluna Göre)
        val momentFormula = when {
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT && result.isMidspanSimplySupportedPointCase ->
                "M_max = F · L / 4    |    R_A = R_B = F / 2"
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT ->
                "M_max = F · a · b / L    |    R_B = F·a/L,  R_A = F − R_B"
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.UNIFORM ->
                "M_max = q · L² / 8 = F · L / 8    (q = F / L)"
            inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.POINT ->
                "M_max = F · a    |    R_A = F  (Ankastre A mesnedi)"
            inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.UNIFORM ->
                "M_max = q · L² / 2 = F · L / 2    (q = F / L)"
            inp.supportType == BendingSupportType.FIXED_FIXED && inp.loadType == BendingLoadType.POINT ->
                "M_A = F·a·b²/L²,  M_B = F·a²·b/L²,  M_F = 2·F·a²·b²/L³"
            else ->
                "M_max = q · L² / 12 = F · L / 12    (q = F / L)"
        }
        BendingFormulaBlockCard(
            badge = "2. MAKSİMUM EĞİLME MOMENTİ (M_max) — ${inp.supportType.shortLabelTr.uppercase(Locale("tr", "TR"))}",
            formulaLine = momentFormula,
            substitutedLine = "L_mesnet = ${p48FmtClean(result.bearingSpanMm)} mm, F = ${p48FmtClean(inp.forceN)} N → M_max = ${p48FmtGrouped(result.maxMomentNmm)} N·mm (${p48Fmt2(result.maxMomentNm)} N·m) @ x = ${p48FmtClean(result.maxMomentLocationMm)} mm",
            unitNote = "Mesnet tepkileri: R_A = ${p48Fmt1(result.reactionAN)} N, R_B = ${p48Fmt1(result.reactionBN)} N.",
            testTag = "card_p48_formula_moment"
        )

        // 3. Eğilme Gerilmesi
        BendingFormulaBlockCard(
            badge = "3. MAKSİMUM EĞİLME GERİLMESİ (σ = M / W)",
            formulaLine = "σ_maks = M_max / W = 32 · M_max / (π · d³)",
            substitutedLine = "σ_maks = ${p48FmtGrouped(result.maxMomentNmm)} / ${p48FmtGrouped(result.sectionModulusMm3)} = ${p48Fmt2(result.maxBendingStressMpa)} MPa  (Sınır σ_em = ${p48Fmt2(result.allowableBendingStressMpa)} MPa)",
            unitNote = "Birim Kontrolü: M [N·mm], W [mm³] → σ [N/mm² = MPa].",
            testTag = "card_p48_formula_stress"
        )

        // 4. Sehim ve Eğilme Açısı
        val deflFormula = when {
            inp.isStepped -> "d²y/dx² = −M(x) / (E · I(x))   [Kademeli Euler-Bernoulli İntegrasyonu]"
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT && result.isMidspanSimplySupportedPointCase ->
                "δ_max = F · L³ / (48 · E · I)    |    θ_max = F · L² / (16 · E · I)"
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT ->
                "δ_max = F·b·(L²−b²)³/² / (9√3·E·I·L)    |    θ = F·a·b·(L+b)/(6·E·I·L)"
            inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.UNIFORM ->
                "δ_max = 5 · q · L⁴ / (384 · E · I)    |    θ_max = q · L³ / (24 · E · I)"
            inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.POINT ->
                "δ_max = F · a² · (3L − a) / (6 · E · I)    |    θ_max = F · a² / (2 · E · I)"
            inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.UNIFORM ->
                "δ_max = q · L⁴ / (8 · E · I)    |    θ_max = q · L³ / (6 · E · I)"
            inp.supportType == BendingSupportType.FIXED_FIXED && inp.loadType == BendingLoadType.POINT ->
                "δ_max = 2 · F · a³ · b² / (3 · E · I · (3a + b)²)"
            else ->
                "δ_max = q · L⁴ / (384 · E · I)"
        }
        BendingFormulaBlockCard(
            badge = "4. SEHİM (δ) VE EĞİLME AÇISI (θ)",
            formulaLine = deflFormula,
            substitutedLine = "E = ${p48Fmt1(result.elasticModulusGpa)} GPa (${p48FmtGrouped(result.elasticModulusGpa * 1000.0)} MPa) → δ_maks = ${p48Fmt4(result.maxDeflectionMm)} mm (Sınır L/500 = ${p48Fmt3(result.allowableDeflectionMm)} mm) | θ_maks = ${p48Fmt5(result.maxSlopeRad)} rad = ${p48Fmt4(result.maxSlopeDeg)}°",
            unitNote = "Birim Kontrolü: E [N/mm² = MPa], I [mm⁴], L [mm] → δ [mm], θ(°) = θ(rad)·180/π.",
            testTag = "card_p48_formula_deflection"
        )

        // 5. Minimum Mil Çapı & Tasarım Kriteri
        BendingFormulaBlockCard(
            badge = "5. MİNİMUM MİL ÇAPI (d_min) VE EMNİYET KRİTERİ",
            formulaLine = "d_min = ∛(32 · M_max / (π · σ_em))    |    S_hesap = Re / σ_maks",
            substitutedLine = "σ_em = ${p48Fmt2(result.allowableBendingStressMpa)} MPa → d_min = ${p48Fmt2(result.requiredMinDiameterMm)} mm (Seçilen Ø${p48FmtClean(result.governingDiameterMm)} mm, önerilen Ø${p48FmtClean(result.recommendedStandardDiameterMm)} mm) | S_hesap = ${p48Fmt2(result.calculatedSafetyFactor)} → ${result.suitabilityText}",
            unitNote = if (result.useCustomAllowableBending) {
                "Tasarım Kriteri: Kullanıcı tanımlı σ_em değeri doğrudan uygulanmıştır (S iki kez uygulanmaz)."
            } else {
                "Tasarım Kriteri: σ_em = Re / S = ${p48Fmt1(result.yieldStrengthMpa ?: 0.0)} / ${p48Fmt2(result.targetSafetyFactor)} = ${p48Fmt2(result.allowableBendingStressMpa)} MPa; S iki kez uygulanmaz."
            },
            accent = statusColor,
            testTag = "card_p48_formula_min_dia"
        )

        // Embedded Drawing
        KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Straighten, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Teknik Çizim, Moment ve Sehim Diyagramı", color = KaplanOrangePrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                }
                BendingShaftTechnicalCanvas(
                    draftInput = draftInput,
                    result = result,
                    showDiagrams = true,
                    modifier = Modifier.testTag("canvas_p48_formula_drawing")
                )
            }
        }

        // Verification Table
        BendingEngineeringVerificationTableCard(result = result)

        // Assumptions Card
        KaplanMetallicCard(
            accentColor = Color(0xFF525866),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p48_assumptions")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(15.dp))
                    Text("Hesaplama Varsayımları ve Birim Zinciri", color = Color(0xFFD4D8DF), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                result.assumptions.forEach { note ->
                    Text("• $note", color = Color(0xFFD4D8DF), fontSize = 10.8.sp, lineHeight = 14.5.sp)
                }
            }
        }
    }
}

@Composable
private fun BendingFormulaBlockCard(
    badge: String,
    formulaLine: String,
    substitutedLine: String,
    unitNote: String,
    accent: Color = KaplanOrangePrimary,
    testTag: String
) {
    KaplanMetallicCard(
        accentColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Functions, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(badge, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
                    .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = formulaLine,
                    color = KaplanOrangePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = substitutedLine,
                color = Color.White,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = unitNote,
                color = Color(0xFFA1A7B3),
                fontSize = 10.5.sp,
                lineHeight = 14.sp
            )
        }
    }
}

internal fun buildBendingShareReportText(result: BendingDesignResult): String = buildString {
    val inp = result.input
    appendLine("KAPLAN MEKANİK PRO - EĞİLME HESAPLAMA RAPORU (P4.8)")
    appendLine("Mil Yapısı: ${if (inp.isStepped) "Kademeli Mil (${inp.sections.size} Kademe)" else "Sabit Çap Ø${p48FmtClean(inp.uniformDiameterMm)} mm"}")
    appendLine("Mesnet / Yük: ${inp.supportType.labelTr} | ${inp.loadType.labelTr}")
    appendLine("---------------------------------------------------")
    appendLine("GİRİŞ VERİLERİ:")
    appendLine("• Malzeme: ${result.materialName} (E = ${p48Fmt1(result.elasticModulusGpa)} GPa, σ_em = ${p48Fmt2(result.allowableBendingStressMpa)} MPa)")
    appendLine("• Toplam Boy / Mesnet Açıklığı: ${p48FmtClean(result.totalLengthMm)} mm / ${p48FmtClean(result.bearingSpanMm)} mm")
    appendLine("• Kuvvet (F): ${p48FmtClean(inp.forceN)} N (${if (inp.loadType == BendingLoadType.POINT) "x=${p48FmtClean(inp.loadPositionMm)} mm" else "q=${p48Fmt2(result.loadIntensityNPerMm)} N/mm"})")
    appendLine("---------------------------------------------------")
    appendLine("SONUÇLAR:")
    appendLine("• Maks. Eğilme Momenti (M_max): ${p48FmtGrouped(result.maxMomentNmm)} N·mm (${p48Fmt2(result.maxMomentNm)} N·m)")
    appendLine("• Maks. Eğilme Gerilmesi (σ_maks): ${p48Fmt2(result.maxBendingStressMpa)} MPa")
    appendLine("• Maks. Sehim (δ_maks): ${p48Fmt4(result.maxDeflectionMm)} mm (Sınır L/500 = ${p48Fmt3(result.allowableDeflectionMm)} mm)")
    appendLine("• Eğilme Açısı (θ_maks): ${p48Fmt4(result.maxSlopeDeg)}° (${p48Fmt5(result.maxSlopeRad)} rad)")
    appendLine("• Kesit Modülü (W) / I: ${p48FmtGrouped(result.sectionModulusMm3)} mm³ / ${p48FmtGrouped(result.momentOfInertiaMm4)} mm⁴")
    appendLine("• Gerekli Min. Çap (d_min): ${p48Fmt2(result.requiredMinDiameterMm)} mm")
    appendLine("• Emniyet Katsayısı (S_hesap): ${p48Fmt2(result.calculatedSafetyFactor)}")
    appendLine("• Durum: ${result.suitabilityText}")
}

internal fun buildBendingHistoryEntity(result: BendingDesignResult): CalculationEntity {
    val inp = result.input
    val diaSummary = if (inp.isStepped) {
        "kademeli (${inp.sections.size} kademe, d_min_sec=${p48FmtClean(result.minDiameterInShaftMm)} mm)"
    } else {
        "d=${p48FmtClean(inp.uniformDiameterMm)} mm"
    }
    val loadDesc = if (inp.loadType == BendingLoadType.POINT) {
        "F=${p48FmtClean(inp.forceN)} N, xf=${p48FmtClean(inp.loadPositionMm)} mm"
    } else {
        "F=${p48FmtClean(inp.forceN)} N (yayılı q=${p48Fmt2(result.loadIntensityNPerMm)} N/mm)"
    }
    return CalculationEntity(
        title = "Eğilme Hesabı: Ø${p48FmtClean(result.governingDiameterMm)} mm (${inp.supportType.shortLabelTr})",
        category = "Mukavemet",
        inputSummary = "$diaSummary, L=${p48FmtClean(result.totalLengthMm)} mm, xa=${p48FmtClean(inp.bearingAPosMm)} mm, xb=${p48FmtClean(inp.bearingBPosMm)} mm, $loadDesc, E=${p48Fmt1(result.elasticModulusGpa)} GPa, S=${p48Fmt2(result.targetSafetyFactor)}, sigma_em=${p48Fmt2(result.allowableBendingStressMpa)} MPa, ${result.materialName}",
        resultSummary = "Mmax=${p48Fmt2(result.maxMomentNm)} Nm, σ=${p48Fmt2(result.maxBendingStressMpa)} MPa, δ=${p48Fmt4(result.maxDeflectionMm)} mm, θ=${p48Fmt4(result.maxSlopeDeg)}°, d_min=${p48Fmt2(result.requiredMinDiameterMm)} mm, S=${p48Fmt2(result.calculatedSafetyFactor)}, ${result.suitabilityText}",
        formulaUsed = "I=πd⁴/64, W=πd³/32, σ=M/W, ${result.formulaEquationSummary}",
        calculationSteps = result.formulaSteps.joinToString("\n")
    )
}
