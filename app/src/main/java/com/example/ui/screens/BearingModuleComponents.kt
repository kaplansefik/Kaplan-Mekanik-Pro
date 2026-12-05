package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.BearingCatalogEntity
import com.example.domain.calculations.BearingCalculationResult
import com.example.domain.calculations.BearingCalculator
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class BearingOperatingCondition(
    val label: String,
    val aIsoFactor: Double,
    val description: String
) {
    CLEAN_GOOD_LUBRICATION(
        "İyi Yağlama / Temiz",
        1.20,
        "Filtrasyonlu yağ banyosu veya temiz gres ortamı (ISO 281 genel a_ISO = 1.20)"
    ),
    NORMAL_INDUSTRIAL(
        "Normal Endüstriyel",
        1.00,
        "Standart endüstriyel çalışma ve düzenli gresleme (a_ISO = 1.00)"
    ),
    MODERATE_CONTAMINATION(
        "Hafif Kirlilik / Sıcak",
        0.70,
        "Yüksek sıcaklık veya hafif tozlu ortam (a_ISO = 0.70)"
    ),
    HEAVY_SHOCK_CONTAMINATED(
        "Ağır Şok / Kirli Ortam",
        0.45,
        "Yüksek titreşim, şok yük veya nem/kirlilik riski (a_ISO = 0.45)"
    )
}

fun reliabilityA1Factor(reliabilityPercent: Double): Double = when {
    reliabilityPercent >= 99.0 -> 0.25
    reliabilityPercent >= 98.0 -> 0.37
    reliabilityPercent >= 97.0 -> 0.47
    reliabilityPercent >= 96.0 -> 0.55
    reliabilityPercent >= 95.0 -> 0.64
    else -> 1.0 // 90% standard ISO 281 nominal
}

@Composable
fun BearingQuickTabPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier
    Box(
        modifier = mod
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) KaplanOrangePrimary else Color(0xFF111317))
            .border(
                1.dp,
                if (isActive) KaplanOrangePrimary else Color(0xFF2D3139),
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) Color(0xFF060709) else Color(0xFFD4D8DF),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = title,
                color = if (isActive) Color(0xFF060709) else Color(0xFFD4D8DF),
                fontSize = 9.5.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BearingMenuRowCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val mod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        modifier = mod
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111317))
            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.Compare, // overridden below by chevron in caller if needed; keep generic clean icon
                contentDescription = null,
                tint = Color.Transparent,
                modifier = Modifier.size(0.dp)
            )
            Text("›", color = KaplanOrangePrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BearingDimensionDropdownRow(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B0C0F))
            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { expanded = true }
                    .padding(vertical = 8.dp)
            ) {
                Text(label, color = Color(0xFFD4D8DF), fontSize = 12.5.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text("▼", color = KaplanOrangePrimary, fontSize = 9.sp)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(Color(0xFF111317))
            ) {
                DropdownMenuItem(
                    text = { Text("Tümü (Temizle)", color = KaplanWarningAmber, fontSize = 12.sp) },
                    onClick = {
                        onValueChange("")
                        expanded = false
                    }
                )
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text("$opt mm", color = Color.White, fontSize = 12.sp) },
                        onClick = {
                            onValueChange(opt)
                            expanded = false
                        }
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                singleLine = true,
                modifier = Modifier.width(80.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("mm", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
        }
    }
}

