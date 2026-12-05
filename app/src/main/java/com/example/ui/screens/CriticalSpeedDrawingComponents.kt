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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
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
import com.example.domain.calculations.MechanicsCalculator.CriticalShaftSection
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedDesignInput
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedValidationResult
import com.example.domain.calculations.MechanicsCalculator.CriticalSupportType
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

private fun metalBrush(topY: Float, height: Float): Brush = Brush.verticalGradient(
    0.0f to Color(0xFF23262E),
    0.18f to Color(0xFFA1A7B3),
    0.36f to Color(0xFFFAFAFA),
    0.58f to Color(0xFF7D8594),
    0.85f to Color(0xFF23262E),
    1.0f to Color(0xFF111317),
    startY = topY,
    endY = topY + height.coerceAtLeast(1f)
)

@Composable
fun CriticalSpeedSchematicCanvas(
    input: CriticalSpeedDesignInput,
    showSectionDiameters: Boolean = true,
    showSubViews: Boolean = false,
    amberBearings: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeSections = input.activeSections().ifEmpty {
        listOf(CriticalShaftSection("fallback", 30.0, 900.0, "Mil"))
    }
    val totalL = activeSections.sumOf { it.lengthMm.coerceAtLeast(1.0) }.coerceAtLeast(1.0)
    val maxD = activeSections.maxOf { it.diameterMm.coerceAtLeast(1.0) }.coerceAtLeast(1.0)

    val semanticSummary = buildString {
        append("Kritik devir mil çizimi: ")
        append(if (input.isStepped) "Kademeli" else "Sabit çaplı")
        append(", L=${p46FmtClean(totalL)} mm")
        append(", A=${p46FmtClean(input.bearingAPosMm)} mm")
        if (input.supportType.requiresTwoBearings) {
            append(", B=${p46FmtClean(input.bearingBPosMm)} mm")
        }
        append(", Disk=${p46Fmt1(input.diskMassKg)} kg @ ${p46FmtClean(input.diskPositionMm)} mm")
        activeSections.forEachIndexed { idx, s ->
            append(", B${idx + 1}: Ø${p46FmtClean(s.diameterMm)}x${p46FmtClean(s.lengthMm)}")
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
                .height(if (showSubViews) 186.dp else 148.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF060709))
                .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
        ) {
            val w = size.width
            val h = size.height
            val padL = w * 0.08f
            val padR = w * 0.08f
            val drawW = (w - padL - padR).coerceAtLeast(10f)
            val cy = h * 0.44f
            val maxShaftHalfH = h * 0.145f

            fun xToPx(mm: Double): Float {
                val frac = (mm / totalL).toFloat().coerceIn(0f, 1f)
                return padL + frac * drawW
            }

            // Faint vertical centerline grid ticks
            drawLine(
                color = KaplanOrangePrimary.copy(alpha = 0.55f),
                start = Offset(padL - 12f, cy),
                end = Offset(w - padR + 12f, cy),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )

            // Draw stepped/uniform shaft segments
            var cursorMm = 0.0
            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val subPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(212, 216, 223)
                textSize = 9.2.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }

            val dimY1 = h * 0.72f
            val dimYTotal = h * 0.89f

            activeSections.forEachIndexed { idx, sec ->
                val secLen = sec.lengthMm.coerceAtLeast(1.0)
                val secDia = sec.diameterMm.coerceAtLeast(1.0)
                val x0 = xToPx(cursorMm)
                val x1 = xToPx(cursorMm + secLen)
                val segW = (x1 - x0).coerceAtLeast(4f)
                val halfH = ((secDia / maxD).toFloat().coerceIn(0.32f, 1f)) * maxShaftHalfH

                drawRect(
                    brush = metalBrush(cy - halfH, halfH * 2f),
                    topLeft = Offset(x0, cy - halfH),
                    size = Size(segW, halfH * 2f)
                )
                drawRect(
                    color = Color(0xFFE5E7EB).copy(alpha = 0.65f),
                    topLeft = Offset(x0, cy - halfH),
                    size = Size(segW, halfH * 2f),
                    style = Stroke(width = 1.dp.toPx())
                )

                val midX = (x0 + x1) * 0.5f
                if (showSectionDiameters && activeSections.size <= 6 && segW > 24f) {
                    val labelY = (cy - halfH - 8.dp.toPx()).coerceAtLeast(14.dp.toPx())
                    drawContext.canvas.nativeCanvas.drawText(
                        "Ø${p46FmtClean(secDia)}",
                        midX,
                        labelY,
                        textPaint
                    )
                }

                // Bottom section dimension arrows L1, L2...
                drawLine(Color(0xFF9CA3AF), Offset(x0, cy + halfH + 3.dp.toPx()), Offset(x0, dimY1 + 4.dp.toPx()), strokeWidth = 0.9.dp.toPx())
                drawLine(Color(0xFF9CA3AF), Offset(x1, cy + halfH + 3.dp.toPx()), Offset(x1, dimY1 + 4.dp.toPx()), strokeWidth = 0.9.dp.toPx())
                drawDimensionArrow(x0, x1, dimY1, Color(0xFFE5E7EB))
                val dimText = if (activeSections.size > 1) "L${idx + 1}=${p46FmtClean(secLen)}" else "L=${p46FmtClean(secLen)}"
                if (segW > 28f || activeSections.size <= 4) {
                    drawContext.canvas.nativeCanvas.drawText(dimText, midX, dimY1 - 4.dp.toPx(), subPaint)
                }

                cursorMm += secLen
            }

            // Overall bottom length arrow
            drawLine(Color(0xFFD4D8DF), Offset(padL, dimY1 + 4.dp.toPx()), Offset(padL, dimYTotal + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
            drawLine(Color(0xFFD4D8DF), Offset(padL + drawW, dimY1 + 4.dp.toPx()), Offset(padL + drawW, dimYTotal + 4.dp.toPx()), strokeWidth = 1.dp.toPx())
            drawDimensionArrow(padL, padL + drawW, dimYTotal, Color.White)
            drawContext.canvas.nativeCanvas.drawText(
                "L = ${p46FmtClean(totalL)} mm",
                padL + drawW * 0.5f,
                dimYTotal - 4.dp.toPx(),
                textPaint
            )

            // Draw Disk / Pulley on shaft
            val diskCenterX = xToPx(input.diskPositionMm)
            val diskPxW = ((input.diskWidthMm / totalL).toFloat() * drawW).coerceIn(14.dp.toPx(), 42.dp.toPx())
            val diskHalfH = (maxShaftHalfH * 1.82f).coerceAtMost(h * 0.30f)
            val diskTop = cy - diskHalfH
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF3C414D),
                    0.22f to Color(0xFFD4D8DF),
                    0.45f to Color(0xFFFFFFFF),
                    0.75f to Color(0xFF7D8594),
                    1.0f to Color(0xFF23262E),
                    startY = diskTop,
                    endY = diskTop + diskHalfH * 2f
                ),
                topLeft = Offset(diskCenterX - diskPxW * 0.5f, diskTop),
                size = Size(diskPxW, diskHalfH * 2f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFFFAFAFA).copy(alpha = 0.85f),
                topLeft = Offset(diskCenterX - diskPxW * 0.5f, diskTop),
                size = Size(diskPxW, diskHalfH * 2f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Center groove on disk
            drawLine(
                color = Color(0xFF23262E).copy(alpha = 0.7f),
                start = Offset(diskCenterX, diskTop + 2f),
                end = Offset(diskCenterX, diskTop + diskHalfH * 2f - 2f),
                strokeWidth = 1.2.dp.toPx()
            )
            // Disk callout above
            val calloutPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(255, 213, 79)
                textSize = 10.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
            val clampedLabelX = diskCenterX.coerceIn(padL + 42f, w - padR - 42f)
            drawContext.canvas.nativeCanvas.drawText(
                "Disk (${p46Fmt1(input.diskMassKg)} kg)",
                clampedLabelX,
                14.dp.toPx(),
                calloutPaint
            )
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(clampedLabelX, 17.dp.toPx()),
                end = Offset(diskCenterX, diskTop - 2.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Draw Bearing A and B (or fixed wall for cantilever)
            val bearPrimary = if (amberBearings) Color(0xFFFFB300) else Color(0xFF7D8594)
            val bearHighlight = if (amberBearings) Color(0xFFFFE082) else Color(0xFFD4D8DF)
            val xAPx = xToPx(input.bearingAPosMm)
            if (input.supportType == CriticalSupportType.CANTILEVER) {
                drawFixedClampBlock(xAPx, cy, maxShaftHalfH * 1.45f, bearPrimary, bearHighlight, "A")
            } else {
                val isClamped = input.supportType == CriticalSupportType.FIXED_FIXED
                drawBearingBlock(xAPx, cy, maxShaftHalfH * 1.25f, bearPrimary, bearHighlight, "A", isClamped)
                val xBPx = xToPx(input.bearingBPosMm)
                drawBearingBlock(xBPx, cy, maxShaftHalfH * 1.25f, bearPrimary, bearHighlight, "B", isClamped)
            }
        }

        if (showSubViews) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Subview 1: Hatched Max Cross-section
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(94.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF060709))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                ) {
                    ShaftHatchedCrossSectionCanvas(
                        diameterLabel = "Ø${p46FmtClean(maxD)}",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subview 2: Close-up Disk Hub Mount
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .height(94.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF060709))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                ) {
                    DiskCloseupCanvas(modifier = Modifier.fillMaxSize())
                }

                // Subview 3: Isometric 3D Assembly View
                Box(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(94.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF060709))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                ) {
                    IsometricRotorAssemblyCanvas(
                        requiresTwoBearings = input.supportType.requiresTwoBearings,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDimensionArrow(x0: Float, x1: Float, y: Float, color: Color) {
    if (x1 - x0 < 4f) return
    drawLine(color, Offset(x0, y), Offset(x1, y), strokeWidth = 1.1.dp.toPx())
    val ah = 4.5.dp.toPx()
    drawLine(color, Offset(x0, y), Offset(x0 + ah, y - ah * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x0, y), Offset(x0 + ah, y + ah * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - ah, y - ah * 0.55f), strokeWidth = 1.1.dp.toPx())
    drawLine(color, Offset(x1, y), Offset(x1 - ah, y + ah * 0.55f), strokeWidth = 1.1.dp.toPx())
}

private fun DrawScope.drawBearingBlock(
    cx: Float,
    cy: Float,
    halfH: Float,
    primary: Color,
    highlight: Color,
    label: String,
    isClamped: Boolean
) {
    val bw = 18.dp.toPx()
    val bh = halfH * 2.1f
    val top = cy - bh * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(highlight, primary, primary.copy(alpha = 0.7f))),
        topLeft = Offset(cx - bw * 0.5f, top),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = Offset(cx - bw * 0.5f, top),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 1.1.dp.toPx())
    )
    // Inner cross-box & base flange
    drawRect(
        color = Color(0xFF0B0C0F),
        topLeft = Offset(cx - bw * 0.28f, cy - halfH * 0.45f),
        size = Size(bw * 0.56f, halfH * 0.90f)
    )
    drawRoundRect(
        color = primary,
        topLeft = Offset(cx - bw * 0.72f, top + bh - 3.dp.toPx()),
        size = Size(bw * 1.44f, 6.dp.toPx()),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
    if (isClamped) {
        drawLine(Color.White, Offset(cx - bw * 0.65f, top), Offset(cx - bw * 0.65f, top + bh), strokeWidth = 2.dp.toPx())
    }
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 11.5.sp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }
    drawContext.canvas.nativeCanvas.drawText(label, cx, top - 6.dp.toPx(), paint)
}

