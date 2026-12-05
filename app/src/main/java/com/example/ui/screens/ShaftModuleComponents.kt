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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EngineeringMaterial
import com.example.data.model.MaterialCategory
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.ShaftLoadingMode
import com.example.domain.calculations.MechanicsCalculator.SteppedShaftGeometry
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun shaftCylinderBrush(topY: Float, height: Float): Brush = Brush.verticalGradient(
    0.0f to Color(0xFF14161B),
    0.16f to Color(0xFF6B7280),
    0.34f to Color(0xFFF3F4F6),
    0.55f to Color(0xFF9CA3AF),
    0.80f to Color(0xFF373B44),
    1.0f to Color(0xFF0A0B0E),
    startY = topY,
    endY = topY + height
)

@Composable
fun Shaft3DMetallicIllustration(
    modifier: Modifier = Modifier,
    tiltDegrees: Float = -20f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = tiltDegrees, pivot = Offset(w / 2f, h / 2f)) {
            val shoulderHighlight = Color(0xFFF3F4F6).copy(alpha = 0.85f)
            val edgeDark = Color(0xFF090A0D)

            // Leftmost small end pin
            val pTop = h * 0.40f
            val pH = h * 0.20f
            drawRoundRect(
                brush = shaftCylinderBrush(pTop, pH),
                topLeft = Offset(w * 0.03f, pTop),
                size = Size(w * 0.12f, pH),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = shoulderHighlight,
                topLeft = Offset(w * 0.03f, pTop),
                size = Size(w * 0.12f, pH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1f)
            )

            // Left journal (d1)
            val lTop = h * 0.34f
            val lH = h * 0.32f
            drawRoundRect(
                brush = shaftCylinderBrush(lTop, lH),
                topLeft = Offset(w * 0.14f, lTop),
                size = Size(w * 0.20f, lH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = shoulderHighlight,
                topLeft = Offset(w * 0.14f, lTop),
                size = Size(w * 0.20f, lH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.2f)
            )

            // Center main shoulder (d2)
            val cTop = h * 0.22f
            val cH = h * 0.56f
            drawRoundRect(
                brush = shaftCylinderBrush(cTop, cH),
                topLeft = Offset(w * 0.33f, cTop),
                size = Size(w * 0.34f, cH),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = shoulderHighlight,
                topLeft = Offset(w * 0.33f, cTop),
                size = Size(w * 0.34f, cH),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 1.4f)
            )

            // Keyway pocket on center shoulder
            drawRoundRect(
                color = Color(0xFF0D0E12),
                topLeft = Offset(w * 0.39f, h * 0.36f),
                size = Size(w * 0.20f, h * 0.14f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFFD4D8DF).copy(alpha = 0.78f),
                topLeft = Offset(w * 0.39f, h * 0.36f),
                size = Size(w * 0.20f, h * 0.14f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1f)
            )

            // Right collar & journal (d3)
            val rTop = h * 0.28f
            val rH = h * 0.44f
            drawRoundRect(
                brush = shaftCylinderBrush(rTop, rH),
                topLeft = Offset(w * 0.66f, rTop),
                size = Size(w * 0.25f, rH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = shoulderHighlight,
                topLeft = Offset(w * 0.66f, rTop),
                size = Size(w * 0.25f, rH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.2f)
            )

            // 3D front end-face ellipse
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE5E7EB), Color(0xFF6B7280), Color(0xFF1F2229)),
                    center = Offset(w * 0.90f, h * 0.50f),
                    radius = rH * 0.6f
                ),
                topLeft = Offset(w * 0.86f, rTop),
                size = Size(w * 0.08f, rH)
            )
            drawOval(
                color = Color(0xFFFFFFFF).copy(alpha = 0.85f),
                topLeft = Offset(w * 0.86f, rTop),
                size = Size(w * 0.08f, rH),
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = edgeDark,
                radius = w * 0.016f,
                center = Offset(w * 0.90f, h * 0.50f)
            )
        }
    }
}

@Composable
fun ShaftHatchedCrossSectionCanvas(
    diameterLabel: String,
    modifier: Modifier = Modifier,
    useWhiteCenterlines: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.50f
        val cy = h * 0.60f
        val r = minOf(w, h) * 0.35f

        // Top dimension label & witness lines
        val dimY = cy - r - 11.dp.toPx()
        val lineColor = Color(0xFFE5E7EB)
        drawLine(lineColor, Offset(cx - r, cy - r * 0.15f), Offset(cx - r, dimY - 4f), strokeWidth = 1.2f)
        drawLine(lineColor, Offset(cx + r, cy - r * 0.15f), Offset(cx + r, dimY - 4f), strokeWidth = 1.2f)
        drawLine(lineColor, Offset(cx - r, dimY), Offset(cx + r, dimY), strokeWidth = 1.4f)
        // Arrowheads
        drawLine(lineColor, Offset(cx - r, dimY), Offset(cx - r + 7f, dimY - 4f), strokeWidth = 1.4f)
        drawLine(lineColor, Offset(cx - r, dimY), Offset(cx - r + 7f, dimY + 4f), strokeWidth = 1.4f)
        drawLine(lineColor, Offset(cx + r, dimY), Offset(cx + r - 7f, dimY - 4f), strokeWidth = 1.4f)
        drawLine(lineColor, Offset(cx + r, dimY), Offset(cx + r - 7f, dimY + 4f), strokeWidth = 1.4f)

        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 12.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        drawContext.canvas.nativeCanvas.drawText(
            diameterLabel,
            cx,
            dimY - 4.5.dp.toPx(),
            textPaint
        )

        // Hatched circle clip
        val circlePath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
        }
        drawCircle(
            color = Color(0xFF0C0D10),
            radius = r,
            center = Offset(cx, cy)
        )
        clipPath(circlePath) {
            val step = 4.8.dp.toPx()
            var offset = -2f * r
            while (offset <= 2f * r) {
                drawLine(
                    color = Color(0xFFD4D8DF).copy(alpha = 0.80f),
                    start = Offset(cx + offset - r, cy + r),
                    end = Offset(cx + offset + r, cy - r),
                    strokeWidth = 1.25f
                )
                offset += step
            }
        }
        drawCircle(
            color = Color(0xFFF3F4F6),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.0f)
        )
        // Centerline crosshairs
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 5f, 3f, 5f), 0f)
        val centerLineColor = if (useWhiteCenterlines) {
            Color(0xFFE5E7EB).copy(alpha = 0.90f)
        } else {
            KaplanOrangePrimary.copy(alpha = 0.85f)
        }
        drawLine(
            color = centerLineColor,
            start = Offset(cx - r * 1.28f, cy),
            end = Offset(cx + r * 1.28f, cy),
            strokeWidth = 1.2f,
            pathEffect = dash
        )
        drawLine(
            color = centerLineColor,
            start = Offset(cx, cy - r * 1.24f),
            end = Offset(cx, cy + r * 1.24f),
            strokeWidth = 1.2f,
            pathEffect = dash
        )
    }
}

