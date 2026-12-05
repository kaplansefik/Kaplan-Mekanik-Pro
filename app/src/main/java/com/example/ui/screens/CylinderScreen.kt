package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.HydraulicCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CylinderScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("cylinder") }
    val pMap = historyPrefill?.params.orEmpty()

    var pistonDMm by remember { mutableStateOf(pMap["D"] ?: pMap["d"] ?: pMap["diameter_hint"] ?: "63") }
    var rodDMm by remember {
        mutableStateOf(
            if (pMap.containsKey("D")) (pMap["d"] ?: pMap["rod"] ?: "25") else (pMap["rod"] ?: "25")
        )
    }
    var strokeMm by remember { mutableStateOf(pMap["strok"] ?: "200") }
    var pressureBar by remember { mutableStateOf(pMap["p"] ?: "10") } // Bar
    var isDoubleActing by remember { mutableStateOf(true) }
    var strokeTimeSec by remember { mutableStateOf("2") }
    var isSaved by remember { mutableStateOf(false) }

    val pD = pistonDMm.toDoubleOrNull() ?: 63.0
    val rD = rodDMm.toDoubleOrNull() ?: 25.0
    val str = strokeMm.toDoubleOrNull() ?: 200.0
    val pr = pressureBar.toDoubleOrNull() ?: 10.0
    val time = strokeTimeSec.toDoubleOrNull() ?: 2.0

    val result = remember(pD, rD, str, pr, isDoubleActing, time) {
        HydraulicCalculator.calculateCylinder(pD, rD, str, pr, isDoubleActing, time)
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Piston & Silindir",
            subtitle = "KUVVET, HACİM, HIZ VE DEBİ HESABI",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftContent = {
                // Type Selector
                item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Silindir Çalışma Tipi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(Pair("Çift Etkili Silindir", true), Pair("Tek Etkili (Yay Geri Dönüşlü)", false)).forEach { (name, doubleAct) ->
                                val isSel = isDoubleActing == doubleAct
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) KaplanOrangePrimary else Color(0xFF17191F))
                                        .clickable {
                                            isDoubleActing = doubleAct
                                            isSaved = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("cylinder_type_${if (doubleAct) "double" else "single"}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = name,
                                        color = if (isSel) Color(0xFF060709) else Color(0xFF9CA3AF),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Inputs Card
            item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Silindir Ölçüleri ve Basınç", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        KaplanNumberField(
                            value = pistonDMm,
                            onValueChange = { pistonDMm = it; isSaved = false },
                            label = "Piston / Boru İç Çapı (D)",
                            unitSuffix = "mm",
                            testTag = "input_piston_d"
                        )
                        if (isDoubleActing) {
                            KaplanNumberField(
                                value = rodDMm,
                                onValueChange = { rodDMm = it; isSaved = false },
                                label = "Piston Mili / Kol Çapı (d)",
                                unitSuffix = "mm",
                                testTag = "input_rod_d"
                            )
                        }
                        KaplanNumberField(
                            value = strokeMm,
                            onValueChange = { strokeMm = it; isSaved = false },
                            label = "Strok Mesafesi (s)",
                            unitSuffix = "mm",
                            testTag = "input_stroke_mm"
                        )
                        KaplanNumberField(
                            value = pressureBar,
                            onValueChange = { pressureBar = it; isSaved = false },
                            label = "Çalışma Basıncı (P)",
                            unitSuffix = "bar",
                            testTag = "input_pressure_bar"
                        )
                        KaplanNumberField(
                            value = strokeTimeSec,
                            onValueChange = { strokeTimeSec = it; isSaved = false },
                            label = "Strok Süresi (t)",
                            unitSuffix = "saniye",
                            testTag = "input_stroke_time"
                        )
                    }
                }
                }
            },
            rightContent = {
                // Results Card
                item {
                val items = buildList {
                    add(Pair("İtme Alanı (A₁)", "${String.format("%.2f", result.pushAreaCm2)} cm²"))
                    if (isDoubleActing) {
                        add(Pair("Çekme Alanı (A₂)", "${String.format("%.2f", result.pullAreaCm2)} cm²"))
                    }
                    add(Pair("İtme Kuvveti (F_itme)", "${String.format("%.2f", result.pushForceKn)} kN (${String.format("%.1f", result.pushForceKg)} kgf)"))
                    if (isDoubleActing) {
                        add(Pair("Çekme Kuvveti (F_çekme)", "${String.format("%.2f", result.pullForceKn)} kN (${String.format("%.1f", result.pullForceKg)} kgf)"))
                    }
                    add(Pair("Silindir Hacmi", "${String.format("%.3f", result.chamberVolumeLiters)} Litre (${String.format("%.1f", result.chamberVolumeLiters * 1000)} cm³)"))
                    add(Pair("Piston Hızı (v = s/t)", "${String.format("%.2f", result.speedMPerSec)} m/s (${String.format("%.0f", result.speedMPerSec * 1000)} mm/s)"))
                    add(Pair("Gerekli Akışkan Debisi (Q)", "${String.format("%.1f", result.requiredFlowLPerMin)} L/dk"))
                    add(Pair("Serbest Hava Tüketimi (Pnömatik)", "${String.format("%.2f", result.airConsumptionLiters)} Litre ANR"))
                }

                ResultCard(
                    title = "Silindir Hesaplama Sonuçları",
                    primaryResultLabel = "Maksimum İtme Kuvveti",
                    primaryResultValue = "${String.format("%.2f", result.pushForceKn)} kN (${String.format("%.0f", result.pushForceKg)} kg)",
                    items = items,
                    formulaSteps = result.formulaSteps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "Silindir: Ø$pD mm, $pr bar",
                                    category = "Piston",
                                    inputSummary = "D=$pD mm, d=$rD mm, Strok=$str mm, P=$pr bar",
                                    resultSummary = "F_itme = ${String.format("%.2f", result.pushForceKn)} kN, Debi = ${String.format("%.1f", result.requiredFlowLPerMin)} L/dk",
                                    formulaUsed = "F = P × A, Q = A × v, V = A × s",
                                    calculationSteps = result.formulaSteps
                                )
                            )
                            isSaved = true
                            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGeneratePdf = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "Hidrolik & Pnömatik Silindir Hesaplama Raporu",
                            category = "Piston ve Silindir",
                            inputs = listOf(
                                Pair("Piston Çapı (D)", "$pD mm"),
                                Pair("Mil Çapı (d)", "$rD mm"),
                                Pair("Strok (s)", "$str mm"),
                                Pair("Çalışma Basıncı (P)", "$pr bar"),
                                Pair("Strok Süresi", "$time s"),
                                Pair("Çalışma Tipi", if (isDoubleActing) "Çift Etkili" else "Tek Etkili")
                            ),
                            formulas = listOf(
                                "F_itme = P × A_itme = P × (π·D² / 4)",
                                "F_çekme = P × A_çekme = P × (π·(D² - d²) / 4)",
                                "Q = A × v, v = s / t",
                                "V = A × s"
                            ),
                            steps = result.formulaSteps.lines(),
                            results = items,
                            technicalNotes = "Piston hızı ve contaların aşınma ömrü için hidrolikte max hız 0.5 m/s, pnömatikte 1.5 m/s geçmemesi tavsiye edilir."
                        )
                    }
                )
            }
            }
        )
        }
    }
}