private fun DrawScope.drawFixedClampBlock(
    cx: Float,
    cy: Float,
    halfH: Float,
    primary: Color,
    highlight: Color,
    label: String
) {
    val bw = 16.dp.toPx()
    val bh = halfH * 2.4f
    val top = cy - bh * 0.5f
    drawRect(
        brush = Brush.verticalGradient(listOf(highlight, primary, Color(0xFF111317))),
        topLeft = Offset(cx - bw * 0.5f, top),
        size = Size(bw, bh)
    )
    for (k in 0..4) {
        val hy = top + (k + 0.5f) * (bh / 5f)
        drawLine(Color.White.copy(alpha = 0.7f), Offset(cx - bw * 0.5f, hy), Offset(cx - bw * 0.1f, hy - 5.dp.toPx()), strokeWidth = 1.2.dp.toPx())
    }
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 11.5.sp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }
    drawContext.canvas.nativeCanvas.drawText(label, cx, top - 6.dp.toPx(), paint)
}

@Composable
private fun DiskCloseupCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f
        val shaftHalfH = h * 0.14f
        val hubHalfH = h * 0.30f
        drawRect(
            brush = metalBrush(cy - shaftHalfH, shaftHalfH * 2f),
            topLeft = Offset(w * 0.08f, cy - shaftHalfH),
            size = Size(w * 0.84f, shaftHalfH * 2f)
        )
        drawRoundRect(
            brush = metalBrush(cy - hubHalfH, hubHalfH * 2f),
            topLeft = Offset(w * 0.28f, cy - hubHalfH),
            size = Size(w * 0.36f, hubHalfH * 2f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFE5E7EB).copy(alpha = 0.8f),
            topLeft = Offset(w * 0.28f, cy - hubHalfH),
            size = Size(w * 0.36f, hubHalfH * 2f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 1.dp.toPx())
        )
        drawLine(
            color = KaplanOrangePrimary,
            start = Offset(w * 0.05f, cy),
            end = Offset(w * 0.95f, cy),
            strokeWidth = 1.1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
        )
    }
}

