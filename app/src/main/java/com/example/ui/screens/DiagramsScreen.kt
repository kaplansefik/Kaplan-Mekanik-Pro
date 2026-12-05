package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.shared.CommonCalcOutcome
import com.example.domain.shared.CommonEngineeringCalculators
import com.example.domain.shared.Geometric2DShape
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagramsScreen(
    onNavigateBack: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    var selectedDiagramIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 7)) }
    val diagramTitles = listOf(
        "Fe-C Faz Diyagramı",
        "Gerilme - Gerinim",
        "Elastik - Plastik",
        "Young Modülü",
        "Sıcaklık - Dayanım",
        "Geometri & Ölçülendirme",
        "Kesit & Teknik Şema",
        "Hesap Sonuç Diyagramı"
    )

    KaplanCarbonBackdrop(
        modifier = modifier.testTag("diagrams_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Teknik Diyagramlar",
                subtitle = "MALZEME, GEOMETRİ, KESİT VE HESAP GRAFİKLERİ",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedDiagramIndex,
                    containerColor = Color(0xFF0A0B0E),
                    contentColor = Color.White,
                    edgePadding = layoutInfo.horizontalPadding,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedDiagramIndex]),
                            color = KaplanOrangePrimary,
                            height = 2.5.dp
                        )
                    },
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth()
                ) {
                    diagramTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedDiagramIndex == index,
                            onClick = { selectedDiagramIndex = index },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("diagrams_tab_$index"),
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedDiagramIndex == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedDiagramIndex == index) KaplanOrangePrimary else Color(0xFF9CA3AF),
                                    fontSize = 13.sp
                                )
                            }
                        )
                    }
                }
            }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = layoutInfo.singleColumnMaxWidth)
                    .fillMaxSize()
                    .padding(horizontal = layoutInfo.horizontalPadding),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedDiagramIndex) {
                    0 -> item { FeCDiagramCard() }
                    1 -> item { StressStrainDiagramCard() }
                    2 -> item { ElasticPlasticDiagramCard() }
                    3 -> item { YoungModulusChartCard() }
                    4 -> item { TemperatureStrengthChartCard() }
                    5 -> item { GeometryDimensioningDiagramCard() }
                    6 -> item { TechnicalCrossSectionDiagramCard() }
                    7 -> item { CalculationResultDiagramCard() }
                }

                item {
                    KaplanMetallicCard(
                        accentColor = KaplanOrangePrimary,
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diagrams_cad_honesty_note")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Teknik Çizim & CAD Format Kapsamı",
                                color = KaplanOrangePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Bu ekran uygulama içi vektör geometri, kesit şemaları ve hesap diyagramlarını etkileşimli olarak çizer. Harici CAD dosya formatları (.DWG, .DXF, .STEP, .IGES) bu sürümde desteklenmemektedir; rapor çıktıları A4 PDF olarak alınır.",
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.sp,
                                lineHeight = 15.5.sp
                            )
                        }
                    }
                }

                item {
                    DisclaimerCard()
                }
            }
        }
        }
    }
}

