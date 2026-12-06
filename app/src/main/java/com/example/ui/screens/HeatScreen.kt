package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.HeatMassUnit
import com.example.domain.calculations.HeatPhaseChangeType
import com.example.domain.calculations.HeatTimeUnit
import com.example.domain.calculations.TemperatureUnit
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch

private enum class HeatEnergySubMode { SENSIBLE_LATENT, EQUILIBRIUM }
private enum class HeatTempInputMode { DELTA_T, T1_T2 }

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

    val tabs = listOf(
        "Isı Enerjisi & Denge",
        "Isıl Genleşme (ΔL)",
        "İletim (Fourier)",
        "Taşınım (Newton)",
        "Işınım (Stefan-Boltzmann)",
        "Isı Kaybı & Yalıtım"
    )
    var selectedTabIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    // Tab 0 State: Q = mcΔT + Gizli Isı + Isıl Denge
    var energySubMode by remember { mutableStateOf(HeatEnergySubMode.SENSIBLE_LATENT) }
    var tempInputMode by remember { mutableStateOf(HeatTempInputMode.DELTA_T) }
    var energyTempUnit by remember { mutableStateOf(TemperatureUnit.CELSIUS) }
    var massUnit by remember { mutableStateOf(HeatMassUnit.KG) }
    var timeUnit by remember { mutableStateOf(HeatTimeUnit.SECONDS) }

    var massKg by remember { mutableStateOf(pMap["m"] ?: "100") }
    var specificHeat by remember { mutableStateOf(pMap["c"] ?: "4186") }
    var deltaTCelsius by remember { mutableStateOf(pMap["δt"] ?: pMap["dt"] ?: "40") }
    var t1Str by remember { mutableStateOf("20") }
    var t2Str by remember { mutableStateOf("60") }
    var durationSec by remember { mutableStateOf("1800") }
    var phaseChangeType by remember { mutableStateOf(HeatPhaseChangeType.NONE) }
    var latentHeatKjKg by remember { mutableStateOf("2257") }
    var phaseFractionStr by remember { mutableStateOf("1.0") }
    var ambientLossPctStr by remember { mutableStateOf("0") }
    var energyMaterialNote by remember { mutableStateOf("Su (Sıvı, 20 °C / 1 atm referansı: c=4186 J/kg·K)") }

    // Tab 0 Equilibrium State
    var eqM1Str by remember { mutableStateOf("50") }
    var eqC1Str by remember { mutableStateOf("4186") }
    var eqT1Str by remember { mutableStateOf("80") }
    var eqM2Str by remember { mutableStateOf("30") }
    var eqC2Str by remember { mutableStateOf("4186") }
    var eqT2Str by remember { mutableStateOf("20") }
    var eqLossKjStr by remember { mutableStateOf("0") }

    // Tab 1 State: Isıl Genleşme
    var lengthMeters by remember { mutableStateOf("6") }
    var alphaVal by remember { mutableStateOf("12") }
    var deltaTExp by remember { mutableStateOf("60") }
    var expMaterialNote by remember { mutableStateOf("Karbon Çeliği (~20 °C referans α=12×10⁻⁶ 1/K)") }

    // Tab 2 State: Fourier İletim
    var kThermal by remember { mutableStateOf("50") }
    var areaM2 by remember { mutableStateOf("2") }
    var thicknessM by remember { mutableStateOf("0.02") }
    var deltaTFourier by remember { mutableStateOf("80") }

    // Tab 3 State: Newton Taşınım
    var hConvection by remember { mutableStateOf("10") }
    var areaConv by remember { mutableStateOf("1.5") }
    var deltaTConv by remember { mutableStateOf("50") }

    // Tab 4 State: Stefan-Boltzmann Işınım
    var radEpsStr by remember { mutableStateOf("0.79") }
    var radAreaStr by remember { mutableStateOf("2.0") }
    var radTsStr by remember { mutableStateOf("150") }
    var radTSurrStr by remember { mutableStateOf("25") }
    var radTempUnit by remember { mutableStateOf(TemperatureUnit.CELSIUS) }
    var radSurfaceNote by remember { mutableStateOf("Oksitli karbon çeliği referans yüzeyi (ε≈0.79)") }

    // Tab 5 State: Toplam Isı Kaybı & Yalıtım
    var lossTempUnit by remember { mutableStateOf(TemperatureUnit.CELSIUS) }
    var lossTInStr by remember { mutableStateOf("180") }
    var lossTOutStr by remember { mutableStateOf("20") }
    var lossAreaStr by remember { mutableStateOf("4.0") }
    var lossWallKStr by remember { mutableStateOf("50") }
    var lossWallMmStr by remember { mutableStateOf("6") }
    var lossHInStr by remember { mutableStateOf("15") }
    var lossHOutStr by remember { mutableStateOf("20") }
    var lossIncludeRad by remember { mutableStateOf(true) }
    var lossEpsStr by remember { mutableStateOf("0.85") }
    var lossInsKStr by remember { mutableStateOf("0.040") }
    var lossTargetWStr by remember { mutableStateOf("500") }
    var lossEffPctStr by remember { mutableStateOf("90") }

    var isSaved by remember { mutableStateOf(false) }

    val saveToHistoryFn: (String, String, String, String) -> Unit = { title, inputSum, resSum, steps ->
        coroutineScope.launch {
            repository.save(
                CalculationEntity(
                    title = title,
                    category = "Isı",
                    inputSummary = inputSum,
                    resultSummary = resSum,
                    formulaUsed = "Termodinamik & Isı Transferi",
                    calculationSteps = steps
                )
            )
            isSaved = true
            Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
        }
    }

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
                    .background(Color(0xFF0B0C0F)),
                contentAlignment = Alignment.TopCenter
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color(0xFF0B0C0F),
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
                0 -> {
                    if (energySubMode == HeatEnergySubMode.SENSIBLE_LATENT) {
                        val mRaw = parseStrictHeatDouble(massKg)
                        val c = parseStrictHeatDouble(specificHeat)
                        val tRaw = parseStrictHeatDouble(durationSec)
                        val lossPct = parseStrictHeatDouble(ambientLossPctStr)
                        val latentVal = if (phaseChangeType == HeatPhaseChangeType.NONE) 0.0 else parseStrictHeatDouble(latentHeatKjKg)
                        val phaseFrac = if (phaseChangeType == HeatPhaseChangeType.NONE) 1.0 else parseStrictHeatDouble(phaseFractionStr)

                        val dtCelsiusResolved: Double?
                        val t1Celsius: Double?
                        val t2Celsius: Double?
                        val dtInvalid: Boolean
                        val t1Invalid: Boolean
                        val t2Invalid: Boolean

                        if (tempInputMode == HeatTempInputMode.DELTA_T) {
                            val dtRaw = parseStrictHeatDouble(deltaTCelsius)
                            dtCelsiusResolved = dtRaw?.let {
                                if (energyTempUnit == TemperatureUnit.FAHRENHEIT) it * (5.0 / 9.0) else it
                            }
                            t1Celsius = null
                            t2Celsius = null
                            dtInvalid = dtRaw == null
                            t1Invalid = false
                            t2Invalid = false
                        } else {
                            val t1Raw = parseStrictHeatDouble(t1Str)
                            val t2Raw = parseStrictHeatDouble(t2Str)
                            val k1 = t1Raw?.let { HeatCalculator.toKelvin(it, energyTempUnit) }
                            val k2 = t2Raw?.let { HeatCalculator.toKelvin(it, energyTempUnit) }
                            t1Invalid = k1 == null
                            t2Invalid = k2 == null
                            dtInvalid = t1Invalid || t2Invalid
                            t1Celsius = k1?.minus(273.15)
                            t2Celsius = k2?.minus(273.15)
                            dtCelsiusResolved = if (k1 != null && k2 != null) k2 - k1 else null
                        }

                        val mInvalid = mRaw == null || mRaw <= 0.0
                        val cInvalid = c == null || c <= 0.0
                        val tInvalid = tRaw == null || tRaw <= 0.0
                        val lossInvalid = lossPct == null || lossPct < 0.0 || lossPct >= 100.0
                        val latentInvalid = phaseChangeType != HeatPhaseChangeType.NONE && (latentVal == null || latentVal < 0.0)
                        val fracInvalid = phaseChangeType != HeatPhaseChangeType.NONE && (phaseFrac == null || phaseFrac < 0.0 || phaseFrac > 1.0)

                        val uiErrors = buildList {
                            if (mInvalid) add("Kütle (m) sıfırdan büyük geçerli bir sayı olmalıdır.")
                            if (cInvalid) add("Özgül ısı (c) sıfırdan büyük geçerli bir sayı olmalıdır.")
                            if (t1Invalid) add("Başlangıç sıcaklığı (T₁) mutlak sıfırın altında olamaz ve geçerli sayı olmalıdır.")
                            if (t2Invalid) add("Hedef sıcaklık (T₂) mutlak sıfırın altında olamaz ve geçerli sayı olmalıdır.")
                            if (tempInputMode == HeatTempInputMode.DELTA_T && dtInvalid) add("Sıcaklık farkı (ΔT) geçerli bir sonlu sayı olmalıdır.")
                            if (tInvalid) add("Süre (t) sıfırdan büyük geçerli bir sayı olmalıdır.")
                            if (latentInvalid) add("Gizli ısı değeri (L) 0 veya pozitif geçerli bir sayı olmalıdır.")
                            if (fracInvalid) add("Faz değişim oranı 0 ile 1 arasında olmalıdır.")
                            if (lossInvalid) add("Çevre ısı kaybı oranı %0 ile %99.9 arasında olmalıdır.")
                        }

                        val res = if (uiErrors.isEmpty() && mRaw != null && c != null && dtCelsiusResolved != null &&
                            tRaw != null && lossPct != null && latentVal != null && phaseFrac != null
                        ) {
                            HeatCalculator.calculateHeatEnergy(
                                massKg = mRaw * massUnit.factorToKg,
                                specificHeatJPerKgK = c,
                                deltaTCelsius = dtCelsiusResolved,
                                durationSeconds = tRaw * timeUnit.factorToSeconds,
                                latentHeatKjPerKg = latentVal,
                                phaseChangeType = phaseChangeType,
                                phaseChangeFraction = phaseFrac,
                                ambientLossPercent = lossPct,
                                initialTempCelsius = t1Celsius,
                                finalTempCelsius = t2Celsius,
                                materialSummary = energyMaterialNote
                            )
                        } else {
                            null
                        }
                        val allErrors = if (res != null && !res.isValid) (uiErrors + res.validationErrors).distinct() else uiErrors
                        val validRes = res?.takeIf { it.isValid && allErrors.isEmpty() }

                        ResponsiveCalculatorLayout(
                            leftContent = {
                                item {
                                    KaplanMetallicCard {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text("Isı Enerjisi & Faz Değişimi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HeatOptionChipRow(
                                                title = "Hesap Modu",
                                                options = listOf(
                                                    HeatEnergySubMode.SENSIBLE_LATENT to "Duyulur & Gizli Isı",
                                                    HeatEnergySubMode.EQUILIBRIUM to "Isıl Denge (Karışım)"
                                                ),
                                                selected = energySubMode,
                                                onSelect = { energySubMode = it; isSaved = false },
                                                testTagPrefix = "energy_submode"
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HeatOptionChipRow(
                                                title = "Malzeme Referansı (c)",
                                                options = listOf(
                                                    "4186" to "Su (4186)",
                                                    "460" to "Çelik (460)",
                                                    "896" to "Alüminyum (896)",
                                                    "385" to "Bakır (385)"
                                                ),
                                                selected = specificHeat.trim().replace(',', '.'),
                                                onSelect = { preset ->
                                                    specificHeat = preset
                                                    isSaved = false
                                                    energyMaterialNote = when (preset) {
                                                        "4186" -> "Su (Sıvı, 20 °C / 1 atm: c=4186 J/kg·K, L_f=333.5, L_v=2257 kJ/kg)"
                                                        "460" -> "Karbon Çeliği (~20 °C referans: c=460 J/kg·K)"
                                                        "896" -> "Alüminyum 6061 (~20 °C referans: c=896 J/kg·K)"
                                                        else -> "Bakır Cu-ETP (~20 °C referans: c=385 J/kg·K)"
                                                    }
                                                },
                                                testTagPrefix = "heat_mat_preset"
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            HeatOptionChipRow(
                                                title = "Kütle Birimi",
                                                options = listOf(HeatMassUnit.KG to "kg", HeatMassUnit.G to "g"),
                                                selected = massUnit,
                                                onSelect = { massUnit = it; isSaved = false },
                                                testTagPrefix = "heat_mass_unit"
                                            )
                                            KaplanNumberField(
                                                value = massKg,
                                                onValueChange = { massKg = it; isSaved = false },
                                                label = "Kütle (m)",
                                                unitSuffix = massUnit.symbol,
                                                isError = mInvalid,
                                                testTag = "input_heat_mass"
                                            )
                                            KaplanNumberField(
                                                value = specificHeat,
                                                onValueChange = {
                                                    specificHeat = it
                                                    isSaved = false
                                                    energyMaterialNote = "Kullanıcı tanımlı (sabit c varsayımı)"
                                                },
                                                label = "Özgül Isı (c)",
                                                unitSuffix = "J/(kg·K)",
                                                isError = cInvalid,
                                                testTag = "input_heat_c",
                                                helperText = "Su: 4186, Çelik: 460, Alüminyum: 896 J/(kg·K)"
                                            )
                                            HeatOptionChipRow(
                                                title = "Sıcaklık Giriş Yöntemi",
                                                options = listOf(
                                                    HeatTempInputMode.DELTA_T to "ΔT Farkı",
                                                    HeatTempInputMode.T1_T2 to "T₁ → T₂"
                                                ),
                                                selected = tempInputMode,
                                                onSelect = { tempInputMode = it; isSaved = false },
                                                testTagPrefix = "heat_temp_mode"
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            HeatOptionChipRow(
                                                title = "Sıcaklık Birimi",
                                                options = listOf(
                                                    TemperatureUnit.CELSIUS to "°C",
                                                    TemperatureUnit.KELVIN to "K",
                                                    TemperatureUnit.FAHRENHEIT to "°F"
                                                ),
                                                selected = energyTempUnit,
                                                onSelect = { energyTempUnit = it; isSaved = false },
                                                testTagPrefix = "heat_temp_unit"
                                            )
                                            if (tempInputMode == HeatTempInputMode.DELTA_T) {
                                                KaplanNumberField(
                                                    value = deltaTCelsius,
                                                    onValueChange = { deltaTCelsius = it; isSaved = false },
                                                    label = "Sıcaklık Farkı (ΔT)",
                                                    unitSuffix = energyTempUnit.symbol,
                                                    isError = dtInvalid,
                                                    testTag = "input_heat_dt"
                                                )
                                            } else {
                                                ResponsiveTwoColumnPair(
                                                    first = { mod ->
                                                        KaplanNumberField(
                                                            value = t1Str,
                                                            onValueChange = { t1Str = it; isSaved = false },
                                                            label = "İlk Sıcaklık (T₁)",
                                                            unitSuffix = energyTempUnit.symbol,
                                                            isError = t1Invalid,
                                                            testTag = "input_heat_t1",
                                                            modifier = mod
                                                        )
                                                    },
                                                    second = { mod ->
                                                        KaplanNumberField(
                                                            value = t2Str,
                                                            onValueChange = { t2Str = it; isSaved = false },
                                                            label = "Son Sıcaklık (T₂)",
                                                            unitSuffix = energyTempUnit.symbol,
                                                            isError = t2Invalid,
                                                            testTag = "input_heat_t2",
                                                            modifier = mod
                                                        )
                                                    }
                                                )
                                            }
                                            HeatOptionChipRow(
                                                title = "Süre Birimi",
                                                options = listOf(
                                                    HeatTimeUnit.SECONDS to "s",
                                                    HeatTimeUnit.MINUTES to "dk",
                                                    HeatTimeUnit.HOURS to "saat"
                                                ),
                                                selected = timeUnit,
                                                onSelect = { timeUnit = it; isSaved = false },
                                                testTagPrefix = "heat_time_unit"
                                            )
                                            KaplanNumberField(
                                                value = durationSec,
                                                onValueChange = { durationSec = it; isSaved = false },
                                                label = "Hedef Süre (t)",
                                                unitSuffix = timeUnit.symbol,
                                                isError = tInvalid,
                                                testTag = "input_heat_time"
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            HeatOptionChipRow(
                                                title = "Faz Değişimi (Gizli Isı)",
                                                options = listOf(
                                                    HeatPhaseChangeType.NONE to "Yok",
                                                    HeatPhaseChangeType.MELTING to "Erime",
                                                    HeatPhaseChangeType.VAPORIZATION to "Buharlaşma",
                                                    HeatPhaseChangeType.FREEZING to "Donma",
                                                    HeatPhaseChangeType.CONDENSATION to "Yoğuşma"
                                                ),
                                                selected = phaseChangeType,
                                                onSelect = { chosen ->
                                                    phaseChangeType = chosen
                                                    isSaved = false
                                                    if (chosen == HeatPhaseChangeType.MELTING || chosen == HeatPhaseChangeType.FREEZING) {
                                                        latentHeatKjKg = "333.5"
                                                    } else if (chosen == HeatPhaseChangeType.VAPORIZATION || chosen == HeatPhaseChangeType.CONDENSATION) {
                                                        latentHeatKjKg = "2257"
                                                    }
                                                },
                                                testTagPrefix = "heat_phase_type"
                                            )
                                            if (phaseChangeType != HeatPhaseChangeType.NONE) {
                                                ResponsiveTwoColumnPair(
                                                    first = { mod ->
                                                        KaplanNumberField(
                                                            value = latentHeatKjKg,
                                                            onValueChange = { latentHeatKjKg = it; isSaved = false },
                                                            label = "Gizli Isı (L)",
                                                            unitSuffix = "kJ/kg",
                                                            isError = latentInvalid,
                                                            testTag = "input_heat_latent",
                                                            modifier = mod
                                                        )
                                                    },
                                                    second = { mod ->
                                                        KaplanNumberField(
                                                            value = phaseFractionStr,
                                                            onValueChange = { phaseFractionStr = it; isSaved = false },
                                                            label = "Faz Oranı (0–1)",
                                                            unitSuffix = "x",
                                                            isError = fracInvalid,
                                                            testTag = "input_heat_frac",
                                                            modifier = mod
                                                        )
                                                    }
                                                )
                                            }
                                            KaplanNumberField(
                                                value = ambientLossPctStr,
                                                onValueChange = { ambientLossPctStr = it; isSaved = false },
                                                label = "Çevre Isı Kaybı Payı",
                                                unitSuffix = "%",
                                                isError = lossInvalid,
                                                testTag = "input_heat_loss_pct",
                                                helperText = "0 = Adyabatik sınır | Gerçek sistem kayıp oranı için %0–99.9"
                                            )
                                        }
                                    }
                                }
                            },
                            rightContent = {
                                if (allErrors.isNotEmpty() || validRes == null) {
                                    item { HeatValidationErrorCard(allErrors, "heat_validation_error_card") }
                                } else {
                                    item { HeatWarningCard(validRes.warnings, "heat_warning_card") }
                                    item {
                                        val items = buildList {
                                            add("Toplam Isı Enerjisi (J / kJ)" to "${fmtHeat(validRes.heatEnergyJoules, 0)} J (${fmtHeat(validRes.heatEnergyKiloJoules, 2)} kJ)")
                                            add("Kalori Karşılığı (kcal_IT)" to "${fmtHeat(validRes.heatEnergyKcal, 2)} kcal")
                                            add("Elektrik Enerjisi Karşılığı" to "${fmtHeat(validRes.heatEnergyKwh, 4)} kWh")
                                            add("Duyulur Isı (m·c·ΔT)" to "${fmtHeat(validRes.sensibleHeatJoules / 1000.0, 2)} kJ")
                                            if (validRes.latentHeatJoules != 0.0) {
                                                add("Gizli Isı (Faz Değişimi)" to "${fmtHeat(validRes.latentHeatJoules / 1000.0, 2)} kJ")
                                            }
                                            add("Sıcaklık Değişimi (ΔT)" to "${fmtHeat(validRes.deltaTCelsius, 2)} °C (${fmtHeat(validRes.deltaTCelsius, 2)} K)")
                                            add("İdeal Isıl Güç (P = Q/t)" to "${fmtHeat(validRes.heatingPowerWatts, 1)} W (${fmtHeat(validRes.heatingPowerKw, 3)} kW)")
                                            add(
                                                (if (validRes.isCooling) "Gerekli Soğutma Gücü (Kayıplı)" else "Gerekli Isıtma Gücü (Kayıplı)") to
                                                    "${fmtHeat(validRes.requiredPowerWithLossKw, 3)} kW"
                                            )
                                        }
                                        ResultCard(
                                            title = "Isı Enerjisi Sonuçları",
                                            primaryResultLabel = "Toplam Isı Enerjisi (Q)",
                                            primaryResultValue = "${fmtHeat(validRes.heatEnergyKiloJoules, 1)} kJ",
                                            items = items,
                                            formulaSteps = validRes.formulaSteps,
                                            isSaved = isSaved,
                                            favoriteCategory = "Isı",
                                            onSaveToHistory = {
                                                saveToHistoryFn(
                                                    "Isı Enerjisi: ${fmtHeat(validRes.heatEnergyKiloJoules, 1)} kJ",
                                                    "m=${fmtHeat(validRes.massKg, 2)} kg, c=${fmtHeat(validRes.specificHeatJPerKgK, 0)}, ΔT=${fmtHeat(validRes.deltaTCelsius, 1)} °C",
                                                    "Q=${fmtHeat(validRes.heatEnergyKiloJoules, 1)} kJ, P=${fmtHeat(validRes.requiredPowerWithLossKw, 2)} kW",
                                                    validRes.formulaSteps
                                                )
                                            },
                                            onGeneratePdf = {
                                                PdfReportGenerator.generateAndShareReport(
                                                    context = context,
                                                    calculationTitle = "Isı Enerjisi ve Isıtıcı Güç Raporu",
                                                    category = "Termodinamik",
                                                    inputs = listOf(
                                                        "Kütle (m)" to "${fmtHeat(validRes.massKg, 3)} kg",
                                                        "Özgül Isı (c)" to "${fmtHeat(validRes.specificHeatJPerKgK, 1)} J/(kg·K)",
                                                        "Sıcaklık Değişimi (ΔT)" to "${fmtHeat(validRes.deltaTCelsius, 2)} °C",
                                                        "Süre (t)" to "${fmtHeat(validRes.durationSeconds, 1)} s",
                                                        "Çevre Kayıp Oranı" to "%${fmtHeat(validRes.ambientLossPercent, 1)}"
                                                    ),
                                                    formulas = listOf("Q = m × c × ΔT + Q_gizli", "P = Q / t"),
                                                    steps = validRes.formulaSteps.lines(),
                                                    results = items,
                                                    technicalNotes = validRes.assumptions.joinToString("\n")
                                                )
                                            }
                                        )
                                    }
                                    item {
                                        HeatAssumptionsCard(
                                            methodTitle = "Termodinamik Yöntem, Birimler ve Sistem Sınırı",
                                            materialInfo = validRes.materialSummary,
                                            assumptions = validRes.assumptions
                                        )
                                    }
                                    item { DisclaimerCard() }
                                }
                            }
                        )
                    } else {
                        val m1 = parseStrictHeatDouble(eqM1Str)
                        val c1 = parseStrictHeatDouble(eqC1Str)
                        val t1 = parseStrictHeatDouble(eqT1Str)
                        val m2 = parseStrictHeatDouble(eqM2Str)
                        val c2 = parseStrictHeatDouble(eqC2Str)
                        val t2 = parseStrictHeatDouble(eqT2Str)
                        val lossKj = parseStrictHeatDouble(eqLossKjStr)

                        val uiErrors = buildList {
                            if (m1 == null || m1 <= 0.0 || m2 == null || m2 <= 0.0) add("Her iki kütle (m₁, m₂) sıfırdan büyük olmalıdır.")
                            if (c1 == null || c1 <= 0.0 || c2 == null || c2 <= 0.0) add("Her iki özgül ısı (c₁, c₂) sıfırdan büyük olmalıdır.")
                            if (t1 == null || t1 < HeatCalculator.ABSOLUTE_ZERO_CELSIUS) add("T₁ ≥ -273.15 °C olmalıdır.")
                            if (t2 == null || t2 < HeatCalculator.ABSOLUTE_ZERO_CELSIUS) add("T₂ ≥ -273.15 °C olmalıdır.")
                            if (lossKj == null || lossKj < 0.0) add("Ortam ısı kaybı ≥ 0 kJ olmalıdır.")
                        }

                        val res = if (uiErrors.isEmpty() && m1 != null && c1 != null && t1 != null &&
                            m2 != null && c2 != null && t2 != null && lossKj != null
                        ) {
                            HeatCalculator.calculateThermalEquilibrium(m1, c1, t1, m2, c2, t2, lossKj * 1000.0)
                        } else {
                            null
                        }
                        val allErrors = if (res != null && !res.isValid) (uiErrors + res.validationErrors).distinct() else uiErrors
                        val validRes = res?.takeIf { it.isValid && allErrors.isEmpty() }

                        ResponsiveCalculatorLayout(
                            leftContent = {
                                item {
                                    KaplanMetallicCard {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text("Isıl Denge (İki Kütle Karışım Analizi)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HeatOptionChipRow(
                                                title = "Hesap Modu",
                                                options = listOf(
                                                    HeatEnergySubMode.SENSIBLE_LATENT to "Duyulur & Gizli Isı",
                                                    HeatEnergySubMode.EQUILIBRIUM to "Isıl Denge (Karışım)"
                                                ),
                                                selected = energySubMode,
                                                onSelect = { energySubMode = it; isSaved = false },
                                                testTagPrefix = "energy_submode"
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            ResponsiveTwoColumnPair(
                                                first = { mod -> KaplanNumberField(eqM1Str, { eqM1Str = it }, "Kütle 1 (m₁)", "kg", "input_eq_m1", isError = m1 == null || m1 <= 0.0, modifier = mod) },
                                                second = { mod -> KaplanNumberField(eqC1Str, { eqC1Str = it }, "Özgül Isı (c₁)", "J/kg·K", "input_eq_c1", isError = c1 == null || c1 <= 0.0, modifier = mod) }
                                            )
                                            KaplanNumberField(eqT1Str, { eqT1Str = it }, "Başlangıç Sıcaklığı (T₁)", "°C", "input_eq_t1", isError = t1 == null || t1 < HeatCalculator.ABSOLUTE_ZERO_CELSIUS)
                                            ResponsiveTwoColumnPair(
                                                first = { mod -> KaplanNumberField(eqM2Str, { eqM2Str = it }, "Kütle 2 (m₂)", "kg", "input_eq_m2", isError = m2 == null || m2 <= 0.0, modifier = mod) },
                                                second = { mod -> KaplanNumberField(eqC2Str, { eqC2Str = it }, "Özgül Isı (c₂)", "J/kg·K", "input_eq_c2", isError = c2 == null || c2 <= 0.0, modifier = mod) }
                                            )
                                            KaplanNumberField(eqT2Str, { eqT2Str = it }, "Başlangıç Sıcaklığı (T₂)", "°C", "input_eq_t2", isError = t2 == null || t2 < HeatCalculator.ABSOLUTE_ZERO_CELSIUS)
                                            KaplanNumberField(eqLossKjStr, { eqLossKjStr = it }, "Sistem Sınırı Isı Kaybı", "kJ", "input_eq_loss", isError = lossKj == null || lossKj < 0.0)
                                        }
                                    }
                                }
                            },
                            rightContent = {
                                if (allErrors.isNotEmpty() || validRes == null) {
                                    item { HeatValidationErrorCard(allErrors, "eq_validation_error_card") }
                                } else {
                                    item { HeatWarningCard(validRes.warnings, "eq_warning_card") }
                                    item {
                                        val items = listOf(
                                            "Denge Sıcaklığı (°C)" to "${fmtHeat(validRes.equilibriumTempCelsius, 2)} °C",
                                            "Denge Sıcaklığı (K)" to "${fmtHeat(validRes.equilibriumTempKelvin, 2)} K",
                                            "Aktarılan Isı Miktarı" to "${fmtHeat(validRes.heatTransferredKiloJoules, 2)} kJ (${fmtHeat(validRes.heatTransferredJoules / HeatCalculator.KCAL_TO_JOULES_IT, 2)} kcal)",
                                            "Ortam Isı Kaybı" to "${fmtHeat(validRes.heatLossToAmbientJoules / 1000.0, 2)} kJ"
                                        )
                                        ResultCard(
                                            title = "Isıl Denge Sonuçları",
                                            primaryResultLabel = "Karışım Denge Sıcaklığı",
                                            primaryResultValue = "${fmtHeat(validRes.equilibriumTempCelsius, 2)} °C",
                                            items = items,
                                            formulaSteps = validRes.formulaSteps,
                                            favoriteCategory = "Isı"
                                        )
                                    }
                                    item {
                                        HeatAssumptionsCard(
                                            methodTitle = "Isıl Denge Sınırları ve Varsayımlar",
                                            materialInfo = "İki bileşenli kontrol hacmi",
                                            assumptions = validRes.assumptions
                                        )
                                    }
                                    item { DisclaimerCard() }
                                }
                            }
                        )
                    }
                }

                1 -> {
                    val l0 = parseStrictHeatDouble(lengthMeters)
                    val alpha = parseStrictHeatDouble(alphaVal)
                    val dt = parseStrictHeatDouble(deltaTExp)

                    val l0Invalid = l0 == null || l0 <= 0.0
                    val alphaInvalid = alpha == null || alpha <= 0.0
                    val dtInvalid = dt == null

                    val uiErrors = buildList {
                        if (l0Invalid) add("İlk parça boyu (L₀) sıfırdan büyük geçerli bir sayı olmalıdır.")
                        if (alphaInvalid) add("Isıl genleşme katsayısı (α) sıfırdan büyük geçerli bir sayı olmalıdır.")
                        if (dtInvalid) add("Sıcaklık değişimi (ΔT) geçerli bir sonlu sayı olmalıdır.")
                    }

                    val res = if (uiErrors.isEmpty() && l0 != null && alpha != null && dt != null) {
                        HeatCalculator.calculateThermalExpansion(l0, alpha, dt, expMaterialNote)
                    } else {
                        null
                    }
                    val allErrors = if (res != null && !res.isValid) (uiErrors + res.validationErrors).distinct() else uiErrors
                    val validRes = res?.takeIf { it.isValid && allErrors.isEmpty() }

                    ResponsiveCalculatorLayout(
                        leftContent = {
                            item {
                                KaplanMetallicCard {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Doğrusal Isıl Genleşme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        HeatOptionChipRow(
                                            title = "Katı Malzeme Referans α (×10⁻⁶ 1/K)",
                                            options = listOf(
                                                "12" to "Çelik (12)",
                                                "17.3" to "Paslanmaz 304 (17.3)",
                                                "23.6" to "Alüminyum (23.6)",
                                                "16.5" to "Bakır (16.5)"
                                            ),
                                            selected = alphaVal.trim().replace(',', '.'),
                                            onSelect = { preset ->
                                                alphaVal = preset
                                                expMaterialNote = when (preset) {
                                                    "12" -> "Karbon Çeliği (~20 °C referans α=12×10⁻⁶ 1/K)"
                                                    "17.3" -> "Paslanmaz Çelik AISI 304 (α=17.3×10⁻⁶ 1/K)"
                                                    "23.6" -> "Alüminyum 6061 (α=23.6×10⁻⁶ 1/K)"
                                                    else -> "Bakır Cu-ETP (α=16.5×10⁻⁶ 1/K)"
                                                }
                                            },
                                            testTagPrefix = "exp_preset"
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        KaplanNumberField(
                                            value = lengthMeters,
                                            onValueChange = { lengthMeters = it; isSaved = false },
                                            label = "İlk Parça Boyu (L₀)",
                                            unitSuffix = "metre",
                                            isError = l0Invalid,
                                            testTag = "input_exp_l0"
                                        )
                                        KaplanNumberField(
                                            value = alphaVal,
                                            onValueChange = {
                                                alphaVal = it
                                                isSaved = false
                                                expMaterialNote = "Kullanıcı tanımlı katı malzeme"
                                            },
                                            label = "Isıl Genleşme Katsayısı (α)",
                                            unitSuffix = "× 10⁻⁶ 1/K",
                                            isError = alphaInvalid,
                                            testTag = "input_exp_alpha",
                                            helperText = "Çelik: 12, Paslanmaz: 17.3, Alüminyum: 23.6, Bakır: 16.5"
                                        )
                                        KaplanNumberField(
                                            value = deltaTExp,
                                            onValueChange = { deltaTExp = it; isSaved = false },
                                            label = "Sıcaklık Değişimi (ΔT)",
                                            unitSuffix = "°C / K",
                                            isError = dtInvalid,
                                            testTag = "input_exp_dt"
                                        )
                                    }
                                }
                            }
                        },
                        rightContent = {
                            if (allErrors.isNotEmpty() || validRes == null) {
                                item { HeatValidationErrorCard(allErrors, "exp_validation_error_card") }
                            } else {
                                item { HeatWarningCard(validRes.warnings, "exp_warning_card") }
                                item {
                                    val items = listOf(
                                        "Boyca Uzama (ΔL)" to "${fmtHeat(validRes.deltaLengthMm, 3)} mm",
                                        "Yeni Toplam Boy (L)" to "${fmtHeat(validRes.finalLengthMeters, 5)} metre",
                                        "Hacimsel Genleşme (γ ≈ 3α)" to "%${fmtHeat(validRes.volumetricExpansionPercent, 4)}"
                                    )
                                    ResultCard(
                                        title = "Isıl Genleşme Analizi",
                                        primaryResultLabel = "Boyca Uzama Miktarı (ΔL)",
                                        primaryResultValue = "${fmtHeat(validRes.deltaLengthMm, 3)} mm",
                                        items = items,
                                        formulaSteps = validRes.formulaSteps,
                                        favoriteCategory = "Isı"
                                    )
                                }
                                item {
                                    HeatAssumptionsCard(
                                        methodTitle = "Isıl Genleşme Varsayımları",
                                        materialInfo = validRes.materialSummary,
                                        assumptions = validRes.assumptions
                                    )
                                }
                                item { DisclaimerCard() }
                            }
                        }
                    )
                }

                2 -> ConductionHeatTab(
                    kThermal = kThermal,
                    onKThermalChange = { kThermal = it },
                    areaM2 = areaM2,
                    onAreaM2Change = { areaM2 = it },
                    thicknessM = thicknessM,
                    onThicknessMChange = { thicknessM = it },
                    deltaTFourier = deltaTFourier,
                    onDeltaTFourierChange = { deltaTFourier = it }
                )

                3 -> ConvectionHeatTab(
                    hConvection = hConvection,
                    onHConvectionChange = { hConvection = it },
                    areaConv = areaConv,
                    onAreaConvChange = { areaConv = it },
                    deltaTConv = deltaTConv,
                    onDeltaTConvChange = { deltaTConv = it }
                )

                4 -> RadiationHeatTab(
                    emissivityStr = radEpsStr,
                    onEmissivityChange = { radEpsStr = it },
                    areaStr = radAreaStr,
                    onAreaChange = { radAreaStr = it },
                    surfaceTempStr = radTsStr,
                    onSurfaceTempChange = { radTsStr = it },
                    surroundingsTempStr = radTSurrStr,
                    onSurroundingsTempChange = { radTSurrStr = it },
                    tempUnit = radTempUnit,
                    onTempUnitChange = { radTempUnit = it },
                    surfaceNote = radSurfaceNote,
                    onSurfaceNoteChange = { radSurfaceNote = it }
                )

                5 -> TotalLossInsulationTab(
                    tempUnit = lossTempUnit,
                    onTempUnitChange = { lossTempUnit = it; isSaved = false },
                    innerTempStr = lossTInStr,
                    onInnerTempChange = { lossTInStr = it; isSaved = false },
                    outerTempStr = lossTOutStr,
                    onOuterTempChange = { lossTOutStr = it; isSaved = false },
                    areaStr = lossAreaStr,
                    onAreaChange = { lossAreaStr = it; isSaved = false },
                    wallConductivityStr = lossWallKStr,
                    onWallConductivityChange = { lossWallKStr = it; isSaved = false },
                    wallThicknessMmStr = lossWallMmStr,
                    onWallThicknessMmChange = { lossWallMmStr = it; isSaved = false },
                    innerHStr = lossHInStr,
                    onInnerHChange = { lossHInStr = it; isSaved = false },
                    outerHStr = lossHOutStr,
                    onOuterHChange = { lossHOutStr = it; isSaved = false },
                    includeRadiation = lossIncludeRad,
                    onIncludeRadiationChange = { lossIncludeRad = it; isSaved = false },
                    outerEmissivityStr = lossEpsStr,
                    onOuterEmissivityChange = { lossEpsStr = it; isSaved = false },
                    insulationKStr = lossInsKStr,
                    onInsulationKChange = { lossInsKStr = it; isSaved = false },
                    targetLossWattsStr = lossTargetWStr,
                    onTargetLossWattsChange = { lossTargetWStr = it; isSaved = false },
                    equipEffPercentStr = lossEffPctStr,
                    onEquipEffPercentChange = { lossEffPctStr = it; isSaved = false },
                    onSaveHistory = saveToHistoryFn,
                    isSaved = isSaved
                )
            }
        }
    }
}
