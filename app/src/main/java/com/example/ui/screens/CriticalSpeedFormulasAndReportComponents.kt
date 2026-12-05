package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedDesignResult
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedRiskLevel
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedValidationResult
import com.example.domain.calculations.MechanicsCalculator.CriticalSupportType
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun riskColorFor(level: CriticalSpeedRiskLevel): Color = when (level) {
    CriticalSpeedRiskLevel.SAFE -> KaplanSuccessGreen
    CriticalSpeedRiskLevel.CAUTION, CriticalSpeedRiskLevel.SUPERCRITICAL -> KaplanWarningAmber
    CriticalSpeedRiskLevel.RESONANCE_DANGER -> KaplanErrorRed
}

@Composable
fun CriticalSpeedResultsCard(
    result: CriticalSpeedDesignResult?,
    validation: CriticalSpeedValidationResult,
    isCalculationStale: Boolean
) {
    KaplanMetallicCard(
        accentColor = when {
            result == null || !validation.isValid -> KaplanErrorRed
            isCalculationStale -> KaplanWarningAmber
            else -> Color(0xFFD4D8DF)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_p46_results")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Assessment, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                Text("Hesaplama Sonuçları", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }

            if (!validation.isValid) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanErrorRed.copy(alpha = 0.14f))
                        .border(1.dp, KaplanErrorRed, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                        .testTag("banner_p46_validation_error")
                ) {
                    Text(
                        text = validation.errors.joinToString("\n• ", prefix = "• "),
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            if (isCalculationStale && validation.isValid) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanWarningAmber.copy(alpha = 0.16f))
                        .border(1.dp, KaplanWarningAmber, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("banner_p46_stale_results")
                ) {
                    Text(
                        text = "Geometri veya giriş verileri değiştirildi. Güncel kritik devir sonuçları için \"Hesapla\" butonuna basın.",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (result != null && validation.isValid && !isCalculationStale) {
                val statusColor = riskColorFor(result.riskLevel)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val narrow = maxWidth < 330.dp
                    if (narrow) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ResultMetricsColumn(result = result, statusColor = statusColor)
                            CriticalSpeedGaugeColumn(result = result, statusColor = statusColor, modifier = Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ResultMetricsColumn(
                                result = result,
                                statusColor = statusColor,
                                modifier = Modifier.weight(1.22f)
                            )
                            CriticalSpeedGaugeColumn(
                                result = result,
                                statusColor = statusColor,
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultMetricsColumn(
    result: CriticalSpeedDesignResult,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ShaftResultMetricRow(
            label = "Kritik Devir (nk)",
            value = "${p46Fmt0(result.criticalSpeedRpm)} d/d",
            valueColor = statusColor,
            valueTestTag = "text_p46_result_nk"
        )
        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
        ShaftResultMetricRow(
            label = "Çalışma Devri (n)",
            value = "${p46Fmt0(result.operatingRpm)} d/d",
            valueColor = Color.White,
            valueTestTag = "text_p46_result_n"
        )
        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
        ShaftResultMetricRow(
            label = "Devir Oranı (n / nk)",
            value = p46Fmt2(result.speedRatio),
            valueColor = statusColor,
            valueTestTag = "text_p46_result_ratio"
        )
        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
        ShaftResultMetricRow(
            label = "Statik Sehim (δ)",
            value = "${p46Fmt3(result.maxStaticDeflectionMm)} mm",
            valueColor = Color.White,
            valueTestTag = "text_p46_result_deflection"
        )
        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
        ShaftResultMetricRow(
            label = "Emniyet Katsayısı",
            value = p46Fmt2(result.safetyFactor),
            valueColor = statusColor,
            valueTestTag = "text_p46_result_safety"
        )
        HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .testTag("text_p46_result_status"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Sonuç", color = Color(0xFFE5E7EB), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(
                    imageVector = if (result.riskLevel == CriticalSpeedRiskLevel.SAFE) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(result.riskLevel.statusBadgeTr, color = statusColor, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("(${result.riskLevel.detailTr})", color = statusColor, fontSize = 9.5.sp)
                }
            }
        }
    }
}

@Composable
private fun CriticalSpeedGaugeColumn(
    result: CriticalSpeedDesignResult,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val w = size.width
            val h = size.height
            val radius = minOf(w * 0.42f, h * 0.72f)
            val cx = w * 0.5f
            val cy = h * 0.78f
            val strokeW = 14.dp.toPx()
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // 3 zones over 180° (left 180° = ratio 0.0 -> right 360° = ratio 1.2)
            // Safe zone: 0.0..0.70 (105 deg sweep)
            drawArc(
                color = KaplanSuccessGreen,
                startAngle = 180f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )
            // Caution zone: 0.70..1.00 (45 deg sweep)
            drawArc(
                color = KaplanWarningAmber,
                startAngle = 285f,
                sweepAngle = 45f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )
            // Danger zone: 1.00..1.20+ (30 deg sweep)
            drawArc(
                color = KaplanErrorRed,
                startAngle = 330f,
                sweepAngle = 30f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
            )

            // Needle angle mapped across 0.0..1.20 -> 180..360 deg
            val clamped = result.speedRatio.coerceIn(0.0, 1.2)
            val deg = 180.0 + (clamped / 1.2) * 180.0
            val rad = Math.toRadians(deg)
            val nx = cx + (radius * 0.88f) * cos(rad).toFloat()
            val ny = cy + (radius * 0.88f) * sin(rad).toFloat()
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(nx, ny),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = statusColor, radius = 4.5.dp.toPx(), center = Offset(cx, cy))

            // Scale labels 0.0, 0.5, 0.7, 1.0
            val labelPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(212, 216, 223)
                textSize = 9.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }
            listOf(0.0 to "0.0", 0.5 to "0.5", 0.7 to "0.7", 1.0 to "1.0").forEach { (r, lbl) ->
                val aRad = Math.toRadians(180.0 + (r / 1.2) * 180.0)
                val lx = cx + (radius + strokeW * 0.85f) * cos(aRad).toFloat()
                val ly = cy + (radius + strokeW * 0.85f) * sin(aRad).toFloat() + 3.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(lbl, lx, ly, labelPaint)
            }
        }
        Text("Devir Oranı\nn / nk", color = Color(0xFFD4D8DF), fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center)
        Text(p46Fmt2(result.speedRatio), color = statusColor, fontSize = 18.sp, fontWeight = FontWeight.Black)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF08090C))
                .border(0.8.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GaugeLegendRow(KaplanSuccessGreen, "≤ 0.70 : Güvenli")
            GaugeLegendRow(KaplanWarningAmber, "0.70 – 1.00 : Dikkat")
            GaugeLegendRow(KaplanErrorRed, "≥ 1.00 : Rezonans Riski")
        }
    }
}

