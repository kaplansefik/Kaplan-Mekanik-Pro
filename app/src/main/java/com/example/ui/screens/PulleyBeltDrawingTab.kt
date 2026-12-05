package com.example.ui.screens

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.BeltCategory
import com.example.domain.drawing.PulleyBeltDrawingGenerator
import com.example.domain.drawing.PulleyBeltDrawingParams
import com.example.domain.visualization3d.CameraPreset
import com.example.domain.visualization3d.Scene3DRenderer
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardAccentSecondary
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanDashboardTitle
import com.example.ui.theme.KaplanOrangePrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PulleyBeltDrawingTab(
    params: PulleyBeltDrawingParams,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    // 0: 2D Parametrik Teknik Çizim, 1: 3D İnteraktif Model
    var viewMode by remember { mutableIntStateOf(0) }

    // 2D Zoom & Pan
    var zoom2D by remember { mutableFloatStateOf(1f) }
    var pan2D by remember { mutableStateOf(Offset.Zero) }
    val transformState2D = rememberTransformableState { zoomChange, offsetChange, _ ->
        zoom2D = (zoom2D * zoomChange).coerceIn(0.6f, 4.5f)
        pan2D += offsetChange
    }

    // 3D Orbit Camera & Explode State
    var yaw3D by remember { mutableFloatStateOf(-32f) }
    var pitch3D by remember { mutableFloatStateOf(22f) }
    var zoom3D by remember { mutableFloatStateOf(1.05f) }
    var explodeFactor by remember { mutableFloatStateOf(0f) }
    var highlightedPartId by remember { mutableStateOf<String?>(null) }

    val drawingBitmap = remember(params) {
        PulleyBeltDrawingGenerator.createTechnicalDrawingBitmap(params)
    }

    val meshParts = remember(params) {
        PulleyBeltDrawingGenerator.buildPulleyBelt3DParts(params)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // View mode switcher (2D CAD vs 3D Model)
        ResponsiveTwoColumnPair(
            first = { mod ->
                FilterChip(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    label = { Text("2D Teknik Çizim", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = KaplanDashboardAccentPrimary,
                        selectedLeadingIconColor = KaplanDashboardAccentPrimary,
                        containerColor = KaplanDashboardCard,
                        labelColor = KaplanDashboardSubtitle
                    ),
                    modifier = mod.defaultMinSize(minHeight = 48.dp).testTag("btn_pulley_mode_2d")
                )
            },
            second = { mod ->
                FilterChip(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    label = { Text("3D Parametrik Model", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KaplanDashboardAccentSecondary.copy(alpha = 0.24f),
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = KaplanDashboardAccentPrimary,
                        containerColor = KaplanDashboardCard,
                        labelColor = KaplanDashboardSubtitle
                    ),
                    modifier = mod.defaultMinSize(minHeight = 48.dp).testTag("btn_pulley_mode_3d")
                )
            }
        )

        // Toolbar for Zoom / Reset / Presets
        KaplanMetallicCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val scalePercent = if (viewMode == 0) (zoom2D * 100).toInt() else (zoom3D * 100).toInt()
                Text(
                    text = if (viewMode == 0) "2D Ölçek: %$scalePercent" else "3D Yakınlaştırma: %$scalePercent",
                    color = KaplanDashboardAccentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = {
                            if (viewMode == 0) zoom2D = (zoom2D + 0.25f).coerceAtMost(4.5f)
                            else zoom3D = (zoom3D + 0.2f).coerceAtMost(3.5f)
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_pulley_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Yakınlaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            if (viewMode == 0) zoom2D = (zoom2D - 0.25f).coerceAtLeast(0.6f)
                            else zoom3D = (zoom3D - 0.2f).coerceAtLeast(0.45f)
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_pulley_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Uzaklaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            if (viewMode == 0) {
                                zoom2D = 1f
                                pan2D = Offset.Zero
                            } else {
                                yaw3D = -32f
                                pitch3D = 22f
                                zoom3D = 1.05f
                                explodeFactor = 0f
                                highlightedPartId = null
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_pulley_zoom_reset")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Görünümü Sıfırla", tint = KaplanDashboardAccentPrimary)
                    }
                }
            }
        }

        // Viewport (2D Blueprint or 3D Interactive Mesh)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF060709)),
            border = BorderStroke(1.2.dp, KaplanDashboardAccentSecondary),
            modifier = Modifier
                .fillMaxWidth()
                .height(layoutInfo.viewportHeight)
                .clip(RoundedCornerShape(14.dp))
                .testTag("pulley_drawing_viewport")
        ) {
            if (viewMode == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(state = transformState2D),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = drawingBitmap.asImageBitmap(),
                        contentDescription = "Parametrik 2D Kasnak ve Kayış Teknik Çizimi",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom2D,
                                scaleY = zoom2D,
                                translationX = pan2D.x,
                                translationY = pan2D.y
                            )
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                yaw3D = (yaw3D + dragAmount.x * 0.45f) % 360f
                                pitch3D = (pitch3D + dragAmount.y * 0.45f).coerceIn(-89f, 89f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        Scene3DRenderer.renderScene(
                            canvas = nativeCanvas,
                            width = size.width,
                            height = size.height,
                            parts = meshParts,
                            cameraYawDeg = yaw3D,
                            cameraPitchDeg = pitch3D,
                            zoomFactor = zoom3D,
                            isPerspective = true,
                            explodeFactor = explodeFactor,
                            highlightedPartId = highlightedPartId,
                            drawAssemblyLines = explodeFactor > 0.05f
                        )
                        val infoPaint = Paint().apply {
                            color = android.graphics.Color.rgb(148, 163, 184)
                            textSize = 26f
                            isAntiAlias = true
                        }
                        nativeCanvas.drawText(
                            "3D Döndürme: Parmağınızla sürükleyin (${params.layout.label})",
                            22f,
                            size.height - 20f,
                            infoPaint
                        )
                    }
                }
            }
        }

        if (viewMode == 1) {
            // 3D Controls: Presets + Explode + Part highlights
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CameraPreset.values().forEach { preset ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            yaw3D = preset.yawDeg
                            pitch3D = preset.pitchDeg
                        },
                        label = { Text(preset.label, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = KaplanDashboardCard,
                            labelColor = Color.White
                        )
                    )
                }
            }

            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Patlatılmış Montaj Görünümü", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("%${(explodeFactor * 100).toInt()}", color = KaplanDashboardAccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = explodeFactor,
                        onValueChange = { explodeFactor = it },
                        colors = SliderDefaults.colors(
                            thumbColor = KaplanDashboardAccentPrimary,
                            activeTrackColor = KaplanDashboardAccentSecondary
                        )
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        meshParts.forEach { part ->
                            val selected = highlightedPartId == part.id
                            FilterChip(
                                selected = selected,
                                onClick = { highlightedPartId = if (selected) null else part.id },
                                label = { Text(part.id.replace("_", " ").uppercase(), fontSize = 10.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KaplanDashboardAccentPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = KaplanDashboardAccentPrimary,
                                    containerColor = KaplanDashboardCard,
                                    labelColor = KaplanDashboardSubtitle
                                )
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "İpucu: Çizimi iki parmakla yakınlaştırıp sürükleyebilirsiniz. Değerler diğer sekmelerden otomatik güncellenir.",
                color = KaplanDashboardSubtitle,
                fontSize = 11.5.sp
            )
        }

        // Export Actions (PNG & PDF)
        ResponsiveTwoColumnPair(
            horizontalSpacing = 10.dp,
            first = { mod ->
                Button(
                    onClick = {
                        val file = PulleyBeltDrawingGenerator.saveAndSharePng(context, params)
                        if (file != null) {
                            Toast.makeText(context, "PNG Teknik Çizimi Hazırlandı", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "PNG dosyası oluşturulamadı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF23262E)),
                    border = BorderStroke(1.dp, KaplanDashboardAccentSecondary.copy(alpha = 0.78f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = mod.defaultMinSize(minHeight = 48.dp).testTag("btn_pulley_export_png")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PNG Dışa Aktar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            },
            second = { mod ->
                KaplanOrangeActionButton(
                    text = "PDF Raporu",
                    onClick = {
                        val file = PulleyBeltDrawingGenerator.generateTechnicalDrawingPdf(context, params)
                        if (file != null) {
                            Toast.makeText(context, "Teknik Çizim PDF Raporu Hazırlandı", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "PDF raporu oluşturulamadı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    icon = Icons.Default.PictureAsPdf,
                    modifier = mod.testTag("btn_pulley_export_pdf")
                )
            }
        )

        // Live Synchronized Parameter Card
        KaplanMetallicCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Canlı Senkronize Teknik Çizim Ölçüleri",
                    color = KaplanDashboardTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                PulleySpecRow("Kayış Düzeni", params.layout.label)
                PulleySpecRow("Kayış Profili", params.profile.displayName)
                PulleySpecRow("Sürücü Kasnak Çapı (D1)", "${String.format("%.1f", params.driverDiameterMm)} mm (${String.format("%.0f", params.inputRpm)} d/dk)")
                PulleySpecRow("Sürülen Kasnak Çapı (D2)", "${String.format("%.1f", params.drivenDiameterMm)} mm (${String.format("%.0f", params.outputRpm)} d/dk)")
                PulleySpecRow("Mil Merkez Mesafesi (C)", "${String.format("%.1f", params.centerDistanceMm)} mm")
                PulleySpecRow(
                    "Kayış Uzunluğu (Teorik / Std)",
                    "${String.format("%.1f", params.theoreticalLengthMm)} mm / ${params.standardLengthMm?.let { "$it mm" } ?: "-"}"
                )
                PulleySpecRow(
                    "Kanal / Diş Yapısı",
                    when (params.profile.category) {
                        BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V -> "${params.beltCountOrRibs} Kanal (Oluk ${params.profile.grooveAngleDeg.toInt()}°)"
                        BeltCategory.POLY_V -> "${params.beltCountOrRibs} Yiv (${params.beltWidthMm} mm)"
                        BeltCategory.SYNCHRONOUS -> "Diş Adımı ${params.profile.toothPitchMm} mm (${params.profile.syncFamily?.label})"
                        BeltCategory.FLAT -> "Bombeli Düz Kasnak (${params.beltWidthMm.toInt()} mm)"
                    }
                )
                PulleySpecRow("Katalog Kaynağı", "${params.profile.manufacturer} • ${params.profile.updateDate}")
            }
        }
    }
}

@Composable
private fun PulleySpecRow(label: String, value: String) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    if ((layoutInfo.isNarrowPhone && layoutInfo.isLargeFont) || layoutInfo.fontScale >= 1.35f) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
        ) {
            Text(label, color = KaplanDashboardSubtitle, fontSize = 12.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = KaplanDashboardSubtitle,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    }
}