@Composable
fun ShaftDynamicSteppedDiagram(
    geometry: SteppedShaftGeometry,
    loadingMode: ShaftLoadingMode,
    torqueNm: Double,
    bendingMomentNm: Double,
    axialForceN: Double,
    recommendedDiameterMm: Double,
    useSteppedSections: Boolean,
    modifier: Modifier = Modifier
) {
    // Live geometry always tracks user d1/d2/d3 & L1/L2/L3 edits in real time
    val effectiveGeom = remember(geometry) {
        SteppedShaftGeometry(
            d1Mm = geometry.d1Mm.coerceAtLeast(1.0),
            l1Mm = geometry.l1Mm.coerceAtLeast(1.0),
            d2Mm = geometry.d2Mm.coerceAtLeast(1.0),
            l2Mm = geometry.l2Mm.coerceAtLeast(1.0),
            d3Mm = geometry.d3Mm.coerceAtLeast(1.0),
            l3Mm = geometry.l3Mm.coerceAtLeast(1.0),
            filletRadiusMm = geometry.filletRadiusMm.coerceAtLeast(0.1)
        )
    }
    val semanticsSummary = remember(effectiveGeom, recommendedDiameterMm, useSteppedSections) {
        val d1S = effectiveGeom.d1Mm.toInt()
        val d2S = effectiveGeom.d2Mm.toInt()
        val d3S = effectiveGeom.d3Mm.toInt()
        val l1S = effectiveGeom.l1Mm.toInt()
        val l2S = effectiveGeom.l2Mm.toInt()
        val l3S = effectiveGeom.l3Mm.toInt()
        "Kademeli mil teknik çizimi: d1=$d1S mm, d2=$d2S mm, d3=$d3S mm, L1=$l1S mm, L2=$l2S mm, L3=$l3S mm"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF07080A))
            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
            .padding(6.dp)
            .testTag("canvas_shaft_geometry")
            .semantics { contentDescription = semanticsSummary }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.44f

            // Subtle dark engineering grid
            val gridStep = 16.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(Color(0xFF15171D), Offset(gx, 0f), Offset(gx, h), strokeWidth = 0.7f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(Color(0xFF15171D), Offset(0f, gy), Offset(w, gy), strokeWidth = 0.7f)
                gy += gridStep
            }

            val totalL = effectiveGeom.totalLengthMm.coerceAtLeast(3.0)
            val usableW = w * 0.68f
            val startX = (w - usableW) / 2f

            val w1 = (usableW * (effectiveGeom.l1Mm / totalL).toFloat()).coerceAtLeast(18f)
            val w2 = (usableW * (effectiveGeom.l2Mm / totalL).toFloat()).coerceAtLeast(22f)
            val w3 = (usableW - w1 - w2).coerceAtLeast(18f)

            val maxD = maxOf(effectiveGeom.d1Mm, effectiveGeom.d2Mm, effectiveGeom.d3Mm, 1.0)
            val maxPixH = h * 0.46f
            val h1 = (maxPixH * (effectiveGeom.d1Mm / maxD).toFloat()).coerceIn(h * 0.14f, maxPixH)
            val h2 = (maxPixH * (effectiveGeom.d2Mm / maxD).toFloat()).coerceIn(h * 0.14f, maxPixH)
            val h3 = (maxPixH * (effectiveGeom.d3Mm / maxD).toFloat()).coerceIn(h * 0.14f, maxPixH)

            val x1 = startX
            val x2 = x1 + w1
            val x3 = x2 + w2
            val x4 = x3 + w3

            // Realistic brushed-steel cylindrical gradients
            val shaftBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF1F2229),
                    0.18f to Color(0xFF6B7280),
                    0.38f to Color(0xFFF3F4F6),
                    0.56f to Color(0xFF9CA3AF),
                    0.82f to Color(0xFF373B44),
                    1.00f to Color(0xFF111317)
                )
            )

            val sections = listOf(
                Triple(x1, w1, h1),
                Triple(x2, w2, h2),
                Triple(x3, w3, h3)
            )
            sections.forEachIndexed { idx, (sx, sw, sh) ->
                drawRoundRect(
                    brush = shaftBrush,
                    topLeft = Offset(sx, cy - sh / 2f),
                    size = Size(sw, sh),
                    cornerRadius = CornerRadius(2.5f, 2.5f)
                )
                drawRoundRect(
                    color = if (idx == 1) Color(0xFFF3F4F6).copy(alpha = 0.85f) else Color(0xFF9CA3AF),
                    topLeft = Offset(sx, cy - sh / 2f),
                    size = Size(sw, sh),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                    style = Stroke(width = 1.2f)
                )
            }

            // 3D front end-face ovals on left & right ends for metallic depth
            drawOval(
                color = Color(0xFFD4D8DF).copy(alpha = 0.7f),
                topLeft = Offset(x1 - 3f, cy - h1 / 2f),
                size = Size(6f, h1),
                style = Stroke(width = 1f)
            )
            drawOval(
                color = Color(0xFFD4D8DF).copy(alpha = 0.7f),
                topLeft = Offset(x4 - 3f, cy - h3 / 2f),
                size = Size(6f, h3),
                style = Stroke(width = 1f)
            )

            // Shoulder fillet accent ticks
            val rVisual = (effectiveGeom.filletRadiusMm.toFloat().coerceIn(1f, 8f) * 1.2f).coerceAtMost(5.5f)
            drawCircle(
                color = KaplanOrangePrimary.copy(alpha = 0.75f),
                radius = rVisual,
                center = Offset(x2, cy - minOf(h1, h2) / 2f),
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = KaplanOrangePrimary.copy(alpha = 0.75f),
                radius = rVisual,
                center = Offset(x3, cy - minOf(h2, h3) / 2f),
                style = Stroke(width = 1.2f)
            )

            // Centerline dashed axis
            drawLine(
                color = KaplanOrangePrimary.copy(alpha = 0.85f),
                start = Offset(startX - 16f, cy),
                end = Offset(x4 + 16f, cy),
                strokeWidth = 1.1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 4f, 3f, 4f), 0f)
            )

            // Active load vector overlays
            if (loadingMode != ShaftLoadingMode.BENDING_ONLY && torqueNm > 0.0) {
                drawArc(
                    color = KaplanOrangePrimary,
                    startAngle = -75f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(x1 - 10f, cy - h1 * 0.70f),
                    size = Size(16f, h1 * 1.40f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
            }
            if (loadingMode != ShaftLoadingMode.TORSION_ONLY && bendingMomentNm > 0.0) {
                val midX = x2 + w2 * 0.5f
                val arrowTop = cy - h2 / 2f - 14.dp.toPx()
                val arrowBot = cy - h2 / 2f - 2.dp.toPx()
                drawLine(KaplanOrangePrimary, Offset(midX, arrowTop), Offset(midX, arrowBot), strokeWidth = 2.0f)
                drawLine(KaplanOrangePrimary, Offset(midX, arrowBot), Offset(midX - 4f, arrowBot - 5f), strokeWidth = 1.8f)
                drawLine(KaplanOrangePrimary, Offset(midX, arrowBot), Offset(midX + 4f, arrowBot - 5f), strokeWidth = 1.8f)
            }
            if (axialForceN != 0.0) {
                drawLine(Color(0xFFD4D8DF), Offset(x4 + 26f, cy), Offset(x4 + 6f, cy), strokeWidth = 2.0f)
                drawLine(Color(0xFFD4D8DF), Offset(x4 + 6f, cy), Offset(x4 + 12f, cy - 4f), strokeWidth = 1.8f)
                drawLine(Color(0xFFD4D8DF), Offset(x4 + 6f, cy), Offset(x4 + 12f, cy + 4f), strokeWidth = 1.8f)
            }

            // Crisp Yellow/Amber CAD Dimension Lines matching reference
            val dimColor = Color(0xFFFACC15)
            val paintDim = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(250, 204, 21)
                textSize = 9.5.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val nc = drawContext.canvas.nativeCanvas

            // Diameter d1 (left extension)
            val d1X = x1 - 11.dp.toPx()
            drawLine(dimColor.copy(alpha = 0.7f), Offset(x1, cy - h1 / 2f), Offset(d1X - 3f, cy - h1 / 2f), strokeWidth = 0.9f)
            drawLine(dimColor.copy(alpha = 0.7f), Offset(x1, cy + h1 / 2f), Offset(d1X - 3f, cy + h1 / 2f), strokeWidth = 0.9f)
            drawDiameterArrow(d1X, cy - h1 / 2f, cy + h1 / 2f, dimColor)
            nc.drawText("d1:${effectiveGeom.d1Mm.toInt()}", d1X - 13.dp.toPx(), cy + 3f, paintDim)

            // Diameter d2 (center section vertical arrow + label)
            val d2X = x2 + w2 * 0.56f
            drawDiameterArrow(d2X, cy - h2 / 2f, cy + h2 / 2f, dimColor)
            nc.drawText("d2:${effectiveGeom.d2Mm.toInt()}", x2 + w2 * 0.42f, cy - h2 / 2f - 4.dp.toPx(), paintDim)

            // Diameter d3 (right extension)
            val d3X = x4 + 11.dp.toPx()
            drawLine(dimColor.copy(alpha = 0.7f), Offset(x4, cy - h3 / 2f), Offset(d3X + 3f, cy - h3 / 2f), strokeWidth = 0.9f)
            drawLine(dimColor.copy(alpha = 0.7f), Offset(x4, cy + h3 / 2f), Offset(d3X + 3f, cy + h3 / 2f), strokeWidth = 0.9f)
            drawDiameterArrow(d3X, cy - h3 / 2f, cy + h3 / 2f, dimColor)
            val d3LabelY = if (axialForceN != 0.0) cy - h3 / 2f - 4.dp.toPx() else cy + 3f
            val d3LabelX = if (axialForceN != 0.0) d3X else d3X + 13.dp.toPx()
            nc.drawText("d3:${effectiveGeom.d3Mm.toInt()}", d3LabelX, d3LabelY, paintDim)

            // Bottom Length Dimension Lines (L1, L2, L3)
            val dimY = h * 0.80f
            drawLengthSegment(x1, x2, dimY, cy + maxOf(h1, h2) / 2f + 2f, dimColor)
            drawLengthSegment(x2, x3, dimY, cy + h2 / 2f + 2f, dimColor)
            drawLengthSegment(x3, x4, dimY, cy + maxOf(h2, h3) / 2f + 2f, dimColor)

            nc.drawText("L1:${effectiveGeom.l1Mm.toInt()}", (x1 + x2) / 2f, dimY + 11.dp.toPx(), paintDim)
            nc.drawText("L2:${effectiveGeom.l2Mm.toInt()}", (x2 + x3) / 2f, dimY + 11.dp.toPx(), paintDim)
            nc.drawText("L3:${effectiveGeom.l3Mm.toInt()}", (x3 + x4) / 2f, dimY + 11.dp.toPx(), paintDim)
        }
    }
}

