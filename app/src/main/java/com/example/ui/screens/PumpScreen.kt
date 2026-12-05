package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.launch

@Composable
fun PumpScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("pump") }
    val pMap = historyPrefill?.params.orEmpty()

    var flowM3H by remember { mutableStateOf(pMap["q"] ?: "25") }
    var headM by remember { mutableStateOf(pMap["h"] ?: "45") }
    var densityKgM3 by remember { mutableStateOf(pMap["ρ"] ?: pMap["rho"] ?: "1000") } // Su
    var pumpEfficiency by remember { mutableStateOf("75") } // %
    var motorEfficiency by remember { mutableStateOf("90") } // %
    var pipeDiameterMm by remember { mutableStateOf("50") }
    var isSaved by remember { mutableStateOf(false) }

    val q = flowM3H.toDoubleOrNull() ?: 25.0
    val h = headM.toDoubleOrNull() ?: 45.0
    val rho = densityKgM3.toDoubleOrNull() ?: 1000.0
    val etaP = pumpEfficiency.toDoubleOrNull() ?: 75.0
    val etaM = motorEfficiency.toDoubleOrNull() ?: 90.0
    val d = pipeDiameterMm.toDoubleOrNull() ?: 50.0

    val res = remember(q, h, rho, etaP, etaM, d) {
        HydraulicCalculator.calculatePump(q, h, rho, etaP, etaM, d)
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Pompa Hesaplamaları",
            subtitle = "GÜÇ, VERİM, BASINÇ VE POMPA SEÇİMİ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftContent = {
                item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Akışkan ve Tesisat Değerleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        KaplanNumberField(
                            value = flowM3H,
                            onValueChange = { flowM3H = it; isSaved = false },
                            label = "Hacimsel Debi (Q)",
                            unitSuffix = "m³/h",
                            testTag = "input_pump_flow"
                        )
                        KaplanNumberField(
                            value = headM,
                            onValueChange = { headM = it; isSaved = false },
                            label = "Basma Yüksekliği (H)",
                            unitSuffix = "mSS (metre)",
                            testTag = "input_pump_head"
                        )
                        KaplanNumberField(
                            value = densityKgM3,
                            onValueChange = { densityKgM3 = it; isSaved = false },
                            label = "Akışkan Yoğunluğu (ρ)",
                            unitSuffix = "kg/m³",
                            testTag = "input_pump_density",
                            helperText = "Su: 1000 kg/m³, Hidrolik Yağ: ~880 kg/m³"
                        )
                        KaplanNumberField(
                            value = pumpEfficiency,
                            onValueChange = { pumpEfficiency = it; isSaved = false },
                            label = "Pompa Hidrolik Verimi (η_pompa)",
                            unitSuffix = "%",
                            testTag = "input_pump_eff"
                        )
                        KaplanNumberField(
                            value = motorEfficiency,
                            onValueChange = { motorEfficiency = it; isSaved = false },
                            label = "Elektrik Motoru Verimi (η_motor)",
                            unitSuffix = "%",
                            testTag = "input_motor_eff"
                        )
                        KaplanNumberField(
                            value = pipeDiameterMm,
                            onValueChange = { pipeDiameterMm = it; isSaved = false },
                            label = "Basma Borusu İç Çapı (d)",
                            unitSuffix = "mm",
                            testTag = "input_pump_pipe_d"
                        )
                    }
                }
                }
            },
            rightContent = {
                item {
                val items = listOf(
                    Pair("Hidrolik Güç (P_hid = ρ·g·Q·H)", "${String.format("%.2f", res.hydraulicPowerKw)} kW (${String.format("%.2f", res.hydraulicPowerKw * 1.36)} HP)"),
                    Pair("Pompa Mil Gücü (P_mil)", "${String.format("%.2f", res.shaftPowerKw)} kW"),
                    Pair("Elektrik Motor Güç Talebi", "${String.format("%.2f", res.electricMotorInputKw)} kW"),
                    Pair("Basınç Farkı (ΔP)", "${String.format("%.2f", res.pressureDiffBar)} bar (${String.format("%.0f", res.pressureDiffBar * 100)} kPa)"),
                    Pair("Boru İçi Akış Hızı (v)", "${String.format("%.2f", res.fluidVelocityMPerSec)} m/s"),
                    Pair("Debi (Litre/dakika)", "${String.format("%.1f", res.flowLitersPerMin)} L/dk"),
                    Pair("Pompa Tipi Tavsiyesi", res.pumpTypeRecommendation)
                )

                ResultCard(
                    title = "Pompa & Motor Seçim Sonuçları",
                    primaryResultLabel = "Gerekli Elektrik Motor Gücü",
                    primaryResultValue = "${String.format("%.2f", res.electricMotorInputKw)} kW (${String.format("%.1f", res.electricMotorInputKw * 1.36)} HP)",
                    items = items,
                    formulaSteps = res.formulaSteps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "Pompa: $q m³/h @ $h m",
                                    category = "Pompa",
                                    inputSummary = "Q=$q m³/h, H=$h m, ρ=$rho kg/m³",
                                    resultSummary = "P_elek = ${String.format("%.2f", res.electricMotorInputKw)} kW, ΔP = ${String.format("%.2f", res.pressureDiffBar)} bar",
                                    formulaUsed = "P_hid = ρ·g·Q·H, P_mil = P_hid / η_pompa",
                                    calculationSteps = res.formulaSteps
                                )
                            )
                            isSaved = true
                            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onGeneratePdf = {
                        PdfReportGenerator.generateAndShareReport(
                            context = context,
                            calculationTitle = "Pompa ve Hidrolik Güç Raporu",
                            category = "Pompa Hesaplamaları",
                            inputs = listOf(
                                Pair("Debi (Q)", "$q m³/h (${String.format("%.1f", res.flowLitersPerMin)} L/dk)"),
                                Pair("Basma Yüksekliği (H)", "$h mSS"),
                                Pair("Yoğunluk (ρ)", "$rho kg/m³"),
                                Pair("Pompa Verimi (η)", "%$etaP"),
                                Pair("Motor Verimi (η)", "%$etaM"),
                                Pair("Boru Çapı", "$d mm")
                            ),
                            formulas = listOf(
                                "P_hid = ρ × g × Q × H (Watt)",
                                "P_mil = P_hid / η_pompa",
                                "P_elek = P_mil / η_motor",
                                "ΔP = ρ × g × H",
                                "v = 4Q / (π·d²)"
                            ),
                            steps = res.formulaSteps.lines(),
                            results = items,
                            technicalNotes = res.pumpTypeRecommendation
                        )
                    }
                )
            }
            }
        )
        }
    }
}