@Composable
fun BearingCleanParameterInputRow(
    label: String,
    value: String,
    unit: String,
    onValueChange: (String) -> Unit,
    readOnly: Boolean = false,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B0C0F))
            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            val fieldMod = if (testTag != null) Modifier.width(96.dp).testTag(testTag) else Modifier.width(96.dp)
            BasicTextField(
                value = value,
                onValueChange = { if (!readOnly) onValueChange(it) },
                readOnly = readOnly,
                textStyle = TextStyle(
                    color = if (readOnly) Color(0xFFD4D8DF) else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                singleLine = true,
                modifier = fieldMod
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(unit, color = Color(0xFF9CA3AF), fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun BearingResultMetricRow(
    label: String,
    value: String,
    valueColor: Color = KaplanSuccessGreen
) {
    Column {
        Text(label, color = Color(0xFFD4D8DF), fontSize = 11.sp)
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * 3D Chrome Ball Bearing Vector Artwork
 */
@Composable
fun ChromeBallBearingIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val outerR = w * 0.46f
        val innerR = w * 0.20f
        val cageOuterR = w * 0.38f
        val cageInnerR = w * 0.28f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE5E7EB), Color(0xFFA1A7B3), Color(0xFF525866), Color(0xFF23262E)),
                center = Offset(center.x - outerR * 0.3f, center.y - outerR * 0.3f),
                radius = outerR * 1.3f
            ),
            radius = outerR,
            center = center
        )
        drawCircle(color = Color(0xFFFAFAFA), radius = outerR, center = center, style = Stroke(width = 1.2f))
        drawCircle(color = Color(0xFF0B0C0F), radius = cageOuterR, center = center)
        drawCircle(
            color = Color(0xFFF59E0B).copy(alpha = 0.75f),
            radius = (cageOuterR + cageInnerR) / 2f,
            center = center,
            style = Stroke(width = (cageOuterR - cageInnerR) * 0.5f)
        )

        val ballCount = 8
        val ballR = (cageOuterR - cageInnerR) * 0.46f
        val pitchR = (cageOuterR + cageInnerR) / 2f
        for (i in 0 until ballCount) {
            val angle = (2.0 * PI * i) / ballCount
            val bx = center.x + (pitchR * cos(angle)).toFloat()
            val by = center.y + (pitchR * sin(angle)).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFF23262E)),
                    center = Offset(bx - ballR * 0.35f, by - ballR * 0.35f),
                    radius = ballR * 1.3f
                ),
                center = Offset(bx, by),
                radius = ballR
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE5E7EB), Color(0xFFA1A7B3), Color(0xFF3C414D)),
                center = Offset(center.x - cageInnerR * 0.3f, center.y - cageInnerR * 0.3f),
                radius = cageInnerR * 1.3f
            ),
            radius = cageInnerR,
            center = center
        )
        drawCircle(color = Color(0xFF08090C), radius = innerR, center = center)
        drawCircle(color = Color(0xFFD4D8DF).copy(alpha = 0.5f), radius = innerR, center = center, style = Stroke(width = 1f))
    }
}

/**
 * 2D Dimensioned Technical Cross-Section Schematic (B, D, d)
 */
