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
import com.example.domain.visualization3d.CameraPreset
import com.example.domain.visualization3d.Reducer3DModelBuilder
import com.example.domain.visualization3d.Reducer3DParams
import com.example.domain.visualization3d.Scene3DRenderer
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Reducer3DScreen(
    params: Reducer3DParams,
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    var cameraYaw by remember { mutableFloatStateOf(-42f) }
    var cameraPitch by remember { mutableFloatStateOf(24f) }
    var zoom by remember { mutableFloatStateOf(1.05f) }
    var isPerspective by remember { mutableStateOf(true) }
    var cutawayHousing by remember { mutableStateOf(true) }
    var showHousing by remember { mutableStateOf(true) }
    var explodeFactor by remember { mutableFloatStateOf(0.25f) }
    var isPlaying by remember { mutableStateOf(true) }
    var animAngleDeg by remember { mutableFloatStateOf(0f) }
    var selectedPartId by remember { mutableStateOf<String?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val transformState = rememberTransformableState { zoomChange, _, _ ->
        zoom = (zoom * zoomChange).coerceIn(0.45f, 3.8f)
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastTime = withFrameNanos { it }
        while (isPlaying) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastTime) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastTime = now
            animAngleDeg = (animAngleDeg + dtSec * 50f) % 3600f
        }
    }

    val parts = remember(params, animAngleDeg, showHousing, cutawayHousing) {
        Reducer3DModelBuilder.buildReducerAssembly(
            params = params,
            animAngleDeg = animAngleDeg.toDouble(),
            showHousing = showHousing,
            cutawayHousing = cutawayHousing
        )
    }

    val selectedPart = remember(parts, selectedPartId) {
        parts.firstOrNull { it.id == selectedPartId }
    }

    val disclaimerBanner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF111317))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "3D Montaj Görselleştirme Modeli: P=${params.motorPowerKw} kW, i=${String.format("%.2f", params.totalRatio)}, T_çıkış=${String.format("%.1f", params.outputTorqueNm)} N·m (İmalat CAD yerine geçmez).",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp
            )
        }
    }

    val viewportCard: @Composable (Modifier) -> Unit = { boxMod ->
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF08090C)),
            border = BorderStroke(1.2.dp, Color(0xFF3C414D)),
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
                        highlightedPartId = selectedPartId,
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
                        text = "${params.stageCount} Kademe | Patlatma: %${(explodeFactor * 100).toInt()}",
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
                        modifier = Modifier.size(48.dp).testTag("btn_reducer3d_zoom_out")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Uzaklaştır", tint = Color.White)
                    }
                    IconButton(
                        onClick = { zoom = (zoom * 1.18f).coerceAtMost(3.8f) },
                        modifier = Modifier.size(48.dp).testTag("btn_reducer3d_zoom_in")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Yakınlaştır", tint = KaplanOrangePrimary)
                    }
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
                        .background(Color(0xFF17191F))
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
                    .background(if (cutawayHousing) KaplanOrangePrimary else Color(0xFF17191F))
                    .clickable {
                        if (!showHousing) showHousing = true
                        cutawayHousing = !cutawayHousing
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (cutawayHousing) "Şeffaf" else "Katı Gövde",
                    color = if (cutawayHousing) Color(0xFF060709) else Color.White,
                    fontSize = 10.5.sp,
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Patlatılmış Montaj: %${(explodeFactor * 100).toInt()}",
                            color = KaplanOrangePrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (showHousing) Color(0xFF17191F) else KaplanWarningAmber.copy(alpha = 0.25f))
                                    .clickable { showHousing = !showHousing }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (showHousing) "Gövde Gizle" else "Gövde Göster", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isPlaying) KaplanWarningAmber else KaplanSuccessGreen)
                                    .clickable { isPlaying = !isPlaying }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("btn_reducer3d_play_pause"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Animasyon",
                                        tint = Color(0xFF060709),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(if (isPlaying) "Dur" else "Çalıştır", color = Color(0xFF060709), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Slider(
                        value = explodeFactor,
                        onValueChange = { explodeFactor = it },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Toplu Montaj" to 0f, "Yarı Patlatılmış" to 0.5f, "Tam Patlatılmış" to 1f).forEach { (label, target) ->
                            val sel = kotlin.math.abs(explodeFactor - target) < 0.05f
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) KaplanOrangePrimary else Color(0xFF17191F))
                                    .clickable { explodeFactor = target }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (sel) Color(0xFF060709) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Bileşen İnceleme (Vurgulamak için seçin)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val sel = selectedPartId == null
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) KaplanOrangePrimary else Color(0xFF17191F))
                                    .clickable { selectedPartId = null }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Tüm Parçalar", color = if (sel) Color(0xFF060709) else Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        items(parts) { part ->
                            val sel = selectedPartId == part.id
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) KaplanOrangePrimary else Color(0xFF17191F))
                                    .clickable { selectedPartId = if (sel) null else part.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(part.name, color = if (sel) Color(0xFF060709) else Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    selectedPart?.let { sp ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF17191F))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("${sp.name} (${sp.category.label})", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text(sp.description, color = Color(0xFFE5E7EB), fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }

            val onExportPng = {
                Scene3DRenderer.exportSnapshotPng(
                    context = context,
                    parts = parts,
                    fileNamePrefix = "Reduktor_3D_${params.type.name}",
                    title = "KAPLAN MEKANİK PRO – 3D Redüktör Montajı",
                    subtitle = "${params.type.label} | ${params.stageCount} Kademe | i=${String.format("%.2f", params.totalRatio)}",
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
                    solidName = "Kaplan_Reduktor_${params.type.name}_${params.stageCount}K",
                    explodeFactor = explodeFactor
                )
            }
            val onExportPdf = {
                val specs = listOf(
                    "Redüktör Tipi" to params.type.label,
                    "Kademe Sayısı" to "${params.stageCount} Kademe",
                    "Tahvil Oranı (i)" to String.format("%.2f", params.totalRatio),
                    "Motor Gücü (P)" to "${params.motorPowerKw} kW",
                    "Giriş Devri" to "${params.inputRpm.toInt()} RPM",
                    "Çıkış Devri" to "${String.format("%.1f", params.outputRpm)} RPM",
                    "Giriş Torku" to "${String.format("%.1f", params.inputTorqueNm)} N·m",
                    "Çıkış Torku" to "${String.format("%.1f", params.outputTorqueNm)} N·m",
                    "Servis Faktörü (fs)" to String.format("%.2f", params.serviceFactor),
                    "Patlatma Oranı" to "%${(explodeFactor * 100).toInt()}"
                )
                Scene3DRenderer.generate3DPdfReport(
                    context = context,
                    parts = parts,
                    reportTitle = "3D REDÜKTÖR MONTAJ RAPORU",
                    subtitle = "${params.type.label} | ${params.stageCount} Kademe | i=${String.format("%.2f", params.totalRatio)}",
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
                                modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_png"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFD4D8DF))
                            ) {
                                Icon(Icons.Default.Image, contentDescription = "PNG", tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PNG", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            }
                        },
                        second = { m ->
                            OutlinedButton(
                                onClick = { onExportStl() },
                                modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_stl"),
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
                        modifier = Modifier.fillMaxWidth().testTag("btn_reducer3d_pdf")
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportPng() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_png"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFD4D8DF))
                    ) {
                        Icon(Icons.Default.Image, contentDescription = "PNG", tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PNG", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    }

                    OutlinedButton(
                        onClick = { onExportStl() },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_stl"),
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
                        modifier = Modifier.weight(1.1f).testTag("btn_reducer3d_pdf")
                    )
                }
            }

            val reducer3dCalc = CalculationEntity(
                title = "3D Redüktör: ${params.type.label} (${params.stageCount}K)",
                category = "Redüktör 3D",
                inputSummary = "P=${params.motorPowerKw} kW, i=${String.format("%.2f", params.totalRatio)}, ${params.stageCount} Kademe",
                resultSummary = "T_çıkış=${String.format("%.1f", params.outputTorqueNm)} Nm, n_çıkış=${String.format("%.1f", params.outputRpm)} RPM",
                formulaUsed = "3D Redüktör Montaj + Exploded View + STL",
                calculationSteps = "Bileşen sayısı: ${parts.size}, Patlatma: %${(explodeFactor * 100).toInt()}"
            )
            val favoriteRepo = LocalFavoriteRepository.current
            val favoriteKeys by remember(favoriteRepo) {
                favoriteRepo?.favoriteUniqueKeys ?: flowOf(emptySet())
            }.collectAsState(initial = emptySet())
            val isReducer3dFav = FavoriteKeyBuilder.forCalculation(
                moduleKey = "reducer",
                title = reducer3dCalc.title,
                inputSummary = reducer3dCalc.inputSummary
            ) in favoriteKeys

            if (favoriteRepo != null) {
                ResponsiveTwoColumnPair(
                    leftWeight = 1.2f,
                    rightWeight = 0.9f,
                    first = { m ->
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    repository.save(reducer3dCalc)
                                    isSaved = true
                                    Toast.makeText(context, "3D redüktör parametreleri kaydedildi", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_save"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSaved) KaplanSuccessGreen else KaplanBorderGray)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Kaydet", tint = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSaved) "Kaydedildi" else "Modeli Kaydet",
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
                                        calculation = reducer3dCalc,
                                        explicitModuleKey = "reducer",
                                        explicitItemType = "Redüktör Hesaplama"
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
                            modifier = m.defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_favorite"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isReducer3dFav) KaplanWarningAmber else KaplanBorderGray)
                        ) {
                            Icon(
                                imageVector = if (isReducer3dFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isReducer3dFav) "Favorilerden Çıkar" else "Favoriye Ekle",
                                tint = if (isReducer3dFav) KaplanWarningAmber else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isReducer3dFav) "Favoride" else "Favori",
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
                            repository.save(reducer3dCalc)
                            isSaved = true
                            Toast.makeText(context, "3D redüktör parametreleri kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("btn_reducer3d_save"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSaved) KaplanSuccessGreen else KaplanBorderGray)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Kaydet", tint = if (isSaved) KaplanSuccessGreen else Color(0xFFD4D8DF), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSaved) "Kaydedildi" else "Modeli Kaydet",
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
                title = "3D Redüktör Montajı",
                subtitle = "${params.type.label.uppercase()} | ${params.stageCount} KADEME",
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
                            modifier = Modifier.weight(1.1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            disclaimerBanner()
                            viewportCard(Modifier.weight(1f))
                            cameraPresetsBar()
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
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
                    disclaimerBanner()
                    viewportCard(Modifier.height(layoutInfo.viewportHeight))
                    cameraPresetsBar()
                    controlsAndExportPanel()
                }
            }
        }
    }
}
