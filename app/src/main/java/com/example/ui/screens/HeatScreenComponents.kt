package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculations.HeatCalculator
import com.example.domain.calculations.TemperatureUnit
import com.example.domain.calculations.WallLayerInput
import com.example.ui.components.DisclaimerCard
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.ResultCard
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

internal fun parseStrictHeatDouble(raw: String): Double? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    return if (parsed.isNaN() || parsed.isInfinite()) null else parsed
}

internal fun fmtHeat(v: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", v)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> HeatOptionChipRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = KaplanMetallicSilver,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEachIndexed { idx, (value, label) ->
                val isSelected = value == selected
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) KaplanOrangePrimary.copy(alpha = 0.22f) else Color(0xFF14171D),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) KaplanOrangePrimary else Color(0xFF343946)
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(value) }
                        .testTag("${testTagPrefix}_$idx")
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) KaplanOrangePrimary else Color(0xFFD1D5DB),
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HeatValidationErrorCard(
    errors: List<String>,
    testTag: String = "heat_validation_error_card"
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF261010),
        border = BorderStroke(1.2.dp, KaplanErrorRed),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = "Giriş Hatası",
                    tint = KaplanErrorRed,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Geçersiz Girdi — Hesaplama Durduruldu",
                    color = Color(0xFFFCA5A5),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            errors.forEach { err ->
                Text(
                    text = "• $err",
                    color = Color(0xFFFECACA),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
internal fun HeatWarningCard(
    warnings: List<String>,
    testTag: String = "heat_warning_card"
) {
    if (warnings.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF241B0A),
        border = BorderStroke(1.dp, KaplanWarningAmber),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Mühendislik Uyarısı",
                    tint = KaplanWarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mühendislik Uyarıları",
                    color = KaplanWarningAmber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            warnings.forEach { warn ->
                Text(
                    text = "• $warn",
                    color = Color(0xFFFDE68A),
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(vertical = 1.5.dp)
                )
            }
        }
    }
}