@Composable
private fun GaugeLegendRow(dotColor: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(text, color = Color(0xFFE5E7EB), fontSize = 9.5.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CriticalSpeedBottomActionBar(
    enabledCalculate: Boolean,
    hasValidResult: Boolean,
    onCalculateClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 330.dp
        if (narrow) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActionButtonsGroup(enabledCalculate, hasValidResult, onCalculateClick, onPdfClick, onSaveClick, onShareClick, useWeights = false)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionButtonsGroup(enabledCalculate, hasValidResult, onCalculateClick, onPdfClick, onSaveClick, onShareClick, useWeights = true)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ActionButtonsGroup(
    enabledCalculate: Boolean,
    hasValidResult: Boolean,
    onCalculateClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    useWeights: Boolean
) {
    Button(
        onClick = onCalculateClick,
        enabled = enabledCalculate,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = KaplanOrangePrimary,
            contentColor = Color(0xFF060709),
            disabledContainerColor = Color(0xFF2D3139),
            disabledContentColor = Color(0xFF7D8594)
        ),
        modifier = (if (useWeights) Modifier.weight(1.05f) else Modifier)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("btn_p46_calculate")
    ) {
        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Hesapla", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }

    SecondaryActionPill("PDF Rapor", Icons.Default.PictureAsPdf, hasValidResult, onPdfClick, Modifier.let { if (useWeights) it.weight(1f) else it }.testTag("btn_p46_pdf"))
    SecondaryActionPill("Kaydet", Icons.Default.Bookmark, hasValidResult, onSaveClick, Modifier.let { if (useWeights) it.weight(0.88f) else it }.testTag("btn_p46_save"))
    SecondaryActionPill("Paylaş", Icons.Default.Share, hasValidResult, onShareClick, Modifier.let { if (useWeights) it.weight(0.88f) else it }.testTag("btn_p46_share"))
}

@Composable
private fun ActionButtonsGroup(
    enabledCalculate: Boolean,
    hasValidResult: Boolean,
    onCalculateClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    useWeights: Boolean
) {
    Button(
        onClick = onCalculateClick,
        enabled = enabledCalculate,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF060709)),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("btn_p46_calculate")
    ) {
        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Hesapla", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
    SecondaryActionPill("PDF Rapor", Icons.Default.PictureAsPdf, hasValidResult, onPdfClick, Modifier.testTag("btn_p46_pdf"))
    SecondaryActionPill("Kaydet", Icons.Default.Bookmark, hasValidResult, onSaveClick, Modifier.testTag("btn_p46_save"))
    SecondaryActionPill("Paylaş", Icons.Default.Share, hasValidResult, onShareClick, Modifier.testTag("btn_p46_share"))
}

@Composable
private fun SecondaryActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        border = BorderStroke(1.dp, Color(0xFF3C414D)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF111317)),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Color.White else Color(0xFF7D8594), modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(label, color = if (enabled) Color.White else Color(0xFF7D8594), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// =========================================================================
// P4.6.3: FORMÜLLER VE MÜHENDİSLİK DOĞRULAMA SEKMESİ
// =========================================================================

@Composable
fun CriticalSpeedFormulasTabContent(
    result: CriticalSpeedDesignResult?,
    validation: CriticalSpeedValidationResult,
    isCalculationStale: Boolean,
    onRecalculateClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (result == null || !validation.isValid || isCalculationStale) {
            KaplanMetallicCard(accentColor = KaplanWarningAmber, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (!validation.isValid) {
                            validation.errors.joinToString("\n• ", prefix = "• ")
                        } else {
                            "Giriş veya geometri verileri değişti. Formül doğrulama değerlerini güncellemek için yeniden hesaplayın."
                        },
                        color = Color(0xFFFDE68A),
                        fontSize = 12.sp
                    )
                    if (validation.isValid) {
                        KaplanOrangeActionButton(
                            text = "Güncel Değerlerle Hesapla",
                            icon = Icons.Default.Calculate,
                            onClick = onRecalculateClick,
                            modifier = Modifier.fillMaxWidth().testTag("btn_p46_formulas_recalculate")
                        )
                    }
                }
            }
            if (result == null) return
        }

        // 1. Hesaplama Formülleri (Rayleigh Yöntemi)
        KaplanMetallicCard(
            accentColor = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_formulas")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("∑", color = KaplanOrangePrimary, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text("Hesaplama Formülleri (Rayleigh Yöntemi)", color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                // 1. Kritik Devir (Rayleigh)
                FormulaSectionBlock(
                    title = "1. Kritik Devir (Rayleigh):",
                    formulaBox = {
                        RayleighFormulaFractionView()
                    },
                    legendItems = listOf(
                        "nk" to "Kritik devir (d/d)",
                        "g" to "Yerçekimi ivmesi (${p46Fmt2(result.gravityMps2)} m/s²)",
                        "Wi" to "i. kütlenin ağırlığı (N)",
                        "yi" to "i. kütlenin statik sehim değeri (m)"
                    ),
                    liveValueLine = "Motor Değeri: Σ(Wi·yi) = ${String.format(Locale.US, "%.4f", result.sumWiYiNm)} N·m | Σ(Wi·yi²) = ${String.format(Locale.US, "%.6f", result.sumWiYiSqNm2)} N·m² → nk = ${p46Fmt0(result.criticalSpeedRpm)} d/d",
                    valueTestTag = "text_p46_formula_rayleigh_values"
                )

                // 2. Statik Sehim
                val refBeamFormulaNum = "P · L³"
                val refBeamDen = when (result.input.supportType) {
                    CriticalSupportType.SIMPLY_SUPPORTED -> "48 · E · I"
                    CriticalSupportType.FIXED_FIXED -> "192 · E · I"
                    CriticalSupportType.CANTILEVER -> "3 · E · I"
                }
                val sehimSubtitle = if (result.input.isStepped) {
                    "Kademeli mil için sayısal Euler-Bernoulli integrali d²y/dx² = M(x)/(E·I(x)); tekdüze kiriş referansı:"
                } else {
                    "Sabit kesitli Euler-Bernoulli kiriş sehimi (d²y/dx² = M(x)/(E·I)):"
                }
                FormulaSectionBlock(
                    title = "2. Statik Sehim (Kiriş Yaklaşımı):",
                    subtitleNote = sehimSubtitle,
                    formulaBox = {
                        SimpleFractionFormulaBox(lhs = "y =", num = refBeamFormulaNum, den = refBeamDen)
                    },
                    legendItems = listOf(
                        "y" to "Sehim (m)",
                        "P" to "Uygulanan yük (N)",
                        "L" to "Mesnetler arası mesafe (m)",
                        "E" to "Elastisite modülü (${result.elasticModulusGpa.toInt()} GPa)",
                        "I" to "Atalet momenti (m⁴)"
                    ),
                    liveValueLine = "P_disk = ${p46Fmt1(result.diskMassKg * result.gravityMps2)} N | L_mesnet = ${p46FmtClean(result.bearingSpanMm)} mm | δ_maks = ${p46Fmt3(result.maxStaticDeflectionMm)} mm (Disk konumu: ${p46Fmt3(result.diskDeflectionMm)} mm)",
                    valueTestTag = "text_p46_formula_deflection_values"
                )

                // 3. Atalet Momenti (Dairesel Kesit)
                FormulaSectionBlock(
                    title = "3. Atalet Momenti (Dairesel Kesit):",
                    formulaBox = {
                        SimpleFractionFormulaBox(lhs = "I =", num = "π · d⁴", den = "64")
                    },
                    legendItems = listOf(
                        "I" to "Atalet momenti (m⁴)",
                        "d" to "Mil çapı (m)"
                    ),
                    liveValueLine = buildString {
                        append("Disk konumu Ø${p46FmtClean(result.referenceDiameterMm)} mm → I = ${String.format(Locale.US, "%.3e", result.referenceInertiaM4)} m⁴")
                        if (result.sectionsSummary.size > 1) {
                            append(" | Bölümler: ")
                            append(result.sectionsSummary.joinToString(", ") { s ->
                                "Ø${p46FmtClean(s.diameterMm)}:${String.format(Locale.US, "%.2e", s.inertiaM4)}"
                            })
                        }
                    },
                    valueTestTag = "text_p46_formula_inertia_values"
                )

                // 4. Devir Oranı ve Emniyet
                FormulaSectionBlock(
                    title = "4. Devir Oranı ve Emniyet:",
                    formulaBox = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SimpleFractionFormulaBox(lhs = "R =", num = "n", den = "nk")
                            SimpleFractionFormulaBox(lhs = "S =", num = "nk", den = "n")
                        }
                    },
                    legendItems = listOf(
                        "R" to "Devir oranı (–)",
                        "S" to "Emniyet katsayısı (–)",
                        "n" to "Çalışma devri (${p46Fmt0(result.operatingRpm)} d/d)",
                        "nk" to "Kritik devir (${p46Fmt0(result.criticalSpeedRpm)} d/d)"
                    ),
                    liveValueLine = "R = ${p46Fmt0(result.operatingRpm)} / ${p46Fmt0(result.criticalSpeedRpm)} = ${p46Fmt2(result.speedRatio)} | S = ${p46Fmt0(result.criticalSpeedRpm)} / ${p46Fmt0(result.operatingRpm)} = ${p46Fmt2(result.safetyFactor)}",
                    valueTestTag = "text_p46_formula_ratio_values"
                )
            }
        }

        // 2. Mühendislik Doğrulama ve Kontrol Tablosu
        KaplanMetallicCard(
            accentColor = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_verification_table")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Mühendislik Doğrulama ve Kontrol", color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF17191F))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Kontrol Kriteri", color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.25f))
                        Text("Hesaplanan", color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                        Text("Sınır / Öneri", color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                        Text("Durum", color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.55f), textAlign = TextAlign.End)
                    }

                    val ratioOk = result.riskLevel == CriticalSpeedRiskLevel.SAFE
                    val safetyOk = result.safetyFactor >= 2.0
                    val safetyMinOk = result.safetyFactor >= (1.0 / 0.70)

                    VerificationTableRow("Kritik Devir (nk)", "${p46Fmt0(result.criticalSpeedRpm)} d/d", "—", true, KaplanSuccessGreen)
                    VerificationTableRow("Çalışma Devri (n)", "${p46Fmt0(result.operatingRpm)} d/d", "—", true, KaplanSuccessGreen)
                    VerificationTableRow(
                        "Devir Oranı (R)",
                        p46Fmt2(result.speedRatio),
                        "≤ 0.70 (Güvenli)",
                        ratioOk,
                        riskColorFor(result.riskLevel)
                    )
                    VerificationTableRow(
                        "Statik Sehim (δ)",
                        "${p46Fmt3(result.maxStaticDeflectionMm)} mm",
                        "≤ L/500 (${p46Fmt2(result.allowableDeflectionMm)} mm)",
                        result.isDeflectionWithinLimit,
                        if (result.isDeflectionWithinLimit) KaplanSuccessGreen else KaplanWarningAmber
                    )
                    VerificationTableRow(
                        "Emniyet Katsayısı (S)",
                        p46Fmt2(result.safetyFactor),
                        "≥ 2.0",
                        safetyOk,
                        if (safetyOk) KaplanSuccessGreen else if (safetyMinOk) KaplanWarningAmber else KaplanErrorRed
                    )
                    VerificationTableRow(
                        "Rezonans Riski",
                        result.riskLevel.riskTableLabelTr,
                        "R < 0.70",
                        ratioOk,
                        riskColorFor(result.riskLevel)
                    )
                }
            }
        }

        // 3. Hesaplama Varsayımları & Sonuç Değerlendirmesi
        val statusColor = riskColorFor(result.riskLevel)
        ResponsiveTwoColumnPair(
            first = { colMod ->
                KaplanMetallicCard(
                    accentColor = null,
                    modifier = colMod.testTag("card_p46_assumptions")
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                            Text("Hesaplama Varsayımları", color = KaplanOrangePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        result.assumptions.forEach { item ->
                            Text("• $item", color = Color(0xFFE5E7EB), fontSize = 10.5.sp, lineHeight = 14.sp)
                        }
                    }
                }
            },
            second = { colMod ->
                KaplanMetallicCard(
                    accentColor = statusColor,
                    modifier = colMod.testTag("card_p46_evaluation")
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (result.riskLevel == CriticalSpeedRiskLevel.SAFE) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Sonuç Değerlendirmesi", color = KaplanOrangePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.14f))
                                .border(1.dp, statusColor, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = result.finalConclusionText,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (result.riskLevel == CriticalSpeedRiskLevel.SAFE) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun FormulaSectionBlock(
    title: String,
    subtitleNote: String? = null,
    formulaBox: @Composable () -> Unit,
    legendItems: List<Pair<String, String>>,
    liveValueLine: String,
    valueTestTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF08090C))
            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitleNote != null) {
            Text(subtitleNote, color = Color(0xFF9CA3AF), fontSize = 10.sp, lineHeight = 13.5.sp)
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 310.dp
            if (narrow) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    formulaBox()
                    SymbolLegendColumn(legendItems)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1.05f), contentAlignment = Alignment.CenterStart) {
                        formulaBox()
                    }
                    SymbolLegendColumn(legendItems, modifier = Modifier.weight(1.1f))
                }
            }
        }
        Text(
            text = liveValueLine,
            color = Color(0xFFD4D8DF),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 14.sp,
            modifier = Modifier.testTag(valueTestTag)
        )
    }
}

