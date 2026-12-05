package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.KeywayStandardRepository
import com.example.domain.calculations.KeywayCalculationResult
import com.example.domain.calculations.KeywayCalculator
import com.example.domain.calculations.KeywaySafetyTier
import com.example.domain.calculations.KeywayType
import com.example.domain.drawing.KeywayTechnicalDrawingGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun fmtKClean(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value)

internal fun fmtKDec(value: Double, digits: Int = 2): String =
    String.format(Locale.US, "%.${digits}f", value)

/**
 * 3D brushed-steel parallel key illustration matching the reference hero banner.
 */
@Composable
fun Keyway3DMetallicHeroIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -14f, pivot = Offset(w / 2f, h / 2f)) {
            val topFace = Path().apply {
                moveTo(w * 0.14f, h * 0.24f)
                lineTo(w * 0.88f, h * 0.24f)
                lineTo(w * 0.78f, h * 0.48f)
                lineTo(w * 0.06f, h * 0.48f)
                close()
            }
            val frontFace = Path().apply {
                moveTo(w * 0.06f, h * 0.48f)
                lineTo(w * 0.78f, h * 0.48f)
                lineTo(w * 0.78f, h * 0.74f)
                lineTo(w * 0.06f, h * 0.74f)
                close()
            }
            val sideFace = Path().apply {
                moveTo(w * 0.78f, h * 0.48f)
                lineTo(w * 0.88f, h * 0.24f)
                lineTo(w * 0.88f, h * 0.50f)
                lineTo(w * 0.78f, h * 0.74f)
                close()
            }
            drawPath(
                path = frontFace,
                brush = Brush.verticalGradient(listOf(Color(0xFFA1A7B3), Color(0xFF525866), Color(0xFF23262E)))
            )
            drawPath(
                path = sideFace,
                brush = Brush.verticalGradient(listOf(Color(0xFF7D8594), Color(0xFF1E2128)))
            )
            drawPath(
                path = topFace,
                brush = Brush.linearGradient(listOf(Color(0xFFFAFAFA), Color(0xFFD4D8DF), Color(0xFFA1A7B3)))
            )
            drawPath(topFace, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.1f))
            drawPath(frontFace, color = Color(0xFFE5E7EB).copy(alpha = 0.65f), style = Stroke(width = 1.0f))
            drawPath(sideFace, color = Color(0xFFD4D8DF).copy(alpha = 0.55f), style = Stroke(width = 1.0f))
        }
    }
}

/**
 * 3D isometric Shaft + Spur Hub + Glowing Orange Key artwork matching the right side of the P4.5 result card.
 */
