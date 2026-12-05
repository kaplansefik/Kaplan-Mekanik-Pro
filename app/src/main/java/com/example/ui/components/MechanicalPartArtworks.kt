package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KaplanOrangePrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val steelLight = Color(0xFFF3F4F6)
private val steelMid = Color(0xFFA1A7B3)
private val steelDark = Color(0xFF3C414D)
private val steelDeep = Color(0xFF181A20)

@Composable
fun MechanicalToolPartThumbnail(
    moduleKey: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val frameShape = RoundedCornerShape(12.dp)
    val frameBorder = if (highlighted) {
        kaplanOrangeAccentBorderBrush(0.9f)
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF7D8594).copy(alpha = 0.72f),
                Color(0xFF22252C),
                Color(0xFFA1A7B3).copy(alpha = 0.55f)
            )
        )
    }

    Box(
        modifier = modifier
            .width(72.dp)
            .height(44.dp)
            .clip(frameShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF17191F),
                        Color(0xFF0A0B0E),
                        Color(0xFF121419)
                    )
                )
            )
            .border(1.dp, frameBorder, frameShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (moduleKey) {
                "mechanics", "shaft" -> drawSteppedShaft()
                "gear", "gear_catalog" -> {
                    drawSpurGear(
                        cx = size.width * 0.36f,
                        cy = size.height * 0.56f,
                        radius = size.minDimension * 0.34f,
                        teeth = 10,
                        accent = if (highlighted) KaplanOrangePrimary else steelLight
                    )
                    drawSpurGear(
                        cx = size.width * 0.68f,
                        cy = size.height * 0.44f,
                        radius = size.minDimension * 0.42f,
                        teeth = 13,
                        accent = if (moduleKey == "gear_catalog") Color(0xFFD4D8DF) else if (highlighted) KaplanOrangePrimary else steelLight
                    )
                }
                "reducer" -> drawReducerGearbox()
                "bearing" -> drawBallBearing()
                "bearing_catalog" -> drawCatalogBearing()
                "keyway" -> drawKeyway()
                "seal_catalog" -> drawOilSeal()
                "pulley_belt" -> drawPulleyAndBelt()
                "spring" -> drawCompressionSpring()
                "coupling" -> drawShaftCoupling()
                "tolerance" -> drawToleranceFit()
                "gdt" -> drawGdtBlueprint()
                else -> drawSpurGear(cx = size.width * 0.5f, cy = size.height * 0.5f, radius = size.minDimension * 0.42f, teeth = 10, accent = steelLight)
            }
        }
    }
}