private fun DrawScope.drawDiameterArrow(x: Float, topY: Float, botY: Float, color: Color) {
    drawLine(color, Offset(x, topY), Offset(x, botY), strokeWidth = 1.2f)
    drawLine(color, Offset(x, topY), Offset(x - 3.5f, topY + 5f), strokeWidth = 1.2f)
    drawLine(color, Offset(x, topY), Offset(x + 3.5f, topY + 5f), strokeWidth = 1.2f)
    drawLine(color, Offset(x, botY), Offset(x - 3.5f, botY - 5f), strokeWidth = 1.2f)
    drawLine(color, Offset(x, botY), Offset(x + 3.5f, botY - 5f), strokeWidth = 1.2f)
}

private fun DrawScope.drawLengthSegment(xLeft: Float, xRight: Float, dimY: Float, shaftBotY: Float, color: Color) {
    drawLine(color.copy(alpha = 0.7f), Offset(xLeft, shaftBotY), Offset(xLeft, dimY + 3f), strokeWidth = 1f)
    drawLine(color.copy(alpha = 0.7f), Offset(xRight, shaftBotY), Offset(xRight, dimY + 3f), strokeWidth = 1f)
    drawLine(color, Offset(xLeft + 2f, dimY), Offset(xRight - 2f, dimY), strokeWidth = 1.3f)
    drawLine(color, Offset(xLeft + 2f, dimY), Offset(xLeft + 7f, dimY - 3f), strokeWidth = 1.2f)
    drawLine(color, Offset(xLeft + 2f, dimY), Offset(xLeft + 7f, dimY + 3f), strokeWidth = 1.2f)
    drawLine(color, Offset(xRight - 2f, dimY), Offset(xRight - 7f, dimY - 3f), strokeWidth = 1.2f)
    drawLine(color, Offset(xRight - 2f, dimY), Offset(xRight - 7f, dimY + 3f), strokeWidth = 1.2f)
}

