package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.SealCatalogEntity
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanOrangePrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun sealMaterialVisualColor(material: String): Color = when {
    material.startsWith("FKM", ignoreCase = true) -> Color(0xFF78350F) // Brown Viton
    material.startsWith("VMQ", ignoreCase = true) -> Color(0xFFB91C1C) // Brick-red Silicone
    material.startsWith("PTFE", ignoreCase = true) -> Color(0xFFE5E7EB) // Crisp white PTFE
    material.startsWith("ACM", ignoreCase = true) -> Color(0xFFD97706) // Amber/orange-tinted ACM
    material.startsWith("EPDM", ignoreCase = true) -> Color(0xFF3C414D) // Charcoal EPDM
    else -> Color(0xFF1F232A) // Classic black NBR
}

/**
 * Renders a shaded 3D-style product visual of the oil seal reflecting its elastomer material,
 * outer housing construction (rubber vs metal), garter spring, and optional dust lip.
 */
@Composable
fun SealProductVisualCanvas(
    seal: SealCatalogEntity,
    modifier: Modifier = Modifier
) {
    val bodyColor = sealMaterialVisualColor(seal.material)
    val isMetalOd = seal.housingType.contains("Metal", ignoreCase = true) ||
        seal.housingType.contains("çift metal", ignoreCase = true) ||
        seal.housingType.contains("Takviyeli", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1014)),
        border = BorderStroke(1.dp, KaplanBorderGray),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ÜRÜN GÖRÜNÜMÜ (${seal.series})",
                    color = KaplanOrangePrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = seal.material,
                    color = Color(0xFFA1A7B3),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            val layoutInfo = LocalKaplanLayoutInfo.current
            val visualHeight = (layoutInfo.viewportHeight * 0.48f).coerceIn(135.dp, 210.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(visualHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF181A20), Color(0xFF07080A))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val maxR = minOf(size.width, size.height) * 0.42f
                    val ratio = (seal.innerDiameterMm / seal.outerDiameterMm).toFloat().coerceIn(0.38f, 0.78f)
                    val innerR = maxR * ratio
                    val depthPx = (seal.widthMm.toFloat() / seal.outerDiameterMm.toFloat() * maxR * 1.4f).coerceIn(10f, 24f)

                    // Subtle perspective shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(cx - maxR * 0.92f, cy + maxR * 0.68f),
                        size = Size(maxR * 1.84f, maxR * 0.34f)
                    )

                    // Back extruded cylinder wall for 3D depth
                    drawCircle(
                        color = if (isMetalOd) Color(0xFF7D8594) else bodyColor.copy(alpha = 0.78f),
                        radius = maxR,
                        center = Offset(cx + depthPx * 0.5f, cy + depthPx * 0.32f)
                    )

                    // Front outer ring face
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = if (isMetalOd) {
                                listOf(Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFFA1A7B3))
                            } else {
                                listOf(bodyColor.copy(alpha = 0.95f), bodyColor, Color(0xFF0B0C0F))
                            }
                        ),
                        radius = maxR,
                        center = Offset(cx, cy)
                    )

                    // Recessed inner face / elastomer web
                    drawCircle(
                        color = bodyColor,
                        radius = maxR * 0.87f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color(0xFF0B0C0F).copy(alpha = 0.45f),
                        radius = maxR * 0.85f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f)
                    )

                    // Garter spring groove / metallic coils hint
                    val springR = (innerR + maxR * 0.85f) * 0.48f
                    drawCircle(
                        color = Color(0xFFD4D8DF).copy(alpha = 0.75f),
                        radius = springR,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 3.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f), 0f)
                        )
                    )

                    // Secondary dust lip ring if present
                    if (seal.hasDustLip) {
                        drawCircle(
                            color = KaplanOrangePrimary.copy(alpha = 0.75f),
                            radius = innerR * 1.12f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.2f)
                        )
                    }

                    // Inner bore opening
                    drawCircle(
                        color = Color(0xFF0B0C0F),
                        radius = innerR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (seal.material == "PTFE") Color(0xFFFFFFFF) else Color(0xFFA1A7B3),
                        radius = innerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2f)
                    )

                    // Highlight arc
                    drawArc(
                        color = Color.White.copy(alpha = 0.25f),
                        startAngle = 200f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(cx - maxR * 0.94f, cy - maxR * 0.94f),
                        size = Size(maxR * 1.88f, maxR * 1.88f),
                        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                    )

                    // Overlay concise dimension label
                    val txtPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#E5E7EB")
                        textSize = 24f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "${formatClean(seal.innerDiameterMm)}×${formatClean(seal.outerDiameterMm)}×${formatClean(seal.widthMm)}",
                        cx,
                        cy + 8f,
                        txtPaint
                    )
                }
            }
        }
    }
}

