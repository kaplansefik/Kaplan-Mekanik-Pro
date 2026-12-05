package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.domain.calculations.MechanicsCalculator.TorsionDesignResult
import com.example.domain.calculations.MechanicsCalculator.TorsionSectionType
import com.example.domain.calculations.MechanicsCalculator.TorsionValidationResult
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun p47Fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
internal fun p47Fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
internal fun p47Fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
internal fun p47Fmt4(v: Double): String = String.format(Locale.US, "%.4f", v)
internal fun p47Fmt5(v: Double): String = String.format(Locale.US, "%.5f", v)
internal fun p47Fmt6(v: Double): String = String.format(Locale.US, "%.6f", v)
internal fun p47FmtGrouped(v: Double): String = String.format(Locale("tr", "TR"), "%,.0f", v)
internal fun p47FmtClean(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

@Composable
fun TorsionShaftTechnicalCanvas(
    sectionType: TorsionSectionType,
    outerDiameterMm: Double,
    innerDiameterMm: Double,
    lengthMm: Double,
    torqueNm: Double,
    twistAngleDeg: Double?,
    isSuitable: Boolean,
    showCrossSectionDetail: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeOuterD = outerDiameterMm.coerceAtLeast(1.0)
    val safeInnerD = if (sectionType == TorsionSectionType.HOLLOW) {
        innerDiameterMm.coerceIn(0.5, (safeOuterD - 0.5).coerceAtLeast(0.5))
    } else {
        0.0
    }
    val safeLen = lengthMm.coerceAtLeast(1.0)

    val semanticSummary = buildString {
        append("Burulma mil teknik çizimi: ")
        append(sectionType.shortLabelTr)
        append(", çift yönlü tork okları T=${p47Fmt2(torqueNm)} N·m")
        append(", ØD=${p47FmtClean(safeOuterD)} mm")
        if (sectionType == TorsionSectionType.HOLLOW) {
            append(", Ød_iç=${p47FmtClean(safeInnerD)} mm")
        }
        append(", L=${p47FmtClean(safeLen)} mm")
        if (twistAngleDeg != null) {
            append(", θ=${p47Fmt3(twistAngleDeg)}°")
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
                .height(if (showCrossSectionDetail) 224.dp else 178.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF08090C))
                .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
        ) {
            val w = size.width
            val h = size.height

            val elevLeft = w * 0.13f
            val elevRight = if (showCrossSectionDetail) w * 0.66f else w * 0.87f
            val elevW = (elevRight - elevLeft).coerceAtLeast(24f)
            val cy = h * 0.45f

            val lenFactor = (safeLen / 1200.0).toFloat().coerceIn(0.28f, 1.0f)
            val activeSpan = elevW * (0.66f + 0.34f * lenFactor)
            val spanStart = elevLeft + (elevW - activeSpan) * 0.5f
            val spanEnd = spanStart + activeSpan

            val outerHalfH = ((safeOuterD / 120.0).toFloat().coerceIn(0.38f, 1.0f)) * (h * 0.165f)
            val innerRatio = if (sectionType == TorsionSectionType.HOLLOW) {
                (safeInnerD / safeOuterD).toFloat().coerceIn(0.18f, 0.90f)
            } else {
                0f
            }
            val innerHalfH = outerHalfH * innerRatio

            val whitePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val cyanPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 167, 38)
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val orangePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 167, 38)
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }

            // Blueprint grid
            val gridColor = Color(0xFF2D3139).copy(alpha = 0.35f)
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

            // Shaft centerline
            drawLine(
                color = KaplanOrangePrimary.copy(alpha = 0.65f),
                start = Offset(spanStart - 20.dp.toPx(), cy),
                end = Offset(spanEnd + 20.dp.toPx(), cy),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), 0f)
            )

            // Main metallic cylindrical shaft elevation
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF23262E),
                    0.18f to Color(0xFFA1A7B3),
                    0.35f to Color(0xFFFAFAFA),
                    0.58f to Color(0xFF7D8594),
                    0.85f to Color(0xFF23262E),
                    1.0f to Color(0xFF111317),
                    startY = cy - outerHalfH,
                    endY = cy + outerHalfH
                ),
                topLeft = Offset(spanStart, cy - outerHalfH),
                size = Size(activeSpan, outerHalfH * 2f)
            )

            // Hollow bore dashed lines & darkened core cavity
            if (sectionType == TorsionSectionType.HOLLOW) {
                drawRect(
                    color = Color(0xFF0A0B0E).copy(alpha = 0.72f),
                    topLeft = Offset(spanStart, cy - innerHalfH),
                    size = Size(activeSpan, innerHalfH * 2f)
                )
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f), 0f)
                drawLine(
                    color = KaplanOrangePrimary,
                    start = Offset(spanStart, cy - innerHalfH),
                    end = Offset(spanEnd, cy - innerHalfH),
                    strokeWidth = 1.3.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = KaplanOrangePrimary,
                    start = Offset(spanStart, cy + innerHalfH),
                    end = Offset(spanEnd, cy + innerHalfH),
                    strokeWidth = 1.3.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            // Outer contour border
            drawRect(
                color = Color(0xFFE5E7EB).copy(alpha = 0.85f),
                topLeft = Offset(spanStart, cy - outerHalfH),
                size = Size(activeSpan, outerHalfH * 2f),
                style = Stroke(width = 1.3.dp.toPx())
            )

            // Left & Right Torque Arrows at BOTH ends (drive T and opposite reaction T)
            val leftArcX = spanStart + 6.dp.toPx()
            val rightArcX = spanEnd - 6.dp.toPx()
            val arcRadius = outerHalfH * 1.42f
            drawTorqueArcArrow(
                center = Offset(leftArcX, cy),
                radius = arcRadius,
                startAngle = 140f,
                sweepAngle = 260f,
                color = KaplanOrangePrimary
            )
            drawContext.canvas.nativeCanvas.drawText(
                "T",
                leftArcX - 4.dp.toPx(),
                (cy - outerHalfH - 18.dp.toPx()).coerceAtLeast(14.dp.toPx()),
                orangePaint
            )

            drawTorqueArcArrow(
                center = Offset(rightArcX, cy),
                radius = arcRadius,
                startAngle = 40f,
                sweepAngle = -260f,
                color = KaplanOrangePrimary
            )
            drawContext.canvas.nativeCanvas.drawText(
                "T",
                rightArcX + 4.dp.toPx(),
                (cy - outerHalfH - 18.dp.toPx()).coerceAtLeast(14.dp.toPx()),
                orangePaint
            )

            // Center Torque & Outer Diameter Dimension Callout on Longitudinal View
            val midX = (spanStart + spanEnd) * 0.5f
            val diaDimX = midX
            drawVerticalDimArrow(diaDimX, cy - outerHalfH, cy + outerHalfH, Color.White)
            drawContext.canvas.nativeCanvas.drawText(
                if (sectionType == TorsionSectionType.HOLLOW) "ØD = ${p47FmtClean(safeOuterD)} mm" else "Ø${p47FmtClean(safeOuterD)} mm",
                midX,
                (cy - outerHalfH - 10.dp.toPx()).coerceAtLeast(14.dp.toPx()),
                whitePaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                "T = ${p47Fmt2(torqueNm)} N·m",
                midX,
                (cy - outerHalfH - 24.dp.toPx()).coerceAtLeast(11.dp.toPx()),
                orangePaint
            )

            if (sectionType == TorsionSectionType.HOLLOW) {
                val innerDimX = spanStart + activeSpan * 0.30f
                drawVerticalDimArrow(innerDimX, cy - innerHalfH, cy + innerHalfH, KaplanOrangePrimary)
                drawContext.canvas.nativeCanvas.drawText(
                    "Ød_iç = ${p47FmtClean(safeInnerD)}",
                    innerDimX,
                    cy + outerHalfH + 13.dp.toPx(),
                    cyanPaint
                )
            }

            // Length Dimension Arrow below shaft
            val dimY = h * 0.81f
            drawLine(Color(0xFFD4D8DF), Offset(spanStart, cy + outerHalfH + 4.dp.toPx()), Offset(spanStart, dimY + 5.dp.toPx()), strokeWidth = 1f)
            drawLine(Color(0xFFD4D8DF), Offset(spanEnd, cy + outerHalfH + 4.dp.toPx()), Offset(spanEnd, dimY + 5.dp.toPx()), strokeWidth = 1f)
            drawHorizontalDimArrow(spanStart, spanEnd, dimY, Color.White)
            drawContext.canvas.nativeCanvas.drawText(
                "L = ${p47FmtClean(safeLen)} mm",
                midX,
                dimY + 14.dp.toPx(),
                whitePaint
            )

            // End Cross-Section Detail (Solid vs Hollow Annulus)
            if (showCrossSectionDetail) {
                val dividerX = w * 0.72f
                drawLine(
                    color = Color(0xFF3C414D),
                    start = Offset(dividerX, h * 0.08f),
                    end = Offset(dividerX, h * 0.92f),
                    strokeWidth = 1.dp.toPx()
                )

                val secCx = w * 0.855f
                val secCy = cy
                val secR = minOf(w * 0.105f, h * 0.24f)
                val secInnerR = secR * innerRatio

                val outerCirclePath = Path().apply {
                    addOval(Rect(secCx - secR, secCy - secR, secCx + secR, secCy + secR))
                }
                val hatchColor = if (isSuitable) Color(0xFF7D8594) else KaplanErrorRed.copy(alpha = 0.55f)

                drawCircle(
                    color = Color(0xFF23262E),
                    radius = secR,
                    center = Offset(secCx, secCy)
                )
                clipPath(outerCirclePath) {
                    val step = 6.dp.toPx()
                    var d = -secR * 2f
                    while (d < secR * 2f) {
                        drawLine(
                            color = hatchColor,
                            start = Offset(secCx + d - secR, secCy + secR),
                            end = Offset(secCx + d + secR, secCy - secR),
                            strokeWidth = 1.1.dp.toPx()
                        )
                        d += step
                    }
                }
                drawCircle(
                    color = Color.White,
                    radius = secR,
                    center = Offset(secCx, secCy),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                if (sectionType == TorsionSectionType.HOLLOW && secInnerR > 2f) {
                    drawCircle(
                        color = Color(0xFF08090C),
                        radius = secInnerR,
                        center = Offset(secCx, secCy)
                    )
                    drawCircle(
                        color = KaplanOrangePrimary,
                        radius = secInnerR,
                        center = Offset(secCx, secCy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val crossDash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                drawLine(KaplanOrangePrimary.copy(alpha = 0.7f), Offset(secCx - secR - 6f, secCy), Offset(secCx + secR + 6f, secCy), strokeWidth = 1f, pathEffect = crossDash)
                drawLine(KaplanOrangePrimary.copy(alpha = 0.7f), Offset(secCx, secCy - secR - 6f), Offset(secCx, secCy + secR + 6f), strokeWidth = 1f, pathEffect = crossDash)

                drawContext.canvas.nativeCanvas.drawText(
                    if (sectionType == TorsionSectionType.HOLLOW) "Kesit (İçi Boş)" else "Kesit (Dolu Mil)",
                    secCx,
                    (secCy - secR - 14.dp.toPx()).coerceAtLeast(14.dp.toPx()),
                    whitePaint
                )
                // Cross-section diameter line
                val secDimY = secCy + secR + 9.dp.toPx()
                drawLine(Color(0xFFD4D8DF), Offset(secCx - secR, secCy), Offset(secCx - secR, secDimY + 3f), strokeWidth = 0.9f)
                drawLine(Color(0xFFD4D8DF), Offset(secCx + secR, secCy), Offset(secCx + secR, secDimY + 3f), strokeWidth = 0.9f)
                drawHorizontalDimArrow(secCx - secR, secCx + secR, secDimY, Color.White)
                drawContext.canvas.nativeCanvas.drawText(
                    "Ø${p47FmtClean(safeOuterD)} mm",
                    secCx,
                    secDimY + 13.dp.toPx(),
                    whitePaint
                )
                if (sectionType == TorsionSectionType.HOLLOW) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "Ød_iç=${p47FmtClean(safeInnerD)}",
                        secCx,
                        secDimY + 25.dp.toPx(),
                        cyanPaint
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawHorizontalDimArrow(x0: Float, x1: Float, y: Float, color: Color) {
    drawLine(color, Offset(x0, y), Offset(x1, y), strokeWidth = 1.2.dp.toPx())
    val a = 5.dp.toPx()
    drawLine(color, Offset(x0, y), Offset(x0 + a, y - a * 0.55f), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x0, y), Offset(x0 + a, y + a * 0.55f), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - a, y - a * 0.55f), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - a, y + a * 0.55f), strokeWidth = 1.2.dp.toPx())
}

private fun DrawScope.drawVerticalDimArrow(x: Float, yTop: Float, yBot: Float, color: Color) {
    drawLine(color, Offset(x, yTop), Offset(x, yBot), strokeWidth = 1.2.dp.toPx())
    val a = 4.5.dp.toPx()
    drawLine(color, Offset(x, yTop), Offset(x - a * 0.55f, yTop + a), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x, yTop), Offset(x + a * 0.55f, yTop + a), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x, yBot), Offset(x - a * 0.55f, yBot - a), strokeWidth = 1.2.dp.toPx())
    drawLine(color, Offset(x, yBot), Offset(x + a * 0.55f, yBot - a), strokeWidth = 1.2.dp.toPx())
}

private fun DrawScope.drawTorqueArcArrow(
    center: Offset,
    radius: Float,
    startAngle: Float,
    sweepAngle: Float,
    color: Color
) {
    val rectW = radius * 0.70f
    val rectH = radius * 2.0f
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - rectW * 0.5f, center.y - rectH * 0.5f),
        size = Size(rectW, rectH),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )
    val endAngleRad = Math.toRadians((startAngle + sweepAngle).toDouble())
    val tipX = center.x + (rectW * 0.5f) * cos(endAngleRad).toFloat()
    val tipY = center.y + (rectH * 0.5f) * sin(endAngleRad).toFloat()
    val sign = if (sweepAngle >= 0f) 1.0 else -1.0
    val tangentAngle = endAngleRad + sign * (PI / 2.0)
    val headLen = 6.5.dp.toPx()
    val wing1 = tangentAngle - 2.45
    val wing2 = tangentAngle + 2.45
    drawLine(
        color = color,
        start = Offset(tipX, tipY),
        end = Offset(tipX + headLen * cos(wing1).toFloat(), tipY + headLen * sin(wing1).toFloat()),
        strokeWidth = 2.1.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(tipX, tipY),
        end = Offset(tipX + headLen * cos(wing2).toFloat(), tipY + headLen * sin(wing2).toFloat()),
        strokeWidth = 2.1.dp.toPx(),
        cap = StrokeCap.Round
    )
}