@Composable
fun BearingCadSchematic(
    d: Double,
    D: Double,
    B: Double,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h / 2f

        val outerHalf = h * 0.40f
        val innerHalf = h * 0.16f
        val ringThickness = (outerHalf - innerHalf) * 0.32f
        val ballRadius = (outerHalf - innerHalf - ringThickness * 2) * 0.50f
        val ringWidth = w * 0.25f

        drawLine(
            color = Color(0xFF7D8594),
            start = Offset(cx - ringWidth * 1.6f, cy),
            end = Offset(cx + ringWidth * 1.6f, cy),
            strokeWidth = 1f
        )

        val upperTop = cy - outerHalf
        val upperBottom = upperTop + ringThickness
        drawRect(color = Color(0xFF23262E), topLeft = Offset(cx - ringWidth / 2f, upperTop), size = Size(ringWidth, ringThickness))
        drawRect(color = Color(0xFFD4D8DF), topLeft = Offset(cx - ringWidth / 2f, upperTop), size = Size(ringWidth, ringThickness), style = Stroke(width = 1f))

        val upperBallCy = (upperBottom + (cy - innerHalf - ringThickness)) / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFA1A7B3), Color(0xFF3C414D)),
                center = Offset(cx - ballRadius * 0.3f, upperBallCy - ballRadius * 0.3f),
                radius = ballRadius * 1.2f
            ),
            center = Offset(cx, upperBallCy),
            radius = ballRadius
        )

        val innerTop = cy - innerHalf - ringThickness
        drawRect(color = Color(0xFF23262E), topLeft = Offset(cx - ringWidth / 2f, innerTop), size = Size(ringWidth, ringThickness))
        drawRect(color = Color(0xFFD4D8DF), topLeft = Offset(cx - ringWidth / 2f, innerTop), size = Size(ringWidth, ringThickness), style = Stroke(width = 1f))

        val lowerInnerTop = cy + innerHalf
        drawRect(color = Color(0xFF23262E), topLeft = Offset(cx - ringWidth / 2f, lowerInnerTop), size = Size(ringWidth, ringThickness))
        drawRect(color = Color(0xFFD4D8DF), topLeft = Offset(cx - ringWidth / 2f, lowerInnerTop), size = Size(ringWidth, ringThickness), style = Stroke(width = 1f))

        val lowerBallCy = (lowerInnerTop + ringThickness + (cy + outerHalf - ringThickness)) / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFA1A7B3), Color(0xFF3C414D)),
                center = Offset(cx - ballRadius * 0.3f, lowerBallCy - ballRadius * 0.3f),
                radius = ballRadius * 1.2f
            ),
            center = Offset(cx, lowerBallCy),
            radius = ballRadius
        )

        val lowerOuterTop = cy + outerHalf - ringThickness
        val lowerOuterBottom = cy + outerHalf
        drawRect(color = Color(0xFF23262E), topLeft = Offset(cx - ringWidth / 2f, lowerOuterTop), size = Size(ringWidth, ringThickness))
        drawRect(color = Color(0xFFD4D8DF), topLeft = Offset(cx - ringWidth / 2f, lowerOuterTop), size = Size(ringWidth, ringThickness), style = Stroke(width = 1f))

        val bY = upperTop - 4f
        val bLeft = cx - ringWidth / 2f
        val bRight = cx + ringWidth / 2f
        drawLine(Color(0xFFF59E0B), Offset(bLeft, bY), Offset(bRight, bY), strokeWidth = 1f)

        val dRightX = cx + ringWidth / 2f + 12f
        drawLine(Color(0xFFD4D8DF), Offset(dRightX, upperTop), Offset(dRightX, lowerOuterBottom), strokeWidth = 1f)

        val dLeftX = cx - ringWidth / 2f - 10f
        drawLine(KaplanOrangePrimary, Offset(dLeftX, cy - innerHalf), Offset(dLeftX, cy + innerHalf), strokeWidth = 1f)

        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            isAntiAlias = true
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        val bStr = if (B % 1.0 == 0.0) B.toInt().toString() else B.toString()
        drawContext.canvas.nativeCanvas.drawText("B=$bStr", cx - 18f, bY - 3f, paint)
        drawContext.canvas.nativeCanvas.drawText("D=${D.toInt()}", dRightX + 3f, cy + 5f, paint)
        drawContext.canvas.nativeCanvas.drawText("d=${d.toInt()}", dLeftX - 38f, cy + 5f, paint)
    }
}

/**
 * Real Compose Canvas Load-Life & Speed-Life Engineering Charts for Tab 2 ("Grafik")
 */