private fun DrawScope.drawSteppedShaft() {
    rotate(degrees = -14f, pivot = center) {
        val steelVert = Brush.verticalGradient(
            colors = listOf(steelDark, steelLight, steelMid, steelDeep)
        )
        // Left journal
        drawRoundRect(
            brush = steelVert,
            topLeft = Offset(size.width * 0.08f, size.height * 0.34f),
            size = Size(size.width * 0.24f, size.height * 0.32f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Center main shoulder
        drawRoundRect(
            brush = steelVert,
            topLeft = Offset(size.width * 0.30f, size.height * 0.22f),
            size = Size(size.width * 0.42f, size.height * 0.56f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Right journal
        drawRoundRect(
            brush = steelVert,
            topLeft = Offset(size.width * 0.70f, size.height * 0.32f),
            size = Size(size.width * 0.22f, size.height * 0.36f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Keyway groove
        drawRoundRect(
            color = Color(0xFF0B0C0F),
            topLeft = Offset(size.width * 0.38f, size.height * 0.38f),
            size = Size(size.width * 0.24f, size.height * 0.14f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = Color(0xFFD4D8DF).copy(alpha = 0.7f),
            topLeft = Offset(size.width * 0.38f, size.height * 0.38f),
            size = Size(size.width * 0.24f, size.height * 0.14f),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(width = 1.1f)
        )
    }
}

private fun DrawScope.drawSpurGear(
    cx: Float,
    cy: Float,
    radius: Float,
    teeth: Int,
    accent: Color
) {
    val outerR = radius
    val rootR = radius * 0.78f
    val path = Path()
    for (i in 0 until teeth) {
        val baseAngle = (2.0 * PI * i) / teeth
        val step = (2.0 * PI) / teeth
        val a0 = baseAngle
        val a1 = baseAngle + step * 0.18
        val a2 = baseAngle + step * 0.36
        val a3 = baseAngle + step * 0.56
        val a4 = baseAngle + step * 0.74
        val p0 = Offset(cx + (rootR * cos(a0)).toFloat(), cy + (rootR * sin(a0)).toFloat())
        val p1 = Offset(cx + (outerR * cos(a1)).toFloat(), cy + (outerR * sin(a1)).toFloat())
        val p2 = Offset(cx + (outerR * cos(a2)).toFloat(), cy + (outerR * sin(a2)).toFloat())
        val p3 = Offset(cx + (rootR * cos(a3)).toFloat(), cy + (rootR * sin(a3)).toFloat())
        val p4 = Offset(cx + (rootR * cos(a4)).toFloat(), cy + (rootR * sin(a4)).toFloat())
        if (i == 0) path.moveTo(p0.x, p0.y) else path.lineTo(p0.x, p0.y)
        path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
        path.lineTo(p3.x, p3.y)
        path.lineTo(p4.x, p4.y)
    }
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(steelLight, steelMid, steelDark),
            start = Offset(cx - outerR, cy - outerR),
            end = Offset(cx + outerR, cy + outerR)
        )
    )
    drawPath(path = path, color = accent.copy(alpha = 0.65f), style = Stroke(width = 1.2f))
    // Inner recessed web
    drawCircle(
        color = Color(0xFF181A20),
        radius = rootR * 0.68f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.linearGradient(listOf(steelLight, steelDark)),
        radius = rootR * 0.44f,
        center = Offset(cx, cy)
    )
    // Bore + keyway notch
    drawCircle(
        color = Color(0xFF07080A),
        radius = rootR * 0.25f,
        center = Offset(cx, cy)
    )
    drawRect(
        color = Color(0xFF07080A),
        topLeft = Offset(cx - rootR * 0.08f, cy - rootR * 0.34f),
        size = Size(rootR * 0.16f, rootR * 0.14f)
    )
}

private fun DrawScope.drawReducerGearbox() {
    // Dark gunmetal cast iron housing with neon orange flange accents
    val housingBrush = Brush.verticalGradient(
        listOf(Color(0xFF525866), Color(0xFF3C414D), Color(0xFF23262E), Color(0xFF111317))
    )
    drawRoundRect(
        brush = housingBrush,
        topLeft = Offset(size.width * 0.16f, size.height * 0.15f),
        size = Size(size.width * 0.68f, size.height * 0.70f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = KaplanOrangePrimary.copy(alpha = 0.85f),
        topLeft = Offset(size.width * 0.16f, size.height * 0.15f),
        size = Size(size.width * 0.68f, size.height * 0.70f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 1.2f)
    )
    // Flange ribs
    drawRect(
        color = Color(0xFF2D3139),
        topLeft = Offset(size.width * 0.32f, size.height * 0.15f),
        size = Size(size.width * 0.08f, size.height * 0.70f)
    )
    drawRect(
        color = Color(0xFF2D3139),
        topLeft = Offset(size.width * 0.58f, size.height * 0.15f),
        size = Size(size.width * 0.08f, size.height * 0.70f)
    )
    // Input / Output shafts
    drawRect(
        brush = Brush.verticalGradient(listOf(steelLight, steelDark, steelMid)),
        topLeft = Offset(size.width * 0.05f, size.height * 0.38f),
        size = Size(size.width * 0.12f, size.height * 0.24f)
    )
    drawRect(
        brush = Brush.verticalGradient(listOf(steelLight, steelDark, steelMid)),
        topLeft = Offset(size.width * 0.83f, size.height * 0.34f),
        size = Size(size.width * 0.12f, size.height * 0.32f)
    )
    // Round bearing cap on front
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF4B515E), Color(0xFF181A20))),
        radius = size.minDimension * 0.24f,
        center = Offset(size.width * 0.50f, size.height * 0.50f)
    )
    drawCircle(
        color = Color(0xFFD4D8DF),
        radius = size.minDimension * 0.24f,
        center = Offset(size.width * 0.50f, size.height * 0.50f),
        style = Stroke(width = 1.2f)
    )
}

private fun DrawScope.drawKeyway() {
    rotate(degrees = -18f, pivot = center) {
        val steelVert = Brush.verticalGradient(
            listOf(steelLight, Color(0xFFD4D8DF), steelDark, steelDeep)
        )
        // Rectangular parallel key (DIN 6885)
        drawRoundRect(
            brush = steelVert,
            topLeft = Offset(size.width * 0.15f, size.height * 0.32f),
            size = Size(size.width * 0.70f, size.height * 0.36f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.8f),
            topLeft = Offset(size.width * 0.15f, size.height * 0.32f),
            size = Size(size.width * 0.70f, size.height * 0.36f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.3f)
        )
        // Chamfer highlights
        drawLine(
            color = Color.White,
            start = Offset(size.width * 0.18f, size.height * 0.35f),
            end = Offset(size.width * 0.82f, size.height * 0.35f),
            strokeWidth = 1.2f
        )
    }
}

private fun DrawScope.drawCompressionSpring() {
    val coilCount = 5
    val left = size.width * 0.22f
    val right = size.width * 0.78f
    val top = size.height * 0.14f
    val bottom = size.height * 0.86f
    val step = (bottom - top) / coilCount

    val path = Path()
    path.moveTo((left + right) / 2f, top)
    for (i in 0 until coilCount) {
        val y1 = top + i * step + step * 0.25f
        val y2 = top + i * step + step * 0.75f
        path.lineTo(left, y1)
        path.lineTo(right, y2)
    }
    path.lineTo((left + right) / 2f, bottom)

    drawPath(
        path = path,
        brush = Brush.linearGradient(listOf(steelLight, Color(0xFF7D8594), steelLight)),
        style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawShaftCoupling() {
    // Two interlocking flanged hubs
    val steelGrad = Brush.verticalGradient(listOf(steelLight, steelMid, steelDark))
    // Left hub
    drawRoundRect(
        brush = steelGrad,
        topLeft = Offset(size.width * 0.12f, size.height * 0.22f),
        size = Size(size.width * 0.36f, size.height * 0.56f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // Right hub
    drawRoundRect(
        brush = steelGrad,
        topLeft = Offset(size.width * 0.52f, size.height * 0.22f),
        size = Size(size.width * 0.36f, size.height * 0.56f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // Elastic spider insert (orange polyurethane)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFA020), Color(0xFFD95000))),
        topLeft = Offset(size.width * 0.44f, size.height * 0.26f),
        size = Size(size.width * 0.12f, size.height * 0.48f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Bolts
    drawCircle(color = Color(0xFF181A20), radius = 2.4f, center = Offset(size.width * 0.24f, size.height * 0.35f))
    drawCircle(color = Color(0xFF181A20), radius = 2.4f, center = Offset(size.width * 0.24f, size.height * 0.65f))
    drawCircle(color = Color(0xFF181A20), radius = 2.4f, center = Offset(size.width * 0.76f, size.height * 0.35f))
    drawCircle(color = Color(0xFF181A20), radius = 2.4f, center = Offset(size.width * 0.76f, size.height * 0.65f))
}

private fun DrawScope.drawBallBearing() {
    val outerR = size.minDimension * 0.44f
    val innerR = size.minDimension * 0.23f
    val pitchR = (outerR + innerR) * 0.5f
    val ballR = (outerR - innerR) * 0.31f

    // Outer race
    drawCircle(
        brush = Brush.linearGradient(listOf(steelLight, steelMid, steelDark)),
        radius = outerR,
        center = center
    )
    // Ball track trough
    drawCircle(
        color = Color(0xFF0B0C0F),
        radius = outerR * 0.84f,
        center = center
    )
    // 7 spherical balls
    val balls = 7
    for (i in 0 until balls) {
        val angle = (2.0 * PI * i) / balls
        val bx = center.x + (pitchR * cos(angle)).toFloat()
        val by = center.y + (pitchR * sin(angle)).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, steelMid, steelDeep),
                center = Offset(bx - ballR * 0.3f, by - ballR * 0.3f),
                radius = ballR * 1.4f
            ),
            radius = ballR,
            center = Offset(bx, by)
        )
    }
    // Inner race & bore
    drawCircle(
        brush = Brush.linearGradient(listOf(steelLight, steelMid, steelDark)),
        radius = innerR,
        center = center
    )
    drawCircle(
        color = Color(0xFF07080A),
        radius = innerR * 0.62f,
        center = center
    )
}

private fun DrawScope.drawCatalogBearing() {
    // Side-angled roller bearing + spec caliper lines
    val leftCX = size.width * 0.38f
    val outerR = size.minDimension * 0.40f
    drawCircle(
        brush = Brush.linearGradient(listOf(steelLight, steelDark)),
        radius = outerR,
        center = Offset(leftCX, center.y),
        style = Stroke(width = 6f)
    )
    drawCircle(
        brush = Brush.linearGradient(listOf(steelMid, steelLight)),
        radius = outerR * 0.54f,
        center = Offset(leftCX, center.y),
        style = Stroke(width = 4.5f)
    )
    // Roller elements
    for (i in 0 until 6) {
        val a = (2.0 * PI * i) / 6.0
        val rx = leftCX + (outerR * 0.77f * cos(a)).toFloat()
        val ry = center.y + (outerR * 0.77f * sin(a)).toFloat()
        drawCircle(color = steelLight, radius = 2.6f, center = Offset(rx, ry))
    }
    // Spec lines on right (6-brand catalog reference)
    val startX = size.width * 0.62f
    listOf(0.28f, 0.44f, 0.60f, 0.76f).forEachIndexed { i, yf ->
        drawLine(
            color = if (i == 0) KaplanOrangePrimary else steelMid.copy(alpha = 0.78f),
            start = Offset(startX, size.height * yf),
            end = Offset(size.width * (0.90f - (i % 2) * 0.08f), size.height * yf),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawOilSeal() {
    val outerR = size.minDimension * 0.43f
    // Metallic outer shell
    drawCircle(
        brush = Brush.linearGradient(listOf(steelLight, steelMid, steelDark)),
        radius = outerR,
        center = center
    )
    // Elastomer nitrile black ring
    drawCircle(
        color = Color(0xFF14161B),
        radius = outerR * 0.82f,
        center = center
    )
    // Garter spring highlight ring
    drawCircle(
        color = KaplanOrangePrimary.copy(alpha = 0.8f),
        radius = outerR * 0.64f,
        center = center,
        style = Stroke(width = 2.0f)
    )
    // Inner sealing lip
    drawCircle(
        color = Color(0xFF4B515E),
        radius = outerR * 0.52f,
        center = center,
        style = Stroke(width = 2.2f)
    )
    drawCircle(
        color = Color(0xFF07080A),
        radius = outerR * 0.42f,
        center = center
    )
}

private fun DrawScope.drawPulleyAndBelt() {
    val leftC = Offset(size.width * 0.27f, size.height * 0.56f)
    val rightC = Offset(size.width * 0.72f, size.height * 0.44f)
    val r1 = size.minDimension * 0.26f
    val r2 = size.minDimension * 0.34f

    // Belt wrap
    val beltPath = Path().apply {
        moveTo(leftC.x, leftC.y - r1)
        lineTo(rightC.x, rightC.y - r2)
        lineTo(rightC.x, rightC.y + r2)
        lineTo(leftC.x, leftC.y + r1)
        close()
    }
    drawPath(
        path = beltPath,
        color = Color(0xFF181A20).copy(alpha = 0.9f)
    )
    drawLine(
        color = steelLight,
        start = Offset(leftC.x, leftC.y - r1),
        end = Offset(rightC.x, rightC.y - r2),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = steelMid,
        start = Offset(leftC.x, leftC.y + r1),
        end = Offset(rightC.x, rightC.y + r2),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    // Pulleys
    listOf(leftC to r1, rightC to r2).forEach { (c, r) ->
        drawCircle(
            brush = Brush.linearGradient(listOf(steelLight, steelDark)),
            radius = r,
            center = c
        )
        drawCircle(color = Color(0xFF0B0C0F), radius = r * 0.64f, center = c)
        drawCircle(color = steelMid, radius = r * 0.24f, center = c)
    }
}

private fun DrawScope.drawToleranceFit() {
    // Outer precision housing cylinder (H7)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(steelLight, steelMid, steelDark)),
        topLeft = Offset(size.width * 0.18f, size.height * 0.18f),
        size = Size(size.width * 0.36f, size.height * 0.64f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Inner clearance bore
    drawRoundRect(
        color = Color(0xFF0B0C0F),
        topLeft = Offset(size.width * 0.22f, size.height * 0.31f),
        size = Size(size.width * 0.32f, size.height * 0.38f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Fitted g6 precision shaft sliding inside
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(steelDark, steelLight, steelMid)),
        topLeft = Offset(size.width * 0.38f, size.height * 0.35f),
        size = Size(size.width * 0.46f, size.height * 0.30f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Tolerance callout ticks
    drawLine(
        color = Color(0xFFD4D8DF),
        start = Offset(size.width * 0.56f, size.height * 0.14f),
        end = Offset(size.width * 0.56f, size.height * 0.34f),
        strokeWidth = 1.6f
    )
    drawLine(
        color = KaplanOrangePrimary,
        start = Offset(size.width * 0.56f, size.height * 0.66f),
        end = Offset(size.width * 0.56f, size.height * 0.86f),
        strokeWidth = 1.6f
    )
}

private fun DrawScope.drawGdtBlueprint() {
    // Dark industrial CAD plate
    drawRoundRect(
        color = Color(0xFF101216),
        topLeft = Offset(size.width * 0.10f, size.height * 0.14f),
        size = Size(size.width * 0.80f, size.height * 0.72f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = KaplanOrangePrimary.copy(alpha = 0.72f),
        topLeft = Offset(size.width * 0.10f, size.height * 0.14f),
        size = Size(size.width * 0.80f, size.height * 0.72f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.2f)
    )
    // Concentricity / position target symbol
    val targetC = Offset(size.width * 0.34f, size.height * 0.50f)
    val tr = size.minDimension * 0.18f
    drawCircle(color = KaplanOrangePrimary, radius = tr, center = targetC, style = Stroke(width = 1.5f))
    drawLine(color = Color(0xFFD4D8DF), start = Offset(targetC.x - tr * 1.4f, targetC.y), end = Offset(targetC.x + tr * 1.4f, targetC.y), strokeWidth = 1.4f)
    drawLine(color = Color(0xFFD4D8DF), start = Offset(targetC.x, targetC.y - tr * 1.4f), end = Offset(targetC.x, targetC.y + tr * 1.4f), strokeWidth = 1.4f)
    // Feature control frame boxes on right
    drawRect(
        color = steelLight.copy(alpha = 0.9f),
        topLeft = Offset(size.width * 0.54f, size.height * 0.38f),
        size = Size(size.width * 0.30f, size.height * 0.24f),
        style = Stroke(width = 1.4f)
    )
    drawLine(
        color = KaplanOrangePrimary,
        start = Offset(size.width * 0.69f, size.height * 0.38f),
        end = Offset(size.width * 0.69f, size.height * 0.62f),
        strokeWidth = 1.3f
    )
}
