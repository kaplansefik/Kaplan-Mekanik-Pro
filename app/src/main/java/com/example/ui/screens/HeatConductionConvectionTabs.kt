package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculations.ConvectionRegime
import com.example.domain.calculations.HeatAreaUnit
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.HeatLengthUnit
import com.example.domain.calculations.ParallelPathInput
import com.example.domain.calculations.WallLayerInput
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary

private enum class ConductionMode(val labelTr: String) {
    SINGLE_LAYER("Tek Katman"),
    MULTI_LAYER_SERIES("Çok Katmanlı Seri"),
    PARALLEL_PATHS("Paralel Direnç")
}

private data class EditableLayerUi(
    val name: String,
    val kStr: String,
    val thicknessMStr: String
)

@Composable
internal fun ConductionHeatTab(
    kThermal: String,
    onKThermalChange: (String) -> Unit,
    areaM2: String,
    onAreaM2Change: (String) -> Unit,
    thicknessM: String,
    onThicknessMChange: (String) -> Unit,
    deltaTFourier: String,
    onDeltaTFourierChange: (String) -> Unit
) {
    var mode by remember { mutableStateOf(ConductionMode.SINGLE_LAYER) }
    var areaUnit by remember { mutableStateOf(HeatAreaUnit.M2) }
    var thicknessUnit by remember { mutableStateOf(HeatLengthUnit.M) }
    var singleMaterialNote by remember { mutableStateOf("Karbon Çeliği referansı (k=50 W/m·K, 20 °C sabit kabul)") }

    // Multi-layer series state
    var mlAreaStr by remember { mutableStateOf("10") }
    var mlInnerTempStr by remember { mutableStateOf("22") }
    var mlOuterTempStr by remember { mutableStateOf("-5") }
    var mlIncludeConv by remember { mutableStateOf(true) }
    var mlHInStr by remember { mutableStateOf("8") }
    var mlHOutStr by remember { mutableStateOf("23") }
    val layers = remember {
        mutableStateListOf(
            EditableLayerUi("Tuğla Duvar", "0.72", "0.20"),
            EditableLayerUi("Taş Yünü Yalıtım", "0.040", "0.05")
        )
    }

    // Parallel path state
    var p1Name by remember { mutableStateOf("Yalıtım Bölgesi") }
    var p1KStr by remember { mutableStateOf("0.040") }
    var p1ThickStr by remember { mutableStateOf("0.10") }
    var p1AreaStr by remember { mutableStateOf("9.0") }
    var p2Name by remember { mutableStateOf("Çelik Karkas / Isı Köprüsü") }
    var p2KStr by remember { mutableStateOf("50.0") }
    var p2ThickStr by remember { mutableStateOf("0.10") }
    var p2AreaStr by remember { mutableStateOf("1.0") }
    var pDeltaTStr by remember { mutableStateOf("30") }

    when (mode) {
        ConductionMode.SINGLE_LAYER -> {
            val k = parseStrictHeatDouble(kThermal)
            val aRaw = parseStrictHeatDouble(areaM2)
            val lRaw = parseStrictHeatDouble(thicknessM)
            val dt = parseStrictHeatDouble(deltaTFourier)

            val kInvalid = k == null || k <= 0.0
            val aInvalid = aRaw == null || aRaw <= 0.0
            val lInvalid = lRaw == null || lRaw <= 0.0
            val dtInvalid = dt == null

            val uiErrors = buildList {
                if (kInvalid) add("Isıl iletkenlik katsayısı (k) sıfırdan büyük geçerli bir sayı olmalıdır.")
                if (aInvalid) add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
                if (lInvalid) add("Duvar kalınlığı (L) sıfırdan büyük geçerli bir sayı olmalıdır.")
                if (dtInvalid) add("Sıcaklık farkı (ΔT) geçerli bir sayı olmalıdır.")
            }

            val res = if (uiErrors.isEmpty() && k != null && aRaw != null && lRaw != null && dt != null) {
                HeatCalculator.calculateConduction(
                    thermalConductivityWPerMK = k,
                    areaM2 = aRaw * areaUnit.factorToM2,
                    thicknessMeters = lRaw * thicknessUnit.factorToMeters,
                    deltaTCelsius = dt,
                    materialSummary = singleMaterialNote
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
                                Text("Fourier İletimle Isı Transferi (Kondüksiyon)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                HeatOptionChipRow(
                                    title = "Hesaplama Modu",
                                    options = listOf(
                                        ConductionMode.SINGLE_LAYER to "Tek Katman",
                                        ConductionMode.MULTI_LAYER_SERIES to "Çok Katmanlı Seri",
                                        ConductionMode.PARALLEL_PATHS to "Paralel Direnç"
                                    ),
                                    selected = mode,
                                    onSelect = { mode = it },
                                    testTagPrefix = "cond_mode"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                HeatOptionChipRow(
                                    title = "Malzeme Referans k (20 °C)",
                                    options = listOf(
                                        "50" to "Çelik (50)",
                                        "167" to "Alüminyum (167)",
                                        "398" to "Bakır (398)",
                                        "0.040" to "Taş Yünü (0.04)",
                                        "0.72" to "Tuğla (0.72)"
                                    ),
                                    selected = kThermal.trim().replace(',', '.'),
                                    onSelect = { preset ->
                                        onKThermalChange(preset)
                                        singleMaterialNote = when (preset) {
                                            "50" -> "Karbon Çeliği (k=50 W/m·K, ~20 °C referans)"
                                            "167" -> "Alüminyum 6061 (k=167 W/m·K, ~20 °C referans)"
                                            "398" -> "Bakır Cu-ETP (k=398 W/m·K, ~20 °C referans)"
                                            "0.040" -> "Taş Yünü Yalıtım (k=0.040 W/m·K, TS 825/EN 13162)"
                                            else -> "Tuğla Duvar (k=0.72 W/m·K, TS 825 referans)"
                                        }
                                    },
                                    testTagPrefix = "cond_preset"
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                KaplanNumberField(
                                    value = kThermal,
                                    onValueChange = {
                                        onKThermalChange(it)
                                        singleMaterialNote = "Kullanıcı tanımlı katman (sabit k kabulü)"
                                    },
                                    label = "Isıl İletkenlik Katsayısı (k)",
                                    unitSuffix = "W/(m·K)",
                                    isError = kInvalid,
                                    testTag = "input_cond_k"
                                )
                                HeatOptionChipRow(
                                    title = "Alan Birimi",
                                    options = listOf(HeatAreaUnit.M2 to "m²", HeatAreaUnit.CM2 to "cm²", HeatAreaUnit.MM2 to "mm²"),
                                    selected = areaUnit,
                                    onSelect = { areaUnit = it },
                                    testTagPrefix = "cond_area_unit"
                                )
                                KaplanNumberField(
                                    value = areaM2,
                                    onValueChange = onAreaM2Change,
                                    label = "Yüzey Alanı (A)",
                                    unitSuffix = areaUnit.symbol,
                                    isError = aInvalid,
                                    testTag = "input_cond_a"
                                )
                                HeatOptionChipRow(
                                    title = "Kalınlık Birimi",
                                    options = listOf(HeatLengthUnit.M to "m", HeatLengthUnit.CM to "cm", HeatLengthUnit.MM to "mm"),
                                    selected = thicknessUnit,
                                    onSelect = { thicknessUnit = it },
                                    testTagPrefix = "cond_len_unit"
                                )
                                KaplanNumberField(
                                    value = thicknessM,
                                    onValueChange = onThicknessMChange,
                                    label = "Duvar Kalınlığı (L)",
                                    unitSuffix = thicknessUnit.symbol,
                                    isError = lInvalid,
                                    testTag = "input_cond_l"
                                )
                                KaplanNumberField(
                                    value = deltaTFourier,
                                    onValueChange = onDeltaTFourierChange,
                                    label = "İki Yüzey Arası Sıcaklık Farkı (ΔT)",
                                    unitSuffix = "°C / K",
                                    isError = dtInvalid,
                                    testTag = "input_cond_dt"
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    if (allErrors.isNotEmpty() || validRes == null) {
                        item { HeatValidationErrorCard(allErrors, "cond_validation_error_card") }
                    } else {
                        item { HeatWarningCard(validRes.warnings, "cond_warning_card") }
                        item {
                            val items = listOf(
                                "Isı İletim Hızı (q)" to "${fmtHeat(validRes.heatRateWatts, 1)} W (${fmtHeat(validRes.heatRateKiloWatts, 3)} kW)",
                                "Saatlik Isı Transferi" to "${fmtHeat(validRes.heatRateKcalPerHour, 1)} kcal/h",
                                "Birim Isı Akısı (q'')" to "${fmtHeat(validRes.heatFluxWPerM2, 1)} W/m²",
                                "İletim Isıl Direnci (R)" to "${fmtHeat(validRes.thermalResistanceKPerW, 5)} K/W",
                                "Birim Isıl Direnç (R'' = L/k)" to "${fmtHeat(validRes.unitThermalResistanceM2KPerW, 4)} m²·K/W",
                                "Isıl Geçirgenlik (U = k/L)" to "${fmtHeat(validRes.overallUValueWPerM2K, 3)} W/(m²·K)"
                            )
                            ResultCard(
                                title = "Fourier İletim Sonuçları",
                                primaryResultLabel = "Isı Akışı (q)",
                                primaryResultValue = "${fmtHeat(validRes.heatRateKiloWatts, 2)} kW",
                                items = items,
                                formulaSteps = validRes.formulaSteps,
                                favoriteCategory = "Isı"
                            )
                        }
                        item {
                            HeatAssumptionsCard(
                                methodTitle = "Fourier İletim Varsayımları",
                                materialInfo = validRes.materialSummary,
                                assumptions = validRes.assumptions
                            )
                        }
                        item { DisclaimerCard() }
                    }
                }
            )
        }

        ConductionMode.MULTI_LAYER_SERIES -> {
            val a = parseStrictHeatDouble(mlAreaStr)
            val tIn = parseStrictHeatDouble(mlInnerTempStr)
            val tOut = parseStrictHeatDouble(mlOuterTempStr)
            val hIn = if (mlIncludeConv) parseStrictHeatDouble(mlHInStr) else null
            val hOut = if (mlIncludeConv) parseStrictHeatDouble(mlHOutStr) else null

            val parsedLayers = layers.map { l ->
                Triple(l.name, parseStrictHeatDouble(l.kStr), parseStrictHeatDouble(l.thicknessMStr))
            }

            val aInvalid = a == null || a <= 0.0
            val tInInvalid = tIn == null || tIn < HeatCalculator.ABSOLUTE_ZERO_CELSIUS
            val tOutInvalid = tOut == null || tOut < HeatCalculator.ABSOLUTE_ZERO_CELSIUS
            val hInInvalid = mlIncludeConv && (hIn == null || hIn <= 0.0)
            val hOutInvalid = mlIncludeConv && (hOut == null || hOut <= 0.0)
            val layerErrors = parsedLayers.flatMapIndexed { idx, (_, kv, lv) ->
                buildList {
                    if (kv == null || kv <= 0.0) add("${idx + 1}. katman k değeri > 0 olmalıdır.")
                    if (lv == null || lv <= 0.0) add("${idx + 1}. katman kalınlığı (m) > 0 olmalıdır.")
                }
            }

            val uiErrors = buildList {
                if (aInvalid) add("Duvar yüzey alanı (A) sıfırdan büyük olmalıdır.")
                if (tInInvalid) add("İç sıcaklık ≥ -273.15 °C olmalıdır.")
                if (tOutInvalid) add("Dış sıcaklık ≥ -273.15 °C olmalıdır.")
                if (hInInvalid) add("İç taşınım katsayısı (h_iç) > 0 olmalıdır.")
                if (hOutInvalid) add("Dış taşınım katsayısı (h_dış) > 0 olmalıdır.")
                addAll(layerErrors)
            }

            val res = if (uiErrors.isEmpty() && a != null && tIn != null && tOut != null) {
                HeatCalculator.calculateMultiLayerWall(
                    layers = parsedLayers.map { (name, kv, lv) -> WallLayerInput(name, kv!!, lv!!) },
                    areaM2 = a,
                    innerTempCelsius = tIn,
                    outerTempCelsius = tOut,
                    innerConvectionH = hIn,
                    outerConvectionH = hOut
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
                                Text("Çok Katmanlı Seri Duvar İletimi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                HeatOptionChipRow(
                                    title = "Hesaplama Modu",
                                    options = listOf(
                                        ConductionMode.SINGLE_LAYER to "Tek Katman",
                                        ConductionMode.MULTI_LAYER_SERIES to "Çok Katmanlı Seri",
                                        ConductionMode.PARALLEL_PATHS to "Paralel Direnç"
                                    ),
                                    selected = mode,
                                    onSelect = { mode = it },
                                    testTagPrefix = "cond_mode"
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                KaplanNumberField(
                                    value = mlAreaStr,
                                    onValueChange = { mlAreaStr = it },
                                    label = "Duvar Alanı (A)",
                                    unitSuffix = "m²",
                                    isError = aInvalid,
                                    testTag = "input_ml_area"
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = mlInnerTempStr,
                                            onValueChange = { mlInnerTempStr = it },
                                            label = "İç Sıcaklık",
                                            unitSuffix = "°C",
                                            isError = tInInvalid,
                                            testTag = "input_ml_tin",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = mlOuterTempStr,
                                            onValueChange = { mlOuterTempStr = it },
                                            label = "Dış Sıcaklık",
                                            unitSuffix = "°C",
                                            isError = tOutInvalid,
                                            testTag = "input_ml_tout",
                                            modifier = mod
                                        )
                                    }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("İç / Dış Taşınım Direnci Dahil", color = Color(0xFFD1D5DB), fontSize = 12.sp)
                                    Switch(
                                        checked = mlIncludeConv,
                                        onCheckedChange = { mlIncludeConv = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KaplanOrangePrimary)
                                    )
                                }
                                if (mlIncludeConv) {
                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            KaplanNumberField(
                                                value = mlHInStr,
                                                onValueChange = { mlHInStr = it },
                                                label = "h_iç",
                                                unitSuffix = "W/m²K",
                                                isError = hInInvalid,
                                                testTag = "input_ml_hin",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            KaplanNumberField(
                                                value = mlHOutStr,
                                                onValueChange = { mlHOutStr = it },
                                                label = "h_dış",
                                                unitSuffix = "W/m²K",
                                                isError = hOutInvalid,
                                                testTag = "input_ml_hout",
                                                modifier = mod
                                            )
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                layers.forEachIndexed { idx, layer ->
                                    Text("${idx + 1}. Katman: ${layer.name}", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            KaplanNumberField(
                                                value = layer.kStr,
                                                onValueChange = { newVal -> layers[idx] = layer.copy(kStr = newVal) },
                                                label = "k_${idx + 1}",
                                                unitSuffix = "W/m·K",
                                                isError = parsedLayers[idx].second == null || (parsedLayers[idx].second ?: 0.0) <= 0.0,
                                                testTag = "input_ml_k_$idx",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            KaplanNumberField(
                                                value = layer.thicknessMStr,
                                                onValueChange = { newVal -> layers[idx] = layer.copy(thicknessMStr = newVal) },
                                                label = "Kalınlık L_${idx + 1}",
                                                unitSuffix = "m",
                                                isError = parsedLayers[idx].third == null || (parsedLayers[idx].third ?: 0.0) <= 0.0,
                                                testTag = "input_ml_l_$idx",
                                                modifier = mod
                                            )
                                        }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (layers.size < 4) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = KaplanOrangePrimary.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, KaplanOrangePrimary),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    layers.add(EditableLayerUi("Ek Katman ${layers.size + 1}", "0.026", "0.03"))
                                                }
                                        ) {
                                            Text("+ Katman Ekle", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                                        }
                                    }
                                    if (layers.size > 1) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF1A1D24),
                                            border = BorderStroke(1.dp, Color(0xFF4B5563)),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { layers.removeAt(layers.lastIndex) }
                                        ) {
                                            Text("- Son Katmanı Sil", color = Color(0xFFD1D5DB), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                rightContent = {
                    if (allErrors.isNotEmpty() || validRes == null) {
                        item { HeatValidationErrorCard(allErrors, "ml_validation_error_card") }
                    } else {
                        item { HeatWarningCard(validRes.warnings, "ml_warning_card") }
                        item {
                            val items = buildList {
                                add("Toplam Isı Transfer Hızı (q)" to "${fmtHeat(validRes.heatRateWatts, 1)} W (${fmtHeat(validRes.heatRateKiloWatts, 3)} kW)")
                                add("Saatlik Isı Kaybı" to "${fmtHeat(validRes.heatRateKcalPerHour, 1)} kcal/h")
                                add("Birim Isı Akısı (q'')" to "${fmtHeat(validRes.heatFluxWPerM2, 2)} W/m²")
                                add("Toplam Isıl Direnç (R_top)" to "${fmtHeat(validRes.totalThermalResistanceKPerW, 5)} K/W")
                                add("Duvar U Değeri" to "${fmtHeat(validRes.overallUValueWPerM2K, 3)} W/(m²·K)")
                                validRes.layerBreakdowns.forEachIndexed { idx, b ->
                                    add(
                                        "${idx + 1}. ${b.name} (%${fmtHeat(b.resistanceSharePercent, 1)})" to
                                            "${fmtHeat(b.hotSideTempCelsius, 1)}°C → ${fmtHeat(b.coldSideTempCelsius, 1)}°C"
                                    )
                                }
                            }
                            ResultCard(
                                title = "Çok Katmanlı Duvar Sonuçları",
                                primaryResultLabel = "Toplam Isı Transferi (q)",
                                primaryResultValue = "${fmtHeat(validRes.heatRateWatts, 1)} W",
                                items = items,
                                formulaSteps = validRes.formulaSteps,
                                favoriteCategory = "Isı"
                            )
                        }
                        item {
                            HeatAssumptionsCard(
                                methodTitle = "Seri Isıl Direnç Yöntemi ve Varsayımlar",
                                materialInfo = validRes.layerBreakdowns.joinToString(", ") { "${it.name} (k=${fmtHeat(it.thermalConductivityWPerMK, 3)})" },
                                assumptions = validRes.assumptions
                            )
                        }
                        item { DisclaimerCard() }
                    }
                }
            )
        }

        ConductionMode.PARALLEL_PATHS -> {
            val k1 = parseStrictHeatDouble(p1KStr)
            val l1 = parseStrictHeatDouble(p1ThickStr)
            val a1 = parseStrictHeatDouble(p1AreaStr)
            val k2 = parseStrictHeatDouble(p2KStr)
            val l2 = parseStrictHeatDouble(p2ThickStr)
            val a2 = parseStrictHeatDouble(p2AreaStr)
            val dt = parseStrictHeatDouble(pDeltaTStr)

            val uiErrors = buildList {
                if (k1 == null || k1 <= 0.0 || l1 == null || l1 <= 0.0 || a1 == null || a1 <= 0.0) add("1. paralel kol için k, L ve A değerleri > 0 olmalıdır.")
                if (k2 == null || k2 <= 0.0 || l2 == null || l2 <= 0.0 || a2 == null || a2 <= 0.0) add("2. paralel kol için k, L ve A değerleri > 0 olmalıdır.")
                if (dt == null) add("Sıcaklık farkı (ΔT) geçerli bir sayı olmalıdır.")
            }

            val res = if (uiErrors.isEmpty() && k1 != null && l1 != null && a1 != null && k2 != null && l2 != null && a2 != null && dt != null) {
                HeatCalculator.calculateParallelThermalResistance(
                    paths = listOf(
                        ParallelPathInput(p1Name, k1, l1, a1),
                        ParallelPathInput(p2Name, k2, l2, a2)
                    ),
                    deltaTCelsius = dt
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
                                Text("Paralel Isıl Direnç Ağı", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                HeatOptionChipRow(
                                    title = "Hesaplama Modu",
                                    options = listOf(
                                        ConductionMode.SINGLE_LAYER to "Tek Katman",
                                        ConductionMode.MULTI_LAYER_SERIES to "Çok Katmanlı Seri",
                                        ConductionMode.PARALLEL_PATHS to "Paralel Direnç"
                                    ),
                                    selected = mode,
                                    onSelect = { mode = it },
                                    testTagPrefix = "cond_mode"
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                KaplanNumberField(value = pDeltaTStr, onValueChange = { pDeltaTStr = it }, label = "Sıcaklık Farkı (ΔT)", unitSuffix = "°C", isError = dt == null, testTag = "input_par_dt")
                                Text("1. Kol: $p1Name", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                KaplanNumberField(value = p1KStr, onValueChange = { p1KStr = it }, label = "k₁", unitSuffix = "W/m·K", isError = k1 == null || k1 <= 0.0, testTag = "input_par_k1")
                                ResponsiveTwoColumnPair(
                                    first = { mod -> KaplanNumberField(value = p1ThickStr, onValueChange = { p1ThickStr = it }, label = "L₁", unitSuffix = "m", isError = l1 == null || l1 <= 0.0, testTag = "input_par_l1", modifier = mod) },
                                    second = { mod -> KaplanNumberField(value = p1AreaStr, onValueChange = { p1AreaStr = it }, label = "Alan A₁", unitSuffix = "m²", isError = a1 == null || a1 <= 0.0, testTag = "input_par_a1", modifier = mod) }
                                )
                                Text("2. Kol: $p2Name", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                KaplanNumberField(value = p2KStr, onValueChange = { p2KStr = it }, label = "k₂", unitSuffix = "W/m·K", isError = k2 == null || k2 <= 0.0, testTag = "input_par_k2")
                                ResponsiveTwoColumnPair(
                                    first = { mod -> KaplanNumberField(value = p2ThickStr, onValueChange = { p2ThickStr = it }, label = "L₂", unitSuffix = "m", isError = l2 == null || l2 <= 0.0, testTag = "input_par_l2", modifier = mod) },
                                    second = { mod -> KaplanNumberField(value = p2AreaStr, onValueChange = { p2AreaStr = it }, label = "Alan A₂", unitSuffix = "m²", isError = a2 == null || a2 <= 0.0, testTag = "input_par_a2", modifier = mod) }
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    if (allErrors.isNotEmpty() || validRes == null) {
                        item { HeatValidationErrorCard(allErrors, "par_validation_error_card") }
                    } else {
                        item { HeatWarningCard(validRes.warnings, "par_warning_card") }
                        item {
                            val items = buildList {
                                add("Toplam Isı Geçişi (q_top)" to "${fmtHeat(validRes.totalHeatRateWatts, 1)} W (${fmtHeat(validRes.totalHeatRateKiloWatts, 3)} kW)")
                                add("Eşdeğer Isıl Direnç (R_eş)" to "${fmtHeat(validRes.equivalentResistanceKPerW, 5)} K/W")
                                add("Eşdeğer U Değeri" to "${fmtHeat(validRes.equivalentUValueWPerM2K, 3)} W/(m²·K)")
                                add("Toplam Kesit Alanı" to "${fmtHeat(validRes.totalAreaM2, 2)} m²")
                                validRes.pathHeatRatesWatts.forEach { (pName, qVal) ->
                                    add("$pName Isı Akışı" to "${fmtHeat(qVal, 1)} W")
                                }
                            }
                            ResultCard(
                                title = "Paralel Isıl Direnç Sonuçları",
                                primaryResultLabel = "Toplam Isı Akışı (q_top)",
                                primaryResultValue = "${fmtHeat(validRes.totalHeatRateWatts, 1)} W",
                                items = items,
                                formulaSteps = validRes.formulaSteps,
                                favoriteCategory = "Isı"
                            )
                        }
                        item {
                            HeatAssumptionsCard(
                                methodTitle = "Paralel Direnç Varsayımları",
                                materialInfo = "$p1Name + $p2Name",
                                assumptions = validRes.assumptions
                            )
                        }
                        item { DisclaimerCard() }
                    }
                }
            )
        }
    }
}

@Composable
internal fun ConvectionHeatTab(
    hConvection: String,
    onHConvectionChange: (String) -> Unit,
    areaConv: String,
    onAreaConvChange: (String) -> Unit,
    deltaTConv: String,
    onDeltaTConvChange: (String) -> Unit
) {
    var regime by remember { mutableStateOf(ConvectionRegime.NATURAL) }
    var areaUnit by remember { mutableStateOf(HeatAreaUnit.M2) }

    val h = parseStrictHeatDouble(hConvection)
    val aRaw = parseStrictHeatDouble(areaConv)
    val dt = parseStrictHeatDouble(deltaTConv)

    val hInvalid = h == null || h <= 0.0
    val aInvalid = aRaw == null || aRaw <= 0.0
    val dtInvalid = dt == null

    val uiErrors = buildList {
        if (hInvalid) add("Taşınım katsayısı (h) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (aInvalid) add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (dtInvalid) add("Sıcaklık farkı (ΔT) geçerli bir sayı olmalıdır.")
    }

    val res = if (uiErrors.isEmpty() && h != null && aRaw != null && dt != null) {
        HeatCalculator.calculateConvection(
            convectionCoefficientWPerM2K = h,
            areaM2 = aRaw * areaUnit.factorToM2,
            deltaTCelsius = dt,
            regime = regime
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
                        Text("Newton Taşınımla Isı Transferi (Konveksiyon)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        HeatOptionChipRow(
                            title = "Taşınım Rejimi (Doğal / Zorlanmış Ayrımı)",
                            options = listOf(
                                ConvectionRegime.NATURAL to "Doğal Taşınım",
                                ConvectionRegime.FORCED to "Zorlanmış Taşınım",
                                ConvectionRegime.CUSTOM to "Özel / Korelasyon"
                            ),
                            selected = regime,
                            onSelect = { selectedReg ->
                                regime = selectedReg
                                if (selectedReg == ConvectionRegime.NATURAL && (h == null || h > 25.0)) {
                                    onHConvectionChange("10")
                                } else if (selectedReg == ConvectionRegime.FORCED && (h == null || h < 25.0)) {
                                    onHConvectionChange("50")
                                }
                            },
                            testTagPrefix = "conv_regime"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = regime.typicalRangeTr,
                            color = KaplanMetallicSilver,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KaplanNumberField(
                            value = hConvection,
                            onValueChange = onHConvectionChange,
                            label = "Taşınım Isı Transfer Katsayısı (h)",
                            unitSuffix = "W/(m²·K)",
                            isError = hInvalid,
                            testTag = "input_conv_h",
                            helperText = "Tipik literatür aralığı; kesin değer Nu/Re/Gr korelasyonuna bağlıdır"
                        )
                        HeatOptionChipRow(
                            title = "Alan Birimi",
                            options = listOf(HeatAreaUnit.M2 to "m²", HeatAreaUnit.CM2 to "cm²", HeatAreaUnit.MM2 to "mm²"),
                            selected = areaUnit,
                            onSelect = { areaUnit = it },
                            testTagPrefix = "conv_area_unit"
                        )
                        KaplanNumberField(
                            value = areaConv,
                            onValueChange = onAreaConvChange,
                            label = "Yüzey Alanı (A)",
                            unitSuffix = areaUnit.symbol,
                            isError = aInvalid,
                            testTag = "input_conv_a"
                        )
                        KaplanNumberField(
                            value = deltaTConv,
                            onValueChange = onDeltaTConvChange,
                            label = "Yüzey - Akışkan Sıcaklık Farkı (ΔT)",
                            unitSuffix = "°C / K",
                            isError = dtInvalid,
                            testTag = "input_conv_dt"
                        )
                    }
                }
            }
        },
        rightContent = {
            if (allErrors.isNotEmpty() || validRes == null) {
                item { HeatValidationErrorCard(allErrors, "conv_validation_error_card") }
            } else {
                item { HeatWarningCard(validRes.warnings, "conv_warning_card") }
                item {
                    val items = listOf(
                        "Taşınım Isı Transfer Hızı (q)" to "${fmtHeat(validRes.heatRateWatts, 1)} W (${fmtHeat(validRes.heatRateKiloWatts, 3)} kW)",
                        "Saatlik Isı Transferi" to "${fmtHeat(validRes.heatRateKcalPerHour, 1)} kcal/h",
                        "Birim Yüzey Isı Akısı (q'')" to "${fmtHeat(validRes.heatFluxWPerM2, 1)} W/m²",
                        "Taşınım Isıl Direnci (R_taş)" to "${fmtHeat(validRes.thermalResistanceKPerW, 5)} K/W",
                        "Taşınım Rejimi" to validRes.regime.titleTr
                    )
                    ResultCard(
                        title = "Newton Taşınım Sonuçları",
                        primaryResultLabel = "Taşınım Gücü (q)",
                        primaryResultValue = "${fmtHeat(validRes.heatRateKiloWatts, 2)} kW",
                        items = items,
                        formulaSteps = validRes.formulaSteps,
                        favoriteCategory = "Isı"
                    )
                }
                item {
                    HeatAssumptionsCard(
                        methodTitle = "Newton Taşınım Varsayımları",
                        materialInfo = validRes.regime.titleTr,
                        assumptions = validRes.assumptions
                    )
                }
                item { DisclaimerCard() }
            }
        }
    )
}