@Composable
private fun SymbolLegendColumn(items: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEach { (sym, desc) ->
            Row {
                Text(sym, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                Text(": $desc", color = Color(0xFFD4D8DF), fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun RayleighFormulaFractionView() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF111317))
            .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("nk =", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("60", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White))
            Text("2π", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Text("√(", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("g · Σ Wi · yi", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White))
            Text("Σ Wi · yi²", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(")", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SimpleFractionFormulaBox(lhs: String, num: String, den: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF111317))
            .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(lhs, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Column(modifier = Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(num, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White))
            Text(den, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VerificationTableRow(
    criterion: String,
    calculated: String,
    limit: String,
    isPass: Boolean,
    valueColor: Color
) {
    HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B0C0F))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(criterion, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1.25f))
        Text(calculated, color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
        Text(limit, color = Color(0xFFD4D8DF), fontSize = 10.5.sp, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
        Box(modifier = Modifier.weight(0.55f), contentAlignment = Alignment.CenterEnd) {
            Icon(
                imageVector = if (isPass) Icons.Default.Check else Icons.Default.Warning,
                contentDescription = if (isPass) "Uygun" else "Uyarı",
                tint = valueColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// =========================================================================
// P4.6: RAPOR SEKMESİ & MERKEZİ PDF / PAYLAŞIM / GEÇMİŞ YARDIMCILARI
// =========================================================================

@Composable
fun CriticalSpeedReportTabContent(
    result: CriticalSpeedDesignResult?,
    validation: CriticalSpeedValidationResult,
    isCalculationStale: Boolean,
    isFavorited: Boolean,
    onRecalculateClick: () -> Unit,
    onGeneratePdf: () -> Unit,
    onSaveFavorite: () -> Unit,
    onShare: () -> Unit
) {
    if (result == null || !validation.isValid || isCalculationStale) {
        KaplanMetallicCard(accentColor = KaplanWarningAmber, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mühendislik Raporu Hazır Değil", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = if (!validation.isValid) {
                        validation.errors.joinToString("\n• ", prefix = "• ")
                    } else {
                        "Geometri veya giriş verileri değiştirildi. Rapor oluşturmadan önce güncel verilerle hesaplayın."
                    },
                    color = Color(0xFFFDE68A),
                    fontSize = 12.sp
                )
                if (validation.isValid) {
                    KaplanOrangeActionButton(
                        text = "Hesapla ve Raporu Güncelle",
                        icon = Icons.Default.Calculate,
                        onClick = onRecalculateClick,
                        modifier = Modifier.fillMaxWidth().testTag("btn_p46_report_recalculate")
                    )
                }
            }
        }
        return
    }

    val statusColor = riskColorFor(result.riskLevel)
    KaplanMetallicCard(
        accentColor = statusColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_p46_report_summary")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Kritik Devir Kontrolü Raporu", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Mil – Rotor Sistemi (${result.input.method.labelTr})", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .border(1.dp, statusColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(result.riskLevel.statusBadgeTr, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF08090C))
                    .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("1. GİRİŞ VERİLERİ VE GEOMETRİ", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text("• Yöntem: ${result.input.method.labelTr} | Yatak: ${result.input.supportType.labelTr}", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                Text("• Malzeme: ${result.materialName} (E = ${result.elasticModulusGpa.toInt()} GPa, ρ = ${result.densityKgM3.toInt()} kg/m³)", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                Text("• Yapı: ${if (result.input.isStepped) "Kademeli (${result.sectionsSummary.size} bölüm)" else "Sabit Çaplı"} | Toplam L = ${p46FmtClean(result.totalLengthMm)} mm", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                Text("• Disk: m = ${p46Fmt1(result.diskMassKg)} kg @ ${p46FmtClean(result.input.diskPositionMm)} mm (D=${p46FmtClean(result.input.diskDiameterMm)} mm)", color = Color(0xFFE5E7EB), fontSize = 11.sp)
                Text("• Çalışma Devri: ${p46Fmt0(result.operatingRpm)} d/d | Mil Ağırlığı: ${if (result.input.includeShaftWeight) "Dahil" else "Hariç"}", color = Color(0xFFE5E7EB), fontSize = 11.sp)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF08090C))
                    .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("2. HESAPLAMA SONUÇLARI", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                ShaftResultMetricRow("Kritik Devir (1. doğal frekans)", "${p46Fmt0(result.criticalSpeedRpm)} d/d", statusColor, "text_p46_report_nk")
                HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.7.dp)
                ShaftResultMetricRow("Devir Oranı (n / nk)", p46Fmt2(result.speedRatio), statusColor, "text_p46_report_ratio")
                HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.7.dp)
                ShaftResultMetricRow("Statik Sehim (δ_maks)", "${p46Fmt3(result.maxStaticDeflectionMm)} mm", Color.White)
                HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.7.dp)
                ShaftResultMetricRow("Emniyet Katsayısı (S)", p46Fmt2(result.safetyFactor), statusColor)
                HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.7.dp)
                ShaftResultMetricRow("Uygunluk Durumu", "${result.riskLevel.statusBadgeTr} (${result.riskLevel.detailTr})", statusColor)
            }

            KaplanOrangeActionButton(
                text = "PDF Raporu Oluştur ve Paylaş",
                icon = Icons.Default.PictureAsPdf,
                onClick = onGeneratePdf,
                modifier = Modifier.fillMaxWidth().testTag("btn_p46_report_pdf")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onSaveFavorite,
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_p46_report_save"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, KaplanOrangePrimary)
                ) {
                    Text(if (isFavorited) "Favorilerde Kayıtlı" else "Kaydet & Favorile", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(0.75f).defaultMinSize(minHeight = 48.dp).testTag("btn_p46_report_share"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFD4D8DF))
                ) {
                    Text("Paylaş", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

internal fun buildCriticalSpeedPdfPayload(result: CriticalSpeedDesignResult): ShaftPdfReportPayload {
    val sectionDesc = result.sectionsSummary.joinToString("; ") {
        "B${it.index}: Ø${p46FmtClean(it.diameterMm)}x${p46FmtClean(it.lengthMm)}mm"
    }
    return ShaftPdfReportPayload(
        calculationTitle = "Kritik Devir Kontrolü Raporu (n_k=${p46Fmt0(result.criticalSpeedRpm)} d/d)",
        category = "Makine ve Mekanik Sistemler",
        inputs = listOf(
            "Hesap Yöntemi" to result.input.method.labelTr,
            "Mil Malzemesi" to "${result.materialName} (E=${result.elasticModulusGpa.toInt()} GPa)",
            "Yatak Tipi" to result.input.supportType.labelTr,
            "Mil Yapısı" to if (result.input.isStepped) "Kademeli ($sectionDesc)" else "Sabit Çaplı (Ø${p46FmtClean(result.input.uniformDiameterMm)} mm)",
            "Toplam Mil Boyu (L)" to "${p46FmtClean(result.totalLengthMm)} mm",
            "Mesnet Konumları" to if (result.input.supportType.requiresTwoBearings) "A=${p46FmtClean(result.input.bearingAPosMm)} mm, B=${p46FmtClean(result.input.bearingBPosMm)} mm" else "A=${p46FmtClean(result.input.bearingAPosMm)} mm (Konsol)",
            "Çalışma Devri (n)" to "${p46Fmt0(result.operatingRpm)} d/d",
            "Disk / Kasnak" to "${p46Fmt1(result.diskMassKg)} kg @ ${p46FmtClean(result.input.diskPositionMm)} mm",
            "Mil Ağırlığı" to if (result.input.includeShaftWeight) "Hesaba Dahil (${p46Fmt2(result.shaftSelfMassKg)} kg)" else "Hariç"
        ),
        formulas = listOf(
            "n_k = (60 / 2π) · √(g · Σ(W_i·y_i) / Σ(W_i·y_i²))  [Rayleigh Yöntemi]",
            "d²y/dx² = M(x) / (E · I(x))  [Euler-Bernoulli Kademeli Kiriş Sehimi]",
            "I = π · d⁴ / 64",
            "R = n / n_k  |  S = n_k / n"
        ),
        steps = result.evaluationNotes + result.assumptions,
        results = listOf(
            "Kritik Devir (1. doğal frekans n_k)" to "${p46Fmt0(result.criticalSpeedRpm)} d/d",
            "Çalışma Devri (n)" to "${p46Fmt0(result.operatingRpm)} d/d",
            "Devir Oranı (n / n_k)" to p46Fmt2(result.speedRatio),
            "Statik Sehim (δ_maks)" to "${p46Fmt3(result.maxStaticDeflectionMm)} mm",
            "Emniyet Katsayısı (S)" to p46Fmt2(result.safetyFactor),
            "Uygunluk Durumu" to "${result.riskLevel.statusBadgeTr} (${result.riskLevel.detailTr})"
        ),
        technicalNotes = result.finalConclusionText
    )
}

internal fun buildCriticalSpeedShareText(result: CriticalSpeedDesignResult): String = """
    KAPLAN MEKANİK PRO - KRİTİK DEVİR KONTROLÜ (P4.6)
    Yöntem: ${result.input.method.labelTr} | Mesnet: ${result.input.supportType.labelTr}
    Malzeme: ${result.materialName} (E = ${result.elasticModulusGpa.toInt()} GPa)
    Geometri: L = ${p46FmtClean(result.totalLengthMm)} mm | Disk = ${p46Fmt1(result.diskMassKg)} kg @ ${p46FmtClean(result.input.diskPositionMm)} mm
    ---------------------------------------------------
    Kritik Devir (n_k): ${p46Fmt0(result.criticalSpeedRpm)} d/d
    Çalışma Devri (n): ${p46Fmt0(result.operatingRpm)} d/d
    Devir Oranı (n/n_k): ${p46Fmt2(result.speedRatio)}
    Statik Sehim (δ_maks): ${p46Fmt3(result.maxStaticDeflectionMm)} mm
    Emniyet Katsayısı (S): ${p46Fmt2(result.safetyFactor)}
    Durum: ${result.riskLevel.statusBadgeTr} (${result.riskLevel.detailTr})
""".trimIndent()

internal fun buildCriticalSpeedHistoryEntity(result: CriticalSpeedDesignResult): CalculationEntity = CalculationEntity(
    title = "Kritik Devir Kontrolü: n_k=${p46Fmt0(result.criticalSpeedRpm)} d/d",
    category = "Mukavemet",
    inputSummary = "L=${p46FmtClean(result.totalLengthMm)} mm, n=${result.operatingRpm.toInt()} rpm, m_disk=${p46Fmt1(result.diskMassKg)} kg @ ${p46FmtClean(result.input.diskPositionMm)} mm, ${result.input.supportType.shortLabelTr}, ${result.materialName}",
    resultSummary = "n_k=${p46Fmt0(result.criticalSpeedRpm)} d/d, R=${p46Fmt2(result.speedRatio)}, δ=${p46Fmt3(result.maxStaticDeflectionMm)} mm, S=${p46Fmt2(result.safetyFactor)}, ${result.riskLevel.statusBadgeTr}",
    formulaUsed = "n_k=(60/2π)·√(g·ΣWi·yi/ΣWi·yi²), I=πd⁴/64",
    calculationSteps = (result.evaluationNotes + result.assumptions).joinToString("\n")
)