// 1. DEMİR-KARBON FAZ DİYAGRAMI (Fe-Fe3C)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeCDiagramCard() {
    var probeCarbon by remember { mutableFloatStateOf(0.76f) }
    var probeTemp by remember { mutableFloatStateOf(850f) }

    val phaseDescription = remember(probeCarbon, probeTemp) {
        when {
            probeTemp > 1538 -> "Sıvı Faz (Liquid - Tamamen Erimiş Çelik)"
            probeTemp in 1400f..1538f && probeCarbon < 0.5f -> "Delta Ferrit (δ) + Sıvı / Ostenit Bölgesi"
            probeTemp > 1147 -> if (probeCarbon > 2.14) "Ostenit + Sıvı / Ledeburit (Dökme Demir Bölgesi)" else "Ostenit (γ) + Sıvı Bölgesi"
            probeTemp in 727f..1147f -> when {
                probeCarbon < 0.022 -> "Alfa Ferrit (α)"
                probeCarbon < 0.76 -> "Ferrit (α) + Ostenit (γ) [Hipötektoid Çelik]"
                probeCarbon in 0.76f..2.14f -> "Ostenit (γ) [Homojen Katı Çözelti]"
                else -> "Ostenit + Sementit (Fe₃C) + Ledeburit"
            }
            else -> when {
                probeCarbon < 0.022 -> "Ferrit (α) [Çok yumuşak, sünek]"
                probeCarbon in 0.022f..0.76f -> "Ferrit + Perlit [Yapı Çelikleri - Tok ve Dayanıklı]"
                probeCarbon == 0.76f -> "Tam Perlit (%100 Ötektoid Çelik - Lamel Karbür)"
                probeCarbon in 0.76f..2.14f -> "Perlit + Tane Sınırı Sementiti [Takım Çelikleri]"
                else -> "Perlit + Sementit + Dönüşmüş Ledeburit (Beyaz Dökme Demir)"
            }
        }
    }

    KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Demir-Karbon (Fe-Fe₃C) Denge Diyagramı",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "A1 (727°C) Ötektoid, A3, Acm ve Ötektik (1147°C, %4.3 C) Dönüşümleri",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.5.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Canvas
            val canvasHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.72f).coerceIn(190.dp, 300.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val c = (offset.x / size.width) * 5.0f
                            val t = 1600f - ((offset.y / size.height) * 1600f)
                            probeCarbon = c.coerceIn(0.01f, 5.0f)
                            probeTemp = t.coerceIn(100f, 1550f)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Draw Axes
                drawLine(Color(0xFF7D8594), Offset(40f, 10f), Offset(40f, h - 30f), 1.5f)
                drawLine(Color(0xFF7D8594), Offset(40f, h - 30f), Offset(w - 10f, h - 30f), 1.5f)

                // 727°C A1 Line (Eutectoid Line)
                val y727 = (h - 30f) - ((727f / 1600f) * (h - 40f))
                drawLine(Color(0xFFF59E0B), Offset(40f, y727), Offset(w - 20f, y727), 1.5f)

                // 1147°C Eutectic Line
                val y1147 = (h - 30f) - ((1147f / 1600f) * (h - 40f))
                drawLine(Color(0xFFEF4444), Offset(40f, y1147), Offset(w - 20f, y1147), 1.2f)

                // Austenite Region Boundaries (A3 & Acm)
                val xEutectoid = 40f + ((0.76f / 5.0f) * (w - 60f))
                val y912 = (h - 30f) - ((912f / 1600f) * (h - 40f))

                val a3Path = Path().apply {
                    moveTo(40f, y912)
                    lineTo(xEutectoid, y727)
                    lineTo(40f + ((2.14f / 5.0f) * (w - 60f)), y1147)
                }
                drawPath(a3Path, Color(0xFFD4D8DF), style = Stroke(width = 2f))

                // Melting Liquidus Curve
                val liquidusPath = Path().apply {
                    moveTo(40f, (h - 30f) - ((1538f / 1600f) * (h - 40f)))
                    lineTo(40f + ((4.3f / 5.0f) * (w - 60f)), y1147)
                    lineTo(w - 20f, (h - 30f) - ((1250f / 1600f) * (h - 40f)))
                }
                drawPath(liquidusPath, Color(0xFFF97316), style = Stroke(width = 2f))

                // Probe Target Point
                val px = 40f + ((probeCarbon / 5.0f) * (w - 60f))
                val py = (h - 30f) - ((probeTemp / 1600f) * (h - 40f))
                drawCircle(KaplanOrangePrimary, radius = 6f, center = Offset(px, py))
                drawCircle(Color.White, radius = 2f, center = Offset(px, py))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sliders to adjust Carbon and Temperature
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Karbon Oranı (% C): ${String.format("%.2f", probeCarbon)}%", color = Color.White, fontSize = 12.sp)
                Text("Sıcaklık: ${probeTemp.toInt()} °C", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Slider(
                value = probeCarbon,
                onValueChange = { probeCarbon = it },
                valueRange = 0.05f..4.5f,
                colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
            )

            Slider(
                value = probeTemp,
                onValueChange = { probeTemp = it },
                valueRange = 200f..1500f,
                colors = SliderDefaults.colors(thumbColor = Color(0xFFF59E0B), activeTrackColor = Color(0xFFF59E0B))
            )

            // Dynamic Phase Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111317))
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        text = "Seçilen Noktadaki Faz Yapısı:",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = phaseDescription,
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

// 2. GERİLME - GERİNİM DİYAGRAMI (Stress-Strain Curve)
@Composable
fun StressStrainDiagramCard() {
    var strainProgress by remember { mutableFloatStateOf(0.45f) }

    val stressState = remember(strainProgress) {
        when {
            strainProgress < 0.15f -> "1. Elastik Bölge (Hooke Kanunu: σ = E·ε)"
            strainProgress < 0.25f -> "2. Belirgin Akma Sınırı (ReH - Üst Akma / ReL - Alt Akma)"
            strainProgress < 0.70f -> "3. Plastik Deformasyon & Pekleşme (Maksimum Çekme Dayanımı Rm)"
            strainProgress < 0.90f -> "4. Boyun Verme (Necking Bölgesi)"
            else -> "5. Kopma Noktası (Fracture)"
        }
    }

    KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Çekme Deneyi Gerilme-Gerinim (σ-ε) Grafiği",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Orantı, Akma (Re), Çekme Dayanımı (Rm) ve Kopma Süreci",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.5.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            val stressHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.66f).coerceIn(175.dp, 260.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stressHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
            ) {
                val w = size.width
                val h = size.height

                // Axes
                drawLine(Color(0xFF7D8594), Offset(35f, 10f), Offset(35f, h - 25f), 1.5f)
                drawLine(Color(0xFF7D8594), Offset(35f, h - 25f), Offset(w - 10f, h - 25f), 1.5f)

                // Curve path
                val originX = 35f
                val originY = h - 25f

                val elasticEndX = originX + (w * 0.12f)
                val elasticEndY = originY - (h * 0.55f)

                val yieldEndX = originX + (w * 0.22f)
                val yieldEndY = originY - (h * 0.53f)

                val ultimateX = originX + (w * 0.65f)
                val ultimateY = originY - (h * 0.85f)

                val fractureX = originX + (w * 0.88f)
                val fractureY = originY - (h * 0.65f)

                val curve = Path().apply {
                    moveTo(originX, originY)
                    lineTo(elasticEndX, elasticEndY) // Linear elastic
                    lineTo(elasticEndX + 15f, elasticEndY + 10f) // Yield dip
                    lineTo(yieldEndX, yieldEndY)
                    cubicTo(
                        yieldEndX + (w * 0.2f), ultimateY,
                        ultimateX - (w * 0.1f), ultimateY,
                        ultimateX, ultimateY
                    ) // Strain hardening
                    cubicTo(
                        ultimateX + (w * 0.1f), ultimateY,
                        fractureX - (w * 0.05f), fractureY + 10f,
                        fractureX, fractureY
                    ) // Necking to fracture
                }

                drawPath(curve, KaplanOrangePrimary, style = Stroke(width = 3f, cap = StrokeCap.Round))

                // Progress Indicator
                val currentX = originX + (strainProgress * (fractureX - originX))
                val currentY = when {
                    strainProgress <= 0.12f / 0.88f -> originY - (strainProgress / (0.12f / 0.88f)) * (originY - elasticEndY)
                    strainProgress <= 0.65f / 0.88f -> ultimateY + (1f - ((strainProgress - 0.12f / 0.88f) / (0.53f / 0.88f))) * (elasticEndY - ultimateY)
                    else -> ultimateY + ((strainProgress - 0.65f / 0.88f) / (0.23f / 0.88f)) * (fractureY - ultimateY)
                }

                drawCircle(Color(0xFFF59E0B), radius = 6f, center = Offset(currentX, currentY))
                drawLine(
                    color = Color(0x66F59E0B),
                    start = Offset(currentX, currentY),
                    end = Offset(currentX, originY),
                    strokeWidth = 1.2f
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Gerinim (Uzama) Simülasyonu: %${(strainProgress * 30).toInt()} Uzama",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Slider(
                value = strainProgress,
                onValueChange = { strainProgress = it },
                valueRange = 0.02f..0.98f,
                colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111317))
                    .padding(12.dp)
            ) {
                Text(
                    text = stressState,
                    color = KaplanSuccessGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// 3. ELASTİK - PLASTİK DEFORMASYON
@Composable
fun ElasticPlasticDiagramCard() {
    KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Elastik ve Plastik Deformasyon / %0.2 Akma (Rp0.2)",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Yük boşaltıldığında elastik uzama geri döner, plastik uzama kalıcı olur.",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            val elasticHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.60f).coerceIn(160.dp, 240.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(elasticHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
            ) {
                val w = size.width
                val h = size.height
                val ox = 35f
                val oy = h - 25f

                drawLine(Color(0xFF7D8594), Offset(ox, 10f), Offset(ox, oy), 1.5f)
                drawLine(Color(0xFF7D8594), Offset(ox, oy), Offset(w - 10f, oy), 1.5f)

                // Main Loading Curve
                val p1x = ox + (w * 0.35f)
                val p1y = oy - (h * 0.65f)
                val p2x = ox + (w * 0.65f)
                val p2y = oy - (h * 0.78f)

                val mainCurve = Path().apply {
                    moveTo(ox, oy)
                    lineTo(p1x, p1y)
                    cubicTo(p1x + 40f, p1y - 10f, p2x - 30f, p2y, p2x, p2y)
                }
                drawPath(mainCurve, KaplanOrangePrimary, style = Stroke(width = 2.5f))

                // Unloading parallel line (Springback)
                val unX = p2x - (p1x - ox)
                drawLine(Color(0xFFF59E0B), Offset(p2x, p2y), Offset(unX, oy), 2f)

                // Permanent strain highlight
                drawRect(
                    color = Color(0x33F59E0B),
                    topLeft = Offset(ox, oy - 15f),
                    size = Size(unX - ox, 15f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Sarı Çizgi: Elastik Geri Yaylanma (Springback)\nTaralı Alan: Parçada Kalan Kalıcı Plastik Uzama (Deformasyon)",
                color = Color(0xFFD4D8DF),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

// 4. YOUNG MODÜLÜ KARŞILAŞTIRMA GRAFİĞİ
@Composable
fun YoungModulusChartCard() {
    val materials = listOf(
        Pair("Tungsten Karbür", 550f),
        Pair("Çelik / Islah Çeliği", 210f),
        Pair("Titanyum (Ti-6Al-4V)", 114f),
        Pair("Bakır (Cu-ETP)", 115f),
        Pair("Alüminyum (6061/7075)", 70f),
        Pair("Magnezyum", 45f),
        Pair("Cam Elyaflı PA66", 8.5f),
        Pair("PEEK", 4.0f),
        Pair("Delrin (POM-C)", 2.8f)
    )

    KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Mühendislik Malzemeleri Young Modülü (E, GPa)",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Rijitlik / Esnemezlik karşılaştırması (Yüksek değer = Daha az esneme)",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                materials.forEach { (name, eVal) ->
                    val ratio = (eVal / 550f).coerceIn(0.02f, 1f)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("$eVal GPa", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF111317))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (eVal > 150) KaplanOrangePrimary else if (eVal > 50) Color(0xFFD4D8DF) else Color(0xFF10B981)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

// 5. SICAKLIK - DAYANIM GRAFİĞİ
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemperatureStrengthChartCard() {
    KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Sıcaklığa Bağlı Akma Dayanımı Düşüş Eğrisi",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Metaller sıcaklık yükseldikçe sürünme (creep) ve mukavemet kaybına uğrar.",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            val tempHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.60f).coerceIn(160.dp, 240.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tempHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
            ) {
                val w = size.width
                val h = size.height
                val ox = 35f
                val oy = h - 25f

                drawLine(Color(0xFF7D8594), Offset(ox, 10f), Offset(ox, oy), 1.5f)
                drawLine(Color(0xFF7D8594), Offset(ox, oy), Offset(w - 10f, oy), 1.5f)

                // Steel 4140 Curve (Red)
                val steelPath = Path().apply {
                    moveTo(ox, oy - (h * 0.75f))
                    lineTo(ox + (w * 0.3f), oy - (h * 0.72f))
                    cubicTo(ox + (w * 0.5f), oy - (h * 0.5f), ox + (w * 0.7f), oy - (h * 0.15f), ox + (w * 0.85f), oy - 5f)
                }
                drawPath(steelPath, Color(0xFFEF4444), style = Stroke(width = 2.5f))

                // Titanium Ti-6Al-4V (Neon Orange)
                val tiPath = Path().apply {
                    moveTo(ox, oy - (h * 0.85f))
                    lineTo(ox + (w * 0.35f), oy - (h * 0.80f))
                    cubicTo(ox + (w * 0.55f), oy - (h * 0.45f), ox + (w * 0.7f), oy - (h * 0.1f), ox + (w * 0.8f), oy - 5f)
                }
                drawPath(tiPath, KaplanOrangePrimary, style = Stroke(width = 2.5f))

                // Aluminum 7075 (Metallic Silver) - drops quickly after 150°C
                val alPath = Path().apply {
                    moveTo(ox, oy - (h * 0.55f))
                    lineTo(ox + (w * 0.18f), oy - (h * 0.52f))
                    cubicTo(ox + (w * 0.25f), oy - (h * 0.25f), ox + (w * 0.35f), oy - (h * 0.05f), ox + (w * 0.45f), oy - 2f)
                }
                drawPath(alPath, Color(0xFFD4D8DF), style = Stroke(width = 2.5f))
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LegendItem("Ti-6Al-4V", KaplanOrangePrimary)
                LegendItem("4140 Islah Çeliği", Color(0xFFEF4444))
                LegendItem("Al 7075-T6", Color(0xFFD4D8DF))
            }
        }
    }
}

@Composable
fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = Color(0xFFD4D8DF), fontSize = 11.sp)
    }
}

private fun DrawScope.drawDimensionArrowLine(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float = 2f
) {
    drawLine(color = color, start = start, end = end, strokeWidth = strokeWidth)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx, dy)
    if (len < 12f) return
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val arrowLen = 9f
    val arrowHalf = 4f
    // Start arrow
    drawLine(color, start, Offset(start.x + ux * arrowLen + px * arrowHalf, start.y + uy * arrowLen + py * arrowHalf), strokeWidth)
    drawLine(color, start, Offset(start.x + ux * arrowLen - px * arrowHalf, start.y + uy * arrowLen - py * arrowHalf), strokeWidth)
    // End arrow
    drawLine(color, end, Offset(end.x - ux * arrowLen + px * arrowHalf, end.y - uy * arrowLen + py * arrowHalf), strokeWidth)
    drawLine(color, end, Offset(end.x - ux * arrowLen - px * arrowHalf, end.y - uy * arrowLen - py * arrowHalf), strokeWidth)
}

private fun DrawScope.drawSectionHatching(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    step: Float = 11f,
    color: Color = Color(0x66D4D8DF)
) {
    val w = right - left
    val h = bottom - top
    if (w <= 0f || h <= 0f) return
    var offset = -h
    while (offset < w + h) {
        val x1 = (left + offset).coerceIn(left, right)
        val y1 = if (left + offset < left) top + (left - (left + offset)) else top
        val endOffset = offset + h
        val x2 = (left + endOffset - h).let { baseX ->
            // 45-deg line: (x - left) - (y - top) = offset => x = left + offset + (y - top)
            (left + offset + h).coerceIn(left, right)
        }
        val y2 = if (left + offset + h > right) top + (right - (left + offset)) else bottom
        if (x1 < x2 && y1 < y2) {
            drawLine(color = color, start = Offset(x1, y2.coerceAtMost(bottom).let { _ -> y1 }), end = Offset(x2, y2), strokeWidth = 1.2f)
        }
        offset += step
    }
}

// 6. TEMEL GEOMETRİK ŞEKİLLER & ÖLÇÜLENDİRME YARDIMCISI
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeometryDimensioningDiagramCard() {
    var selectedShapeIdx by remember { mutableIntStateOf(0) }
    val shapeLabels = listOf("Dikdörtgen", "Daire / Halka", "Üçgen", "I-Kesit")
    var dimB by remember { mutableFloatStateOf(120f) }
    var dimH by remember { mutableFloatStateOf(80f) }
    val textMeasurer = rememberTextMeasurer()

    val geomSummary = remember(selectedShapeIdx, dimB, dimH) {
        when (selectedShapeIdx) {
            0 -> {
                val res = (CommonEngineeringCalculators.calculateGeometric2D(
                    Geometric2DShape.RECTANGLE, dimB.toDouble(), dimH.toDouble()
                ) as? CommonCalcOutcome.Success)?.data
                Triple(
                    "Alan A = ${String.format(Locale.US, "%.1f", res?.areaMm2 ?: 0.0)} mm²",
                    "Çevre Ç = ${String.format(Locale.US, "%.1f", res?.perimeterMm ?: 0.0)} mm",
                    "Atalet Ix = ${String.format(Locale.US, "%.2f", res?.momentOfInertiaIxCm4 ?: 0.0)} cm⁴"
                )
            }
            1 -> {
                val dOut = dimB.coerceAtLeast(40f)
                val dIn = (dimH * 0.55f).coerceIn(10f, dOut - 10f)
                val res = (CommonEngineeringCalculators.calculateGeometric2D(
                    Geometric2DShape.ANNULUS, dOut.toDouble(), dIn.toDouble()
                ) as? CommonCalcOutcome.Success)?.data
                Triple(
                    "Halka Alan A = ${String.format(Locale.US, "%.1f", res?.areaMm2 ?: 0.0)} mm²",
                    "Dış D=${dOut.toInt()} mm | İç d=${dIn.toInt()} mm",
                    "Atalet Ix = ${String.format(Locale.US, "%.2f", res?.momentOfInertiaIxCm4 ?: 0.0)} cm⁴"
                )
            }
            2 -> {
                val res = (CommonEngineeringCalculators.calculateGeometric2D(
                    Geometric2DShape.TRIANGLE, dimB.toDouble(), dimH.toDouble()
                ) as? CommonCalcOutcome.Success)?.data
                Triple(
                    "Üçgen Alan A = ${String.format(Locale.US, "%.1f", res?.areaMm2 ?: 0.0)} mm²",
                    "Taban b=${dimB.toInt()} mm | Yükseklik h=${dimH.toInt()} mm",
                    "Atalet Ix = ${String.format(Locale.US, "%.2f", res?.momentOfInertiaIxCm4 ?: 0.0)} cm⁴"
                )
            }
            else -> {
                val b = dimB.toDouble()
                val h = dimH.toDouble().coerceAtLeast(50.0)
                val tf = (h * 0.14).coerceAtLeast(6.0)
                val tw = (b * 0.10).coerceAtLeast(5.0)
                val hw = (h - 2.0 * tf).coerceAtLeast(10.0)
                val area = 2.0 * b * tf + hw * tw
                val ixMm4 = (b * h * h * h - (b - tw) * hw * hw * hw) / 12.0
                Triple(
                    "I-Kesit Alan A = ${String.format(Locale.US, "%.1f", area)} mm²",
                    "b=${b.toInt()} mm | h=${h.toInt()} mm | tf=${tf.toInt()} | tw=${tw.toInt()}",
                    "Atalet Ix = ${String.format(Locale.US, "%.2f", ixMm4 / 10_000.0)} cm⁴"
                )
            }
        }
    }

    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagram_geometry_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Temel Geometrik Şekiller ve Teknik Ölçülendirme",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "ISO 129 ölçü çizgileri, eksen çizgisi ve kesit atalet değerleri",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                shapeLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedShapeIdx == idx,
                        onClick = { selectedShapeIdx = idx },
                        label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("diag_geom_shape_$idx"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val canvasHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.72f).coerceIn(200.dp, 280.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
            ) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.48f
                val scale = minOf(w * 0.52f / 180f, h * 0.52f / 140f)
                val drawW = (dimB * scale).coerceIn(50f, w * 0.62f)
                val drawH = (dimH * scale).coerceIn(40f, h * 0.54f)
                val dashAxis = PathEffect.dashPathEffect(floatArrayOf(14f, 6f, 3f, 6f), 0f)
                val dimColor = KaplanWarningAmber

                // Center axes
                drawLine(Color(0xFF7D8594), Offset(cx - drawW * 0.7f, cy), Offset(cx + drawW * 0.7f, cy), 1.2f, pathEffect = dashAxis)
                drawLine(Color(0xFF7D8594), Offset(cx, cy - drawH * 0.7f), Offset(cx, cy + drawH * 0.7f), 1.2f, pathEffect = dashAxis)

                val left = cx - drawW / 2f
                val top = cy - drawH / 2f
                val right = cx + drawW / 2f
                val bottom = cy + drawH / 2f

                when (selectedShapeIdx) {
                    0 -> {
                        drawRect(Color(0x26D4D8DF), Offset(left, top), Size(drawW, drawH))
                        drawRect(Color(0xFFD4D8DF), Offset(left, top), Size(drawW, drawH), style = Stroke(2.8f))
                    }
                    1 -> {
                        val rOut = minOf(drawW, drawH) * 0.54f
                        val rIn = (rOut * (dimH / 180f).coerceIn(0.25f, 0.75f))
                        drawCircle(Color(0x26D4D8DF), radius = rOut, center = Offset(cx, cy))
                        drawCircle(Color(0xFF08090C), radius = rIn, center = Offset(cx, cy))
                        drawCircle(Color(0xFFD4D8DF), radius = rOut, center = Offset(cx, cy), style = Stroke(2.8f))
                        drawCircle(Color(0xFFD4D8DF), radius = rIn, center = Offset(cx, cy), style = Stroke(2.2f))
                    }
                    2 -> {
                        val tri = Path().apply {
                            moveTo(cx, top)
                            lineTo(right, bottom)
                            lineTo(left, bottom)
                            close()
                        }
                        drawPath(tri, Color(0x26D4D8DF))
                        drawPath(tri, Color(0xFFD4D8DF), style = Stroke(2.8f))
                    }
                    else -> {
                        val tf = (drawH * 0.16f).coerceAtLeast(8f)
                        val tw = (drawW * 0.14f).coerceAtLeast(8f)
                        val iPath = Path().apply {
                            moveTo(left, top)
                            lineTo(right, top)
                            lineTo(right, top + tf)
                            lineTo(cx + tw / 2f, top + tf)
                            lineTo(cx + tw / 2f, bottom - tf)
                            lineTo(right, bottom - tf)
                            lineTo(right, bottom)
                            lineTo(left, bottom)
                            lineTo(left, bottom - tf)
                            lineTo(cx - tw / 2f, bottom - tf)
                            lineTo(cx - tw / 2f, top + tf)
                            lineTo(left, top + tf)
                            close()
                        }
                        drawPath(iPath, Color(0x26D4D8DF))
                        drawPath(iPath, Color(0xFFD4D8DF), style = Stroke(2.6f))
                    }
                }

                // Extension & Dimension lines (b / D below, h / d right)
                val dimY = bottom + 24f
                drawLine(Color(0x88F59E0B), Offset(left, bottom + 4f), Offset(left, dimY + 6f), 1f)
                drawLine(Color(0x88F59E0B), Offset(right, bottom + 4f), Offset(right, dimY + 6f), 1f)
                drawDimensionArrowLine(Offset(left, dimY), Offset(right, dimY), dimColor, 1.8f)

                val dimX = right + 26f
                drawLine(Color(0x88F59E0B), Offset(right + 4f, top), Offset(dimX + 6f, top), 1f)
                drawLine(Color(0x88F59E0B), Offset(right + 4f, bottom), Offset(dimX + 6f, bottom), 1f)
                drawDimensionArrowLine(Offset(dimX, top), Offset(dimX, bottom), dimColor, 1.8f)

                val labelW = if (selectedShapeIdx == 1) "ØD=${dimB.toInt()} mm" else "b=${dimB.toInt()} mm"
                val labelH = if (selectedShapeIdx == 1) "d≈${(dimB * (dimH / 180f).coerceIn(0.25f, 0.75f)).toInt()} mm" else "h=${dimH.toInt()} mm"
                val wLayout = textMeasurer.measure(labelW, TextStyle(color = dimColor, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                val hLayout = textMeasurer.measure(labelH, TextStyle(color = dimColor, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                drawText(wLayout, topLeft = Offset((cx - wLayout.size.width / 2f).coerceIn(8f, w - wLayout.size.width - 8f), (dimY + 4f).coerceAtMost(h - wLayout.size.height - 4f)))
                drawText(hLayout, topLeft = Offset((dimX + 6f).coerceAtMost(w - hLayout.size.width - 6f), (cy - hLayout.size.height / 2f).coerceIn(8f, h - hLayout.size.height - 8f)))
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (selectedShapeIdx == 1) "Dış Çap D: ${dimB.toInt()} mm" else "Genişlik / Taban b: ${dimB.toInt()} mm", color = Color.White, fontSize = 12.sp)
                Text(if (selectedShapeIdx == 1) "İç Oran Kontrol: ${dimH.toInt()}" else "Yükseklik h: ${dimH.toInt()} mm", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = dimB,
                onValueChange = { dimB = it },
                valueRange = 40f..180f,
                colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
            )
            Slider(
                value = dimH,
                onValueChange = { dimH = it },
                valueRange = 30f..140f,
                colors = SliderDefaults.colors(thumbColor = KaplanWarningAmber, activeTrackColor = KaplanWarningAmber)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111317))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(geomSummary.first, color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(geomSummary.second, color = Color(0xFFD4D8DF), fontSize = 12.sp)
                    Text(geomSummary.third, color = KaplanSuccessGreen, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

// 7. KESİT ÇİZİMLERİ & BASİT TEKNİK ŞEMALAR (ISO 128)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechnicalCrossSectionDiagramCard() {
    var selectedSchematicIdx by remember { mutableIntStateOf(0) }
    val titles = listOf("Delik–Mil Geçme", "Kademeli Mil", "Boru Kesit & Akış")
    val textMeasurer = rememberTextMeasurer()

    val schematicNotes = remember(selectedSchematicIdx) {
        when (selectedSchematicIdx) {
            0 -> "ISO 128 taramalı göbek kesiti: Delik tolerans bölgesi (H7) ile mil tolerans bölgesi (g6) arasındaki boşluk/geçme ekseni."
            1 -> "Kademeli mil teknik şeması: Rulman omzu (ØD1 → ØD2), pah/radyüs geçişi ve kama kanalı montaj referansı."
            else -> "Boru kesiti ve akış şeması: Et kalınlığı t = (D_dış - d_iç) / 2, taralı duvar kesiti ve laminer/türbülans akış doğrultusu."
        }
    }

    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagram_cross_section_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Kesit Çizimleri ve Teknik Şemalar",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "ISO 128 kesit taraması, simetri ekseni, kademe ve akış şeması gösterimi",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                titles.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedSchematicIdx == idx,
                        onClick = { selectedSchematicIdx = idx },
                        label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("diag_section_type_$idx"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val canvasHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.72f).coerceIn(200.dp, 280.dp)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08090C))
            ) {
                val w = size.width
                val h = size.height
                val cy = h * 0.5f
                val dashAxis = PathEffect.dashPathEffect(floatArrayOf(16f, 6f, 3f, 6f), 0f)

                // Symmetry axis
                drawLine(Color(0xFF9CA3AF), Offset(20f, cy), Offset(w - 20f, cy), 1.4f, pathEffect = dashAxis)

                when (selectedSchematicIdx) {
                    0 -> {
                        // Hub cross-section (top & bottom walls) + inner shaft
                        val hubLeft = w * 0.22f
                        val hubRight = w * 0.78f
                        val hubOuterTop = cy - h * 0.34f
                        val hubInnerTop = cy - h * 0.17f
                        val hubInnerBottom = cy + h * 0.17f
                        val hubOuterBottom = cy + h * 0.34f

                        // Hatched hub walls
                        drawRect(Color(0x1ED4D8DF), Offset(hubLeft, hubOuterTop), Size(hubRight - hubLeft, hubInnerTop - hubOuterTop))
                        drawSectionHatching(hubLeft, hubOuterTop, hubRight, hubInnerTop)
                        drawRect(Color(0xFFD4D8DF), Offset(hubLeft, hubOuterTop), Size(hubRight - hubLeft, hubInnerTop - hubOuterTop), style = Stroke(2.2f))

                        drawRect(Color(0x1ED4D8DF), Offset(hubLeft, hubInnerBottom), Size(hubRight - hubLeft, hubOuterBottom - hubInnerBottom))
                        drawSectionHatching(hubLeft, hubInnerBottom, hubRight, hubOuterBottom)
                        drawRect(Color(0xFFD4D8DF), Offset(hubLeft, hubInnerBottom), Size(hubRight - hubLeft, hubOuterBottom - hubInnerBottom), style = Stroke(2.2f))

                        // Inner Shaft (unhatched solid outline per ISO 128)
                        val shaftTop = cy - h * 0.145f
                        val shaftBottom = cy + h * 0.145f
                        drawRect(Color(0x28F59E0B), Offset(w * 0.10f, shaftTop), Size(w * 0.80f, shaftBottom - shaftTop))
                        drawRect(KaplanWarningAmber, Offset(w * 0.10f, shaftTop), Size(w * 0.80f, shaftBottom - shaftTop), style = Stroke(2.4f))

                        val holeLbl = textMeasurer.measure("Delik H7 (Taralı Göbek)", TextStyle(color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        val shaftLbl = textMeasurer.measure("Mil g6", TextStyle(color = KaplanWarningAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        drawText(holeLbl, topLeft = Offset(hubLeft, (hubOuterTop - holeLbl.size.height - 6f).coerceAtLeast(6f)))
                        drawText(shaftLbl, topLeft = Offset(w * 0.45f, cy - shaftLbl.size.height / 2f))
                    }
                    1 -> {
                        // Stepped shaft
                        val s1L = w * 0.12f
                        val s1R = w * 0.34f
                        val s2R = w * 0.66f
                        val s3R = w * 0.88f
                        val r1 = h * 0.16f
                        val r2 = h * 0.28f
                        val r3 = h * 0.19f

                        val stepped = Path().apply {
                            moveTo(s1L, cy - r1); lineTo(s1R, cy - r1); lineTo(s1R, cy - r2)
                            lineTo(s2R, cy - r2); lineTo(s2R, cy - r3); lineTo(s3R, cy - r3)
                            lineTo(s3R, cy + r3); lineTo(s2R, cy + r3); lineTo(s2R, cy + r2)
                            lineTo(s1R, cy + r2); lineTo(s1R, cy + r1); lineTo(s1L, cy + r1)
                            close()
                        }
                        drawPath(stepped, Color(0x22D4D8DF))
                        drawPath(stepped, Color(0xFFD4D8DF), style = Stroke(2.6f))
                        // Keyway slot on middle shoulder
                        drawRect(KaplanWarningAmber, Offset(w * 0.42f, cy - r2 + 8f), Size(w * 0.16f, 10f), style = Stroke(1.8f))

                        drawDimensionArrowLine(Offset(s1L, cy + r2 + 20f), Offset(s1R, cy + r2 + 20f), KaplanWarningAmber, 1.6f)
                        drawDimensionArrowLine(Offset(s1R, cy + r2 + 20f), Offset(s2R, cy + r2 + 20f), KaplanSuccessGreen, 1.6f)
                        val lbl = textMeasurer.measure("ØD2 Omzu + Kama Kanalı", TextStyle(color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        drawText(lbl, topLeft = Offset(w * 0.36f, (cy - r2 - lbl.size.height - 8f).coerceAtLeast(6f)))
                    }
                    else -> {
                        // Pipe longitudinal section with flow arrows
                        val pLeft = w * 0.12f
                        val pRight = w * 0.88f
                        val outTop = cy - h * 0.30f
                        val inTop = cy - h * 0.19f
                        val inBot = cy + h * 0.19f
                        val outBot = cy + h * 0.30f

                        drawRect(Color(0x1ED4D8DF), Offset(pLeft, outTop), Size(pRight - pLeft, inTop - outTop))
                        drawSectionHatching(pLeft, outTop, pRight, inTop)
                        drawRect(Color(0xFFD4D8DF), Offset(pLeft, outTop), Size(pRight - pLeft, inTop - outTop), style = Stroke(2.2f))

                        drawRect(Color(0x1ED4D8DF), Offset(pLeft, inBot), Size(pRight - pLeft, outBot - inBot))
                        drawSectionHatching(pLeft, inBot, pRight, outBot)
                        drawRect(Color(0xFFD4D8DF), Offset(pLeft, inBot), Size(pRight - pLeft, outBot - inBot), style = Stroke(2.2f))

                        // Flow arrows
                        drawDimensionArrowLine(Offset(w * 0.24f, cy - 16f), Offset(w * 0.76f, cy - 16f), KaplanSuccessGreen, 2.2f)
                        drawDimensionArrowLine(Offset(w * 0.24f, cy + 16f), Offset(w * 0.76f, cy + 16f), KaplanSuccessGreen, 2.2f)

                        val flowLbl = textMeasurer.measure("Akış (Q = A · v) | Et Kalınlığı t", TextStyle(color = KaplanSuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        drawText(flowLbl, topLeft = Offset(w * 0.26f, (outTop - flowLbl.size.height - 6f).coerceAtLeast(6f)))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111317))
                    .padding(12.dp)
            ) {
                Text(schematicNotes, color = Color(0xFFD4D8DF), fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
    }
}

// 8. HESAP SONUÇ DİYAGRAMLARI (ENTERPOLASYON & EMNİYET KATSAYISI)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculationResultDiagramCard() {
    var modeIdx by remember { mutableIntStateOf(0) }
    var xTarget by remember { mutableFloatStateOf(35f) }
    var workingStress by remember { mutableFloatStateOf(160f) }
    val yieldLimit = 355f // S355 Çelik Referans Akma
    val textMeasurer = rememberTextMeasurer()

    val interpRes = remember(xTarget) {
        (CommonEngineeringCalculators.calculateLinearInterpolation(
            x1 = 10.0, y1 = 25.0, x2 = 50.0, y2 = 105.0, xTarget = xTarget.toDouble()
        ) as? CommonCalcOutcome.Success)?.data
    }
    val fosRes = remember(workingStress) {
        (CommonEngineeringCalculators.calculateSafetyFactor(
            limitValue = yieldLimit.toDouble(), workingValue = workingStress.toDouble(), unitSymbol = "MPa"
        ) as? CommonCalcOutcome.Success)?.data
    }

    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagram_calc_result_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Hesap Sonuç Diyagramları",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Enterpolasyon eğrisi ve Emniyet Katsayısı (FOS) kapasite kullanım görselleştirmesi",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Enterpolasyon Grafiği", "Emniyet (FOS) Çubuğu").forEachIndexed { idx, lbl ->
                    FilterChip(
                        selected = modeIdx == idx,
                        onClick = { modeIdx = idx },
                        label = { Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("diag_result_mode_$idx"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = Color(0xFFD4D8DF)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val canvasHeight = (LocalKaplanLayoutInfo.current.viewportHeight * 0.65f).coerceIn(180.dp, 250.dp)
            if (modeIdx == 0) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(canvasHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF08090C))
                ) {
                    val w = size.width
                    val h = size.height
                    val ox = 42f
                    val oy = h - 28f
                    val plotW = w - 68f
                    val plotH = h - 52f

                    drawLine(Color(0xFF7D8594), Offset(ox, 16f), Offset(ox, oy), 1.5f)
                    drawLine(Color(0xFF7D8594), Offset(ox, oy), Offset(w - 16f, oy), 1.5f)

                    fun mapX(x: Float): Float = ox + (x / 70f) * plotW
                    fun mapY(y: Float): Float = oy - (y / 145f) * plotH

                    val p1 = Offset(mapX(10f), mapY(25f))
                    val p2 = Offset(mapX(50f), mapY(105f))
                    val pExtrap = Offset(mapX(65f), mapY(135f))

                    // Extrapolation extension dashed
                    drawLine(
                        color = KaplanWarningAmber.copy(alpha = 0.7f),
                        start = p2,
                        end = pExtrap,
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    // Main interpolation line
                    drawLine(KaplanOrangePrimary, p1, p2, 3f)

                    drawCircle(Color(0xFFD4D8DF), 6f, p1)
                    drawCircle(Color(0xFFD4D8DF), 6f, p2)

                    val yVal = (interpRes?.yResult ?: 75.0).toFloat()
                    val pt = Offset(mapX(xTarget), mapY(yVal))
                    drawLine(Color(0x6610B981), Offset(pt.x, oy), pt, 1.5f)
                    drawLine(Color(0x6610B981), Offset(ox, pt.y), pt, 1.5f)
                    drawCircle(KaplanSuccessGreen, 7f, pt)

                    val lbl = textMeasurer.measure(
                        "x=${String.format(Locale.US, "%.1f", xTarget)} → y=${String.format(Locale.US, "%.1f", yVal)}",
                        TextStyle(color = KaplanSuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(lbl, topLeft = Offset((ox + 8f), 12f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Hedef x = ${String.format(Locale.US, "%.1f", xTarget)} (x₁=10, y₁=25 | x₂=50, y₂=105)",
                    color = Color.White,
                    fontSize = 12.sp
                )
                Slider(
                    value = xTarget,
                    onValueChange = { xTarget = it },
                    valueRange = 5f..65f,
                    colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111317))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (interpRes != null) {
                            "Sonuç y = ${String.format(Locale.US, "%.2f", interpRes.yResult)} • Eğim m = ${String.format(Locale.US, "%.2f", interpRes.slope)} • " +
                                if (interpRes.isExtrapolation) "Ekstrapolasyon" else "İç Enterpolasyon"
                        } else "",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(canvasHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF08090C))
                ) {
                    val w = size.width
                    val h = size.height
                    val barLeft = 28f
                    val barRight = w - 28f
                    val barWidth = barRight - barLeft
                    val barY = h * 0.44f
                    val barH = 32f

                    val ratio = (workingStress / yieldLimit).coerceIn(0f, 1.3f)
                    val fillColor = when {
                        ratio >= 1.0f -> KaplanErrorRed
                        ratio >= 0.67f -> KaplanWarningAmber
                        else -> KaplanSuccessGreen
                    }
                    // Yield limit background bar
                    drawRoundRect(Color(0xFF23262E), Offset(barLeft, barY), Size(barWidth, barH), CornerRadius(8f, 8f))
                    val cappedRatio = (ratio / 1.3f).coerceIn(0.02f, 1f)
                    drawRoundRect(fillColor, Offset(barLeft, barY), Size(barWidth * cappedRatio, barH), CornerRadius(8f, 8f))

                    // 100% Yield Limit Marker
                    val limitX = barLeft + (barWidth / 1.3f)
                    drawLine(Color.White, Offset(limitX, barY - 14f), Offset(limitX, barY + barH + 14f), 2.5f)
                    val limitLbl = textMeasurer.measure("Akma Sınırı: ${yieldLimit.toInt()} MPa", TextStyle(color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold))
                    drawText(limitLbl, topLeft = Offset((limitX - limitLbl.size.width / 2f).coerceIn(8f, w - limitLbl.size.width - 8f), barY - 34f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Çalışma Gerilmesi σ = ${workingStress.toInt()} MPa (Sınır S355 Re = ${yieldLimit.toInt()} MPa)",
                    color = Color.White,
                    fontSize = 12.sp
                )
                Slider(
                    value = workingStress,
                    onValueChange = { workingStress = it },
                    valueRange = 40f..420f,
                    colors = SliderDefaults.colors(thumbColor = KaplanWarningAmber, activeTrackColor = KaplanOrangePrimary)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF111317))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (fosRes != null) {
                            "Emniyet Katsayısı FOS = ${String.format(Locale.US, "%.2f", fosRes.safetyFactor)} • Kapasite %${String.format(Locale.US, "%.1f", fosRes.utilizationPercent)} • ${fosRes.assessmentTr}"
                        } else "",
                        color = if ((fosRes?.safetyFactor ?: 1.0) < 1.0) KaplanErrorRed else KaplanSuccessGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

