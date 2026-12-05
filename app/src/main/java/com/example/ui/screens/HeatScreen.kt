package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.HeatCalculator
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

@Composable
fun HeatScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("heat") }
    val pMap = historyPrefill?.params.orEmpty()

    var selectedTabIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Isı Enerjisi (Q=mcΔT)", "Isıl Genleşme (ΔL)", "İletim (Fourier)", "Taşınım (Newton)")

    // Tab 0 State: Q = mcΔT
    var massKg by remember { mutableStateOf(pMap["m"] ?: "100") }
    var specificHeat by remember { mutableStateOf(pMap["c"] ?: "4186") } // Su
    var deltaTCelsius by remember { mutableStateOf(pMap["δt"] ?: pMap["dt"] ?: "40") }
    var durationSec by remember { mutableStateOf("1800") }

    // Tab 1 State: Isıl Genleşme
    var lengthMeters by remember { mutableStateOf("6") }
    var alphaVal by remember { mutableStateOf("12") } // 10^-6
    var deltaTExp by remember { mutableStateOf("60") }

    // Tab 2 State: Fourier İletim
    var kThermal by remember { mutableStateOf("50") } // Çelik 50 W/mK
    var areaM2 by remember { mutableStateOf("2") }
    var thicknessM by remember { mutableStateOf("0.02") }
    var deltaTFourier by remember { mutableStateOf("80") }

    // Tab 3 State: Newton Taşınım
    var hConvection by remember { mutableStateOf("25") } // Hava doğal/zorlanmış
    var areaConv by remember { mutableStateOf("1.5") }
    var deltaTConv by remember { mutableStateOf("50") }

    var isSaved by remember { mutableStateOf(false) }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Sıcaklık ve Isı",
            subtitle = "ENERJİ, GENLEŞME VE ISI TRANSFERİ",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B0D11)),
            contentAlignment = Alignment.TopCenter
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color(0xFF0B0D11),
                contentColor = Color.White,
                edgePadding = layoutInfo.horizontalPadding,
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth(),
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = KaplanOrangePrimary,
                        height = 2.5.dp
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index; isSaved = false },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTabIndex == index) KaplanOrangePrimary else Color(0xFF9CA3AF),
                                fontSize = 12.5.sp
                            )
                        }
                    )
                }
            }
        }

        when (selectedTabIndex) {
            0 -> ResponsiveCalculatorLayout(
                leftContent = {
                    // Q = m * c * ΔT
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Isı Enerjisi Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                KaplanNumberField(
                                    value = massKg,
                                    onValueChange = { massKg = it; isSaved = false },
                                    label = "Kütle (m)",
                                    unitSuffix = "kg",
                                    testTag = "input_heat_mass"
                                )
                                KaplanNumberField(
                                    value = specificHeat,
                                    onValueChange = { specificHeat = it; isSaved = false },
                                    label = "Özgül Isı (c)",
                                    unitSuffix = "J/(kg·K)",
                                    testTag = "input_heat_c",
                                    helperText = "Su: 4186, Çelik: 460, Alüminyum: 900 J/(kg·K)"
                                )
                                KaplanNumberField(
                                    value = deltaTCelsius,
                                    onValueChange = { deltaTCelsius = it; isSaved = false },
                                    label = "Sıcaklık Farkı (ΔT)",
                                    unitSuffix = "°C",
                                    testTag = "input_heat_dt"
                                )
                                KaplanNumberField(
                                    value = durationSec,
                                    onValueChange = { durationSec = it; isSaved = false },
                                    label = "Hedef Isıtma Süresi (t)",
                                    unitSuffix = "saniye",
                                    testTag = "input_heat_time",
                                    helperText = "1 saat = 3600 sn, 30 dk = 1800 sn"
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        val m = massKg.toDoubleOrNull() ?: 100.0
                        val c = specificHeat.toDoubleOrNull() ?: 4186.0
                        val dt = deltaTCelsius.toDoubleOrNull() ?: 40.0
                        val t = durationSec.toDoubleOrNull() ?: 1800.0

                        val res = HeatCalculator.calculateHeatEnergy(m, c, dt, t)

                        val items = listOf(
                            Pair("Gereken Isı Enerjisi (kJ)", "${String.format("%.1f", res.heatEnergyKiloJoules)} kJ"),
                            Pair("Kalori Karşılığı (kcal)", "${String.format("%.1f", res.heatEnergyKcal)} kcal"),
                            Pair("Elektrik Enerjisi Karşılığı", "${String.format("%.2f", res.heatEnergyKiloJoules / 3600.0)} kWh"),
                            Pair("Gereken Isıtıcı Gücü (P = Q/t)", "${String.format("%.2f", res.heatingPowerKw)} kW")
                        )

                        ResultCard(
                            title = "Isı Enerjisi Sonuçları",
                            primaryResultLabel = "Toplam Isı Enerjisi (Q)",
                            primaryResultValue = "${String.format("%.1f", res.heatEnergyKiloJoules)} kJ",
                            items = items,
                            formulaSteps = res.formulaSteps,
                            isSaved = isSaved,
                            onSaveToHistory = {
                                coroutineScope.launch {
                                    repository.save(
                                        CalculationEntity(
                                            title = "Isı Enerjisi: ${String.format("%.0f", res.heatEnergyKiloJoules)} kJ",
                                            category = "Isı",
                                            inputSummary = "m=$m kg, c=$c J/kgK, ΔT=$dt °C",
                                            resultSummary = "Q = ${String.format("%.1f", res.heatEnergyKiloJoules)} kJ, P = ${String.format("%.2f", res.heatingPowerKw)} kW",
                                            formulaUsed = "Q = m × c × ΔT, P = Q / t",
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
                                    calculationTitle = "Isı Enerjisi ve Isıtıcı Güç Raporu",
                                    category = "Termodinamik",
                                    inputs = listOf(
                                        Pair("Kütle (m)", "$m kg"),
                                        Pair("Özgül Isı (c)", "$c J/(kg·K)"),
                                        Pair("Sıcaklık Değişimi (ΔT)", "$dt °C"),
                                        Pair("Isıtma Süresi", "$t saniye")
                                    ),
                                    formulas = listOf("Q = m × c × ΔT", "P = Q / t"),
                                    steps = res.formulaSteps.lines(),
                                    results = items,
                                    technicalNotes = "Sistemdeki ısı kayıpları için ısıtıcı gücüne %15 - 25 güvenlik payı eklenmesi önerilir."
                                )
                            }
                        )
                    }
                }
            )
            1 -> ResponsiveCalculatorLayout(
                leftContent = {
                    // Isıl Genleşme
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Doğrusal Isıl Genleşme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                KaplanNumberField(
                                    value = lengthMeters,
                                    onValueChange = { lengthMeters = it; isSaved = false },
                                    label = "İlk Parça Boyu (L₀)",
                                    unitSuffix = "metre",
                                    testTag = "input_exp_l0"
                                )
                                KaplanNumberField(
                                    value = alphaVal,
                                    onValueChange = { alphaVal = it; isSaved = false },
                                    label = "Isıl Genleşme Katsayısı (α)",
                                    unitSuffix = "× 10⁻⁶ 1/K",
                                    testTag = "input_exp_alpha",
                                    helperText = "Çelik: 12, Alüminyum: 23, Bakır: 17, Titanyum: 8.8"
                                )
                                KaplanNumberField(
                                    value = deltaTExp,
                                    onValueChange = { deltaTExp = it; isSaved = false },
                                    label = "Sıcaklık Değişimi (ΔT)",
                                    unitSuffix = "°C",
                                    testTag = "input_exp_dt"
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        val l0 = lengthMeters.toDoubleOrNull() ?: 6.0
                        val alpha = alphaVal.toDoubleOrNull() ?: 12.0
                        val dt = deltaTExp.toDoubleOrNull() ?: 60.0

                        val res = HeatCalculator.calculateThermalExpansion(l0, alpha, dt)

                        val items = listOf(
                            Pair("Boyca Uzama (ΔL)", "${String.format("%.3f", res.deltaLengthMm)} mm"),
                            Pair("Yeni Toplam Boy (L)", "${String.format("%.5f", res.finalLengthMeters)} metre"),
                            Pair("Hacimsel Genleşme Yüzdesi (γ ≈ 3α)", "%${String.format("%.3f", res.volumetricExpansionPercent)}")
                        )

                        ResultCard(
                            title = "Isıl Genleşme Analizi",
                            primaryResultLabel = "Boyca Uzama Miktarı (ΔL)",
                            primaryResultValue = "${String.format("%.3f", res.deltaLengthMm)} mm",
                            items = items,
                            formulaSteps = res.formulaSteps
                        )
                    }
                }
            )
            2 -> ResponsiveCalculatorLayout(
                leftContent = {
                    // Fourier İletim
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Fourier İletimle Isı Transferi (Kondüksiyon)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                KaplanNumberField(
                                    value = kThermal,
                                    onValueChange = { kThermal = it },
                                    label = "Isıl İletkenlik Katsayısı (k)",
                                    unitSuffix = "W/(m·K)",
                                    testTag = "input_cond_k"
                                )
                                KaplanNumberField(
                                    value = areaM2,
                                    onValueChange = { areaM2 = it },
                                    label = "Yüzey Alanı (A)",
                                    unitSuffix = "m²",
                                    testTag = "input_cond_a"
                                )
                                KaplanNumberField(
                                    value = thicknessM,
                                    onValueChange = { thicknessM = it },
                                    label = "Duvar Kalınlığı (L)",
                                    unitSuffix = "metre",
                                    testTag = "input_cond_l"
                                )
                                KaplanNumberField(
                                    value = deltaTFourier,
                                    onValueChange = { deltaTFourier = it },
                                    label = "İki Yüzey Arası Sıcaklık Farkı (ΔT)",
                                    unitSuffix = "°C",
                                    testTag = "input_cond_dt"
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        val k = kThermal.toDoubleOrNull() ?: 50.0
                        val a = areaM2.toDoubleOrNull() ?: 2.0
                        val l = thicknessM.toDoubleOrNull() ?: 0.02
                        val dt = deltaTFourier.toDoubleOrNull() ?: 80.0

                        val res = HeatCalculator.calculateConduction(k, a, l, dt)

                        val items = listOf(
                            Pair("Isı İletim Oranı (q)", "${String.format("%.1f", res.heatRateWatts)} Watt"),
                            Pair("Isı İletim Oranı (kW)", "${String.format("%.2f", res.heatRateKiloWatts)} kW"),
                            Pair("Saatlik Isı Transferi", "${String.format("%.1f", res.heatRateKcalPerHour)} kcal/h")
                        )

                        ResultCard(
                            title = "Fourier İletim Sonuçları",
                            primaryResultLabel = "Isı Akışı (q)",
                            primaryResultValue = "${String.format("%.2f", res.heatRateKiloWatts)} kW",
                            items = items,
                            formulaSteps = res.formulaSteps
                        )
                    }
                }
            )
            3 -> ResponsiveCalculatorLayout(
                leftContent = {
                    // Newton Taşınım
                    item {
                        KaplanMetallicCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Newton Taşınımla Isı Transferi (Konveksiyon)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(6.dp))

                                KaplanNumberField(
                                    value = hConvection,
                                    onValueChange = { hConvection = it },
                                    label = "Taşınım Isı Transfer Katsayısı (h)",
                                    unitSuffix = "W/(m²·K)",
                                    testTag = "input_conv_h",
                                    helperText = "Doğal hava: 5-25, Zorlanmış hava: 25-250, Sıvı: 500-10000"
                                )
                                KaplanNumberField(
                                    value = areaConv,
                                    onValueChange = { areaConv = it },
                                    label = "Yüzey Alanı (A)",
                                    unitSuffix = "m²",
                                    testTag = "input_conv_a"
                                )
                                KaplanNumberField(
                                    value = deltaTConv,
                                    onValueChange = { deltaTConv = it },
                                    label = "Yüzey - Akışkan Sıcaklık Farkı (ΔT)",
                                    unitSuffix = "°C",
                                    testTag = "input_conv_dt"
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        val h = hConvection.toDoubleOrNull() ?: 25.0
                        val a = areaConv.toDoubleOrNull() ?: 1.5
                        val dt = deltaTConv.toDoubleOrNull() ?: 50.0

                        val res = HeatCalculator.calculateConvection(h, a, dt)

                        val items = listOf(
                            Pair("Taşınım Isı Transfer Hızı (q)", "${String.format("%.1f", res.heatRateWatts)} Watt"),
                            Pair("Taşınım Gücü (kW)", "${String.format("%.2f", res.heatRateKiloWatts)} kW"),
                            Pair("Saatlik Isı Kaybı", "${String.format("%.1f", res.heatRateKcalPerHour)} kcal/h")
                        )

                        ResultCard(
                            title = "Newton Taşınım Sonuçları",
                            primaryResultLabel = "Taşınım Gücü (q)",
                            primaryResultValue = "${String.format("%.2f", res.heatRateKiloWatts)} kW",
                            items = items,
                            formulaSteps = res.formulaSteps
                        )
                    }
                }
            )
        }
        }
    }
}
