package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.domain.visualization3d.Reducer3DParams
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.DailyOperatingHours
import com.example.domain.calculations.LoadCharacteristic
import com.example.domain.calculations.ReducerCalculator
import com.example.domain.calculations.ReducerType
import com.example.domain.calculations.StartFrequency
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReducerScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    onOpen3D: ((Reducer3DParams) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("reducer") }
    val pMap = historyPrefill?.params.orEmpty()

    var selectedType by remember { mutableStateOf(ReducerType.HELICAL) }
    var motorPowerKw by remember { mutableStateOf(pMap["p"] ?: "5.5") }
    var motorRpm by remember { mutableStateOf(pMap["n"] ?: pMap["n_in"] ?: "1450") }
    var desiredOutputRpm by remember { mutableStateOf(pMap["n_out"] ?: pMap["nout"] ?: "145") }
    var stageCount by remember { mutableIntStateOf(2) }
    var efficiencyPercent by remember { mutableStateOf(pMap["η"] ?: pMap["eta"] ?: "95") }

    var selectedLoad by remember { mutableStateOf(LoadCharacteristic.MODERATE) }
    var selectedHours by remember { mutableStateOf(DailyOperatingHours.NORMAL) }
    var selectedStarts by remember { mutableStateOf(StartFrequency.LOW) }
    var customServiceFactor by remember { mutableStateOf("") }

    var isSaved by remember { mutableStateOf(false) }

    val p = motorPowerKw.toDoubleOrNull() ?: 5.5
    val nIn = motorRpm.toDoubleOrNull() ?: 1450.0
    val nOutTarget = desiredOutputRpm.toDoubleOrNull() ?: 145.0
    val eff = efficiencyPercent.toDoubleOrNull() ?: 95.0
    val sfCustom = customServiceFactor.toDoubleOrNull()

    val res = remember(p, nIn, nOutTarget, stageCount, eff, selectedType, selectedLoad, selectedHours, selectedStarts, sfCustom) {
        ReducerCalculator.calculateReducer(
            motorPowerKw = p,
            motorRpm = nIn,
            desiredOutputRpm = nOutTarget,
            stageCount = stageCount,
            efficiencyPercent = eff,
            type = selectedType,
            loadType = selectedLoad,
            dailyHours = selectedHours,
            starts = selectedStarts,
            customServiceFactor = sfCustom
        )
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Redüktör Hesaplamaları",
            subtitle = "TORK, ÇEVRİM ORANI, VERİM VE GÜÇ AKIŞI",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        val layoutInfo = LocalKaplanLayoutInfo.current

        ResponsiveCalculatorLayout(
            modifier = Modifier.weight(1f),
            leftContent = {
                // Reducer Type Selector Chips
                item {
                    Column {
                        Text(
                            text = "Redüktör Tipi Seçimi",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFF9CA3AF),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ReducerType.values()) { rType ->
                                val isSelected = selectedType == rType
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
                                        .clickable {
                                            selectedType = rType
                                            stageCount = rType.defaultStages
                                            efficiencyPercent = (rType.typicalEfficiencyPerStage * 100).toInt().toString()
                                            isSaved = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = rType.label,
                                        color = if (isSelected) Color(0xFF060709) else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Inputs Card
                item {
                    KaplanMetallicCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Motor ve Kinematik Girişleri",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            ResponsiveTwoColumnPair(
                                first = { m ->
                                    KaplanNumberField(
                                        value = motorPowerKw,
                                        onValueChange = { motorPowerKw = it; isSaved = false },
                                        label = "Motor Gücü (P)",
                                        unitSuffix = "kW",
                                        testTag = "input_reducer_power",
                                        modifier = m
                                    )
                                },
                                second = { m ->
                                    KaplanNumberField(
                                        value = motorRpm,
                                        onValueChange = { motorRpm = it; isSaved = false },
                                        label = "Motor Devri (n_giriş)",
                                        unitSuffix = "RPM",
                                        testTag = "input_reducer_nin",
                                        modifier = m
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            ResponsiveTwoColumnPair(
                                first = { m ->
                                    KaplanNumberField(
                                        value = desiredOutputRpm,
                                        onValueChange = { desiredOutputRpm = it; isSaved = false },
                                        label = "İstenen Çıkış Devri",
                                        unitSuffix = "RPM",
                                        testTag = "input_reducer_nout",
                                        modifier = m
                                    )
                                },
                                second = { m ->
                                    KaplanNumberField(
                                        value = efficiencyPercent,
                                        onValueChange = { efficiencyPercent = it; isSaved = false },
                                        label = "Redüktör Verimi (η)",
                                        unitSuffix = "%",
                                        testTag = "input_reducer_eff",
                                        modifier = m
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Stage Count Selector
                            Text("Kademe Sayısı: $stageCount Kademe", color = Color(0xFFD4D8DF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 2, 3, 4).forEach { st ->
                                    val isCur = stageCount == st
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCur) KaplanOrangePrimary else Color(0xFF17191F))
                                            .clickable { stageCount = st; isSaved = false }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$st",
                                            color = if (isCur) Color(0xFF060709) else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Service Factor & Operating Conditions Card
                item {
                    KaplanMetallicCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Servis Faktörü (fs) Seçimi",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "fs = ${String.format("%.2f", res.serviceFactor)}",
                                    color = KaplanOrangePrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Load Characteristic Selection
                            Text("Yük Tipi:", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LoadCharacteristic.values().forEach { load ->
                                    val sel = selectedLoad == load
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (sel) KaplanOrangePrimary.copy(alpha = 0.22f) else Color(0xFF1D2028))
                                            .clickable { selectedLoad = load; isSaved = false }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = load.name,
                                            color = if (sel) KaplanOrangePrimary else Color(0xFF9CA3AF),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Daily Hours
                            Text("Günlük Çalışma Süresi:", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DailyOperatingHours.values().forEach { h ->
                                    val sel = selectedHours == h
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (sel) KaplanOrangePrimary.copy(alpha = 0.22f) else Color(0xFF1D2028))
                                            .clickable { selectedHours = h; isSaved = false }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (h) {
                                                DailyOperatingHours.SHORT -> "<2h"
                                                DailyOperatingHours.NORMAL -> "2-8h"
                                                DailyOperatingHours.LONG -> "8-16h"
                                                DailyOperatingHours.HEAVY_DUTY -> ">16h"
                                            },
                                            color = if (sel) KaplanOrangePrimary else Color(0xFF9CA3AF),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            rightContent = {
                // Visual Power Transmission Schematic Card
                item {
                    KaplanMetallicCard(
                        accentColor = KaplanOrangePrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Güç Aktarımı & Kademe Dağılım Şeması",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((layoutInfo.viewportHeight * 0.48f).coerceIn(130.dp, 190.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0B0E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                val w = size.width
                                val h = size.height
                                val cy = h / 2f
                                val margin = (w * 0.03f).coerceAtLeast(6f)
                                val motorW = (w * 0.14f).coerceIn(28f, 70f)
                                val motorH = (h * 0.42f).coerceIn(36f, 80f)
                                val inShaftLen = (w * 0.09f).coerceAtLeast(16f)
                                val outShaftLen = (w * 0.14f).coerceAtLeast(24f)
                                val stagesX = margin + motorW + inShaftLen
                                val stagesBoxW = (w - stagesX - outShaftLen - margin).coerceAtLeast(48f)
                                val stagesBoxH = (h * 0.56f).coerceIn(48f, 96f)

                                // Motor kutusu
                                drawRoundRect(
                                    color = Color(0xFF2D3139),
                                    topLeft = Offset(margin, cy - motorH / 2f),
                                    size = Size(motorW, motorH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = Color(0xFF9CA3AF),
                                    topLeft = Offset(margin, cy - motorH / 2f),
                                    size = Size(motorW, motorH),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(1.5f)
                                )

                                // Giriş Mili
                                val shaftY = cy
                                drawLine(
                                    color = Color(0xFF9CA3AF),
                                    start = Offset(margin + motorW, shaftY),
                                    end = Offset(stagesX, shaftY),
                                    strokeWidth = (h * 0.045f).coerceIn(4f, 8f)
                                )

                                // Kademeler Kutusu
                                drawRoundRect(
                                    color = Color(0xFF17191F),
                                    topLeft = Offset(stagesX, cy - stagesBoxH / 2f),
                                    size = Size(stagesBoxW, stagesBoxH),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                                drawRoundRect(
                                    color = KaplanOrangePrimary,
                                    topLeft = Offset(stagesX, cy - stagesBoxH / 2f),
                                    size = Size(stagesBoxW, stagesBoxH),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = Stroke(1.5f)
                                )

                                // Kademe Dişlileri çizimi
                                val stCount = res.stages.size.coerceAtLeast(1)
                                val subW = stagesBoxW / stCount
                                val pinionR = (minOf(subW * 0.24f, stagesBoxH * 0.22f)).coerceAtLeast(8f)
                                val gearR = (minOf(subW * 0.32f, stagesBoxH * 0.30f)).coerceAtLeast(11f)
                                for (idx in 0 until stCount) {
                                    val midX = stagesX + idx * subW + subW / 2f
                                    drawCircle(
                                        color = KaplanOrangePrimary.copy(alpha = 0.35f),
                                        radius = pinionR,
                                        center = Offset(midX, cy - stagesBoxH * 0.11f)
                                    )
                                    drawCircle(
                                        color = Color(0xFF9CA3AF).copy(alpha = 0.35f),
                                        radius = gearR,
                                        center = Offset(midX, cy + stagesBoxH * 0.13f)
                                    )
                                }

                                // Çıkış Mili
                                val outShaftStart = stagesX + stagesBoxW
                                drawLine(
                                    color = KaplanOrangePrimary,
                                    start = Offset(outShaftStart, shaftY),
                                    end = Offset(w - margin, shaftY),
                                    strokeWidth = (h * 0.06f).coerceIn(5f, 10f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Motor: ${res.motorRpm.toInt()} RPM | ${String.format("%.1f", res.inputTorqueNm)} Nm", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                            Text("Toplam i = ${String.format("%.2f", res.totalRatio)}", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Çıkış: ${String.format("%.1f", res.actualOutputRpm)} RPM | ${String.format("%.1f", res.outputTorqueNm)} Nm", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        if (onOpen3D != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            KaplanOrangeActionButton(
                                text = "3D Modeli Görüntüle (Exploded View)",
                                onClick = { onOpen3D(Reducer3DParams.fromResult(res)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_view_reducer_3d_model")
                            )
                        }
                    }
                }
            }

            // Results Card
            item {
                val items = listOf(
                    Pair("Motor Gücü (P_giriş)", "$p kW"),
                    Pair("Çıkış Gücü (P_çıkış = P·η)", "${String.format("%.2f", res.outputPowerKw)} kW"),
                    Pair("Termal Güç Kaybı (P_kayıp)", "${String.format("%.2f", res.powerLossKw)} kW (Isı Dönüşümü)"),
                    Pair("Motor Devri (n_giriş)", "${res.motorRpm.toInt()} d/dk"),
                    Pair("Çıkış Devri (n_çıkış = n/i)", "${String.format("%.1f", res.actualOutputRpm)} d/dk"),
                    Pair("Toplam Tahvil Oranı (i)", String.format("%.2f", res.totalRatio)),
                    Pair("Toplam Verim (η)", "%${String.format("%.1f", res.totalEfficiency * 100)}"),
                    Pair("Giriş Torku (T_giriş = 9550·P/n)", "${String.format("%.2f", res.inputTorqueNm)} N·m"),
                    Pair("Gerçek Çıkış Torku (T_çıkış)", "${String.format("%.1f", res.outputTorqueNm)} N·m (${String.format("%.1f", res.outputTorqueNm / 9.81)} kgf·m)"),
                    Pair("Servis Faktörü (fs)", String.format("%.2f", res.serviceFactor)),
                    Pair("Gerekli Min. Anma Torku (T_req)", "${String.format("%.1f", res.requiredNominalTorqueNm)} N·m (Katalog Seçim Kriteri)")
                )

                val reducerCalc = CalculationEntity(
                    title = "Redüktör: $p kW, i=${String.format("%.2f", res.totalRatio)}",
                    category = "Redüktör",
                    inputSummary = "P=$p kW, n=$nIn d/dk -> ${String.format("%.1f", res.actualOutputRpm)} d/dk, i=${String.format("%.2f", res.totalRatio)}, ${stageCount}K",
                    resultSummary = "T_çıkış = ${String.format("%.1f", res.outputTorqueNm)} Nm, T_req = ${String.format("%.1f", res.requiredNominalTorqueNm)} Nm, η=%${(res.totalEfficiency * 100).toInt()}",
                    formulaUsed = "i = n_in/n_out, T = 9550·P/n, P_out = P_in·η, T_out = T_in·i·η",
                    calculationSteps = res.formulaSteps
                )

                ResultCard(
                    title = "Redüktör Hesaplama Sonuçları",
                    primaryResultLabel = "Çıkış Torku (T_çıkış) & Çıkış Devri",
                    primaryResultValue = "${String.format("%.1f", res.outputTorqueNm)} N·m / ${String.format("%.1f", res.actualOutputRpm)} RPM",
                    items = items,
                    formulaSteps = res.formulaSteps,
                    isSaved = isSaved,
                    favoriteCategory = "Redüktör",
                    favoriteCalculation = reducerCalc,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(reducerCalc)
                            isSaved = true
                            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGeneratePdf = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "Redüktör ve Güç Aktarımı Raporu",
                            category = "Redüktör Hesaplamaları",
                            inputs = listOf(
                                Pair("Redüktör Tipi", selectedType.label),
                                Pair("Motor Gücü (P)", "$p kW"),
                                Pair("Motor Devri", "$nIn d/dk"),
                                Pair("İstenen Çıkış Devri", "$nOutTarget d/dk"),
                                Pair("Kademe Sayısı", "$stageCount Kademe"),
                                Pair("Verim", "%$eff"),
                                Pair("Servis Faktörü (fs)", String.format("%.2f", res.serviceFactor))
                            ),
                            formulas = listOf(
                                "Tahvil Oranı: i = n_giriş / n_çıkış",
                                "Çıkış Gücü: P_çıkış = P_giriş × η",
                                "Tork: T = 9550 × P(kW) / n(d/dk)",
                                "Çıkış Torku: T_çıkış = T_giriş × i × η",
                                "Gerekli Katalog Torku: T_req = T_çıkış × fs"
                            ),
                            steps = res.formulaSteps.lines(),
                            results = items,
                            technicalNotes = "Redüktör seçiminde hesaplanan çıkış torkunun servis faktörü (fs) ile çarpılarak üretici katalog anma torkuyla karşılaştırılması şarttır. Ağır şoklu ve yüksek kalkış sıklığına sahip uygulamalarda elastik kaplin kullanımı tavsiye edilir."
                        )
                    }
                )
            }
            }
        )
        }
    }
}