@Composable
fun KeywayAssembly3DArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -18f, pivot = Offset(w * 0.52f, h * 0.52f)) {
            val shaftBrush = Brush.verticalGradient(
                listOf(Color(0xFF23262E), Color(0xFFA1A7B3), Color(0xFFFAFAFA), Color(0xFF525866), Color(0xFF14161B))
            )
            val gearBrush = Brush.verticalGradient(
                listOf(Color(0xFF7D8594), Color(0xFFE5E7EB), Color(0xFF525866), Color(0xFF23262E))
            )

            // Spur hub body on right half
            val gCx = w * 0.64f
            val gCy = h * 0.48f
            val gearRx = w * 0.22f
            val gearRy = h * 0.36f
            val teeth = 14
            val gearPath = Path()
            for (i in 0 until teeth) {
                val base = (2.0 * PI * i) / teeth
                val step = (2.0 * PI) / teeth
                val r1x = gearRx * 0.82f
                val r1y = gearRy * 0.82f
                val a0 = base
                val a1 = base + step * 0.22
                val a2 = base + step * 0.48
                val a3 = base + step * 0.70
                val p0 = Offset(gCx + (r1x * cos(a0)).toFloat(), gCy + (r1y * sin(a0)).toFloat())
                val p1 = Offset(gCx + (gearRx * cos(a1)).toFloat(), gCy + (gearRy * sin(a1)).toFloat())
                val p2 = Offset(gCx + (gearRx * cos(a2)).toFloat(), gCy + (gearRy * sin(a2)).toFloat())
                val p3 = Offset(gCx + (r1x * cos(a3)).toFloat(), gCy + (r1y * sin(a3)).toFloat())
                if (i == 0) gearPath.moveTo(p0.x, p0.y) else gearPath.lineTo(p0.x, p0.y)
                gearPath.lineTo(p1.x, p1.y)
                gearPath.lineTo(p2.x, p2.y)
                gearPath.lineTo(p3.x, p3.y)
            }
            gearPath.close()
            drawPath(gearPath, brush = gearBrush)
            drawPath(gearPath, color = Color(0xFFE5E7EB).copy(alpha = 0.72f), style = Stroke(width = 1.2f))

            // Cylindrical shaft extending left from hub
            val sTop = h * 0.35f
            val sH = h * 0.27f
            drawRoundRect(
                brush = shaftBrush,
                topLeft = Offset(w * 0.08f, sTop),
                size = Size(w * 0.56f, sH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFFF3F4F6).copy(alpha = 0.78f),
                topLeft = Offset(w * 0.08f, sTop),
                size = Size(w * 0.56f, sH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.1f)
            )
            // Front oval face on left end of shaft
            drawOval(
                color = Color(0xFFA1A7B3),
                topLeft = Offset(w * 0.05f, sTop),
                size = Size(w * 0.065f, sH)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.05f, sTop),
                size = Size(w * 0.065f, sH),
                style = Stroke(width = 1.1f)
            )

            // Highlighted orange parallel key seated in the shaft keyway
            val keyLeft = w * 0.25f
            val keyTop = sTop - h * 0.075f
            val keyW = w * 0.27f
            val keyH = h * 0.115f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFD54F), KaplanOrangePrimary, Color(0xFFE65100))),
                topLeft = Offset(keyLeft, keyTop),
                size = Size(keyW, keyH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = Color(0xFFFFE082),
                topLeft = Offset(keyLeft, keyTop),
                size = Size(keyW, keyH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.2f)
            )
        }
    }
}

/**
 * Hatched shaft cross-section diagram with orange key and yellow "b" / "h" dimension arrows
 * matching the bottom-right graphic in the P4.5 reference image.
 */
@Composable
fun KeywayCrossSectionMiniCanvas(
    bMm: Double,
    hMm: Double,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.44f
        val cy = h * 0.58f
        val r = minOf(w, h) * 0.30f

        val notchHalfW = r * 0.26f
        val keyH = r * 0.38f
        val keyBottomY = cy - r + keyH * 0.52f
        val keyTopY = keyBottomY - keyH

        // Dark background fill + 45 deg hatching inside shaft
        drawCircle(color = Color(0xFF0E1014), radius = r, center = Offset(cx, cy))
        val circlePath = Path().apply {
            addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        }
        clipPath(circlePath) {
            val step = 4.5.dp.toPx()
            var offset = -2f * r
            while (offset <= 2f * r) {
                drawLine(
                    color = Color(0xFFD4D8DF).copy(alpha = 0.78f),
                    start = Offset(cx + offset - r, cy + r),
                    end = Offset(cx + offset + r, cy - r),
                    strokeWidth = 1.15f
                )
                offset += step
            }
        }
        drawCircle(color = Color(0xFFFAFAFA), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.8f))

        // Clear notch + draw orange hatched key
        drawRect(
            color = Color(0xFF0B0C0F),
            topLeft = Offset(cx - notchHalfW, keyTopY),
            size = Size(notchHalfW * 2f, keyBottomY - keyTopY)
        )
        drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFB703), Color(0xFFEA580C))),
            topLeft = Offset(cx - notchHalfW, keyTopY),
            size = Size(notchHalfW * 2f, keyH)
        )
        drawRect(
            color = Color(0xFFFFE082),
            topLeft = Offset(cx - notchHalfW, keyTopY),
            size = Size(notchHalfW * 2f, keyH),
            style = Stroke(width = 1.3f)
        )

        // Centerline crosshairs
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 4f, 3f, 4f), 0f)
        drawLine(Color(0xFFE5E7EB).copy(alpha = 0.7f), Offset(cx - r * 1.18f, cy), Offset(cx + r * 1.18f, cy), strokeWidth = 1f, pathEffect = dash)
        drawLine(Color(0xFFE5E7EB).copy(alpha = 0.7f), Offset(cx, cy - r * 1.18f), Offset(cx, cy + r * 1.18f), strokeWidth = 1f, pathEffect = dash)

        // Yellow dimension lines: b on top, h on right
        val dimColor = Color(0xFFFACC15)
        val bDimY = keyTopY - 9.dp.toPx()
        drawLine(dimColor, Offset(cx - notchHalfW, keyTopY), Offset(cx - notchHalfW, bDimY - 3f), strokeWidth = 1.1f)
        drawLine(dimColor, Offset(cx + notchHalfW, keyTopY), Offset(cx + notchHalfW, bDimY - 3f), strokeWidth = 1.1f)
        drawLine(dimColor, Offset(cx - notchHalfW - 8f, bDimY), Offset(cx + notchHalfW + 8f, bDimY), strokeWidth = 1.3f)

        val hDimX = cx + r + 10.dp.toPx()
        drawLine(dimColor, Offset(cx + notchHalfW, keyTopY), Offset(hDimX + 3f, keyTopY), strokeWidth = 1.1f)
        drawLine(dimColor, Offset(cx + notchHalfW, keyBottomY), Offset(hDimX + 3f, keyBottomY), strokeWidth = 1.1f)
        drawLine(dimColor, Offset(hDimX, keyTopY - 4f), Offset(hDimX, keyBottomY + 4f), strokeWidth = 1.3f)

        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(250, 204, 21)
            textSize = 11.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        drawContext.canvas.nativeCanvas.drawText("b:${fmtKClean(bMm)}", cx, bDimY - 4.dp.toPx(), labelPaint)
        labelPaint.textAlign = android.graphics.Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText("h:${fmtKClean(hMm)}", hDimX + 4.dp.toPx(), (keyTopY + keyBottomY) / 2f + 4f, labelPaint)
    }
}