/**
 * Renders a parametric CAD half cross-section drawing showing:
 * - Shaft centerline, shaft wall (d), housing bore wall (D), seal width (b)
 * - Outer rubber/metal case & L-shaped metal reinforcement insert
 * - Primary sealing lip + garter spring + optional secondary dust lip
 */
@Composable
fun SealTechnicalCrossSectionCanvas(
    seal: SealCatalogEntity,
    modifier: Modifier = Modifier
) {
    val lipColor = sealMaterialVisualColor(seal.material)
    val isMetalOd = seal.housingType.contains("Metal", ignoreCase = true) ||
        seal.housingType.contains("Takviyeli", ignoreCase = true)
    val isReinforced = seal.housingType.contains("Takviyeli", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1014)),
        border = BorderStroke(1.dp, KaplanBorderGray),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TEKNİK KESİT ÇİZİMİ (YARI KESİT CAD)",
                    color = KaplanOrangePrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (seal.hasDustLip) "Ana Dudak + Toz Dudağı" else "Tek Dudaklı Profil",
                    color = Color(0xFFA1A7B3),
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            val layoutInfo = LocalKaplanLayoutInfo.current
            val crossSectionHeight = (layoutInfo.viewportHeight * 0.56f).coerceIn(150.dp, 230.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(crossSectionHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF07080A))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val axisY = h * 0.78f
                    val shaftTopY = h * 0.62f
                    val housingBottomY = h * 0.22f
                    val sealLeftX = w * 0.34f
                    val sealRightX = w * 0.66f
                    val sealW = sealRightX - sealLeftX
                    val sealH = shaftTopY - housingBottomY

                    // Subtle CAD grid
                    val gridColor = Color(0xFF22252C).copy(alpha = 0.55f)
                    for (gx in 1..9) {
                        val x = w * gx / 10f
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    for (gy in 1..5) {
                        val y = h * gy / 6f
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }

                    // Shaft centerline (dash-dot)
                    drawLine(
                        color = Color(0xFFEF4444).copy(alpha = 0.85f),
                        start = Offset(w * 0.08f, axisY),
                        end = Offset(w * 0.92f, axisY),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 6f, 4f, 6f), 0f)
                    )

                    // Shaft body
                    drawRect(
                        color = Color(0xFF3C414D).copy(alpha = 0.55f),
                        topLeft = Offset(w * 0.14f, shaftTopY),
                        size = Size(w * 0.72f, axisY - shaftTopY)
                    )
                    drawLine(
                        color = Color(0xFFD4D8DF),
                        start = Offset(w * 0.14f, shaftTopY),
                        end = Offset(w * 0.86f, shaftTopY),
                        strokeWidth = 2.5f
                    )

                    // Housing bore wall
                    drawRect(
                        color = Color(0xFF525866).copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.20f, housingBottomY - 18f),
                        size = Size(w * 0.60f, 18f)
                    )
                    drawLine(
                        color = Color(0xFFD4D8DF),
                        start = Offset(w * 0.20f, housingBottomY),
                        end = Offset(w * 0.80f, housingBottomY),
                        strokeWidth = 2.5f
                    )

                    // Seal elastomer outer section
                    val elastomerPath = Path().apply {
                        moveTo(sealLeftX, housingBottomY)
                        lineTo(sealRightX, housingBottomY)
                        lineTo(sealRightX, housingBottomY + sealH * 0.48f)
                        lineTo(sealLeftX + sealW * 0.52f, housingBottomY + sealH * 0.58f)
                        // Primary lip tip touching shaft
                        lineTo(sealLeftX + sealW * 0.30f, shaftTopY)
                        lineTo(sealLeftX + sealW * 0.18f, shaftTopY - sealH * 0.28f)
                        if (seal.hasDustLip) {
                            // Dust lip extending towards outside (right side)
                            lineTo(sealRightX - sealW * 0.12f, shaftTopY - sealH * 0.03f)
                            lineTo(sealRightX - sealW * 0.26f, shaftTopY - sealH * 0.28f)
                        }
                        lineTo(sealLeftX, housingBottomY + sealH * 0.42f)
                        close()
                    }
                    drawPath(
                        path = elastomerPath,
                        color = if (seal.material == "PTFE") Color(0xFFE5E7EB) else lipColor.copy(alpha = 0.92f)
                    )
                    drawPath(
                        path = elastomerPath,
                        color = KaplanOrangePrimary.copy(alpha = 0.85f),
                        style = Stroke(width = 2f)
                    )

                    // Outer metal case or elastomer OD indicator
                    if (isMetalOd) {
                        drawRect(
                            color = Color(0xFFA1A7B3),
                            topLeft = Offset(sealLeftX, housingBottomY),
                            size = Size(sealW, 6f)
                        )
                        if (isReinforced) {
                            drawRect(
                                color = Color(0xFFD4D8DF),
                                topLeft = Offset(sealRightX - 7f, housingBottomY),
                                size = Size(7f, sealH * 0.52f)
                            )
                        }
                    }

                    // Internal L-shaped steel stiffening insert
                    val insertThickness = 6f
                    val insertPath = Path().apply {
                        moveTo(sealLeftX + 8f, housingBottomY + 8f)
                        lineTo(sealRightX - 8f, housingBottomY + 8f)
                        lineTo(sealRightX - 8f, housingBottomY + 8f + insertThickness)
                        lineTo(sealLeftX + 8f + insertThickness, housingBottomY + 8f + insertThickness)
                        lineTo(sealLeftX + 8f + insertThickness, housingBottomY + sealH * 0.48f)
                        lineTo(sealLeftX + 8f, housingBottomY + sealH * 0.48f)
                        close()
                    }
                    drawPath(path = insertPath, color = Color(0xFFD4D8DF))

                    // Garter spring cross-section circle
                    val springCenter = Offset(sealLeftX + sealW * 0.31f, shaftTopY - sealH * 0.22f)
                    drawCircle(
                        color = Color(0xFFE5E7EB),
                        radius = 7f,
                        center = springCenter
                    )
                    drawCircle(
                        color = Color(0xFF0B0C0F),
                        radius = 3.5f,
                        center = springCenter,
                        style = Stroke(width = 1.5f)
                    )

                    // Dimension lines: width b above housing
                    val dimBY = housingBottomY - 26f
                    drawLine(KaplanOrangePrimary, Offset(sealLeftX, housingBottomY), Offset(sealLeftX, dimBY - 4f), strokeWidth = 1.4f)
                    drawLine(KaplanOrangePrimary, Offset(sealRightX, housingBottomY), Offset(sealRightX, dimBY - 4f), strokeWidth = 1.4f)
                    drawLine(KaplanOrangePrimary, Offset(sealLeftX, dimBY), Offset(sealRightX, dimBY), strokeWidth = 1.8f)

                    // Dimension lines: d (shaft) on left, D (housing) on right
                    val dimDX = w * 0.17f
                    drawLine(Color(0xFFD4D8DF), Offset(dimDX, shaftTopY), Offset(dimDX, axisY), strokeWidth = 1.8f)
                    val dimOuterDX = w * 0.83f
                    drawLine(Color(0xFFD4D8DF), Offset(dimOuterDX, housingBottomY), Offset(dimOuterDX, axisY), strokeWidth = 1.8f)

                    val paint = Paint().apply {
                        color = android.graphics.Color.parseColor("#FF8A00")
                        textSize = 23f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                    }
                    val subPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#A1A7B3")
                        textSize = 18f
                        textAlign = Paint.Align.LEFT
                        isAntiAlias = true
                    }

                    val nc = drawContext.canvas.nativeCanvas
                    nc.drawText("b = ${formatClean(seal.widthMm)} mm", (sealLeftX + sealRightX) / 2f, dimBY - 6f, paint)
                    nc.drawText("d=${formatClean(seal.innerDiameterMm)}", dimDX - 36f, (shaftTopY + axisY) / 2f + 6f, paint)
                    nc.drawText("D=${formatClean(seal.outerDiameterMm)}", dimOuterDX + 44f, (housingBottomY + axisY) / 2f + 6f, paint)
                    nc.drawText("Mil Ekseni", w * 0.14f, axisY + 20f, subPaint)
                    nc.drawText(
                        if (isMetalOd) "Metal Gövde" else "Elastomer Gövde",
                        sealRightX + 8f,
                        housingBottomY + 18f,
                        subPaint
                    )
                }
            }
        }
    }
}

private fun formatClean(v: Double): String {
    return if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.2f", v)
}
