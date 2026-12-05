package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.drawing.GearDrawingParams
import com.example.domain.visualization3d.CameraPreset
import com.example.domain.visualization3d.Gear3DModelBuilder
import com.example.domain.visualization3d.Gear3DViewMode
import com.example.domain.visualization3d.Scene3DRenderer
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Gear3DScreen(
    params: GearDrawingParams,
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    var cameraYaw by remember { mutableFloatStateOf(CameraPreset.ISOMETRIC.yawDeg) }
    var cameraPitch by remember { mutableFloatStateOf(CameraPreset.ISOMETRIC.pitchDeg) }
    var zoom by remember { mutableFloatStateOf(1.05f) }
    var isPerspective by remember { mutableStateOf(true) }
    var viewMode by remember { mutableStateOf(Gear3DViewMode.PAIR) }
    var isPlaying by remember { mutableStateOf(true) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var explodeFactor by remember { mutableFloatStateOf(0.0f) }
    var pinionAngleDeg by remember { mutableFloatStateOf(0.0f) }
    var isSaved by remember { mutableStateOf(false) }

    val transformState = rememberTransformableState { zoomChange, _, _ ->
        zoom = (zoom * zoomChange).coerceIn(0.45f, 3.8f)
    }

    LaunchedEffect(isPlaying, speedMultiplier) {
        if (!isPlaying) return@LaunchedEffect
        var lastTime = withFrameNanos { it }
        while (isPlaying) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastTime) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastTime = now
            pinionAngleDeg = (pinionAngleDeg + dtSec * 45f * speedMultiplier) % 360f
        }
    }

    val parts = remember(params, viewMode, pinionAngleDeg) {
        Gear3DModelBuilder.buildGearAssembly(
            params = params,
            viewMode = viewMode,
            pinionAngleDeg = pinionAngleDeg.toDouble()
        )
    }

    val disclaimerPill: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF111317))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Görselleştirme Modeli: Gerçek hesaplanan m=${params.moduleMm} mm, Z₁=${params.z1}, Z₂=${params.z2}, a=${String.format("%.1f", params.centerDistanceMm)} mm değerlerinden üretilmiştir (üretim CAD yerine geçmez).",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp
            )
        }
    }

    val viewportCard: @Composable (Modifier) -> Unit = { boxMod ->
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF08090C)),
            border = BorderStroke(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.55f)),
            modifier = boxMod.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = transformState)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            cameraYaw = (cameraYaw + dragAmount.x * 0.45f) % 360f
                            cameraPitch = (cameraPitch + dragAmount.y * 0.45f).coerceIn(-89f, 89f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    Scene3DRenderer.renderScene(
                        canvas = drawContext.canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        parts = parts,
                        cameraYawDeg = cameraYaw,
                        cameraPitchDeg = cameraPitch,
                        zoomFactor = zoom,
                        isPerspective = isPerspective,
                        explodeFactor = explodeFactor,
                        drawAssemblyLines = explodeFactor > 0.05f
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111317))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Oran i=${String.format("%.2f", params.gearRatio)} | θ₁=${pinionAngleDeg.toInt()}° | ${if (isPerspective) "Perspektif" else "Ortografik"}",
                        color = KaplanOrangePrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC111317)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { zoom = (zoom * 0.85f).coerceAtLeast(0.45f) },
                        modifier = Modifier.size(48.dp).testTag("btn_gear3d_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Uzaklaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = { zoom = (zoom * 1.18f).coerceAtMost(3.8f) },
                        modifier = Modifier.size(48.dp).testTag("btn_gear3d_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Yakınlaştır", tint = KaplanOrangePrimary)
                    }
                }

                if (viewMode == Gear3DViewMode.PAIR || viewMode == Gear3DViewMode.ON_SHAFT) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(KaplanWarningAmber.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "● Kavrama Temas Bölgesi",
                            color = KaplanWarningAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    val viewModeChips: @Composable () -> Unit = {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Gear3DViewMode.values()) { mode ->
                val sel = viewMode == mode
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) KaplanOrangePrimary else Color(0xFF17191F))
                        .clickable { viewMode = mode }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (sel) Color(0xFF060709) else Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    val cameraPresetsBar: @Composable () -> Unit = {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CameraPreset.values().forEach { preset ->
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1D2028))
                        .clickable {
                            cameraYaw = preset.yawDeg
                            cameraPitch = preset.pitchDeg
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(preset.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                }
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 76.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isPerspective) KaplanOrangePrimary else Color(0xFF1D2028))
                    .clickable { isPerspective = !isPerspective }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPerspective) "3D Persp." else "Orto",
                    color = if (isPerspective) Color(0xFF060709) else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
            }
        }
    }

    val controlsAndExportPanel: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Kavrama Animasyonu",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Button(
                            onClick = { isPlaying = !isPlaying },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) KaplanWarningAmber else KaplanSuccessGreen
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("btn_gear3d_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Durdur" else "Oynat",
                                tint = Color(0xFF060709),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "Duraklat" else "Oynat",
                                color = Color(0xFF060709),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Animasyon Hızı: ${String.format("%.1f", speedMultiplier)}x", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                    Slider(
                        value = speedMultiplier,
                        onValueChange = { speedMultiplier = it },
                        valueRange = 0.2f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
                    )

                    Text("Patlatılmış Görünüm (Exploded View): %${(explodeFactor * 100).toInt()}", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                    Slider(
                        value = explodeFactor,
                        onValueChange = { explodeFactor = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFD4D8DF), activeTrackColor = Color(0xFF9CA3AF))
                    )
                }
            }

            val onExportPng = {
                Scene3DRenderer.exportSnapshotPng(
                    context = context,
                    parts = parts,
                    fileNamePrefix = "Disli_3D_Z${params.z1}x${params.z2}",
                    title = "KAPLAN MEKANİK PRO – 3D Dişli Görseli",
                    subtitle = "m=${params.moduleMm} mm | Z₁=${params.z1}, Z₂=${params.z2}, a=${String.format("%.1f", params.centerDistanceMm)} mm",
                    cameraYawDeg = cameraYaw,
                    cameraPitchDeg = cameraPitch,
                    zoomFactor = zoom,
                    isPerspective = isPerspective,
                    explodeFactor = explodeFactor
                )
            }
            val onExportStl = {
                Scene3DRenderer.exportStlFile(
                    context = context,
                    parts = parts,
                    solidName = "Kaplan_Disli_m${params.moduleMm}_Z${params.z1}_${params.z2}",
                    explodeFactor = explodeFactor
                )
            }
            val onExportPdf = {
                val specs = listOf(
                    "Tip" to if (params.isHelical) "Helisel Dişli" else "Düz Dişli",
                    "Modül (m)" to "${params.moduleMm} mm",
                    "Pinyon Diş (Z₁)" to "${params.z1}",
                    "Çark Diş (Z₂)" to "${params.z2}",
                    "Çevrim Oranı (i)" to String.format("%.2f", params.gearRatio),
                    "Hatve d₁ / d₂" to "${String.format("%.1f", params.pitchDiameter1Mm)} / ${String.format("%.1f", params.pitchDiameter2Mm)} mm",
                    "Dış Çap da₁ / da₂" to "${String.format("%.1f", params.tipDiameter1Mm)} / ${String.format("%.1f", params.tipDiameter2Mm)} mm",
                    "Diş Genişliği (b)" to "${params.faceWidthMm} mm",
                    "Eksen Mesafesi (a)" to "${String.format("%.2f", params.centerDistanceMm)} mm",
                    "Helis Açısı (β)" to "${params.helixAngleDeg}°",
                    "Mil Deliği d_mil" to "${params.boreDiameter1Mm.toInt()} / ${params.boreDiameter2Mm.toInt()} mm"
                )
                Scene3DRenderer.generate3DPdfReport(
                    context = context,
                    parts = parts,
                    reportTitle = "3D DİŞLİ MODELİ TEKNİK RAPORU",
                    subtitle = "m=${params.moduleMm} mm | Z₁=${params.z1}, Z₂=${params.z2}",
                    specs = specs,
                    cameraYawDeg = cameraYaw,
                    cameraPitchDeg = cameraPitch,
                    zoomFactor = zoom,
                    isPerspective = isPerspective,
                    explodeFactor = explodeFactor
                )
            }

            if (layoutInfo.isUltraNarrowPhone || layoutInfo.isLargeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResponsiveTwoColumnPair(
                        first = { m ->
                            OutlinedButton(
                                onClick = { onExportPng() },
                                modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_png"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFF525866))
                            ) {
                                Icon(Icons.Default.Image, contentDescription = "PNG", tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PNG", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            }
                        },
                        second = { m ->
                            OutlinedButton(
                                onClick = { onExportStl() },
                                modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_stl"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, KaplanWarningAmber)
                            ) {
                                Icon(Icons.Default.ViewInAr, contentDescription = "STL", tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("STL", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            }
                        }
                    )
                    KaplanOrangeActionButton(
                        text = "PDF",
                        onClick = { onExportPdf() },
                        icon = Icons.Default.PictureAsPdf,
                        modifier = Modifier.fillMaxWidth().testTag("btn_gear3d_pdf")
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportPng() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_png"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF525866))
                    ) {
                        Icon(Icons.Default.Image, contentDescription = "PNG", tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PNG", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    }

                    OutlinedButton(
                        onClick = { onExportStl() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_stl"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KaplanWarningAmber)
                    ) {
                        Icon(Icons.Default.ViewInAr, contentDescription = "STL", tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("STL", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    }

                    KaplanOrangeActionButton(
                        text = "PDF",
                        onClick = { onExportPdf() },
                        icon = Icons.Default.PictureAsPdf,
                        modifier = Modifier.weight(1.1f).testTag("btn_gear3d_pdf")
                    )
                }
            }

            val gear3dCalc = CalculationEntity(
                title = "3D Dişli Modeli: m=${params.moduleMm}, Z=${params.z1}/${params.z2}",
                category = "Dişli 3D",
                inputSummary = "m=${params.moduleMm} mm, Z1=${params.z1}, Z2=${params.z2}, b=${params.faceWidthMm} mm, β=${params.helixAngleDeg}°",
                resultSummary = "d1=${String.format("%.1f", params.pitchDiameter1Mm)} mm, d2=${String.format("%.1f", params.pitchDiameter2Mm)} mm, a=${String.format("%.1f", params.centerDistanceMm)} mm",
                formulaUsed = "3D Parametrik Dişli Mesh + STL Export",
                calculationSteps = "Mod: ${viewMode.label}, Patlatma: %${(explodeFactor * 100).toInt()}"
            )
            val favoriteRepo = LocalFavoriteRepository.current
            val favoriteKeys by remember(favoriteRepo) {
                favoriteRepo?.favoriteUniqueKeys ?: flowOf(emptySet())
            }.collectAsState(initial = emptySet())
            val isGear3dFav = FavoriteKeyBuilder.forCalculation(
                moduleKey = "gear",
                title = gear3dCalc.title,
                inputSummary = gear3dCalc.inputSummary
            ) in favoriteKeys

            if (favoriteRepo != null) {
                ResponsiveTwoColumnPair(
                    leftWeight = 1.2f,
                    rightWeight = 0.9f,
                    first = { m ->
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    repository.save(gear3dCalc)
                                    isSaved = true
                                    Toast.makeText(context, "3D model parametreleri kaydedildi", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_save"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSaved) KaplanSuccessGreen else KaplanBorderGray)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Kaydet", tint = if (isSaved) KaplanSuccessGreen else KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSaved) "Kaydedildi" else "Parametreleri Kaydet",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 2
                            )
                        }
                    },
                    second = { m ->
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    favoriteRepo.toggleCalculationFavorite(
                                        calculation = gear3dCalc,
                                        explicitModuleKey = "gear",
                                        explicitItemType = "Dişli Hesaplama"
                                    ).onSuccess { nowFav ->
                                        Toast.makeText(
                                            context,
                                            if (nowFav) "Favorilere eklendi" else "Favorilerden çıkarıldı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, "Favori hatası: ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_favorite"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isGear3dFav) KaplanWarningAmber else KaplanBorderGray)
                        ) {
                            Icon(
                                imageVector = if (isGear3dFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isGear3dFav) "Favorilerden Çıkar" else "Favoriye Ekle",
                                tint = if (isGear3dFav) KaplanWarningAmber else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isGear3dFav) "Favoride" else "Favori",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 2
                            )
                        }
                    }
                )
            } else {
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            repository.save(gear3dCalc)
                            isSaved = true
                            Toast.makeText(context, "3D model parametreleri kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("btn_gear3d_save"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSaved) KaplanSuccessGreen else KaplanBorderGray)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Kaydet", tint = if (isSaved) KaplanSuccessGreen else KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSaved) "Kaydedildi" else "Parametreleri Kaydet",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "3D Dişli Modeli",
                subtitle = if (params.isHelical) "HELİSEL DİŞLİ ÇİFTİ (β=${params.helixAngleDeg}°)" else "DÜZ DİŞLİ ÇİFTİ (SPUR)",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            if (layoutInfo.isTwoPane) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = layoutInfo.wideContentMaxWidth)
                            .fillMaxWidth()
                            .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            disclaimerPill()
                            viewportCard(Modifier.weight(1f))
                            viewModeChips()
                            cameraPresetsBar()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            controlsAndExportPanel()
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    disclaimerPill()
                    viewportCard(Modifier.height(layoutInfo.viewportHeight))
                    viewModeChips()
                    cameraPresetsBar()
                    controlsAndExportPanel()
                }
            }
        }
    }
}