@Composable
fun BearingLifeCurveCharts(
    result: BearingCalculationResult,
    a1Factor: Double,
    aIsoFactor: Double,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Chart 1: Equivalent Load P [kN] vs L10h [hours]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF111317))
                .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = "Yük – Ömür Karakteristik Eğrisi (P vs L₁₀h)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Eşdeğer yük (P) arttıkça rulman ömrü (C/P)^p üstel bağıntısıyla düşer.",
                    color = Color(0xFF9CA3AF),
                    fontSize = 10.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val leftPad = 56f
                    val rightPad = 18f
                    val topPad = 16f
                    val bottomPad = 32f
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                    // Grid lines
                    for (i in 0..4) {
                        val y = topPad + (plotH * i / 4f)
                        drawLine(Color(0xFF2D3139), Offset(leftPad, y), Offset(leftPad + plotW, y), strokeWidth = 1f)
                    }
                    // Axes
                    drawLine(Color(0xFF7D8594), Offset(leftPad, topPad), Offset(leftPad, topPad + plotH), strokeWidth = 1.5f)
                    drawLine(Color(0xFF7D8594), Offset(leftPad, topPad + plotH), Offset(leftPad + plotW, topPad + plotH), strokeWidth = 1.5f)

                    val pCur = result.equivalentDynamicLoadP_kN.coerceAtLeast(0.5)
                    val pMin = (pCur * 0.5).coerceAtLeast(0.2)
                    val pMax = (pCur * 1.8).coerceAtLeast(pMin + 1.0)
                    val steps = 28

                    fun l10hAtLoad(pLoad: Double): Double {
                        val rev = (result.dynamicRatingC_kN / pLoad.coerceAtLeast(0.05)).pow(result.lifeExponentP)
                        return (1_000_000.0 / (60.0 * result.operatingRpm.coerceAtLeast(1.0))) * rev
                    }

                    val maxLifeY = l10hAtLoad(pMin).coerceAtLeast(result.targetHours * 1.2).coerceAtMost(200_000.0)

                    // Target life horizontal line
                    val targetRatio = (result.targetHours / maxLifeY).toFloat().coerceIn(0f, 1f)
                    val targetY = topPad + plotH * (1f - targetRatio)
                    drawLine(Color(0xFFD4D8DF).copy(alpha = 0.6f), Offset(leftPad, targetY), Offset(leftPad + plotW, targetY), strokeWidth = 1.5f)

                    // Nominal L10h curve
                    val path = Path()
                    val adjPath = Path()
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val pSample = pMin + (pMax - pMin) * t
                        val life = l10hAtLoad(pSample)
                        val adjLife = life * a1Factor * aIsoFactor
                        val x = leftPad + plotW * t
                        val y = topPad + plotH * (1f - (life / maxLifeY).toFloat().coerceIn(0f, 1f))
                        val yAdj = topPad + plotH * (1f - (adjLife / maxLifeY).toFloat().coerceIn(0f, 1f))
                        if (i == 0) {
                            path.moveTo(x, y)
                            adjPath.moveTo(x, yAdj)
                        } else {
                            path.lineTo(x, y)
                            adjPath.lineTo(x, yAdj)
                        }
                    }
                    drawPath(path, color = KaplanOrangePrimary, style = Stroke(width = 3f))
                    drawPath(adjPath, color = KaplanSuccessGreen, style = Stroke(width = 2.5f))

                    // Current operating point marker
                    val curT = ((pCur - pMin) / (pMax - pMin)).toFloat().coerceIn(0f, 1f)
                    val curX = leftPad + plotW * curT
                    val curY = topPad + plotH * (1f - (result.lifeL10hHours / maxLifeY).toFloat().coerceIn(0f, 1f))
                    drawCircle(color = Color.White, center = Offset(curX, curY), radius = 6f)
                    drawCircle(color = KaplanOrangePrimary, center = Offset(curX, curY), radius = 4f)

                    val labelPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.LTGRAY
                        textSize = 22f
                        isAntiAlias = true
                    }
                    drawContext.canvas.nativeCanvas.drawText("${String.format("%.1f", pMin)} kN", leftPad, size.height - 6f, labelPaint)
                    drawContext.canvas.nativeCanvas.drawText("${String.format("%.1f", pMax)} kN", leftPad + plotW - 64f, size.height - 6f, labelPaint)
                    drawContext.canvas.nativeCanvas.drawText("${maxLifeY.toInt()} sa", 4f, topPad + 16f, labelPaint)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("● Turuncu: L₁₀h", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Text("● Yeşil: Lₙₘh (Düzeltilmiş)", color = KaplanSuccessGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Text("— Hedef Lh", color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Chart 2: RPM [n] vs Life [L10h]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF111317))
                .border(1.dp, Color(0xFFD4D8DF).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column {
                Text(
                    text = "Devir – Ömür İlişkisi (n [rpm] vs L₁₀h [saat])",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val leftPad = 56f
                    val rightPad = 18f
                    val topPad = 14f
                    val bottomPad = 28f
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

                    drawLine(Color(0xFF7D8594), Offset(leftPad, topPad), Offset(leftPad, topPad + plotH), strokeWidth = 1.5f)
                    drawLine(Color(0xFF7D8594), Offset(leftPad, topPad + plotH), Offset(leftPad + plotW, topPad + plotH), strokeWidth = 1.5f)

                    val nCur = result.operatingRpm.coerceAtLeast(100.0)
                    val nMin = (nCur * 0.3).coerceAtLeast(100.0)
                    val nMax = (nCur * 2.0).coerceAtLeast(1000.0)
                    val maxLifeN = ((1_000_000.0 / (60.0 * nMin)) * result.lifeL10RevolutionsMillions).coerceAtMost(250_000.0)

                    val path = Path()
                    val steps = 24
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val nSample = nMin + (nMax - nMin) * t
                        val life = (1_000_000.0 / (60.0 * nSample)) * result.lifeL10RevolutionsMillions
                        val x = leftPad + plotW * t
                        val y = topPad + plotH * (1f - (life / maxLifeN).toFloat().coerceIn(0f, 1f))
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = Color(0xFFD4D8DF), style = Stroke(width = 3f))

                    val curT = ((nCur - nMin) / (nMax - nMin)).toFloat().coerceIn(0f, 1f)
                    val curX = leftPad + plotW * curT
                    val curY = topPad + plotH * (1f - (result.lifeL10hHours / maxLifeN).toFloat().coerceIn(0f, 1f))
                    drawCircle(color = Color.White, center = Offset(curX, curY), radius = 6f)
                    drawCircle(color = KaplanOrangePrimary, center = Offset(curX, curY), radius = 4f)

                    val labelPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.LTGRAY
                        textSize = 21f
                        isAntiAlias = true
                    }
                    drawContext.canvas.nativeCanvas.drawText("${nMin.toInt()} rpm", leftPad, size.height - 4f, labelPaint)
                    drawContext.canvas.nativeCanvas.drawText("${nMax.toInt()} rpm", leftPad + plotW - 88f, size.height - 4f, labelPaint)
                }
            }
        }
    }
}