@Composable
fun KeywayStandardsTabContent(
    currentDiameterMm: Double,
    selectedKeyType: KeywayType,
    onSelectKeyType: (KeywayType) -> Unit,
    onApplyStandardDiameter: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("panel_keyway_standards_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Standard vs Strength Method Clarification
        KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "DIN 6885-1 (Ölçü) ve Mukavemet Hesabı Ayrımı",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = "• DIN 6885-1 / ISO 773 YALNIZCA boyut, kanal derinliği (t₁, t₂), köşe pahı (r) ve geçme tolerans (h9 / N9 / JS9 / h11) standardıdır.\n• Kesme gerilmesi (τ) ve yüzey basıncı (p) kontrolü ise Roloff/Matek Makine Elemanları ve DIN 6892-1 basitleştirilmiş mukavemet yöntemi ile yürütülür.",
                    color = Color(0xFFD4D8DF),
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp
                )
            }
        }

        // 2. Form A / Form B / Form C Geometry Rules
        KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kama Tipleri ve Efektif Temas Boyu (L_etkin)", color = KaplanOrangePrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                KeywayType.entries.forEach { kType ->
                    val active = kType == selectedKeyType
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFF281706) else Color(0xFF0E1014))
                            .border(
                                1.dp,
                                if (active) KaplanOrangePrimary else Color(0xFF2D3139),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectKeyType(kType) }
                            .padding(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(kType.shortOptionLabel, color = if (active) KaplanOrangePrimary else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            if (active) {
                                Text("AKTİF", color = KaplanSuccessGreen, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(kType.geometryNote, color = Color(0xFFA1A7B3), fontSize = 11.sp)
                    }
                }
            }
        }

        // 3. Verified DIN 6885-1 Full Diameter Table (6 - 200 mm)
        KaplanMetallicCard(accentColor = Color(0xFF525866), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DIN 6885-1 / ISO 773 Doğrulanmış Ölçü Tablosu (Ø6–200 mm)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                Text("Bir satıra dokunarak ilgili orta mil çapını hesaplayıcıya yükleyebilirsiniz.", color = Color(0xFFA1A7B3), fontSize = 11.sp)
                HorizontalDivider(color = KaplanBorderGray)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("Çap d (mm)", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                    Text("b × h", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                    Text("t₁ / t₂", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.0f))
                }
                KeywayStandardRepository.din6885Table.forEach { row ->
                    val isMatched = if (row.minDiameterMm <= 6.0) {
                        currentDiameterMm >= row.minDiameterMm && currentDiameterMm <= row.maxDiameterMm
                    } else {
                        currentDiameterMm > row.minDiameterMm && currentDiameterMm <= row.maxDiameterMm
                    }
                    val midD = ((row.minDiameterMm + row.maxDiameterMm) / 2.0).let { kotlin.math.round(it) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isMatched) Color(0xFF281706) else Color(0xFF0E1014))
                            .border(
                                width = if (isMatched) 1.dp else 0.5.dp,
                                color = if (isMatched) KaplanOrangePrimary else Color(0xFF22252C),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable { onApplyStandardDiameter(midD) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${row.minDiameterMm.toInt()} – ${row.maxDiameterMm.toInt()}",
                            color = if (isMatched) KaplanOrangePrimary else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = if (isMatched) FontWeight.ExtraBold else FontWeight.SemiBold,
                            modifier = Modifier.weight(1.2f)
                        )
                        Text(
                            text = "${row.keyWidthB_Mm.toInt()} × ${row.keyHeightH_Mm.toInt()}",
                            color = if (isMatched) KaplanSuccessGreen else Color(0xFFE5E7EB),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = "${row.shaftDepthT1_Mm} / ${row.hubDepthT2_Mm}",
                            color = Color(0xFFA1A7B3),
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1.0f)
                        )
                    }
                }
            }
        }

        // 4. Material Repository Honesty Summary
        KaplanMetallicCard(accentColor = KaplanWarningAmber, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Doğrulanmış Malzeme Kaynakları (MaterialRepository)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                KeywayCalculator.hubMaterialCatalog.forEach { preset ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(preset.standardNorm, color = Color(0xFFA1A7B3), fontSize = 10.sp)
                        }
                        if (preset.isVerified) {
                            Text(
                                text = "p_em=${fmtKDec(preset.allowableCrushingMpa, 1)} MPa",
                                color = KaplanSuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Re Doğrulanmadı (Manuel)",
                                color = KaplanWarningAmber,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeywayDrawingTabContent(
    result: KeywayCalculationResult,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val previewBitmap = remember(result) {
        if (result.matchedStandard != null) KeywayTechnicalDrawingGenerator.createKeywayDrawingBitmap(result) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("panel_keyway_drawing_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("2D Parametrik Kama & Kanal Çizimi", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text("${result.keyType.shortCode} • Kesit (A–A) + Boylamasına & Üst Görünüş", color = Color(0xFFA1A7B3), fontSize = 11.sp)
                    }
                    KeywayStatusBadgePill(result)
                }

                if (previewBitmap != null) {
                    val drawingHeight = (layoutInfo.viewportHeight * 0.56f).coerceIn(220.dp, 320.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(drawingHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0B0C0F))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                            .testTag("canvas_keyway_technical_drawing")
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "DIN 6885 Kama 2D Teknik Çizimi: d=${fmtKClean(result.shaftDiameterMm)} mm, b=${fmtKClean(result.keyWidthB_Mm)} mm, h=${fmtKClean(result.keyHeightH_Mm)} mm",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF450A0A))
                            .padding(14.dp)
                    ) {
                        Text(
                            "Teknik çizim oluşturmak için DIN 6885-1 aralığında (Ø6–200 mm) geçerli bir mil çapı giriniz.",
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(color = KaplanBorderGray)
                Text("Çizim Ölçüleri ve Temas Geometrisi", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                KeywayRefSummaryRow("Mil Çapı (d)", "${fmtKClean(result.shaftDiameterMm)} mm", Color.White)
                KeywayRefSummaryRow("Kama Kesiti (b × h)", "${fmtKClean(result.keyWidthB_Mm)} × ${fmtKClean(result.keyHeightH_Mm)} mm", KaplanSuccessGreen)
                KeywayRefSummaryRow("Kama Boyu (L) / L_etkin", "${result.recommendedStandardLengthMm?.let { "${fmtKClean(it)} mm" } ?: "-"} / ${result.effectiveContactLengthMm?.let { "${fmtKDec(it, 2)} mm" } ?: "-"}", KaplanSuccessGreen)
                KeywayRefSummaryRow("Mil / Göbek Kanal Derinliği (t₁ / t₂)", "${fmtKClean(result.shaftDepthT1_Mm)} mm / ${fmtKClean(result.hubDepthT2_Mm)} mm", Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Taşıyıcı Yan Yükseklik (h_temas ≈ h/2)", "${fmtKDec(result.contactHeightMm, 2)} mm", Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Göbek Uzunluğu (L_göbek)", result.hubLengthMm?.let { "${fmtKClean(it)} mm" } ?: "Girilmedi", Color(0xFFE5E7EB))

                ResponsiveTwoColumnPair(
                    first = { mod ->
                        OutlinedButton(
                            onClick = onExportPng,
                            enabled = previewBitmap != null,
                            modifier = mod.defaultMinSize(minHeight = 48.dp).testTag("btn_keyway_drawing_png"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFD4D8DF))
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "PNG İndir", tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PNG Çizim", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    second = { mod ->
                        KaplanOrangeActionButton(
                            text = "Çizimli PDF",
                            onClick = onExportPdf,
                            enabled = previewBitmap != null,
                            icon = Icons.Default.PictureAsPdf,
                            modifier = mod.testTag("btn_keyway_drawing_pdf")
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun KeywayReportTabContent(
    result: KeywayCalculationResult,
    isSaved: Boolean,
    isFavorite: Boolean,
    onSaveHistory: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onGeneratePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewBitmap = remember(result) {
        if (result.matchedStandard != null) KeywayTechnicalDrawingGenerator.createKeywayDrawingBitmap(result) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("panel_keyway_report_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KaplanMetallicCard(
            accentColor = when (result.safetyTier) {
                KeywaySafetyTier.SAFE_GREEN -> KaplanSuccessGreen
                KeywaySafetyTier.LOW_MARGIN_YELLOW, KeywaySafetyTier.INCOMPLETE_YELLOW -> KaplanWarningAmber
                KeywaySafetyTier.UNSAFE_RED -> KaplanErrorRed
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kama Mühendislik Raporu", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                        Text(result.designMethodSource, color = Color(0xFFA1A7B3), fontSize = 10.5.sp)
                    }
                    KeywayStatusBadgePill(result)
                }

                HorizontalDivider(color = KaplanBorderGray)
                Text("1. GİRİŞ & MALZEME ÖZETİ", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                KeywayRefSummaryRow("Mil Çapı (d)", "${fmtKClean(result.shaftDiameterMm)} mm", Color.White)
                KeywayRefSummaryRow("İletilecek Tork (T)", result.torqueNm?.let { "${fmtKClean(it)} N·m (T·K_A = ${fmtKDec(result.designTorqueNm ?: it)} N·m)" } ?: "Girilmedi", Color.White)
                KeywayRefSummaryRow("Çalışma Koşulu (K_A)", result.operatingCondition.label, Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Kama Tipi", result.keyType.shortOptionLabel, Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Mil Malzemesi", result.shaftMaterialNote ?: "-", Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Göbek Malzemesi", result.hubMaterialNote ?: "-", Color(0xFFE5E7EB))
                KeywayRefSummaryRow("Göbek Uzunluğu (L_göbek)", result.hubLengthMm?.let { "${fmtKClean(it)} mm" } ?: "Girilmedi", Color(0xFFE5E7EB))

                HorizontalDivider(color = KaplanBorderGray)
                Text("2. KAMA ÖLÇÜLERİ & MUKAVEMET SONUÇLARI", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                KeywayRefSummaryRow("Kama Ölçüsü (b × h × L)", "${fmtKClean(result.keyWidthB_Mm)} × ${fmtKClean(result.keyHeightH_Mm)} × ${result.recommendedStandardLengthMm?.let { "${fmtKClean(it)} mm" } ?: "-"}", KaplanSuccessGreen)
                KeywayRefSummaryRow("Efektif Boy (L_etkin)", result.effectiveContactLengthMm?.let { "${fmtKDec(it, 2)} mm" } ?: "-", KaplanSuccessGreen)
                KeywayRefSummaryRow("Yüzey Basıncı (p / p_em)", "${result.actualCrushingStressMpa?.let { "${fmtKDec(it)} MPa" } ?: "-"} / ${result.allowableCrushingMpa?.let { "${fmtKDec(it)} MPa" } ?: "-"}", if (result.isCrushingSafe == false) Color(0xFFFCA5A5) else KaplanSuccessGreen)
                KeywayRefSummaryRow("Kesme Gerilmesi (τ / τ_em)", "${result.actualShearStressMpa?.let { "${fmtKDec(it)} MPa" } ?: "-"} / ${result.allowableShearMpa?.let { "${fmtKDec(it)} MPa" } ?: "-"}", if (result.isShearSafe == false) Color(0xFFFCA5A5) else KaplanSuccessGreen)
                KeywayRefSummaryRow("Emniyet Katsayıları (S_τ / S_c / S)", "${result.shearSafetyFactor?.let { fmtKDec(it) } ?: "-"} / ${result.crushingSafetyFactor?.let { fmtKDec(it) } ?: "-"} / ${result.overallSafetyFactor?.let { fmtKDec(it) } ?: "-"}", if (result.isAllChecksPassed) KaplanSuccessGreen else KaplanWarningAmber)
                KeywayRefSummaryRow("Uygunluk Değerlendirmesi", result.statusMessage, if (result.isAllChecksPassed) KaplanSuccessGreen else Color(0xFFFCA5A5))

                if (previewBitmap != null) {
                    HorizontalDivider(color = KaplanBorderGray)
                    Text("3. 2D TEKNİK ÇİZİM ÖNİZLEME (PDF SAYFA 2)", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Rapor Teknik Çizim Önizlemesi",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0B0C0F))
                    )
                }

                HorizontalDivider(color = KaplanBorderGray)
                Text("4. FORMÜLLER VE ADIMLAR", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = result.formulaSteps.trim(),
                    color = Color(0xFFD4D8DF),
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(4.dp))
                KeywayReferenceActionRow(
                    isFavorite = isFavorite,
                    isSaved = isSaved,
                    canExport = result.matchedStandard != null,
                    onToggleFavorite = onToggleFavorite,
                    onShare = onShare,
                    onGeneratePdf = onGeneratePdf,
                    onSaveHistory = onSaveHistory,
                    onExportPng = null,
                    useReportTags = true
                )
            }
        }
    }
}

@Composable
internal fun KeywayStatusBadgePill(result: KeywayCalculationResult, modifier: Modifier = Modifier) {
    val isFailed = result.failedChecks.isNotEmpty() || result.safetyTier == KeywaySafetyTier.UNSAFE_RED
    val accent = when {
        isFailed -> KaplanErrorRed
        result.isAllChecksPassed -> KaplanSuccessGreen
        else -> KaplanWarningAmber
    }
    val textColor = when {
        isFailed -> Color(0xFFFCA5A5)
        result.isAllChecksPassed -> KaplanSuccessGreen
        else -> KaplanWarningAmber
    }
    Box(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.20f))
            .border(1.dp, accent, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when {
                    isFailed -> Icons.Default.Error
                    result.isAllChecksPassed -> Icons.Default.CheckCircle
                    else -> Icons.Default.Warning
                },
                contentDescription = result.safetyStatusLabel,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = result.safetyStatusLabel,
                color = textColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun KeywayRefSummaryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 11.5.sp,
            modifier = Modifier.weight(0.95f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.05f)
        )
    }
}

/**
 * Bottom Action Bar matching the P4.5 Reference Screen ("Favorilere Ekle", "Paylaş", "PDF Rapor")
 * plus Room History Save ("Kaydet") and CAD PNG export ("PNG"), guaranteed >= 48.dp touch targets
 * and simultaneous visibility within a 320dp x 640dp viewport.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KeywayReferenceActionRow(
    isFavorite: Boolean,
    isSaved: Boolean,
    canExport: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onGeneratePdf: () -> Unit,
    onSaveHistory: () -> Unit,
    onExportPng: (() -> Unit)?,
    useReportTags: Boolean = false
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val favTag = if (useReportTags) "btn_keyway_report_favorite" else "btn_keyway_favorite"
    val shareTag = if (useReportTags) "btn_keyway_report_share" else "btn_keyway_share"
    val pdfTag = if (useReportTags) "btn_keyway_report_pdf" else "btn_keyway_pdf"
    val saveTag = if (useReportTags) "btn_keyway_report_save" else "btn_keyway_save"
    val pngTag = if (useReportTags) "btn_keyway_report_png" else "btn_keyway_png"

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (layoutInfo.isNarrowPhone) {
            // Two-column compact rows for 320dp phones so zero labels clip and all 4 tested tags stay visible
            ResponsiveTwoColumnPair(
                first = { mod ->
                    ActionDarkGlowButton(
                        text = if (isFavorite) "Favoride" else "Favorilere Ekle",
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        iconTint = KaplanWarningAmber,
                        borderColor = if (isFavorite) KaplanWarningAmber else Color(0xFFB45309),
                        onClick = onToggleFavorite,
                        modifier = mod.testTag(favTag)
                    )
                },
                second = { mod ->
                    ActionDarkGlowButton(
                        text = "Paylaş",
                        icon = Icons.Default.Share,
                        iconTint = Color.White,
                        borderColor = Color(0xFFA1A7B3),
                        onClick = onShare,
                        modifier = mod.testTag(shareTag)
                    )
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionDarkGlowButton(
                    text = if (isSaved) "Kaydedildi" else "Kaydet",
                    icon = Icons.Default.Save,
                    iconTint = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF),
                    borderColor = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF),
                    onClick = onSaveHistory,
                    modifier = Modifier.weight(1f).testTag(saveTag)
                )
                if (onExportPng != null) {
                    ActionDarkGlowButton(
                        text = "PNG",
                        icon = Icons.Default.Image,
                        iconTint = Color(0xFFD4D8DF),
                        borderColor = Color(0xFF525866),
                        enabled = canExport,
                        onClick = onExportPng,
                        modifier = Modifier.weight(0.75f).testTag(pngTag)
                    )
                }
                ActionDarkGlowButton(
                    text = "PDF",
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = Color.White,
                    borderColor = KaplanOrangePrimary,
                    enabled = canExport,
                    onClick = onGeneratePdf,
                    modifier = Modifier.weight(0.95f).testTag(pdfTag)
                )
            }
        } else {
            // Reference 3-button bottom bar: Favorilere Ekle | Paylaş | PDF Rapor
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionDarkGlowButton(
                    text = if (isFavorite) "Favoride" else "Favorilere Ekle",
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    iconTint = KaplanWarningAmber,
                    borderColor = if (isFavorite) KaplanWarningAmber else KaplanOrangePrimary.copy(alpha = 0.85f),
                    onClick = onToggleFavorite,
                    modifier = Modifier.weight(1.15f).testTag(favTag)
                )
                ActionDarkGlowButton(
                    text = "Paylaş",
                    icon = Icons.Default.Share,
                    iconTint = Color.White,
                    borderColor = KaplanOrangePrimary.copy(alpha = 0.72f),
                    onClick = onShare,
                    modifier = Modifier.weight(0.90f).testTag(shareTag)
                )
                ActionDarkGlowButton(
                    text = "PDF Rapor",
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = Color.White,
                    borderColor = KaplanOrangePrimary.copy(alpha = 0.85f),
                    enabled = canExport,
                    onClick = onGeneratePdf,
                    modifier = Modifier.weight(1.05f).testTag(pdfTag)
                )
            }
            // Secondary persistence & CAD export row: Geçmişe Kaydet + 2D Çizim PNG
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionDarkGlowButton(
                    text = if (isSaved) "Geçmişe Kaydedildi" else "Geçmişe Kaydet",
                    icon = Icons.Default.Save,
                    iconTint = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF),
                    borderColor = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF).copy(alpha = 0.75f),
                    onClick = onSaveHistory,
                    modifier = Modifier.weight(1f).testTag(saveTag)
                )
                if (onExportPng != null) {
                    ActionDarkGlowButton(
                        text = "2D Çizim PNG",
                        icon = Icons.Default.Image,
                        iconTint = Color(0xFFD4D8DF),
                        borderColor = Color(0xFF525866),
                        enabled = canExport,
                        onClick = onExportPng,
                        modifier = Modifier.weight(1f).testTag(pngTag)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionDarkGlowButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, if (enabled) borderColor else Color(0xFF2D3139)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF111317),
            disabledContainerColor = Color(0xFF0A0B0E)
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        color = borderColor.copy(alpha = 0.16f),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
    ) {
        Icon(icon, contentDescription = text, tint = if (enabled) iconTint else Color(0xFF7D8594), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            color = if (enabled) Color.White else Color(0xFF7D8594),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