@Composable
internal fun HeatAssumptionsCard(
    methodTitle: String,
    materialInfo: String,
    assumptions: List<String>
) {
    KaplanMetallicCard(
        accentColor = Color(0xFF6B7280),
        cornerRadius = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Yöntem ve Varsayımlar",
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = methodTitle,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )
            }
            if (materialInfo.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Malzeme / Yüzey Özelliği: $materialInfo",
                    color = Color(0xFFD1D5DB),
                    fontSize = 11.5.sp
                )
            }
            assumptions.forEach { item ->
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "• $item",
                    color = KaplanMetallicSilver,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
internal fun RadiationHeatTab(
    emissivityStr: String,
    onEmissivityChange: (String) -> Unit,
    areaStr: String,
    onAreaChange: (String) -> Unit,
    surfaceTempStr: String,
    onSurfaceTempChange: (String) -> Unit,
    surroundingsTempStr: String,
    onSurroundingsTempChange: (String) -> Unit,
    tempUnit: TemperatureUnit,
    onTempUnitChange: (TemperatureUnit) -> Unit,
    surfaceNote: String,
    onSurfaceNoteChange: (String) -> Unit
) {
    val eps = parseStrictHeatDouble(emissivityStr)
    val area = parseStrictHeatDouble(areaStr)
    val ts = parseStrictHeatDouble(surfaceTempStr)
    val tSurr = parseStrictHeatDouble(surroundingsTempStr)

    val epsInvalid = eps == null || eps <= 0.0 || eps > 1.0
    val areaInvalid = area == null || area <= 0.0
    val tsInvalid = ts == null || HeatCalculator.toKelvin(ts, tempUnit) == null
    val tSurrInvalid = tSurr == null || HeatCalculator.toKelvin(tSurr, tempUnit) == null

    val uiErrors = buildList {
        if (epsInvalid) add("Emisivite (ε) 0'dan büyük ve en fazla 1.0 olmalıdır.")
        if (areaInvalid) add("Yüzey alanı (A) sıfırdan büyük geçerli bir sayı olmalıdır.")
        if (tsInvalid) add("Yüzey sıcaklığı (T_s) mutlak sıfırın altında olamaz ve geçerli bir sayı olmalıdır.")
        if (tSurrInvalid) add("Ortam sıcaklığı (T_ortam) mutlak sıfırın altında olamaz ve geçerli bir sayı olmalıdır.")
    }

    val res = if (uiErrors.isEmpty() && eps != null && area != null && ts != null && tSurr != null) {
        HeatCalculator.calculateRadiation(
            emissivity = eps,
            areaM2 = area,
            surfaceTempValue = ts,
            surroundingsTempValue = tSurr,
            tempUnit = tempUnit,
            surfaceSummary = surfaceNote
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
                        Text(
                            "Stefan-Boltzmann Işınım Isı Transferi",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HeatOptionChipRow(
                            title = "Sıcaklık Giriş Birimi (Hesapta Kelvin'e çevrilir)",
                            options = listOf(
                                TemperatureUnit.CELSIUS to "°C",
                                TemperatureUnit.KELVIN to "K",
                                TemperatureUnit.FAHRENHEIT to "°F"
                            ),
                            selected = tempUnit,
                            onSelect = onTempUnitChange,
                            testTagPrefix = "rad_temp_unit"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HeatOptionChipRow(
                            title = "Referans Yüzey Emisivitesi (ε)",
                            options = listOf(
                                "0.79" to "Oksitli Çelik (0.79)",
                                "0.93" to "Mat Boya/Tuğla (0.93)",
                                "0.45" to "Paslanmaz (0.45)",
                                "0.09" to "Parlak Alüminyum (0.09)"
                            ),
                            selected = emissivityStr.trim().replace(',', '.'),
                            onSelect = { preset ->
                                onEmissivityChange(preset)
                                val label = when (preset) {
                                    "0.79" -> "Oksitli karbon çeliği referans yüzeyi (ε≈0.79)"
                                    "0.93" -> "Mat boyalı / tuğla referans yüzeyi (ε≈0.93)"
                                    "0.45" -> "Paslanmaz çelik referans yüzeyi (ε≈0.45)"
                                    else -> "Parlak alüminyum referans yüzeyi (ε≈0.09)"
                                }
                                onSurfaceNoteChange(label)
                            },
                            testTagPrefix = "rad_preset"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KaplanNumberField(
                            value = emissivityStr,
                            onValueChange = {
                                onEmissivityChange(it)
                                onSurfaceNoteChange("Kullanıcı tanımlı emisivite")
                            },
                            label = "Emisivite (ε)",
                            unitSuffix = "0 < ε ≤ 1",
                            isError = epsInvalid,
                            testTag = "input_rad_eps",
                            helperText = "Kara cisim: 1.0 | Yüzey pürüzlülüğü ve oksidasyona bağlıdır"
                        )
                        KaplanNumberField(
                            value = areaStr,
                            onValueChange = onAreaChange,
                            label = "Yayıcı Yüzey Alanı (A)",
                            unitSuffix = "m²",
                            isError = areaInvalid,
                            testTag = "input_rad_area"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = surfaceTempStr,
                                    onValueChange = onSurfaceTempChange,
                                    label = "Yüzey Sıcaklığı (T_s)",
                                    unitSuffix = tempUnit.symbol,
                                    isError = tsInvalid,
                                    testTag = "input_rad_ts",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = surroundingsTempStr,
                                    onValueChange = onSurroundingsTempChange,
                                    label = "Ortam Sıcaklığı (T_ortam)",
                                    unitSuffix = tempUnit.symbol,
                                    isError = tSurrInvalid,
                                    testTag = "input_rad_tsurr",
                                    modifier = mod
                                )
                            }
                        )
                    }
                }
            }
        },
        rightContent = {
            if (allErrors.isNotEmpty() || validRes == null) {
                item { HeatValidationErrorCard(allErrors, "rad_validation_error_card") }
            } else {
                item { HeatWarningCard(validRes.warnings, "rad_warning_card") }
                item {
                    val items = listOf(
                        "Işınım Isı Akışı (q_rad)" to "${fmtHeat(validRes.heatRateWatts, 1)} W (${fmtHeat(validRes.heatRateKiloWatts, 3)} kW)",
                        "Saatlik Işınım Transferi" to "${fmtHeat(validRes.heatRateKcalPerHour, 1)} kcal/h",
                        "Birim Yüzey Işınım Akısı (q'')" to "${fmtHeat(validRes.heatFluxWPerM2, 1)} W/m²",
                        "Yüzey Mutlak Sıcaklığı (T_s)" to "${fmtHeat(validRes.surfaceTempKelvin, 2)} K (${fmtHeat(validRes.surfaceTempCelsius, 2)} °C)",
                        "Ortam Mutlak Sıcaklığı (T_ortam)" to "${fmtHeat(validRes.surroundingsTempKelvin, 2)} K (${fmtHeat(validRes.surroundingsTempCelsius, 2)} °C)",
                        "Doğrusallaştırılmış h_rad" to "${fmtHeat(validRes.linearizedCoeffWPerM2K, 2)} W/(m²·K)",
                        "Işınım Isıl Direnci (R_rad)" to (validRes.radiationResistanceKPerW?.let { "${fmtHeat(it, 5)} K/W" } ?: "Tanımsız (0 K)")
                    )
                    ResultCard(
                        title = "Işınım Analizi (Stefan-Boltzmann)",
                        primaryResultLabel = "Işınım Isı Transfer Hızı (q_rad)",
                        primaryResultValue = "${fmtHeat(validRes.heatRateWatts, 1)} W",
                        items = items,
                        formulaSteps = validRes.formulaSteps,
                        favoriteCategory = "Isı"
                    )
                }
                item {
                    HeatAssumptionsCard(
                        methodTitle = "Stefan-Boltzmann Yöntemi ve Varsayımlar",
                        materialInfo = surfaceNote,
                        assumptions = validRes.assumptions
                    )
                }
                item { DisclaimerCard() }
            }
        }
    )
}