/**
 * Room-backed Equivalent Bearing Finder across SKF, FAG, NSK, NTN, TIMKEN, KOYO/JTEKT
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BearingRoomEquivalentFinderDialog(
    allCatalogBearings: List<BearingCatalogEntity>,
    initialBearingCode: String,
    onDismiss: () -> Unit,
    onSelectBearing: (BearingCatalogEntity) -> Unit
) {
    var query by remember { mutableStateOf(initialBearingCode.substringAfterLast(" ").takeIf { it.isNotBlank() } ?: "6205") }

    val seedBearing = remember(query, allCatalogBearings) {
        val clean = query.trim()
        allCatalogBearings.firstOrNull { it.code.equals(clean, ignoreCase = true) }
            ?: allCatalogBearings.firstOrNull { it.code.contains(clean, ignoreCase = true) }
    }

    val equivalents = remember(seedBearing, allCatalogBearings) {
        if (seedBearing == null) {
            emptyList()
        } else {
            allCatalogBearings.filter { candidate ->
                candidate.innerDiameterMm == seedBearing.innerDiameterMm &&
                    candidate.outerDiameterMm == seedBearing.outerDiameterMm &&
                    candidate.widthMm == seedBearing.widthMm
            }.sortedBy { it.manufacturer }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .padding(vertical = 12.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = KaplanOrangePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Eşdeğer Rulman Bul (Doğrulanmış Katalog)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0B0C0F))
                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(KaplanOrangePrimary),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (seedBearing != null) {
                    Text(
                        text = "Referans Ölçü: d=${seedBearing.innerDiameterMm.toInt()} mm × D=${seedBearing.outerDiameterMm.toInt()} mm × B=${seedBearing.widthMm.toInt()} mm",
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (equivalents.isEmpty()) {
                    Text(
                        text = "Girilen kod için yerel Room kataloğunda doğrulanmış eşdeğer bulunamadı. Üretici katalogundan doğrulanmayan veri üretilmez.",
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(equivalents) { item ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF17191F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectBearing(item)
                                        onDismiss()
                                    }
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${item.manufacturer} ${item.code}", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text("Hesapla ›", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(item.category, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                                    Text(
                                        text = "C=${item.dynamicRatingC_kN} kN | C₀=${item.staticRatingC0_kN} kN | Limit=${item.speedLimitRpm.toInt()} rpm",
                                        color = KaplanSuccessGreen,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text("Kaynak: ${item.catalogSource}", color = Color(0xFF7D8594), fontSize = 9.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF111317)
    )
}

/**
 * Room-backed Bearing Comparison Picker & Launcher using BearingComparisonDialog
 */