@Composable
fun ShaftQuickTabPill(
    icon: ImageVector,
    title: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightOrangeBorder: Boolean = false,
    testTag: String? = null
) {
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier
    val borderBrush = when {
        isActive -> Brush.verticalGradient(listOf(Color(0xFFFFE082), KaplanOrangePrimary))
        highlightOrangeBorder -> Brush.linearGradient(
            listOf(Color(0xFFD4D8DF).copy(alpha = 0.7f), Color(0xFFFF8C00), Color(0xFF9CA3AF).copy(alpha = 0.65f))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFFE5E7EB).copy(alpha = 0.72f), Color(0xFF4B515E), Color(0xFFD4D8DF).copy(alpha = 0.55f))
        )
    }
    Box(
        modifier = mod
            .defaultMinSize(minHeight = 54.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (isActive) Brush.verticalGradient(listOf(Color(0xFFFFB703), Color(0xFFF57C00), Color(0xFFE65100)))
                else Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216)))
            )
            .border(
                width = if (isActive || highlightOrangeBorder) 1.3.dp else 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 3.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) Color(0xFF060709) else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                color = if (isActive) Color(0xFF060709) else Color(0xFFF3F4F6),
                fontSize = 8.8.sp,
                lineHeight = 10.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShaftMenuRowCard(
    iconContent: @Composable () -> Unit,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val metallicBorder = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFE5E7EB).copy(alpha = 0.72f),
                Color(0xFF4B515E),
                Color(0xFFD4D8DF).copy(alpha = 0.56f),
                Color(0xFF373B44)
            )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF191B22), Color(0xFF0D0E12), Color(0xFF111317))
                )
            )
            .border(1.dp, metallicBorder, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(width = 48.dp, height = 38.dp),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.8.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFFD4D8DF),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun ShaftPinMenuArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -18f, pivot = Offset(w / 2f, h / 2f)) {
            val metal = Brush.verticalGradient(
                listOf(Color(0xFF373B44), Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF1F2229))
            )
            drawRoundRect(
                brush = metal,
                topLeft = Offset(w * 0.08f, h * 0.30f),
                size = Size(w * 0.56f, h * 0.40f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFFF3F4F6).copy(alpha = 0.7f),
                topLeft = Offset(w * 0.08f, h * 0.30f),
                size = Size(w * 0.56f, h * 0.40f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.1f)
            )
            drawRoundRect(
                brush = metal,
                topLeft = Offset(w * 0.62f, h * 0.24f),
                size = Size(w * 0.28f, h * 0.52f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawOval(
                color = Color(0xFF4B515E),
                topLeft = Offset(w * 0.05f, h * 0.30f),
                size = Size(w * 0.08f, h * 0.40f)
            )
            drawCircle(color = Color(0xFF0A0B0E), radius = w * 0.025f, center = Offset(w * 0.09f, h * 0.50f))
        }
    }
}

@Composable
fun ShaftTorsionArrowGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = minOf(w, h) * 0.35f
        val cx = w / 2f
        val cy = h / 2f
        drawArc(
            color = Color.White,
            startAngle = -35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        // Arrowhead near top-right (-35 deg)
        val ax = cx + r * cos(-0.55f)
        val ay = cy + r * sin(-0.55f)
        val arrowPath = Path().apply {
            moveTo(ax + 3.dp.toPx(), ay + 3.5.dp.toPx())
            lineTo(ax + 1.dp.toPx(), ay - 5.5.dp.toPx())
            lineTo(ax - 6.dp.toPx(), ay - 0.5.dp.toPx())
            close()
        }
        drawPath(arrowPath, color = Color.White)
    }
}

@Composable
fun ShaftBendingBeamGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val beamY = h * 0.56f
        val beamH = 4.5.dp.toPx()
        // Horizontal beam
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.10f, beamY),
            size = Size(w * 0.80f, beamH),
            cornerRadius = CornerRadius(2f, 2f)
        )
        // Left & right triangle supports
        val supTop = beamY + beamH
        val supBot = h * 0.84f
        listOf(w * 0.22f, w * 0.78f).forEach { sx ->
            val p = Path().apply {
                moveTo(sx, supTop)
                lineTo(sx - 5.dp.toPx(), supBot)
                lineTo(sx + 5.dp.toPx(), supBot)
                close()
            }
            drawPath(p, color = Color(0xFFE5E7EB))
        }
        // 3 downward force arrows
        listOf(0.24f, 0.50f, 0.76f).forEach { xf ->
            val ax = w * xf
            val aTop = h * 0.14f
            val aBot = beamY - 2.dp.toPx()
            drawLine(Color.White, Offset(ax, aTop), Offset(ax, aBot), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color.White, Offset(ax, aBot), Offset(ax - 3.dp.toPx(), aBot - 3.5.dp.toPx()), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color.White, Offset(ax, aBot), Offset(ax + 3.dp.toPx(), aBot - 3.5.dp.toPx()), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
fun ShaftCombinedGearGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = minOf(size.width, size.height) * 0.41f
        val rootR = outerR * 0.74f
        val teeth = 8
        val path = Path()
        for (i in 0 until teeth) {
            val base = (2.0 * PI * i) / teeth
            val step = (2.0 * PI) / teeth
            val a0 = base
            val a1 = base + step * 0.18
            val a2 = base + step * 0.42
            val a3 = base + step * 0.60
            val p0 = Offset(cx + (rootR * cos(a0)).toFloat(), cy + (rootR * sin(a0)).toFloat())
            val p1 = Offset(cx + (outerR * cos(a1)).toFloat(), cy + (outerR * sin(a1)).toFloat())
            val p2 = Offset(cx + (outerR * cos(a2)).toFloat(), cy + (outerR * sin(a2)).toFloat())
            val p3 = Offset(cx + (rootR * cos(a3)).toFloat(), cy + (rootR * sin(a3)).toFloat())
            if (i == 0) path.moveTo(p0.x, p0.y) else path.lineTo(p0.x, p0.y)
            path.lineTo(p1.x, p1.y)
            path.lineTo(p2.x, p2.y)
            path.lineTo(p3.x, p3.y)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF)))
        )
        drawCircle(color = Color(0xFF101216), radius = rootR * 0.45f, center = Offset(cx, cy))
        drawCircle(color = Color(0xFFD4D8DF), radius = rootR * 0.45f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
    }
}