@Composable
internal fun TotalLossInsulationTab(
    tempUnit: TemperatureUnit,
    onTempUnitChange: (TemperatureUnit) -> Unit,
    innerTempStr: String,
    onInnerTempChange: (String) -> Unit,
    outerTempStr: String,
    onOuterTempChange: (String) -> Unit,
    areaStr: String,
    onAreaChange: (String) -> Unit,
    wallConductivityStr: String,
    onWallConductivityChange: (String) -> Unit,
    wallThicknessMmStr: String,
    onWallThicknessMmChange: (String) -> Unit,
    innerHStr: String,
    onInnerHChange: (String) -> Unit,
    outerHStr: String,
    onOuterHChange: (String) -> Unit,
    includeRadiation: Boolean,
    onIncludeRadiationChange: (Boolean) -> Unit,
    outerEmissivityStr: String,
    onOuterEmissivityChange: (String) -> Unit,
    insulationKStr: String,
    onInsulationKChange: (String) -> Unit,
    targetLossWattsStr: String,
    onTargetLossWattsChange: (String) -> Unit,
    equipEffPercentStr: String,
    onEquipEffPercentChange: (String) -> Unit,
    onSaveHistory: ((String, String, String, String) -> Unit)? = null,
    isSaved: Boolean = false
) {
    val tIn = parseStrictHeatDouble(innerTempStr)
    val tOut = parseStrictHeatDouble(outerTempStr)
    val area = parseStrictHeatDouble(areaStr)
    val wallK = parseStrictHeatDouble(wallConductivityStr)
    val wallThickMm = parseStrictHeatDouble(wallThicknessMmStr)
    val hIn = parseStrictHeatDouble(innerHStr)
    val hOut = parseStrictHeatDouble(outerHStr)
    val eps = parseStrictHeatDouble(outerEmissivityStr)
    val insK = parseStrictHeatDouble(insulationKStr)
    val targetLoss = parseStrictHeatDouble(targetLossWattsStr)
    val effPct = parseStrictHeatDouble(equipEffPercentStr)

    val tInInvalid = tIn == null || HeatCalculator.toKelvin(tIn, tempUnit) == null
    val tOutInvalid = tOut == null || HeatCalculator.toKelvin(tOut, tempUnit) == null
    val areaInvalid = area == null || area <= 0.0
    val wallKInvalid = wallK == null || wallK <= 0.0
    val wallThickInvalid = wallThickMm == null || wallThickMm <= 0.0
    val hInInvalid = hIn == null || hIn <= 0.0
    val hOutInvalid = hOut == null || hOut <= 0.0
    val epsInvalid = includeRadiation && (eps == null || eps <= 0.0 || eps > 1.0)
    val insKInvalid = insK == null || insK <= 0.0
    val targetInvalid = targetLoss == null || targetLoss <= 0.0
    val effInvalid = effPct == null || effPct <= 0.0 || effPct > 100.0

    val uiErrors = buildList {
        if (tInInvalid) add("İç ortam sıcaklığı mutlak sıfırın altında olamaz ve geçerli sayı olmalıdır.")
        if (tOutInvalid) add("Dış ortam sıcaklığı mutlak sıfırın altında olamaz ve geçerli sayı olmalıdır.")
        if (areaInvalid) add("Yüzey alanı (A) sıfırdan büyük olmalıdır.")
        if (wallKInvalid) add("Duvar ısıl iletkenliği (k_duvar) sıfırdan büyük olmalıdır.")
        if (wallThickInvalid) add("Duvar kalınlığı (mm) sıfırdan büyük olmalıdır.")
        if (hInInvalid) add("İç taşınım katsayısı (h_iç) sıfırdan büyük olmalıdır.")
        if (hOutInvalid) add("Dış taşınım katsayısı (h_dış) sıfırdan büyük olmalıdır.")
        if (epsInvalid) add("Dış yüzey emisivitesi (ε) 0 < ε ≤ 1 aralığında olmalıdır.")
        if (insKInvalid) add("Yalıtım iletkenliği (k_yalıtım) sıfırdan büyük olmalıdır.")
        if (targetInvalid) add("Hedef maksimum ısı kaybı (W) sıfırdan büyük olmalıdır.")
        if (effInvalid) add("Isıtma/soğutma ekipman verimi %0 < η ≤ %100 olmalıdır.")
    }

    val res = if (uiErrors.isEmpty() && tIn != null && tOut != null && area != null &&
        wallK != null && wallThickMm != null && hIn != null && hOut != null &&
        insK != null && targetLoss != null && effPct != null
    ) {
        HeatCalculator.calculateTotalHeatLossAndInsulation(
            innerTempValue = tIn,
            outerAmbientTempValue = tOut,
            tempUnit = tempUnit,
            areaM2 = area,
            wallLayers = listOf(WallLayerInput("Ana Duvar", wallK, wallThickMm / 1000.0)),
            innerConvectionH = hIn,
            outerConvectionH = hOut,
            includeRadiation = includeRadiation,
            outerEmissivity = eps ?: 0.85,
            insulationConductivityWPerMK = insK,
            targetMaxHeatLossWatts = targetLoss,
            systemEfficiencyPercent = effPct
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
                        Text(
                            "Toplam Isı Kaybı & Yalıtım Tasarımı",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HeatOptionChipRow(
                            title = "Sıcaklık Birimi",
                            options = listOf(
                                TemperatureUnit.CELSIUS to "°C",
                                TemperatureUnit.KELVIN to "K",
                                TemperatureUnit.FAHRENHEIT to "°F"
                            ),
                            selected = tempUnit,
                            onSelect = onTempUnitChange,
                            testTagPrefix = "loss_temp_unit"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = innerTempStr,
                                    onValueChange = onInnerTempChange,
                                    label = "İç Sıcaklık (T_iç)",
                                    unitSuffix = tempUnit.symbol,
                                    isError = tInInvalid,
                                    testTag = "input_loss_tin",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = outerTempStr,
                                    onValueChange = onOuterTempChange,
                                    label = "Dış Sıcaklık (T_dış)",
                                    unitSuffix = tempUnit.symbol,
                                    isError = tOutInvalid,
                                    testTag = "input_loss_tout",
                                    modifier = mod
                                )
                            }
                        )
                        KaplanNumberField(
                            value = areaStr,
                            onValueChange = onAreaChange,
                            label = "Toplam Yüzey Alanı (A)",
                            unitSuffix = "m²",
                            isError = areaInvalid,
                            testTag = "input_loss_area"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = wallConductivityStr,
                                    onValueChange = onWallConductivityChange,
                                    label = "Duvar k Değeri",
                                    unitSuffix = "W/m·K",
                                    isError = wallKInvalid,
                                    testTag = "input_loss_wall_k",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = wallThicknessMmStr,
                                    onValueChange = onWallThicknessMmChange,
                                    label = "Duvar Kalınlığı",
                                    unitSuffix = "mm",
                                    isError = wallThickInvalid,
                                    testTag = "input_loss_wall_mm",
                                    modifier = mod
                                )
                            }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = innerHStr,
                                    onValueChange = onInnerHChange,
                                    label = "İç Taşınım (h_iç)",
                                    unitSuffix = "W/m²K",
                                    isError = hInInvalid,
                                    testTag = "input_loss_hin",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = outerHStr,
                                    onValueChange = onOuterHChange,
                                    label = "Dış Taşınım (h_dış)",
                                    unitSuffix = "W/m²K",
                                    isError = hOutInvalid,
                                    testTag = "input_loss_hout",
                                    modifier = mod
                                )
                            }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Dış Yüzey Işınımını Dahil Et (Stefan-Boltzmann)",
                                color = Color(0xFFD1D5DB),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = includeRadiation,
                                onCheckedChange = onIncludeRadiationChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = KaplanOrangePrimary
                                ),
                                modifier = Modifier.testTag("switch_loss_radiation")
                            )
                        }
                        if (includeRadiation) {
                            KaplanNumberField(
                                value = outerEmissivityStr,
                                onValueChange = onOuterEmissivityChange,
                                label = "Dış Yüzey Emisivitesi (ε)",
                                unitSuffix = "0 < ε ≤ 1",
                                isError = epsInvalid,
                                testTag = "input_loss_eps"
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HeatOptionChipRow(
                            title = "Yalıtım Malzemesi Referansı (k_yalıtım)",
                            options = listOf(
                                "0.040" to "Taş Yünü (0.040)",
                                "0.026" to "PUR Köpük (0.026)"
                            ),
                            selected = insulationKStr.trim().replace(',', '.'),
                            onSelect = onInsulationKChange,
                            testTagPrefix = "loss_ins_preset"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = insulationKStr,
                                    onValueChange = onInsulationKChange,
                                    label = "Yalıtım k Değeri",
                                    unitSuffix = "W/m·K",
                                    isError = insKInvalid,
                                    testTag = "input_loss_insk",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = targetLossWattsStr,
                                    onValueChange = onTargetLossWattsChange,
                                    label = "Hedef Maks. Kayıp",
                                    unitSuffix = "W",
                                    isError = targetInvalid,
                                    testTag = "input_loss_target",
                                    modifier = mod
                                )
                            }
                        )
                        KaplanNumberField(
                            value = equipEffPercentStr,
                            onValueChange = onEquipEffPercentChange,
                            label = "Isıtma / Soğutma Sistemi Verimi (η)",
                            unitSuffix = "%",
                            isError = effInvalid,
                            testTag = "input_loss_eff"
                        )
                    }
                }
            }
        },
        rightContent = {
            if (allErrors.isNotEmpty() || validRes == null) {
                item { HeatValidationErrorCard(allErrors, "loss_validation_error_card") }
            } else {
                item { HeatWarningCard(validRes.warnings, "loss_warning_card") }
                item {
                    val items = buildList {
                        add("Toplam Isı Kaybı (Yalıtımsız)" to "${fmtHeat(validRes.totalHeatLossWatts, 1)} W (${fmtHeat(validRes.totalHeatLossKiloWatts, 3)} kW)")
                        add("Saatlik Toplam Kayıp" to "${fmtHeat(validRes.totalHeatLossKcalPerHour, 1)} kcal/h")
                        add("İletim + İç Taşınım Direnci" to "R_iletim=${fmtHeat(validRes.conductionResistanceKPerW, 5)} | R_iç=${fmtHeat(validRes.innerConvectionResistanceKPerW, 5)} K/W")
                        add("Dış Taşınım / Işınım Payları" to "Taşınım=${fmtHeat(validRes.outerConvectionHeatRateWatts, 1)} W | Işınım=${fmtHeat(validRes.outerRadiationHeatRateWatts, 1)} W")
                        add("Toplam Isıl Direnç / U Değeri" to "R_top=${fmtHeat(validRes.totalThermalResistanceKPerW, 5)} K/W | U=${fmtHeat(validRes.overallUValueWPerM2K, 3)} W/m²K")
                        add("Dış Yüzey Sıcaklığı" to "${fmtHeat(validRes.outerSurfaceTempCelsius, 2)} °C (${fmtHeat(validRes.outerSurfaceTempKelvin, 2)} K)")
                        add(
                            (if (validRes.isCoolingLoad) "Gerekli Soğutma Gücü" else "Gerekli Isıtma Gücü") to
                                "${fmtHeat(validRes.requiredHeatingOrCoolingPowerKw, 3)} kW"
                        )
                        validRes.requiredInsulationThicknessMm?.let { reqMm ->
                            add("Hedef İçin Gerekli Yalıtım Kalınlığı" to "${fmtHeat(reqMm, 1)} mm (${fmtHeat(reqMm / 1000.0, 4)} m)")
                        }
                        validRes.heatLossWithRequiredInsulationWatts?.let { qRem ->
                            val red = validRes.heatLossReductionPercent ?: 0.0
                            add("Yalıtım Sonrası Isı Kaybı" to "${fmtHeat(qRem, 1)} W (%${fmtHeat(red, 1)} azalma)")
                        }
                        validRes.insulationComparisons.forEach { comp ->
                            add("Kalınlık Etkisi (+${fmtHeat(comp.thicknessMm, 0)} mm)" to "${fmtHeat(comp.heatLossWatts, 1)} W (%${fmtHeat(comp.reductionPercent, 1)} düşüş)")
                        }
                    }
                    ResultCard(
                        title = "Birleşik Isı Kaybı ve Yalıtım",
                        primaryResultLabel = "Toplam Isı Kaybı (Yalıtımsız)",
                        primaryResultValue = "${fmtHeat(validRes.totalHeatLossWatts, 1)} W",
                        items = items,
                        formulaSteps = validRes.formulaSteps,
                        isSaved = isSaved,
                        favoriteCategory = "Isı",
                        onSaveToHistory = onSaveHistory?.let { saveFn ->
                            {
                                saveFn(
                                    "Isı Kaybı: ${fmtHeat(validRes.totalHeatLossKiloWatts, 2)} kW",
                                    "T_iç=${fmtHeat(validRes.innerTempCelsius, 1)}°C, T_dış=${fmtHeat(validRes.outerAmbientTempCelsius, 1)}°C, A=${fmtHeat(validRes.areaM2, 1)}m²",
                                    "q=${fmtHeat(validRes.totalHeatLossWatts, 1)}W, L_yal=${fmtHeat(validRes.requiredInsulationThicknessMm ?: 0.0, 1)}mm",
                                    validRes.formulaSteps
                                )
                            }
                        }
                    )
                }
                item {
                    HeatAssumptionsCard(
                        methodTitle = "Hesaplama Yöntemi ve Sistem Sınırı",
                        materialInfo = validRes.materialSummary,
                        assumptions = validRes.assumptions
                    )
                }
                item { DisclaimerCard() }
            }
        }
    )
}