@Composable
fun BearingRoomComparisonPickerDialog(
    allCatalogBearings: List<BearingCatalogEntity>,
    onDismiss: () -> Unit,
    onSelectForCalculation: (BearingCatalogEntity) -> Unit
) {
    val selectedList = remember { mutableStateListOf<BearingCatalogEntity>() }
    var showRealComparison by remember { mutableStateOf(false) }
    var compFr by remember { mutableStateOf("4.5") }
    var compFa by remember { mutableStateOf("1.2") }
    var compRpm by remember { mutableStateOf("1500") }

    if (showRealComparison && selectedList.isNotEmpty()) {
        BearingComparisonDialog(
            bearings = selectedList,
            frInput = compFr,
            faInput = compFa,
            rpmInput = compRpm,
            onFrChange = { compFr = it },
            onFaChange = { compFa = it },
            onRpmChange = { compRpm = it },
            onDismiss = { showRealComparison = false },
            onSelectForCalculation = { chosen ->
                showRealComparison = false
                onSelectForCalculation(chosen)
                onDismiss()
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 12.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Compare, contentDescription = null, tint = KaplanOrangePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rulman Karşılaştırma (${selectedList.size}/4 Seçili)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Karşılaştırmak için doğrulanmış Room kataloğundan en fazla 4 rulman seçin:",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.5.sp
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 330.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allCatalogBearings.take(40)) { item ->
                            val isSel = selectedList.any { it.id == item.id }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color(0xFF9A3412).copy(alpha = 0.45f) else Color(0xFF17191F))
                                    .border(1.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isSel) selectedList.removeAll { it.id == item.id }
                                        else if (selectedList.size < 4) selectedList.add(item)
                                    }
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.manufacturer} ${item.code}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = "d=${item.innerDiameterMm.toInt()}×D=${item.outerDiameterMm.toInt()}×B=${item.widthMm.toInt()} | C=${item.dynamicRatingC_kN} kN",
                                            color = Color(0xFFD4D8DF),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Text(
                                        text = if (isSel) "✓ Seçildi" else "+ Ekle",
                                        color = if (isSel) KaplanSuccessGreen else KaplanOrangePrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (selectedList.isNotEmpty()) showRealComparison = true },
                    enabled = selectedList.isNotEmpty()
                ) {
                    Text(
                        text = "Karşılaştır (${selectedList.size})",
                        color = if (selectedList.isNotEmpty()) KaplanOrangePrimary else Color(0xFF7D8594),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Kapat", color = Color(0xFF9CA3AF))
                }
            },
            containerColor = Color(0xFF111317)
        )
    }
}