@Composable
fun ShaftVibrationWaveGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f
        val wave = Path().apply {
            moveTo(w * 0.06f, cy)
            lineTo(w * 0.24f, cy)
            lineTo(w * 0.34f, h * 0.18f)
            lineTo(w * 0.44f, h * 0.84f)
            lineTo(w * 0.54f, h * 0.12f)
            lineTo(w * 0.64f, h * 0.82f)
            lineTo(w * 0.74f, h * 0.36f)
            lineTo(w * 0.80f, cy)
            lineTo(w * 0.94f, cy)
        }
        drawPath(
            path = wave,
            color = Color.White,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ShaftSteelIngotsArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barTop = Brush.linearGradient(listOf(Color(0xFFF3F4F6), Color(0xFFD4D8DF)))
        val barSide = Brush.verticalGradient(listOf(Color(0xFF6B7280), Color(0xFF1F2229)))

        fun drawBar(xOffset: Float, yOffset: Float, bw: Float, bh: Float) {
            val topFace = Path().apply {
                moveTo(xOffset + bw * 0.18f, yOffset)
                lineTo(xOffset + bw, yOffset + bh * 0.22f)
                lineTo(xOffset + bw * 0.82f, yOffset + bh * 0.62f)
                lineTo(xOffset, yOffset + bh * 0.36f)
                close()
            }
            val frontFace = Path().apply {
                moveTo(xOffset, yOffset + bh * 0.36f)
                lineTo(xOffset + bw * 0.82f, yOffset + bh * 0.62f)
                lineTo(xOffset + bw * 0.82f, yOffset + bh)
                lineTo(xOffset, yOffset + bh * 0.74f)
                close()
            }
            drawPath(frontFace, brush = barSide)
            drawPath(topFace, brush = barTop)
            drawPath(topFace, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 0.9f))
        }

        drawBar(w * 0.08f, h * 0.44f, w * 0.50f, h * 0.44f)
        drawBar(w * 0.36f, h * 0.40f, w * 0.54f, h * 0.46f)
        drawBar(w * 0.22f, h * 0.14f, w * 0.52f, h * 0.42f)
    }
}

@Composable
fun ShaftParallelKeyArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -16f, pivot = Offset(w / 2f, h / 2f)) {
            val metal = Brush.verticalGradient(
                listOf(Color(0xFFF3F4F6), Color(0xFFD4D8DF), Color(0xFF4B515E), Color(0xFF1F2229))
            )
            drawRoundRect(
                brush = metal,
                topLeft = Offset(w * 0.12f, h * 0.28f),
                size = Size(w * 0.76f, h * 0.44f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.82f),
                topLeft = Offset(w * 0.12f, h * 0.28f),
                size = Size(w * 0.76f, h * 0.44f),
                cornerRadius = CornerRadius(5f, 5f),
                style = Stroke(width = 1.2f)
            )
            drawOval(
                color = Color(0xFF0A0B0E),
                topLeft = Offset(w * 0.52f, h * 0.42f),
                size = Size(w * 0.16f, h * 0.16f)
            )
        }
    }
}

@Composable
fun ShaftPdfDocumentGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val docLeft = w * 0.22f
        val docRight = w * 0.78f
        val docTop = h * 0.10f
        val docBot = h * 0.90f
        val fold = w * 0.18f

        val docPath = Path().apply {
            moveTo(docLeft, docTop)
            lineTo(docRight - fold, docTop)
            lineTo(docRight, docTop + fold)
            lineTo(docRight, docBot)
            lineTo(docLeft, docBot)
            close()
        }
        drawPath(docPath, color = Color.White)
        val foldPath = Path().apply {
            moveTo(docRight - fold, docTop)
            lineTo(docRight - fold, docTop + fold)
            lineTo(docRight, docTop + fold)
            close()
        }
        drawPath(foldPath, color = Color(0xFFD4D8DF))
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(17, 19, 23)
            textSize = 9.5.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        drawContext.canvas.nativeCanvas.drawText("PDF", w * 0.50f, h * 0.68f, paint)
    }
}