@Composable
private fun IsometricRotorAssemblyCanvas(
    requiresTwoBearings: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val x0 = w * 0.16f
        val y0 = h * 0.72f
        val x1 = w * 0.86f
        val y1 = h * 0.32f
        // Angled 3D shaft cylinder
        val dx = x1 - x0
        val dy = y1 - y0
        val shaftPath = Path().apply {
            moveTo(x0, y0 - 7.dp.toPx())
            lineTo(x1, y1 - 7.dp.toPx())
            lineTo(x1, y1 + 7.dp.toPx())
            lineTo(x0, y0 + 7.dp.toPx())
            close()
        }
        drawPath(
            shaftPath,
            brush = Brush.verticalGradient(listOf(Color(0xFFFAFAFA), Color(0xFFA1A7B3), Color(0xFF3C414D)))
        )
        // Bearing pillow block A
        drawRoundRect(
            color = Color(0xFF7D8594),
            topLeft = Offset(x0 - 8.dp.toPx(), y0 - 12.dp.toPx()),
            size = Size(18.dp.toPx(), 24.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        if (requiresTwoBearings) {
            drawRoundRect(
                color = Color(0xFF7D8594),
                topLeft = Offset(x1 - 10.dp.toPx(), y1 - 12.dp.toPx()),
                size = Size(16.dp.toPx(), 22.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
        // Central 3D disk oval
        val mx = x0 + dx * 0.48f
        val my = y0 + dy * 0.48f
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFA1A7B3), Color(0xFF23262E))),
            topLeft = Offset(mx - 15.dp.toPx(), my - 22.dp.toPx()),
            size = Size(28.dp.toPx(), 44.dp.toPx())
        )
        drawOval(
            color = Color(0xFFE5E7EB),
            topLeft = Offset(mx - 15.dp.toPx(), my - 22.dp.toPx()),
            size = Size(28.dp.toPx(), 44.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CriticalSpeedDrawingTabContent(
    input: CriticalSpeedDesignInput,
    validation: CriticalSpeedValidationResult,
    isCalculationStale: Boolean,
    onUpdateInput: (CriticalSpeedDesignInput) -> Unit,
    onApplyAndCalculate: () -> Unit
) {
    var selectedSectionIndex by remember(input.sections.size) {
        mutableStateOf((input.sections.size - 1).coerceAtLeast(0).coerceAtMost(2))
    }
    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingExistingIndex by remember { mutableStateOf<Int?>(null) }
    var supportMenuExpanded by remember { mutableStateOf(false) }

    // Text buffers for direct real-time editing of Disk & Bearing parameters
    var diskMassText by remember(input.diskMassKg) { mutableStateOf(p46Fmt1(input.diskMassKg)) }
    var diskPosText by remember(input.diskPositionMm) { mutableStateOf(p46FmtClean(input.diskPositionMm)) }
    var diskDiaText by remember(input.diskDiameterMm) { mutableStateOf(p46FmtClean(input.diskDiameterMm)) }
    var diskWidthText by remember(input.diskWidthMm) { mutableStateOf(p46FmtClean(input.diskWidthMm)) }
    var bearingAText by remember(input.bearingAPosMm) { mutableStateOf(p46FmtClean(input.bearingAPosMm)) }
    var bearingBText by remember(input.bearingBPosMm) { mutableStateOf(p46FmtClean(input.bearingBPosMm)) }

    var uniformDiaText by remember(input.uniformDiameterMm) { mutableStateOf(p46FmtClean(input.uniformDiameterMm)) }
    var uniformLenText by remember(input.uniformLengthMm) { mutableStateOf(p46FmtClean(input.uniformLengthMm)) }

    val activeSections = input.activeSections()
    val totalLength = activeSections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
    val maxDia = activeSections.maxOfOrNull { it.diameterMm } ?: 0.0
    val minDia = activeSections.minOfOrNull { it.diameterMm } ?: 0.0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Teknik Çizim ve Geometri Düzenleme
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_drawing")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Teknik Çizim ve Geometri Düzenleme",
                        color = KaplanOrangePrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Mil Yapısı selector pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0B0C0F))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mil Yapısı :", color = Color(0xFFE5E7EB), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onUpdateInput(input.copy(isStepped = false)) }
                                .padding(horizontal = 4.dp)
                                .testTag("radio_p46_drawing_uniform")
                        ) {
                            RadioButton(
                                selected = !input.isStepped,
                                onClick = { onUpdateInput(input.copy(isStepped = false)) },
                                colors = RadioButtonDefaults.colors(selectedColor = KaplanOrangePrimary, unselectedColor = Color(0xFF9CA3AF))
                            )
                            Text("Sabit Çaplı", color = Color.White, fontSize = 11.5.sp)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onUpdateInput(input.copy(isStepped = true)) }
                                .padding(horizontal = 4.dp)
                                .testTag("radio_p46_drawing_stepped")
                        ) {
                            RadioButton(
                                selected = input.isStepped,
                                onClick = { onUpdateInput(input.copy(isStepped = true)) },
                                colors = RadioButtonDefaults.colors(selectedColor = KaplanOrangePrimary, unselectedColor = Color(0xFF9CA3AF))
                            )
                            Text("Kademeli Mil", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                CriticalSpeedSchematicCanvas(
                    input = input,
                    showSectionDiameters = true,
                    showSubViews = true,
                    amberBearings = false,
                    modifier = Modifier.testTag("canvas_p46_drawing")
                )
            }
        }

        // 2. Mil Bölümleri (Kademeli veya Sabit Çaplı)
        KaplanMetallicCard(
            accentColor = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_sections_table")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val narrow = maxWidth < 340.dp
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (input.isStepped) "Mil Bölümleri (Kademeli)" else "Sabit Çaplı Mil Ölçüleri",
                                color = KaplanOrangePrimary,
                                fontSize = if (narrow) 12.5.sp else 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (input.isStepped) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionActionChip(
                                    text = "+ Bölüm Ekle",
                                    containerColor = Color(0xFF15803D),
                                    borderColor = KaplanSuccessGreen,
                                    onClick = {
                                        editingExistingIndex = null
                                        showAddOrEditDialog = true
                                    },
                                    modifier = Modifier.testTag("btn_p46_add_section")
                                )
                                SectionActionChip(
                                    text = "Düzenle",
                                    icon = Icons.Default.Edit,
                                    containerColor = Color(0xFF2D3139),
                                    borderColor = Color(0xFFD4D8DF),
                                    enabled = input.sections.isNotEmpty(),
                                    onClick = {
                                        val idx = selectedSectionIndex.coerceIn(0, input.sections.lastIndex)
                                        editingExistingIndex = idx
                                        showAddOrEditDialog = true
                                    },
                                    modifier = Modifier.testTag("btn_p46_edit_section")
                                )
                                SectionActionChip(
                                    text = "Sil",
                                    icon = Icons.Default.Delete,
                                    containerColor = Color(0xFF991B1B),
                                    borderColor = KaplanErrorRed,
                                    enabled = input.sections.size > 1,
                                    onClick = {
                                        if (input.sections.size > 1) {
                                            val idxToRemove = selectedSectionIndex.coerceIn(0, input.sections.lastIndex)
                                            val updated = input.sections.toMutableList().apply { removeAt(idxToRemove) }
                                            val newTotalL = updated.sumOf { it.lengthMm }
                                            onUpdateInput(
                                                input.copy(
                                                    sections = updated,
                                                    bearingBPosMm = if (input.bearingBPosMm > newTotalL) newTotalL else input.bearingBPosMm,
                                                    diskPositionMm = input.diskPositionMm.coerceAtMost(newTotalL)
                                                )
                                            )
                                            selectedSectionIndex = idxToRemove.coerceAtMost(updated.lastIndex)
                                        }
                                    },
                                    modifier = Modifier.testTag("btn_p46_delete_section")
                                )
                            }
                        }
                    }
                }

                if (input.isStepped) {
                    // Header row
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
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.width(26.dp))
                            Text("No", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.45f))
                            Text("Çap d (mm)", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.95f), textAlign = TextAlign.Center)
                            Text("Uzunluk L (mm)", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.05f), textAlign = TextAlign.Center)
                            Text("Açıklama", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.45f))
                        }

                        input.sections.forEachIndexed { idx, sec ->
                            val isSelected = idx == selectedSectionIndex
                            HorizontalDivider(color = Color(0xFF2D3139), thickness = 0.8.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .background(if (isSelected) Color(0xFF9A3412).copy(alpha = 0.65f) else Color(0xFF0B0C0F))
                                    .clickable { selectedSectionIndex = idx }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("row_p46_section_${idx + 1}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, if (isSelected) KaplanOrangePrimary else Color(0xFF7D8594), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(KaplanOrangePrimary))
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${idx + 1}", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.45f))
                                Text(p46FmtClean(sec.diameterMm), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.95f), textAlign = TextAlign.Center)
                                Text(p46FmtClean(sec.lengthMm), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1.05f), textAlign = TextAlign.Center)
                                Text(
                                    text = sec.description.ifBlank { "Bölüm ${idx + 1}" },
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.45f)
                                )
                            }
                        }
                    }
                } else {
                    ResponsiveTwoColumnPair(
                        first = { colMod ->
                            CompactMetricInputRow(
                                label = "Mil Çapı (d)",
                                value = uniformDiaText,
                                unit = "mm",
                                testTag = "input_p46_uniform_diameter",
                                modifier = colMod,
                                onValueChange = { txt ->
                                    uniformDiaText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { d ->
                                        onUpdateInput(input.copy(uniformDiameterMm = d))
                                    }
                                }
                            )
                        },
                        second = { colMod ->
                            CompactMetricInputRow(
                                label = "Toplam Boy (L)",
                                value = uniformLenText,
                                unit = "mm",
                                testTag = "input_p46_uniform_length",
                                modifier = colMod,
                                onValueChange = { txt ->
                                    uniformLenText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { len ->
                                        onUpdateInput(
                                            input.copy(
                                                uniformLengthMm = len,
                                                bearingBPosMm = if (input.bearingBPosMm > len || input.bearingBPosMm == input.uniformLengthMm) len else input.bearingBPosMm,
                                                diskPositionMm = input.diskPositionMm.coerceAtMost(len)
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    )
                }
            }
        }

        // 3. Disk / Kasnak Bilgileri & Yatak ve Mesnetler (2 side-by-side cards on standard screens)
        ResponsiveTwoColumnPair(
            first = { colMod ->
                KaplanMetallicCard(
                    accentColor = null,
                    modifier = colMod.testTag("card_p46_disk_editor")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                            Text("Disk / Kasnak Bilgileri", color = KaplanOrangePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        CompactMetricInputRow(
                            label = "Kütle (m)",
                            value = diskMassText,
                            unit = "kg",
                            testTag = "input_p46_drawing_disk_mass",
                            onValueChange = { txt ->
                                diskMassText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { m ->
                                    onUpdateInput(input.copy(diskMassKg = m))
                                }
                            }
                        )
                        CompactMetricInputRow(
                            label = "Konum (A'dan)",
                            value = diskPosText,
                            unit = "mm",
                            testTag = "input_p46_drawing_disk_pos",
                            onValueChange = { txt ->
                                diskPosText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { pos ->
                                    onUpdateInput(input.copy(diskPositionMm = pos))
                                }
                            }
                        )
                        CompactMetricInputRow(
                            label = "Çap (D)",
                            value = diskDiaText,
                            unit = "mm",
                            testTag = "input_p46_drawing_disk_dia",
                            onValueChange = { txt ->
                                diskDiaText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { dia ->
                                    onUpdateInput(input.copy(diskDiameterMm = dia))
                                }
                            }
                        )
                        CompactMetricInputRow(
                            label = "Genişlik (b)",
                            value = diskWidthText,
                            unit = "mm",
                            testTag = "input_p46_drawing_disk_width",
                            onValueChange = { txt ->
                                diskWidthText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { bw ->
                                    onUpdateInput(input.copy(diskWidthMm = bw))
                                }
                            }
                        )
                    }
                }
            },
            second = { colMod ->
                KaplanMetallicCard(
                    accentColor = null,
                    modifier = colMod.testTag("card_p46_bearings_editor")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                            Text("Yatak ve Mesnetler", color = KaplanOrangePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Yatak Tipi", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                            Box {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0B0C0F))
                                        .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
                                        .clickable { supportMenuExpanded = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("dropdown_p46_drawing_support"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = input.supportType.shortLabelTr,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Yatak Tipi Seç", tint = Color(0xFFD4D8DF))
                                }
                                DropdownMenu(
                                    expanded = supportMenuExpanded,
                                    onDismissRequest = { supportMenuExpanded = false },
                                    containerColor = Color(0xFF111317)
                                ) {
                                    CriticalSupportType.entries.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st.labelTr, color = Color.White, fontSize = 12.sp) },
                                            onClick = {
                                                supportMenuExpanded = false
                                                onUpdateInput(input.copy(supportType = st))
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        CompactMetricInputRow(
                            label = "A Yatak Konumu",
                            value = bearingAText,
                            unit = "mm",
                            testTag = "input_p46_drawing_bearing_a",
                            onValueChange = { txt ->
                                bearingAText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { a ->
                                    onUpdateInput(input.copy(bearingAPosMm = a))
                                }
                            }
                        )

                        if (input.supportType.requiresTwoBearings) {
                            CompactMetricInputRow(
                                label = "B Yatak Konumu",
                                value = bearingBText,
                                unit = "mm",
                                testTag = "input_p46_drawing_bearing_b",
                                onValueChange = { txt ->
                                    bearingBText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { b ->
                                        onUpdateInput(input.copy(bearingBPosMm = b))
                                    }
                                }
                            )
                        } else {
                            Text(
                                text = "Konsol modunda yalnızca A ankastre mesnedi kullanılır.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        )

        // 4. Geometri Özeti
        KaplanMetallicCard(
            accentColor = if (validation.isValid) Color(0xFFD4D8DF) else KaplanErrorRed,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_geometry_summary")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Geometri Özeti", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                ResponsiveTwoColumnPair(
                    first = { colMod ->
                        Column(
                            modifier = colMod
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF08090C))
                                .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(9.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Toplam Uzunluk (L) :", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                                Text(
                                    text = "${p46FmtClean(totalLength)} mm",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("text_p46_summary_total_length")
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Maks. Çap :", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                                Text(
                                    text = "${p46FmtClean(maxDia)} mm",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("text_p46_summary_max_dia")
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Min. Çap :", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                                Text(
                                    text = "${p46FmtClean(minDia)} mm",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("text_p46_summary_min_dia")
                                )
                            }
                        }
                    },
                    second = { colMod ->
                        val boxColor = if (validation.isValid) KaplanSuccessGreen else KaplanErrorRed
                        Row(
                            modifier = colMod
                                .defaultMinSize(minHeight = 68.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(boxColor.copy(alpha = 0.14f))
                                .border(1.2.dp, boxColor, RoundedCornerShape(9.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("text_p46_geometry_status"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (validation.isValid) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = boxColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (validation.isValid) "Geometri geçerli." else validation.errors.first(),
                                color = if (validation.isValid) KaplanSuccessGreen else Color(0xFFFCA5A5),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 16.sp
                            )
                        }
                    }
                )

                if (isCalculationStale || !validation.isValid) {
                    KaplanOrangeActionButton(
                        text = "Geometriyi Uygula ve Yeniden Hesapla",
                        icon = Icons.Default.CheckCircle,
                        enabled = validation.isValid,
                        onClick = onApplyAndCalculate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_p46_apply_recalculate")
                    )
                }
            }
        }
    }

    if (showAddOrEditDialog) {
        val editingItem = editingExistingIndex?.let { input.sections.getOrNull(it) }
        SectionEditDialog(
            initialSection = editingItem,
            sectionNumber = (editingExistingIndex ?: input.sections.size) + 1,
            onDismiss = { showAddOrEditDialog = false },
            onConfirm = { newSection ->
                val list = input.sections.toMutableList()
                val editIdx = editingExistingIndex
                if (editIdx != null && editIdx in list.indices) {
                    list[editIdx] = newSection
                    selectedSectionIndex = editIdx
                } else {
                    list.add(newSection)
                    selectedSectionIndex = list.lastIndex
                }
                val updatedTotal = list.sumOf { it.lengthMm }
                onUpdateInput(
                    input.copy(
                        isStepped = true,
                        sections = list,
                        bearingBPosMm = if (input.bearingBPosMm == totalLength || input.bearingBPosMm > updatedTotal) updatedTotal else input.bearingBPosMm,
                        diskPositionMm = input.diskPositionMm.coerceAtMost(updatedTotal)
                    )
                )
                showAddOrEditDialog = false
            }
        )
    }
}

@Composable
private fun SectionActionChip(
    text: String,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    enabled: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) containerColor else Color(0xFF1C1F26),
        border = BorderStroke(1.dp, if (enabled) borderColor else Color(0xFF2D3139)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CompactMetricInputRow(
    label: String,
    value: String,
    unit: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.9f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            modifier = Modifier
                .weight(1.1f)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0B0C0F))
                .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(unit, color = Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionEditDialog(
    initialSection: CriticalShaftSection?,
    sectionNumber: Int,
    onDismiss: () -> Unit,
    onConfirm: (CriticalShaftSection) -> Unit
) {
    var diaText by remember(initialSection) {
        mutableStateOf(initialSection?.let { p46FmtClean(it.diameterMm) } ?: "35")
    }
    var lenText by remember(initialSection) {
        mutableStateOf(initialSection?.let { p46FmtClean(it.lengthMm) } ?: "150")
    }
    var descText by remember(initialSection) {
        mutableStateOf(initialSection?.description ?: "Ek kademe ($sectionNumber)")
    }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initialSection == null) "Yeni Mil Bölümü Ekle" else "Bölüm $sectionNumber Düzenle",
                    color = KaplanOrangePrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = diaText,
                    onValueChange = { diaText = it; localError = null },
                    label = { Text("Bölüm Çapı d (mm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = kaplanOutlinedFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_input_section_dia")
                )
                OutlinedTextField(
                    value = lenText,
                    onValueChange = { lenText = it; localError = null },
                    label = { Text("Bölüm Uzunluğu L (mm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = kaplanOutlinedFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_input_section_len")
                )
                OutlinedTextField(
                    value = descText,
                    onValueChange = { descText = it },
                    label = { Text("Açıklama") },
                    singleLine = true,
                    colors = kaplanOutlinedFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_input_section_desc")
                )
                if (localError != null) {
                    Text(localError!!, color = KaplanErrorRed, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("İptal", color = Color(0xFFD4D8DF))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val d = diaText.replace(',', '.').toDoubleOrNull()
                            val l = lenText.replace(',', '.').toDoubleOrNull()
                            if (d == null || d <= 0.0) {
                                localError = "Çap sıfırdan büyük olmalıdır."
                            } else if (l == null || l <= 0.0) {
                                localError = "Uzunluk sıfırdan büyük olmalıdır."
                            } else {
                                onConfirm(
                                    CriticalShaftSection(
                                        id = initialSection?.id ?: "sec_${System.currentTimeMillis()}",
                                        diameterMm = d,
                                        lengthMm = l,
                                        description = descText.trim().ifBlank { "Bölüm $sectionNumber" }
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF080B10)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("dialog_btn_confirm_section")
                    ) {
                        Text("Kaydet", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

internal fun p46Fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
internal fun p46Fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
internal fun p46Fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
internal fun p46Fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
internal fun p46FmtClean(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