@Composable
fun BearingFailureAnalysisDialog(onDismiss: () -> Unit) {
    val failureModes = listOf(
        Pair("1. Yüzey Yorulması (ISO 15243 Spalling/Flaking)", "Yuvarlanma yollarında pul pul dökülme. Neden: Aşırı yükleme, yetersiz yağ filmi veya servis ömrünün sonu. Çözüm: Daha yüksek C kapasiteli rulman seçimi, viskozitesi uygun yağ."),
        Pair("2. Aşınma (Abrasif ve Adezif)", "Kir girişinden veya yetersiz yağlamadan kaynaklanır. Çözüm: Çift keçeli (2RS) veya labirent sızdırmazlık, periyodik gres yenileme."),
        Pair("3. Korozyon ve Paslanma", "Nem veya agresif sıvı teması. Çözüm: Paslanmaz seri, suya dayanıklı sentetik gres ve çift dudaklı keçe."),
        Pair("4. Elektriksel Erozyon", "VFD motorlarda mil akımı kaynaklı ark çukurları. Çözüm: Seramik bilyalı hibrit veya INSOCOAT yalıtımlı rulman."),
        Pair("5. Plastik Deformasyon (Brinelling)", "Darbe yükü veya yanlış çakma. Çözüm: İndüksiyon ısıtıcı veya hidrolik montaj aleti kullanımı."),
        Pair("6. Çatlak ve Kırılma", "Aşırı sıkı geçme toleransı. Çözüm: Mil toleranslarının (k5/m5) kumpas/mikrometre ile kontrolü.")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanOrangePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ISO 15243 Rulman Arıza Analizi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(failureModes) { (title, desc) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF17191F))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(title, color = Color(0xFFD4D8DF), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(desc, color = Color(0xFFD4D8DF), fontSize = 11.sp, lineHeight = 14.5.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF111317)
    )
}

@Composable
fun BearingMaintenanceGuideDialog(
    outerDMm: Double,
    widthBMm: Double,
    onDismiss: () -> Unit
) {
    val greaseGram = 0.005 * outerDMm * widthBMm

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Build, contentDescription = null, tint = KaplanOrangePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Montaj ve Bakım Rehberi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF064E3B))
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Yeniden Yağlama Gres Miktarı (Genel Formül):", color = KaplanSuccessGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("G = 0.005 × D × B = ${String.format("%.1f", greaseGram)} gram", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text("D = ${outerDMm.toInt()} mm, B = ${widthBMm.toInt()} mm için hesaplanmıştır.", color = Color(0xFFE5E7EB), fontSize = 10.5.sp)
                        }
                    }
                }
                item {
                    Text("1. Sıcak Montaj (İndüksiyon Isıtıcı):", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Açık alevle ısıtma yapılmaz. İndüksiyon ısıtıcıyla 80°C - 110°C arasına homojen ısıtılmalıdır.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                }
                item {
                    Text("2. Mekanik Çakma Kuralları:", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Baskı her zaman sıkı geçme yapılan bileziğe uygulanır; bilya/makara üzerinden kuvvet aktarılmaz.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                }
                item {
                    Text("3. Radyal İç Boşluklar (ISO 5753):", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("C2 (Dar), Normal, C3 (Motor/Redüktörlerde ısıl genleşme için yaygın), C4 ve C5.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Anladım", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF111317)
    )
}

@Composable
fun BearingStandardsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = KaplanOrangePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ISO Rulman Standartları", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F))
                        .padding(10.dp)
                ) {
                    Column {
                        Text("ISO 281: Dinamik Yük & Ömür Hesabı", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("L10 = (C/P)^p (Bilyalı: p=3, Makaralı: p=10/3). Düzeltilmiş ömür: Lnm = a1 × a_ISO × L10.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F))
                        .padding(10.dp)
                ) {
                    Column {
                        Text("ISO 76: Statik Yük & Emniyet Faktörü", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("s0 = C0 / P0 formülü ile kalıcı plastik deformasyon riskini ölçer. Normal çalışma için s0 ≥ 1.5 önerilir.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F))
                        .padding(10.dp)
                ) {
                    Column {
                        Text("ISO 15: Ana Boyutlar & Seri Sistemi", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("6000, 6200, 6300, 7200, 30200, 22200, NU/NJ serilerinin d × D × B standart ölçülerini tanımlar.", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tamam", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF111317)
    )
}