@Composable
fun ShaftLoadingModeSelectorRow(
    selectedMode: ShaftLoadingMode,
    onModeSelected: (ShaftLoadingMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShaftLoadingMode.entries.forEach { mode ->
            val isSelected = selectedMode == mode
            val tag = when (mode) {
                ShaftLoadingMode.TORSION_ONLY -> "shaft_load_torsion"
                ShaftLoadingMode.BENDING_ONLY -> "shaft_load_bending"
                ShaftLoadingMode.COMBINED_BENDING_TORSION -> "shaft_load_combined"
            }
            val borderBrush = if (isSelected) {
                Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFFF8C00), Color(0xFFFF6D00)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFD4D8DF).copy(alpha = 0.65f), Color(0xFF4B515E), Color(0xFF9CA3AF).copy(alpha = 0.5f)))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 82.dp)
                    .drawBehind {
                        if (isSelected) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFFFF9800).copy(alpha = 0.34f), Color(0xFFFF6D00).copy(alpha = 0.16f))
                                ),
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                style = Stroke(width = 5.dp.toPx())
                            )
                        }
                    }
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (isSelected) Brush.verticalGradient(listOf(Color(0xFF331D06), Color(0xFF1A0F03), Color(0xFF211304)))
                        else Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216)))
                    )
                    .border(
                        width = if (isSelected) 1.7.dp else 1.dp,
                        brush = borderBrush,
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable { onModeSelected(mode) }
                    .padding(horizontal = 5.dp, vertical = 8.dp)
                    .testTag(tag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ShaftLoadingModeGlyph(mode = mode, highlighted = isSelected, modifier = Modifier.size(54.dp, 28.dp))
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = mode.shortLabelTr,
                    color = if (isSelected) Color(0xFFFFD54F) else Color(0xFFF3F4F6),
                    fontSize = 9.8.sp,
                    lineHeight = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ShaftLoadingModeGlyph(
    mode: ShaftLoadingMode,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (highlighted) Color(0xFFFFB74D) else Color(0xFFD4D8DF)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.60f
        when (mode) {
            ShaftLoadingMode.TORSION_ONLY -> {
                rotate(degrees = -12f, pivot = Offset(w / 2f, cy)) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4B515E), Color(0xFFF3F4F6), Color(0xFF373B44))),
                        topLeft = Offset(w * 0.14f, cy - 3.5.dp.toPx()),
                        size = Size(w * 0.72f, 7.dp.toPx()),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
                    )
                }
                drawArc(
                    color = accent,
                    startAngle = -65f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, cy - 10.dp.toPx()),
                    size = Size(w * 0.36f, 20.dp.toPx()),
                    style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                )
            }
            ShaftLoadingMode.BENDING_ONLY -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF6B7280), Color(0xFFF3F4F6), Color(0xFF373B44))),
                    topLeft = Offset(w * 0.10f, cy - 2.5.dp.toPx()),
                    size = Size(w * 0.80f, 5.dp.toPx()),
                    cornerRadius = CornerRadius(2.5f, 2.5f)
                )
                listOf(0.28f, 0.50f, 0.72f).forEach { xf ->
                    val x = w * xf
                    drawLine(accent, Offset(x, 2f), Offset(x, cy - 4.dp.toPx()), strokeWidth = 1.9f)
                    drawLine(accent, Offset(x, cy - 4.dp.toPx()), Offset(x - 3f, cy - 8.dp.toPx()), strokeWidth = 1.6f)
                    drawLine(accent, Offset(x, cy - 4.dp.toPx()), Offset(x + 3f, cy - 8.dp.toPx()), strokeWidth = 1.6f)
                }
            }
            ShaftLoadingMode.COMBINED_BENDING_TORSION -> {
                drawLine(Color(0xFFF3F4F6), Offset(w * 0.12f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), strokeWidth = 2.6f)
                drawCircle(
                    color = accent,
                    radius = h * 0.24f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = Stroke(width = 2.4f)
                )
                drawCircle(color = Color(0xFFF3F4F6), radius = h * 0.08f, center = Offset(w * 0.50f, h * 0.50f))
                drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.22f, h * 0.34f), strokeWidth = 1.8f)
                drawLine(accent, Offset(w * 0.12f, h * 0.50f), Offset(w * 0.22f, h * 0.66f), strokeWidth = 1.8f)
                drawLine(accent, Offset(w * 0.88f, h * 0.50f), Offset(w * 0.78f, h * 0.34f), strokeWidth = 1.8f)
                drawLine(accent, Offset(w * 0.88f, h * 0.50f), Offset(w * 0.78f, h * 0.66f), strokeWidth = 1.8f)
            }
        }
    }
}

@Composable
fun ShaftCleanInputRow(
    label: String,
    value: String,
    unit: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    readOnly: Boolean = false,
    isError: Boolean = false,
    dimmed: Boolean = false,
    valueColor: Color? = null,
    subCaption: String? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val resolvedValueColor = valueColor ?: when {
        isError -> KaplanErrorRed
        readOnly -> KaplanSuccessGreen
        else -> Color.White
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 46.dp)
            .alpha(if (dimmed) 0.58f else 1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E1014))
            .border(
                width = if (isError) 1.3.dp else 0.8.dp,
                color = if (isError) KaplanErrorRed else Color(0xFF2D3139),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (dimmed) Color(0xFFA1A7B3) else Color(0xFFE5E7EB),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (subCaption != null) {
                Text(
                    text = subCaption,
                    color = if (isError) KaplanErrorRed else Color(0xFFA1A7B3),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF07080A))
                    .border(
                        width = 1.dp,
                        color = if (isError) KaplanErrorRed else Color(0xFF3C414D),
                        shape = RoundedCornerShape(7.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = value,
                        onValueChange = { if (!readOnly) onValueChange(it) },
                        readOnly = readOnly,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = resolvedValueColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        cursorBrush = SolidColor(KaplanOrangePrimary),
                        singleLine = true,
                        modifier = Modifier
                            .width(74.dp)
                            .testTag(testTag)
                    )
                    if (unit.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(unit, color = Color(0xFFA1A7B3), fontSize = 11.sp)
                    }
                }
            }
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingAction()
            }
        }
    }
}

@Composable
fun ShaftCompactDimensionInput(
    label: String,
    value: String,
    unit: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF0D0E12))
            .border(
                width = if (isError) 1.2.dp else 0.8.dp,
                color = if (isError) KaplanErrorRed else Color(0xFF2D3139),
                shape = RoundedCornerShape(7.dp)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D8DF),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF060709))
                .border(1.dp, if (isError) KaplanErrorRed else Color(0xFF3C414D), RoundedCornerShape(5.dp))
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = if (isError) KaplanErrorRed else Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                singleLine = true,
                modifier = Modifier
                    .width(42.dp)
                    .testTag(testTag)
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(unit, color = Color(0xFFA1A7B3), fontSize = 9.5.sp)
            }
        }
    }
}