@Composable
fun TorsionStaleWarningCard(
    onRecalculateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    KaplanMetallicCard(
        accentColor = KaplanWarningAmber,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_p47_stale_warning")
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
                text = "Giriş verileri değiştirildi. Eski sonuçlar güvenlik nedeniyle geçersiz kılındı; güncel gerilme, burulma açısı ve doğrulama tablosu için 'Hesapla' butonuna dokunun.",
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
                    .testTag("btn_p47_recalculate")
            )
        }
    }
}

@Composable
fun TorsionEngineeringVerificationTableCard(
    result: TorsionDesignResult,
    modifier: Modifier = Modifier
) {
    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    val selectedDiaLabel = if (result.sectionType == TorsionSectionType.HOLLOW) {
        "Ø${p47FmtClean(result.outerDiameterMm)} / Ø${p47FmtClean(result.innerDiameterMm)} mm"
    } else {
        "Ø${p47FmtClean(result.outerDiameterMm)} mm"
    }
    val twistPerMm = result.twistAngleDeg / result.lengthMm.coerceAtLeast(1.0)
    val isDiaSufficient = result.outerDiameterMm + 1e-6 >= result.requiredMinDiameterMm
    val isTwistAdvisoryOk = result.twistAngleDeg <= 0.25 + 0.01

    data class VerificationRow(
        val param: String,
        val computed: String,
        val criterion: String,
        val passed: Boolean,
        val tag: String
    )

    val rows = listOf(
        VerificationRow(
            param = "Aktarılan Tork (T)",
            computed = "${p47Fmt2(result.torqueNm)} N·m",
            criterion = if (result.autoTorqueFromPower) "9550·P/n" else "Manuel T",
            passed = result.torqueNm > 0.0,
            tag = "verif_p47_torque"
        ),
        VerificationRow(
            param = "Burulma Kayma Gerilmesi (τ)",
            computed = "${p47Fmt2(result.shearStressMpa)} MPa",
            criterion = "≤ ${p47Fmt2(result.allowableShearStressMpa)} MPa",
            passed = result.isStressSafe,
            tag = "verif_p47_shear"
        ),
        VerificationRow(
            param = "İzin Verilen Gerilme (τ_em)",
            computed = "${p47Fmt2(result.allowableShearStressMpa)} MPa",
            criterion = if (result.useCustomAllowableShear) "Özel Kriter" else "Re/(√3·S)",
            passed = result.allowableShearStressMpa > 0.0,
            tag = "verif_p47_allowable"
        ),
        VerificationRow(
            param = "Hesaplanan Emniyet (S_hesap)",
            computed = p47Fmt2(result.calculatedSafetyFactor),
            criterion = "≥ ${p47Fmt2(result.targetSafetyFactor)}",
            passed = result.isSafetyFactorSafe,
            tag = "verif_p47_safety"
        ),
        VerificationRow(
            param = "Burulma Açısı (θ)",
            computed = "${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt5(result.twistAngleRad)} rad)",
            criterion = "≤ 0.25° (rijitlik ref.)",
            passed = isTwistAdvisoryOk,
            tag = "verif_p47_twist"
        ),
        VerificationRow(
            param = "Birim Boyda Açı (θ/L)",
            computed = "${p47Fmt3(result.twistAngleDegPerMeter)} °/m (${p47Fmt6(twistPerMm)} °/mm)",
            criterion = "≤ 1.00 °/m",
            passed = result.twistAngleDegPerMeter <= 1.0 + 1e-6,
            tag = "verif_p47_twist_per_len"
        ),
        VerificationRow(
            param = "Gerekli Minimum Çap (d_min)",
            computed = "${p47Fmt2(result.requiredMinDiameterMm)} mm",
            criterion = "≤ ${p47FmtClean(result.outerDiameterMm)} mm",
            passed = isDiaSufficient,
            tag = "verif_p47_min_dia"
        ),
        VerificationRow(
            param = "Seçilen Mil Çapı",
            computed = selectedDiaLabel,
            criterion = "≥ ${p47Fmt2(result.requiredMinDiameterMm)} mm",
            passed = isDiaSufficient,
            tag = "verif_p47_selected_dia"
        ),
        VerificationRow(
            param = "Uygunluk Durumu",
            computed = result.suitabilityText,
            criterion = if (result.isSuitable) "Tüm Sınırlar Uygun" else "Gerilme/Çap Yetersiz",
            passed = result.isSuitable,
            tag = "verif_p47_status"
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = modifier
                .fillMaxWidth()
                .testTag("card_p47_verification_table")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Mühendislik Doğrulama Tablosu", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0D0E12))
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
                        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.7.dp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .testTag(row.tag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.param,
                            color = Color(0xFFE5E7EB),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            text = row.computed,
                            color = if (row.tag == "verif_p47_status") statusColor else Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.0f)
                        )
                        Text(
                            text = row.criterion,
                            color = Color(0xFFA1A7B3),
                            fontSize = 10.sp,
                            modifier = Modifier.weight(0.85f)
                        )
                        Box(
                            modifier = Modifier.width(36.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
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

        // Evaluation Summary Checklist (Hesap Özeti ve Değerlendirme) + Verdict banner
        KaplanMetallicCard(
            accentColor = statusColor,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p47_eval_summary")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Hesap Özeti ve Değerlendirme", color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                val evalChecks = listOf(
                    Pair(
                        result.isStressSafe,
                        if (result.isStressSafe) {
                            "Mildeki kayma gerilmesi (${p47Fmt2(result.shearStressMpa)} MPa), izin verilen değer (${p47Fmt2(result.allowableShearStressMpa)} MPa) altındadır."
                        } else {
                            "Mildeki kayma gerilmesi (${p47Fmt2(result.shearStressMpa)} MPa), izin verilen sınırı (${p47Fmt2(result.allowableShearStressMpa)} MPa) aşmaktadır."
                        }
                    ),
                    Pair(
                        result.isSafetyFactorSafe,
                        if (result.isSafetyFactorSafe) {
                            "Emniyet katsayısı ${p47Fmt2(result.calculatedSafetyFactor)} olup, tasarım kriterini (≥ ${p47Fmt2(result.targetSafetyFactor)}) sağlamaktadır."
                        } else {
                            "Emniyet katsayısı ${p47Fmt2(result.calculatedSafetyFactor)}, hedef sınırın (${p47Fmt2(result.targetSafetyFactor)}) altındadır."
                        }
                    ),
                    Pair(
                        isTwistAdvisoryOk,
                        "Burulma açısı ${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt5(result.twistAngleRad)} rad) ve birim boyda ${p47Fmt3(result.twistAngleDegPerMeter)} °/m olarak hesaplanmıştır."
                    ),
                    Pair(
                        isDiaSufficient,
                        if (isDiaSufficient) {
                            "Seçilen mil çapı (${p47FmtClean(result.outerDiameterMm)} mm), gerekli minimum çaptan (${p47Fmt2(result.requiredMinDiameterMm)} mm) büyüktür."
                        } else {
                            "Seçilen mil çapı (${p47FmtClean(result.outerDiameterMm)} mm), gerekli minimum çaptan (${p47Fmt2(result.requiredMinDiameterMm)} mm) küçüktür."
                        }
                    )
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
                    evalChecks.forEach { (ok, msg) ->
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = null,
                                tint = if (ok) KaplanSuccessGreen else KaplanErrorRed,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = msg,
                                color = Color(0xFFE5E7EB),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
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
                        .testTag("card_p47_verdict_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Sonuç: ${result.suitabilityReason}",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("text_p47_verdict_summary")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TorsionFormulasTabContent(
    draftSectionType: TorsionSectionType,
    draftOuterDiaMm: Double,
    draftInnerDiaMm: Double,
    draftLengthMm: Double,
    draftTorqueNm: Double,
    result: TorsionDesignResult?,
    validation: TorsionValidationResult,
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
            TorsionStaleWarningCard(onRecalculateClick = onRecalculateClick)
            KaplanMetallicCard(accentColor = Color(0xFF525866), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Straighten, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                        Text("Teknik Çizim ve Kesit (Canlı Giriş)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                    TorsionShaftTechnicalCanvas(
                        sectionType = draftSectionType,
                        outerDiameterMm = draftOuterDiaMm,
                        innerDiameterMm = draftInnerDiaMm,
                        lengthMm = draftLengthMm,
                        torqueNm = draftTorqueNm,
                        twistAngleDeg = null,
                        isSuitable = true,
                        showCrossSectionDetail = true,
                        modifier = Modifier.testTag("canvas_p47_formula_drawing")
                    )
                }
            }
        }
        return
    }

    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    val torqueNmm = result.torqueNm * 1000.0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Tork Hesabı
        TorsionFormulaBlockCard(
            badge = "1. AKTARILAN TORK (T = 9550 · P / n)",
            formulaLine = if (result.autoTorqueFromPower) "T = 9550 × P / n" else "T = Manuel Tanımlı Tork",
            substitutedLine = if (result.autoTorqueFromPower) {
                "T = 9550 × ${p47Fmt2(result.powerKw)} / ${p47FmtClean(result.rpm)} = ${p47Fmt2(result.torqueNm)} N·m (${p47FmtGrouped(torqueNmm)} N·mm)"
            } else {
                "T = ${p47Fmt2(result.torqueNm)} N·m (${p47FmtGrouped(torqueNmm)} N·mm)"
            },
            unitNote = "Birim Dönüşümü: P [kW], n [d/d] → T [N·m];  T [N·mm] = T [N·m] × 1000",
            testTag = "card_p47_formula_torque"
        )

        // 2. Kutupsal Atalet Momenti & Kesit Modülü
        val inertiaFormula = if (result.sectionType == TorsionSectionType.SOLID) {
            "J = π · d⁴ / 32    |    Wp = π · d³ / 16"
        } else {
            "J = π · (D⁴ − d_iç⁴) / 32    |    Wp = J / (D / 2)"
        }
        val inertiaSub = if (result.sectionType == TorsionSectionType.SOLID) {
            "J = π × ${p47FmtClean(result.outerDiameterMm)}⁴ / 32 = ${p47FmtGrouped(result.polarInertiaMm4)} mm⁴ | Wp = ${p47FmtGrouped(result.polarSectionModulusMm3)} mm³"
        } else {
            "J = π × (${p47FmtClean(result.outerDiameterMm)}⁴ − ${p47FmtClean(result.innerDiameterMm)}⁴) / 32 = ${p47FmtGrouped(result.polarInertiaMm4)} mm⁴ | Wp = ${p47FmtGrouped(result.polarSectionModulusMm3)} mm³"
        }
        val inertiaUnitNote = if (result.sectionType == TorsionSectionType.SOLID) {
            "d [mm] → J [mm⁴] = ${String.format(Locale.US, "%.4e", result.polarInertiaM4)} m⁴ (1 m⁴ = 10¹² mm⁴)"
        } else {
            "Koşul: d_iç (${p47FmtClean(result.innerDiameterMm)} mm) < D (${p47FmtClean(result.outerDiameterMm)} mm) | J = ${String.format(Locale.US, "%.4e", result.polarInertiaM4)} m⁴"
        }
        TorsionFormulaBlockCard(
            badge = "2. KUTUPSAL ATALET MOMENTİ (J) — ${result.sectionType.shortLabelTr.uppercase(Locale("tr", "TR"))}",
            formulaLine = inertiaFormula,
            substitutedLine = inertiaSub,
            unitNote = inertiaUnitNote,
            testTag = "card_p47_formula_inertia"
        )

        // 3. Burulma Kayma Gerilmesi (τ)
        val shearFormula = if (result.sectionType == TorsionSectionType.SOLID) {
            "τ = 16 · T / (π · d³) = T / Wp"
        } else {
            "τ_maks = T · (D / 2) / J = 16 · T · D / (π · (D⁴ − d_iç⁴))"
        }
        val shearSub = if (result.sectionType == TorsionSectionType.SOLID) {
            "τ = 16 × ${p47FmtGrouped(torqueNmm)} / (π × ${p47FmtClean(result.outerDiameterMm)}³) = ${p47Fmt2(result.shearStressMpa)} MPa"
        } else {
            "τ_maks = ${p47FmtGrouped(torqueNmm)} × ${p47Fmt2(result.outerDiameterMm / 2.0)} / ${p47FmtGrouped(result.polarInertiaMm4)} = ${p47Fmt2(result.shearStressMpa)} MPa"
        }
        val shearUnitNote = if (result.sectionType == TorsionSectionType.SOLID) {
            "T [N·mm], d [mm] → τ [N/mm² = MPa]"
        } else {
            "Maksimum kayma gerilmesi dış yüzeyde (r_maks = D/2 = ${p47Fmt2(result.outerDiameterMm / 2.0)} mm) hesaplanır; d_iç < D sağlanmıştır."
        }
        TorsionFormulaBlockCard(
            badge = "3. BURULMA KAYMA GERİLMESİ (τ)",
            formulaLine = shearFormula,
            substitutedLine = shearSub,
            unitNote = shearUnitNote,
            testTag = "card_p47_formula_shear"
        )

        // 4. Burulma Açısı (θ) ve Birim Uzunluk Başına Açı (θ/L)
        val twistPerMm = result.twistAngleDeg / result.lengthMm.coerceAtLeast(1.0)
        TorsionFormulaBlockCard(
            badge = "4. BURULMA AÇISI (θ = T · L / (G · J))",
            formulaLine = "θ [rad] = (T · L) / (G · J)    |    θ [°] = θ [rad] × (180 / π)",
            substitutedLine = "θ = (${p47FmtGrouped(torqueNmm)} × ${p47FmtClean(result.lengthMm)}) / (${p47FmtGrouped(result.shearModulusGpa * 1000.0)} × ${p47FmtGrouped(result.polarInertiaMm4)}) = ${p47Fmt5(result.twistAngleRad)} rad = ${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt3(result.twistAngleDegPerMeter)} °/m | ${p47Fmt6(twistPerMm)} °/mm)",
            unitNote = "Birim Kontrolü: T [N·mm], L [mm], G = ${p47Fmt1(result.shearModulusGpa)} GPa = ${p47FmtGrouped(result.shearModulusGpa * 1000.0)} N/mm², J [mm⁴]",
            testTag = "card_p47_formula_twist"
        )

        // 5. Minimum Mil Çapı & Tasarım Kriteri (no double application of S!)
        val minDiaFormula = if (result.sectionType == TorsionSectionType.SOLID) {
            "d_min = ∛(16 · T / (π · τ_em))"
        } else {
            "D_min: 16 · T · D / (π · (D⁴ − d_iç⁴)) ≤ τ_em"
        }
        val safetyHeaderFormula = if (result.useCustomAllowableShear) {
            "$minDiaFormula  |  τ_em = Özel Sınır  |  ${if (result.shearYieldStressMpa != null) "S_hesap = τ_akma / τ" else "τ ≤ τ_em"}"
        } else {
            "$minDiaFormula  |  τ_em = (Re / √3) / S  |  S_hesap = τ_akma / τ"
        }
        val safetySubLine = if (result.useCustomAllowableShear) {
            "τ_em = ${p47Fmt2(result.allowableShearStressMpa)} MPa (Özel) → d_min = ${p47Fmt2(result.requiredMinDiameterMm)} mm (Seçilen Ø${p47FmtClean(result.outerDiameterMm)} mm) | τ = ${p47Fmt2(result.shearStressMpa)} MPa | S_hesap = ${p47Fmt2(result.calculatedSafetyFactor)} → ${result.suitabilityText}"
        } else {
            "τ_akma = ${p47Fmt1(result.yieldStrengthMpa ?: 0.0)}/√3 = ${p47Fmt2(result.shearYieldStressMpa ?: 0.0)} MPa → τ_em = ${p47Fmt2(result.allowableShearStressMpa)} MPa (S=${p47Fmt2(result.targetSafetyFactor)})\nd_min = ${p47Fmt2(result.requiredMinDiameterMm)} mm (Seçilen Ø${p47FmtClean(result.outerDiameterMm)} mm) | S_hesap = ${p47Fmt2(result.calculatedSafetyFactor)} → ${result.suitabilityText}"
        }
        val designCriterionNote = if (result.useCustomAllowableShear) {
            "Tasarım Kriteri: Kullanıcı tanımlı τ_em = ${p47Fmt2(result.allowableShearStressMpa)} MPa doğrudan d_min formülünde uygulanır; emniyet katsayısı S ayrıca iki kez çarpılmaz."
        } else {
            "Tasarım Kriteri (von Mises): τ_em = (Re / √3) / S = ${p47Fmt2(result.allowableShearStressMpa)} MPa olarak tanımlandığından d_min formülünde S iki kez uygulanmaz."
        }
        TorsionFormulaBlockCard(
            badge = "5. MİNİMUM MİL ÇAPI & TASARIM KRİTERİ",
            formulaLine = safetyHeaderFormula,
            substitutedLine = safetySubLine,
            unitNote = designCriterionNote,
            accent = statusColor,
            testTag = "card_p47_formula_safety"
        )

        // Embedded Teknik Çizim ve Kesit synced with real inputs
        KaplanMetallicCard(accentColor = Color(0xFFD4D8DF), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Straighten, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                    Text("Teknik Çizim ve Kesit", color = KaplanOrangePrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                }
                TorsionShaftTechnicalCanvas(
                    sectionType = draftSectionType,
                    outerDiameterMm = draftOuterDiaMm,
                    innerDiameterMm = draftInnerDiaMm,
                    lengthMm = draftLengthMm,
                    torqueNm = draftTorqueNm,
                    twistAngleDeg = result.twistAngleDeg,
                    isSuitable = result.isSuitable,
                    showCrossSectionDetail = true,
                    modifier = Modifier.testTag("canvas_p47_formula_drawing")
                )
            }
        }

        // Engineering Verification Table + Hesap Özeti ve Değerlendirme
        TorsionEngineeringVerificationTableCard(result = result)

        // Assumptions & Unit Consistency Card
        KaplanMetallicCard(
            accentColor = Color(0xFF525866),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p47_assumptions")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(15.dp))
                    Text("Hesaplama Varsayımları ve Birim Kontrolü", color = Color(0xFFD4D8DF), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("• Kesit doğrusal elastik (Hooke bölgesi, τ ≤ τ_akma), homojen ve izotropiktir.", color = Color(0xFFD4D8DF), fontSize = 10.8.sp)
                Text("• Saf Saint-Venant burulması esas alınmıştır; kama kanalı / fatura çentik faktörleri P4.2–P4.5 modüllerinde ayrıca değerlendirilir.", color = Color(0xFFD4D8DF), fontSize = 10.8.sp)
                Text("• İçi boş milde maksimum kayma gerilmesi dış yüzeyde (r = D/2) oluşur ve d_iç < D koşulu zorunludur.", color = Color(0xFFD4D8DF), fontSize = 10.8.sp)
                Text("• Birim zinciri: T [N·m] × 10³ → [N·mm], G [GPa] × 10³ → [N/mm² = MPa], L [mm], J [mm⁴] → θ [rad] → θ·180/π [°].", color = Color(0xFFA1A7B3), fontSize = 10.5.sp)
                Text("• Malzeme verisi doğrulanmamışsa (Re veya G eksikse) varsayımsal değer üretilmez; kullanıcıdan özel giriş istenir.", color = Color(0xFFA1A7B3), fontSize = 10.5.sp)
            }
        }
    }
}

@Composable
private fun TorsionFormulaBlockCard(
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
                    .background(Color(0xFF0B0C0F))
                    .border(0.9.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = formulaLine,
                    color = Color(0xFFE5E7EB),
                    fontSize = 12.2.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = substitutedLine,
                color = Color.White,
                fontSize = 11.6.sp,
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


internal data class TorsionPdfReportPayload(
    val calculationTitle: String,
    val category: String,
    val inputs: List<Pair<String, String>>,
    val formulas: List<String>,
    val steps: List<String>,
    val results: List<Pair<String, String>>,
    val technicalNotes: String
)

internal fun buildTorsionPdfReportPayload(result: TorsionDesignResult): TorsionPdfReportPayload {
    val torqueFormula = if (result.autoTorqueFromPower) "T = 9550 · P / n" else "T = Manuel Tork"
    val inertiaFormula = if (result.sectionType == TorsionSectionType.SOLID) {
        "J = π·d⁴ / 32 ; τ = 16·T / (π·d³)"
    } else {
        "J = π·(D⁴ − d_iç⁴) / 32 ; τ = T·(D/2) / J"
    }
    return TorsionPdfReportPayload(
        calculationTitle = "Burulma Hesaplama Raporu (Ø${p47FmtClean(result.outerDiameterMm)} mm)",
        category = "Makine ve Mekanik Sistemler",
        inputs = buildList {
            add("Mil Kesit Tipi" to result.sectionType.labelTr)
            add("Güç / Devir" to "${p47Fmt2(result.powerKw)} kW @ ${p47FmtClean(result.rpm)} d/d")
            add("Aktarılan Tork (T)" to "${p47Fmt2(result.torqueNm)} N·m")
            add("Dış Çap (D) / Boy (L)" to "${p47FmtClean(result.outerDiameterMm)} mm / ${p47FmtClean(result.lengthMm)} mm")
            if (result.sectionType == TorsionSectionType.HOLLOW) {
                add("İç Çap (d_iç)" to "${p47FmtClean(result.innerDiameterMm)} mm")
            }
            add("Malzeme" to "${result.materialName} (${result.materialNorm})")
            add("Kayma Modülü (G)" to "${p47Fmt1(result.shearModulusGpa)} GPa")
            add("Hedef Emniyet (S) / τ_em" to "${p47Fmt2(result.targetSafetyFactor)} / ${p47Fmt2(result.allowableShearStressMpa)} MPa")
        },
        formulas = listOf(
            torqueFormula,
            inertiaFormula,
            "θ = T·L / (G·J) [rad] → θ(°) = θ(rad)·180/π",
            "d_min = ∛(16·T / (π·τ_em))"
        ),
        steps = result.formulaSteps,
        results = listOf(
            "Aktarılan Tork (T)" to "${p47Fmt2(result.torqueNm)} N·m",
            "Kutupsal Atalet Momenti (J)" to "${p47FmtGrouped(result.polarInertiaMm4)} mm⁴",
            "Burulma Kayma Gerilmesi (τ)" to "${p47Fmt2(result.shearStressMpa)} MPa",
            "Burulma Açısı (θ)" to "${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt5(result.twistAngleRad)} rad)",
            "Birim Uzunluk Burulma (θ/L)" to "${p47Fmt3(result.twistAngleDegPerMeter)} °/m",
            "Gerekli Min. Mil Çapı (d_min)" to "${p47Fmt2(result.requiredMinDiameterMm)} mm (Std. Ø${p47FmtClean(result.recommendedStandardDiameterMm)} mm)",
            "Emniyet Katsayısı (S_hesap)" to p47Fmt2(result.calculatedSafetyFactor),
            "İzin Verilen Gerilme Kontrolü" to if (result.isStressSafe) "τ ≤ τ_em (Güvenli)" else "τ > τ_em (Sınır Aşıldı)",
            "Uygunluk Durumu" to result.suitabilityText
        ),
        technicalNotes = "Standartlar: DIN 743, von Mises (τ_akma = Re / √3). ${result.suitabilityReason}"
    )
}

internal fun buildTorsionShareReportText(result: TorsionDesignResult): String = buildString {
    appendLine("KAPLAN MEKANİK PRO - BURULMA HESAPLAMA RAPORU (P4.7)")
    appendLine("Kesit: ${result.sectionType.labelTr}")
    appendLine("---------------------------------------------------")
    appendLine("GİRİŞ VERİLERİ:")
    appendLine("• Güç / Devir: ${p47Fmt2(result.powerKw)} kW @ ${p47FmtClean(result.rpm)} d/d")
    appendLine("• Tork (T): ${p47Fmt2(result.torqueNm)} N·m")
    if (result.sectionType == TorsionSectionType.HOLLOW) {
        appendLine("• Dış / İç Çap / Boy: Ø${p47FmtClean(result.outerDiameterMm)} / Ø${p47FmtClean(result.innerDiameterMm)} / ${p47FmtClean(result.lengthMm)} mm")
    } else {
        appendLine("• Çap / Boy: Ø${p47FmtClean(result.outerDiameterMm)} / ${p47FmtClean(result.lengthMm)} mm")
    }
    appendLine("• Malzeme: ${result.materialName} (G = ${p47Fmt1(result.shearModulusGpa)} GPa, τ_em = ${p47Fmt2(result.allowableShearStressMpa)} MPa)")
    appendLine("---------------------------------------------------")
    appendLine("SONUÇLAR:")
    appendLine("• Kutupsal Atalet Momenti (J): ${p47FmtGrouped(result.polarInertiaMm4)} mm⁴")
    appendLine("• Burulma Kayma Gerilmesi (τ): ${p47Fmt2(result.shearStressMpa)} MPa")
    appendLine("• Burulma Açısı (θ): ${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt5(result.twistAngleRad)} rad)")
    appendLine("• Birim Boy Burulma (θ/L): ${p47Fmt3(result.twistAngleDegPerMeter)} °/m")
    appendLine("• Gerekli Min. Çap (d_min): ${p47Fmt2(result.requiredMinDiameterMm)} mm")
    appendLine("• Emniyet Katsayısı (S_hesap): ${p47Fmt2(result.calculatedSafetyFactor)}")
    appendLine("• Durum: ${result.suitabilityText}")
}

internal fun buildTorsionHistoryEntity(result: TorsionDesignResult): CalculationEntity {
    val dims = if (result.sectionType == TorsionSectionType.HOLLOW) {
        "D=${p47FmtClean(result.outerDiameterMm)} mm, di=${p47FmtClean(result.innerDiameterMm)} mm"
    } else {
        "d=${p47FmtClean(result.outerDiameterMm)} mm"
    }
    return CalculationEntity(
        title = "Burulma Hesabı: Ø${p47FmtClean(result.outerDiameterMm)} mm (${result.sectionType.shortLabelTr})",
        category = "Mukavemet",
        inputSummary = "P=${p47Fmt2(result.powerKw)} kW, n=${p47FmtClean(result.rpm)} d/d, T=${p47Fmt2(result.torqueNm)} Nm, $dims, L=${p47FmtClean(result.lengthMm)} mm, G=${p47Fmt1(result.shearModulusGpa)} GPa, S=${p47Fmt2(result.targetSafetyFactor)}, tau_em=${p47Fmt2(result.allowableShearStressMpa)} MPa, ${result.materialName}",
        resultSummary = "T=${p47Fmt2(result.torqueNm)} Nm, τ=${p47Fmt2(result.shearStressMpa)} MPa, θ=${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt3(result.twistAngleDegPerMeter)} °/m), d_min=${p47Fmt2(result.requiredMinDiameterMm)} mm, S=${p47Fmt2(result.calculatedSafetyFactor)}, ${result.suitabilityText}",
        formulaUsed = if (result.sectionType == TorsionSectionType.SOLID) "T=9550·P/n, τ=16T/(πd³), J=πd⁴/32, θ=TL/(GJ)" else "T=9550·P/n, τ=T(D/2)/J, J=π(D⁴-d_i⁴)/32, θ=TL/(GJ)",
        calculationSteps = result.formulaSteps.joinToString("\n")
    )
}
