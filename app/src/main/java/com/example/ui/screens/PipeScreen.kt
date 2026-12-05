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
import com.example.domain.calculations.PipeFlowCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import kotlinx.coroutines.launch

@Composable
fun PipeScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("pipe") }
    val pMap = historyPrefill?.params.orEmpty()

    var diameterMm by remember { mutableStateOf(pMap["d"] ?: "50") }
    var lengthM by remember { mutableStateOf(pMap["l"] ?: "100") }
    var flowM3H by remember { mutableStateOf(pMap["q"] ?: "20") }
    var densityKgM3 by remember { mutableStateOf(pMap["ρ"] ?: pMap["rho"] ?: "1000") }
    var viscosityCSt by remember { mutableStateOf("1.0") }
    var roughnessMm by remember { mutableStateOf("0.045") } // Ticari çelik

    var elbow90 by remember { mutableStateOf("4") }
    var elbow45 by remember { mutableStateOf("2") }
    var ballValve by remember { mutableStateOf("2") }
    var gateValve by remember { mutableStateOf("1") }
    var checkValve by remember { mutableStateOf("1") }
    var filterLossBar by remember { mutableStateOf("0.2") }

    var isSaved by remember { mutableStateOf(false) }

    val d = diameterMm.toDoubleOrNull() ?: 50.0
    val l = lengthM.toDoubleOrNull() ?: 100.0
    val q = flowM3H.toDoubleOrNull() ?: 20.0
    val rho = densityKgM3.toDoubleOrNull() ?: 1000.0
    val nu = viscosityCSt.toDoubleOrNull() ?: 1.0
    val eps = roughnessMm.toDoubleOrNull() ?: 0.045

    val e90 = elbow90.toIntOrNull() ?: 0
    val e45 = elbow45.toIntOrNull() ?: 0
    val bv = ballValve.toIntOrNull() ?: 0
    val gv = gateValve.toIntOrNull() ?: 0
    val cv = checkValve.toIntOrNull() ?: 0
    val fl = filterLossBar.toDoubleOrNull() ?: 0.0

    val res = remember(d, l, q, rho, nu, eps, e90, e45, bv, gv, cv, fl) {
        PipeFlowCalculator.calculatePipeLoss(
            innerDiameterMm = d,
            lengthMeters = l,
            flowRateM3PerHour = q,
            fluidDensityKgM3 = rho,
            kinematicViscosityCSt = nu,
            roughnessMm = eps,
            elbow90Count = e90,
            elbow45Count = e45,
            ballValveCount = bv,
            gateValveCount = gv,
            checkValveCount = cv,
            filterLossBar = fl
        )
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Boru & Basınç Kaybı",
            subtitle = "DARCY-WEISBACH VE YEREL DİRENÇLER",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        ResponsiveCalculatorLayout(
            leftContent = {
                item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Boru ve Akışkan Özellikleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        KaplanNumberField(
                            value = diameterMm,
                            onValueChange = { diameterMm = it; isSaved = false },
                            label = "Boru İç Çapı (d)",
                            unitSuffix = "mm",
                            testTag = "input_pipe_d"
                        )
                        KaplanNumberField(
                            value = lengthM,
                            onValueChange = { lengthM = it; isSaved = false },
                            label = "Boru Toplam Boyu (L)",
                            unitSuffix = "metre",
                            testTag = "input_pipe_len"
                        )
                        KaplanNumberField(
                            value = flowM3H,
                            onValueChange = { flowM3H = it; isSaved = false },
                            label = "Debi (Q)",
                            unitSuffix = "m³/h",
                            testTag = "input_pipe_flow"
                        )
                        KaplanNumberField(
                            value = viscosityCSt,
                            onValueChange = { viscosityCSt = it; isSaved = false },
                            label = "Kinematik Viskozite (ν)",
                            unitSuffix = "cSt (mm²/s)",
                            testTag = "input_pipe_viscosity",
                            helperText = "Su (20°C): 1.0 cSt, Hidrolik Yağ (VG 46): ~46 cSt"
                        )
                        KaplanNumberField(
                            value = roughnessMm,
                            onValueChange = { roughnessMm = it; isSaved = false },
                            label = "Boru Yüzey Pürüzlülüğü (ε)",
                            unitSuffix = "mm",
                            testTag = "input_pipe_roughness",
                            helperText = "Ticari Çelik: 0.045 mm, Plastik: 0.007 mm"
                        )
                    }
                }
            }

            // Minor Losses (Elbows & Valves)
            item {
                KaplanMetallicCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Yerel Kayıp Elemanları (Armatür & Vana)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = elbow90,
                                    onValueChange = { elbow90 = it; isSaved = false },
                                    label = "90° Dirsek Adedi",
                                    unitSuffix = "adet",
                                    testTag = "input_elbow_90",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = elbow45,
                                    onValueChange = { elbow45 = it; isSaved = false },
                                    label = "45° Dirsek Adedi",
                                    unitSuffix = "adet",
                                    testTag = "input_elbow_45",
                                    modifier = mod
                                )
                            }
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = ballValve,
                                    onValueChange = { ballValve = it; isSaved = false },
                                    label = "Küresel Vana",
                                    unitSuffix = "adet",
                                    testTag = "input_ball_valve",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = checkValve,
                                    onValueChange = { checkValve = it; isSaved = false },
                                    label = "Çekvalf Adedi",
                                    unitSuffix = "adet",
                                    testTag = "input_check_valve",
                                    modifier = mod
                                )
                            }
                        )

                        KaplanNumberField(
                            value = filterLossBar,
                            onValueChange = { filterLossBar = it; isSaved = false },
                            label = "Filtre / Cihaz Ek Direnci",
                            unitSuffix = "bar",
                            testTag = "input_filter_loss"
                        )
                    }
                }
                }
            },
            rightContent = {
                item {
                val items = listOf(
                    Pair("Akış Hızı (v = 4Q/πd²)", "${String.format("%.2f", res.flowVelocityMPerSec)} m/s"),
                    Pair("Reynolds Sayısı (Re)", "${String.format("%.0f", res.reynoldsNumber)} (${res.flowRegime.titleTr})"),
                    Pair("Darcy Sürtünme Faktörü (f)", String.format("%.4f", res.frictionFactor)),
                    Pair("Düz Boru Kaybı (hf)", "${String.format("%.2f", res.majorLossMeters)} mSS"),
                    Pair("Yerel Armatür Kaybı (hm)", "${String.format("%.2f", res.minorLossMeters)} mSS"),
                    Pair("Toplam Basınç Kaybı (mSS)", "${String.format("%.2f", res.totalLossMeters)} mSS"),
                    Pair("Toplam Basınç Kaybı (kPa)", "${String.format("%.1f", res.totalLossKpa)} kPa")
                )

                ResultCard(
                    title = "Boru Hattı Basınç Düşüşü",
                    primaryResultLabel = "Toplam Basınç Kaybı (ΔP)",
                    primaryResultValue = "${String.format("%.3f", res.totalLossBar)} bar",
                    items = items,
                    formulaSteps = res.formulaSteps,
                    isSaved = isSaved,
                    onSaveToHistory = {
                        coroutineScope.launch {
                            repository.save(
                                CalculationEntity(
                                    title = "Boru Kaybı: Ø$d mm, $l m",
                                    category = "Boru",
                                    inputSummary = "d=$d mm, L=$l m, Q=$q m³/h",
                                    resultSummary = "ΔP = ${String.format("%.3f", res.totalLossBar)} bar, v = ${String.format("%.2f", res.flowVelocityMPerSec)} m/s",
                                    formulaUsed = "hf = f·(L/d)·(v²/2g), Re = v·d/ν",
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
                            calculationTitle = "Boru Hattı ve Hidrolik Direnç Raporu",
                            category = "Boru Hesaplamaları",
                            inputs = listOf(
                                Pair("Boru İç Çapı (d)", "$d mm"),
                                Pair("Boru Boyu (L)", "$l m"),
                                Pair("Debi (Q)", "$q m³/h"),
                                Pair("Viskozite (ν)", "$nu cSt"),
                                Pair("Pürüzlülük (ε)", "$eps mm"),
                                Pair("Fiting ve Vana Kayıpları", "$e90 adet 90° dirsek, $bv vana, $cv çekvalf")
                            ),
                            formulas = listOf(
                                "Re = v × d / ν",
                                "Darcy-Weisbach: hf = f × (L/d) × (v² / 2g)",
                                "Yerel Kayıplar: hm = ΣK × (v² / 2g)",
                                "ΔP_toplam = ρ × g × (hf + hm)"
                            ),
                            steps = res.formulaSteps.lines(),
                            results = items,
                            technicalNotes = "Ekonomik boru çapı için emiş hatlarında v ≤ 1.5 m/s, basma hatlarında v = 2.0 - 4.0 m/s aralığı önerilir."
                        )
                    }
                )
            }
            }
        )
        }
    }
}