@Composable
fun ShaftTargetCrosshairGlyph(
    modifier: Modifier = Modifier,
    color: Color = KaplanOrangePrimary
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = minOf(size.width, size.height) * 0.36f
        val rInner = rOuter * 0.44f
        drawCircle(color = color, radius = rOuter, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
        drawCircle(color = color, radius = rInner, center = Offset(cx, cy))
        val tick = rOuter * 1.36f
        drawLine(color, Offset(cx - tick, cy), Offset(cx - rOuter * 0.68f, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(cx + rOuter * 0.68f, cy), Offset(cx + tick, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy - tick), Offset(cx, cy - rOuter * 0.68f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy + rOuter * 0.68f), Offset(cx, cy + tick), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun ShaftResultMetricRow(
    label: String,
    value: String,
    valueColor: Color = KaplanSuccessGreen,
    valueTestTag: String? = null,
    leadingValueIcon: ImageVector? = null,
    leadingValueIconTint: Color = valueColor
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            if (leadingValueIcon != null) {
                Icon(
                    imageVector = leadingValueIcon,
                    contentDescription = null,
                    tint = leadingValueIconTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = value,
                color = valueColor,
                fontSize = 12.2.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
            )
        }
    }
}

@Composable
fun ShaftFormulaDetailRow(
    title: String,
    formula: String,
    resultText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color(0xFFD4D8DF),
            fontSize = 11.5.sp,
            modifier = Modifier.weight(0.36f)
        )
        Text(
            text = formula,
            color = Color(0xFFE5E7EB),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.36f)
        )
        Text(
            text = resultText,
            color = KaplanSuccessGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.28f)
        )
    }
}

@Composable
fun ShaftStackedFormulaDetailRow(
    title: String,
    prefix: String,
    numerator: String? = null,
    denominator: String? = null,
    inlineFormula: String? = null,
    resultText: String,
    resultColor: Color = KaplanSuccessGreen,
    formulaTestTag: String? = null,
    resultTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color(0xFFE5E7EB),
            fontSize = 10.8.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 13.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.32f)
        )
        Row(
            modifier = Modifier
                .weight(0.37f)
                .padding(horizontal = 3.dp)
                .then(if (formulaTestTag != null) Modifier.testTag(formulaTestTag) else Modifier),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (inlineFormula != null) {
                Text(
                    text = inlineFormula,
                    color = Color(0xFFF3F4F6),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            } else {
                if (prefix.isNotEmpty()) {
                    Text(
                        text = prefix,
                        color = Color(0xFFF3F4F6),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                if (numerator != null && denominator != null) {
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = numerator,
                            color = Color(0xFFFAFAFA),
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 11.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .padding(vertical = 1.5.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFD4D8DF))
                        )
                        Text(
                            text = denominator,
                            color = Color(0xFFFAFAFA),
                            fontSize = 9.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 11.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        Text(
            text = resultText,
            color = resultColor,
            fontSize = 11.2.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .weight(0.31f)
                .then(if (resultTestTag != null) Modifier.testTag(resultTestTag) else Modifier)
        )
    }
}

@Composable
fun ShaftStandardsContent(
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            KaplanMetallicCard(accentColor = Color(0xFFD4D8DF), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mil ve Şaft Tasarım Standartları", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        "Bu modül, mil mukavemeti, kama bağlantıları, toleranslar ve kritik devir için doğrulanmış makine mühendisliği standartlarını kullanır. (Not: ISO 281 yalnızca rulman ömür hesabı içindir; mil standardı olarak sunulmaz.)",
                        color = Color(0xFFA1A7B3),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        val standards = listOf(
            Triple(
                "DIN 743 (Mil ve Aks Taşıma Kapasitesi)",
                "Kademeli miller, omuz geçişleri (r/d) ve kombine eğilme/burulma/eksenel yükleme altında mukavemet değerlendirme esasları.",
                "Hesap Kapsamı: Statik/eşdeğer von Mises dayanım kontrolü ve omuz r/d geometrik uyarısı uygulanır; tam yorulma çentik faktörü (Kt/Kf) detaylı laboratuvar veya geometrik veri gerektirir."
            ),
            Triple(
                "Von Mises (Şekil Değiştirme Enerjisi Hipotezi)",
                "Sünek çelik ve alaşımlı millerde kombine normal (σ = σ_eğilme + σ_eksenel) ve kayma (τ) gerilmelerinin eşdeğer gerilmeye dönüştürülmesi: σ_eq = √(σ² + 3τ²).",
                "İzin verilen kayma gerilmesi τ_em = σ_em / √3 olarak tutarlı biçimde türetilir."
            ),
            Triple(
                "DIN 6885-1 / ISO 773 (Paralel Kama Kanalları)",
                "Mil çapına göre kama genişliği (b), yüksekliği (h), mil kanal derinliği (t1), göbek kanal derinliği (t2) ve boy serileri.",
                "Projede mevcut Kama Hesaplama motoru (KeywayStandardRepository) ile doğrudan entegredir."
            ),
            Triple(
                "ISO 286-2 & DIN 3 (Standart Mil Çapları ve Geçmeler)",
                "Rulman muyluları (k5, m5, g6) ve güç aktarım elemanları için standart tercihli mil çapı serisi.",
                "Önerilen standart çaplar metrik ve rulman iç çap serileriyle (6..250 mm) uyumludur."
            ),
            Triple(
                "Rayleigh Kritik Devir Kontrolü",
                "İki uçtan basit mesnetli kademeli milin statik eğilme sehiminden ilk yanal doğal frekans (n_k) hesabı.",
                "Güvenli çalışma için n ≤ 0,70·n_k (alt kritik) veya kontrollü geçişle n ≥ 1,30·n_k önerilir."
            )
        )

        items(standards) { (title, desc, note) ->
            KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = KaplanOrangePrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text(desc, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                    Text(note, color = Color(0xFFA1A7B3), fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShaftMaterialsSelectionContent(
    selectedMaterialId: String,
    onSelectMaterial: (EngineeringMaterial) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<MaterialCategory?>(null) }

    val shaftEligibleCategories = remember {
        listOf(
            MaterialCategory.CARBON_STEEL,
            MaterialCategory.ALLOY_STEEL,
            MaterialCategory.STAINLESS_STEEL,
            MaterialCategory.TOOL_STEEL,
            MaterialCategory.ALUMINUM,
            MaterialCategory.BRONZE,
            MaterialCategory.TITANIUM
        )
    }

    val filteredMaterials = remember(searchQuery, selectedCategoryFilter) {
        MaterialRepository.search(searchQuery, selectedCategoryFilter).filter {
            it.verifiedYieldStrengthOrNull() != null &&
                it.category in shaftEligibleCategories
        }
    }

    val featuredMaterials = remember {
        listOfNotNull(
            MaterialRepository.getById("c45"),
            MaterialRepository.getById("s235jr"),
            MaterialRepository.getById("s355j2"),
            MaterialRepository.getById("4140"),
            MaterialRepository.getById("aisi304"),
            MaterialRepository.getById("aisi316")
        ).filter { it.verifiedYieldStrengthOrNull() != null }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mil ve Şaft Malzemesi Seçimi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Doğrulanmış Malzeme Kütüphanesi (MaterialRepository) üzerinden akma dayanımı (Re), elastisite modülü (E) ve yoğunluk verilerini yükleyin.",
                        color = Color(0xFFA1A7B3),
                        fontSize = 11.5.sp
                    )
                    if (featuredMaterials.isNotEmpty()) {
                        Text("Önerilen Mil Çelikleri (Hızlı Seçim)", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(featuredMaterials, key = { "quick_${it.id}" }) { mat ->
                                val active = mat.id == selectedMaterialId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) KaplanOrangePrimary else Color(0xFF14161B))
                                        .border(1.dp, if (active) Color(0xFFFFE082) else Color(0xFF3C414D), RoundedCornerShape(8.dp))
                                        .clickable { onSelectMaterial(mat) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("shaft_quick_material_${mat.id}")
                                ) {
                                    Text(
                                        text = mat.shaftShortDisplayName(),
                                        color = if (active) Color(0xFF060709) else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    // Search bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0B0C0F))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            cursorBrush = SolidColor(KaplanOrangePrimary),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_shaft_material_search"),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) Text("C45, S235, S355, 42CrMo4, 304 ara...", color = Color(0xFF7D8594), fontSize = 12.5.sp)
                                inner()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color(0xFFA1A7B3), modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val active = selectedCategoryFilter == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) KaplanOrangePrimary else Color(0xFF14161B))
                                    .clickable { selectedCategoryFilter = null }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Tümü", color = if (active) Color(0xFF060709) else Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        items(shaftEligibleCategories) { cat ->
                            val active = selectedCategoryFilter == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) KaplanOrangePrimary else Color(0xFF14161B))
                                    .clickable { selectedCategoryFilter = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(cat.titleTr, color = if (active) Color(0xFF060709) else Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        items(filteredMaterials, key = { it.id }) { mat ->
            val isSelected = mat.id == selectedMaterialId
            val reVerified = mat.verifiedYieldStrengthOrNull()
            val rmVerified = mat.verifiedTensileStrengthOrNull()
            val eVerified = mat.verifiedElasticModulusOrNull()
            val gVerified = mat.verifiedShearModulusOrNull()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFF1A140B) else Color(0xFF101216))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) KaplanOrangePrimary else Color(0xFF262A33),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectMaterial(mat) }
                    .padding(12.dp)
                    .testTag("shaft_material_item_${mat.id}")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mat.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            Text(mat.standardNorm, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                        }
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Seçili", tint = KaplanSuccessGreen, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Seç ›", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Re: ${reVerified?.let { "${it.toInt()} MPa" } ?: "Doğrulanmadı"}", color = if (reVerified != null) KaplanSuccessGreen else KaplanWarningAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text("Rm: ${rmVerified?.let { "${it.toInt()} MPa" } ?: "—"}", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                        Text("E: ${eVerified?.let { "${it.toInt()} GPa" } ?: "—"}", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                        Text("G: ${gVerified?.let { "${it.toInt()} GPa" } ?: "—"}", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                    }
                    Text(MaterialRepository.resolvedDataSource(mat), color = Color(0xFF7D8594), fontSize = 10.sp)
                }
            }
        }
    }
}

fun EngineeringMaterial.shaftShortDisplayName(): String = when (id) {
    "c45" -> "C45 (1.0503 / 1.1191)"
    "s235jr" -> "S235JR (1.0037)"
    "s355j2" -> "S355J2 (1.0570)"
    "4140" -> "42CrMo4 (1.7225)"
    else -> name
}

@Composable
fun ShaftCatalogContent(
    onSelectDiameterForShaft: (Double) -> Unit,
    onSelectDiameterForKeyway: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterText by remember { mutableStateOf("") }
    val diameters = remember(filterText) {
        MechanicsCalculator.standardShaftDiametersMm.filter { d ->
            filterText.isBlank() || d.toInt().toString().contains(filterText.trim())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            KaplanMetallicCard(accentColor = Color(0xFFD4D8DF), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Standart Mil Çapları ve DIN 6885 Kama Kataloğu", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "DIN 3 / ISO R10 metrik standart mil çapları ve karşılık gelen DIN 6885-1 paralel kama kesitleri.",
                        color = Color(0xFFA1A7B3),
                        fontSize = 11.5.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF0B0C0F))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = filterText,
                            onValueChange = { filterText = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            cursorBrush = SolidColor(KaplanOrangePrimary),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (filterText.isEmpty()) Text("Çap filtrele (örn: 25, 30, 45)...", color = Color(0xFF7D8594), fontSize = 12.sp)
                                inner()
                            }
                        )
                    }
                }
            }
        }

        items(diameters) { d ->
            val keyway = remember(d) { KeywayStandardRepository.findInMemory(d) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF101216))
                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ø ${d.toInt()} mm Standart Mil", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        val kwText = if (keyway != null) {
                            "DIN 6885 Kama: ${keyway.keyWidthB_Mm.toInt()}×${keyway.keyHeightH_Mm.toInt()} mm • t₁=${keyway.shaftDepthT1_Mm} mm"
                        } else {
                            "Kama tablosu aralığı dışında"
                        }
                        Text(kwText, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanOrangePrimary.copy(alpha = 0.18f))
                                .border(1.dp, KaplanOrangePrimary, RoundedCornerShape(8.dp))
                                .clickable { onSelectDiameterForShaft(d) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text("Şaftta Kullan", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (keyway != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1F2229))
                                    .border(1.dp, Color(0xFFD4D8DF).copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                    .clickable { onSelectDiameterForKeyway(d) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text("Kama", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShaftMaterialPickerDialog(
    selectedMaterialId: String,
    onSelectMaterial: (EngineeringMaterial) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0D0E12))
            .border(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.75f), RoundedCornerShape(16.dp)),
        containerColor = Color(0xFF0D0E12),
        title = {
            Text("Mil Malzemesi Seçin", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        },
        text = {
            Box(modifier = Modifier.height(420.dp)) {
                ShaftMaterialsSelectionContent(
                    selectedMaterialId = selectedMaterialId,
                    onSelectMaterial = {
                        onSelectMaterial(it)
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
