package com.example.ui.screens.fluid

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.fluid.FluidFlowUnit
import com.example.domain.fluid.FluidPressureUnit
import com.example.domain.fluid.FluidTemperatureUnit
import com.example.domain.fluid.PneumaticAirSystemResult
import com.example.domain.fluid.PneumaticCylinderSpec
import com.example.domain.fluid.ProportionalValveInput
import com.example.domain.fluid.ProportionalValveResult
import com.example.domain.fluid.ValveAndPneumaticAirCalculator
import com.example.domain.fluid.ValveCoefficientUnit
import com.example.domain.fluid.ValveServiceType
import com.example.domain.fluid.ValveSolveMode
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

@Composable
fun ValveAndPneumaticAirScreen(
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    initialTab: Int = 0,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    // -------------------------------------------------------------------------
    // TAB 0 STATE: Oransal Valf (Kv / Cv)
    // -------------------------------------------------------------------------
    var serviceType by remember { mutableStateOf(ValveServiceType.LIQUID) }
    var solveMode by remember { mutableStateOf(ValveSolveMode.SOLVE_KV_CV) }
    var selectedPresetId by remember { mutableStateOf("water") }
    var pressureUnit by remember { mutableStateOf(FluidPressureUnit.BAR_G) }
    var flowUnit by remember { mutableStateOf(FluidFlowUnit.M3_H) }
    var coeffUnit by remember { mutableStateOf(ValveCoefficientUnit.KV) }
    var tempUnit by remember { mutableStateOf(FluidTemperatureUnit.CELSIUS) }

    var p1Str by remember { mutableStateOf("6.0") }
    var p2Str by remember { mutableStateOf("4.0") }
    var flowStr by remember { mutableStateOf("10.0") }
    var coeffStr by remember { mutableStateOf("5.0") }
    var densityStr by remember { mutableStateOf("998.2") }
    var tempStr by remember { mutableStateOf("20.0") }
    var gammaStr by remember { mutableStateOf("1.40") }
    var xtStr by remember { mutableStateOf("") }

    var valveIsDirty by remember { mutableStateOf(false) }
    var valveSaved by remember { mutableStateOf(false) }

    fun buildValveInput(): ProportionalValveInput {
        val densityVal = densityStr.parseFluidDoubleOrNull()
        val p1Val = p1Str.parseFluidDoubleOrNull()
        val p2Val = p2Str.parseFluidDoubleOrNull()
        val flowVal = flowStr.parseFluidDoubleOrNull()
        val coeffVal = coeffStr.parseFluidDoubleOrNull()
        val tempVal = tempStr.parseFluidDoubleOrNull()
        val gammaVal = gammaStr.parseFluidDoubleOrNull() ?: 1.40
        val xtVal = xtStr.trim().takeIf { it.isNotEmpty() }?.let { it.replace(',', '.').toDoubleOrNull() ?: -1.0 }

        return ProportionalValveInput(
            serviceType = serviceType,
            solveMode = solveMode,
            presetId = selectedPresetId,
            flowValue = flowVal,
            flowUnit = flowUnit,
            valveCoefficientValue = coeffVal,
            valveCoefficientUnit = coeffUnit,
            inletPressure = p1Val,
            outletPressure = p2Val,
            pressureUnit = pressureUnit,
            temperature = tempVal,
            temperatureUnit = tempUnit,
            densityKgM3 = densityVal,
            gammaRatio = gammaVal,
            manufacturerXt = xtVal
        )
    }

    var valveResult by remember {
        mutableStateOf<ProportionalValveResult>(
            ValveAndPneumaticAirCalculator.calculateProportionalValve(buildValveInput())
        )
    }

    // -------------------------------------------------------------------------
    // TAB 1 STATE: Pnömatik Silindir & Kompresör Hava Tüketimi
    // -------------------------------------------------------------------------
    var cylLabelStr by remember { mutableStateOf("Ana Silindir") }
    var isDoubleActing by remember { mutableStateOf(true) }
    var pistonDStr by remember { mutableStateOf("63") }
    var rodDStr by remember { mutableStateOf("20") }
    var strokeStr by remember { mutableStateOf("200") }
    var cyclesStr by remember { mutableStateOf("15") }
    var pneuPressureStr by remember { mutableStateOf("6.0") }
    var pneuPressureUnit by remember { mutableStateOf(FluidPressureUnit.BAR_G) }
    var qtyStr by remember { mutableStateOf("1") }
    var deadVolumePctStr by remember { mutableStateOf("0") }

    var simultaneityStr by remember { mutableStateOf("1.0") }
    var leakagePctStr by remember { mutableStateOf("15") }
    var safetyMarginPctStr by remember { mutableStateOf("20") }

    val extraCylinders = remember { mutableStateListOf<PneumaticCylinderSpec>() }
    var pneuIsDirty by remember { mutableStateOf(false) }
    var pneuSaved by remember { mutableStateOf(false) }

    fun buildActiveCylinderSpec(id: String = "primary", labelOverride: String? = null): PneumaticCylinderSpec {
        return PneumaticCylinderSpec(
            id = id,
            label = labelOverride ?: cylLabelStr.ifBlank { "Ana Silindir" },
            isDoubleActing = isDoubleActing,
            pistonDiameterMm = pistonDStr.parseFluidDoubleOrNull() ?: -1.0,
            rodDiameterMm = if (isDoubleActing) (rodDStr.parseFluidDoubleOrNull() ?: -1.0) else 0.0,
            strokeMm = strokeStr.parseFluidDoubleOrNull() ?: -1.0,
            cyclesPerMinute = cyclesStr.parseFluidDoubleOrNull() ?: -1.0,
            workingPressure = pneuPressureStr.parseFluidDoubleOrNull() ?: -1.0,
            pressureUnit = pneuPressureUnit,
            quantity = qtyStr.trim().toIntOrNull() ?: -1,
            deadVolumeAllowancePct = deadVolumePctStr.parseFluidDoubleOrNull() ?: -1.0
        )
    }

    fun calculatePneumaticNow(): PneumaticAirSystemResult {
        val primary = buildActiveCylinderSpec()
        val allCyls = listOf(primary) + extraCylinders
        return ValveAndPneumaticAirCalculator.calculatePneumaticAirSystem(
            cylinders = allCyls,
            simultaneityFactor = simultaneityStr.parseFluidDoubleOrNull() ?: -1.0,
            leakageAllowancePct = leakagePctStr.parseFluidDoubleOrNull() ?: -1.0,
            safetyMarginPct = safetyMarginPctStr.parseFluidDoubleOrNull() ?: -1.0
        )
    }

    var pneumaticResult by remember {
        mutableStateOf(calculatePneumaticNow())
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Oransal Valf & Pnömatik",
                subtitle = "Kv/Cv AKIŞ & HAVA TÜKETİMİ",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // Sub-module Tab Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Pair(0, "Oransal Valf (Kv/Cv)"),
                    Pair(1, "Pnömatik Hava Tüketimi")
                ).forEach { (idx, title) ->
                    val isSel = selectedTab == idx
                    val tag = if (idx == 0) "tab_valve_sizing" else "tab_pneumatic_air"
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSel) KaplanOrangePrimary else Color(0xFF17191F)
                        ),
                        border = BorderStroke(1.dp, if (isSel) KaplanOrangePrimary else KaplanBorderGray),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                color = if (isSel) Color(0xFF060709) else KaplanDashboardSubtitle,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                ResponsiveCalculatorLayout(
                    leftContent = {
                        item {
                            KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Valf Servis Tipi ve Hesap Modu",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                FluidOptionChipRow(
                                    title = "Akışkan Fazı",
                                    options = ValveServiceType.entries.map { it.name to it.labelTr },
                                    selectedKey = serviceType.name,
                                    onSelect = { key ->
                                        val nextType = ValveServiceType.valueOf(key)
                                        if (nextType != serviceType) {
                                            serviceType = nextType
                                            val defaultPreset = ValveAndPneumaticAirCalculator.fluidPresets.first { it.serviceType == nextType }
                                            selectedPresetId = defaultPreset.id
                                            densityStr = defaultPreset.defaultDensityKgM3.toString()
                                            gammaStr = defaultPreset.specificHeatRatioGamma.toString()
                                            flowUnit = if (nextType == ValveServiceType.LIQUID) FluidFlowUnit.M3_H else FluidFlowUnit.NM3_H
                                            flowStr = if (nextType == ValveServiceType.LIQUID) "10.0" else "60.0"
                                            valveIsDirty = true
                                            valveSaved = false
                                        }
                                    },
                                    testTagPrefix = "valve_service"
                                )

                                FluidOptionChipRow(
                                    title = "Çözüm Modu",
                                    options = ValveSolveMode.entries.map { it.name to it.labelTr },
                                    selectedKey = solveMode.name,
                                    onSelect = { key ->
                                        solveMode = ValveSolveMode.valueOf(key)
                                        valveIsDirty = true
                                        valveSaved = false
                                    },
                                    testTagPrefix = "valve_mode"
                                )

                                if (solveMode != ValveSolveMode.CONVERT_KV_CV) {
                                    val matchingPresets = ValveAndPneumaticAirCalculator.fluidPresets.filter {
                                        it.serviceType == serviceType
                                    }
                                    FluidOptionChipRow(
                                        title = "Akışkan Türü",
                                        options = matchingPresets.map { it.id to it.nameTr },
                                        selectedKey = selectedPresetId,
                                        onSelect = { id ->
                                            selectedPresetId = id
                                            ValveAndPneumaticAirCalculator.presetById(id)?.let { p ->
                                                densityStr = p.defaultDensityKgM3.toString()
                                                gammaStr = p.specificHeatRatioGamma.toString()
                                                if (tempUnit == FluidTemperatureUnit.CELSIUS) {
                                                    tempStr = p.defaultTempCelsius.toString()
                                                }
                                            }
                                            valveIsDirty = true
                                            valveSaved = false
                                        },
                                        testTagPrefix = "valve_preset"
                                    )
                                }
                            }
                        }
                    }

                    item {
                        KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Akışkan, Basınç ve Debi Girişleri",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                if (solveMode == ValveSolveMode.CONVERT_KV_CV ||
                                    solveMode == ValveSolveMode.SOLVE_FLOW ||
                                    solveMode == ValveSolveMode.SOLVE_DELTA_P
                                ) {
                                    FluidOptionChipRow(
                                        title = "Valf Katsayısı Birimi",
                                        options = ValveCoefficientUnit.entries.map { it.name to it.symbol },
                                        selectedKey = coeffUnit.name,
                                        onSelect = {
                                            coeffUnit = ValveCoefficientUnit.valueOf(it)
                                            valveIsDirty = true
                                            valveSaved = false
                                        },
                                        testTagPrefix = "valve_coeff_unit"
                                    )
                                    KaplanNumberField(
                                        value = coeffStr,
                                        onValueChange = { coeffStr = it; valveIsDirty = true; valveSaved = false },
                                        label = if (coeffUnit == ValveCoefficientUnit.KV) "Valf Katsayısı (Kv)" else "Valf Katsayısı (Cv)",
                                        unitSuffix = if (coeffUnit == ValveCoefficientUnit.KV) "m³/h" else "gpm",
                                        testTag = "input_valve_coeff"
                                    )
                                }

                                if (solveMode != ValveSolveMode.CONVERT_KV_CV) {
                                    FluidOptionChipRow(
                                        title = "Basınç Birimi",
                                        options = FluidPressureUnit.entries.map { it.name to it.symbol },
                                        selectedKey = pressureUnit.name,
                                        onSelect = {
                                            pressureUnit = FluidPressureUnit.valueOf(it)
                                            valveIsDirty = true
                                            valveSaved = false
                                        },
                                        testTagPrefix = "valve_press_unit"
                                    )

                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            KaplanNumberField(
                                                value = p1Str,
                                                onValueChange = { p1Str = it; valveIsDirty = true; valveSaved = false },
                                                label = "Giriş Basıncı (P₁)",
                                                unitSuffix = pressureUnit.symbol,
                                                testTag = "input_valve_p1",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            if (solveMode != ValveSolveMode.SOLVE_DELTA_P) {
                                                KaplanNumberField(
                                                    value = p2Str,
                                                    onValueChange = { p2Str = it; valveIsDirty = true; valveSaved = false },
                                                    label = "Çıkış Basıncı (P₂)",
                                                    unitSuffix = pressureUnit.symbol,
                                                    testTag = "input_valve_p2",
                                                    modifier = mod
                                                )
                                            }
                                        }
                                    )

                                    if (solveMode == ValveSolveMode.SOLVE_KV_CV || solveMode == ValveSolveMode.SOLVE_DELTA_P) {
                                        val validFlowUnits = FluidFlowUnit.entries.filter {
                                            if (serviceType == ValveServiceType.LIQUID) it.supportsLiquid else it.supportsGas
                                        }
                                        FluidOptionChipRow(
                                            title = "Debi Birimi",
                                            options = validFlowUnits.map { it.name to it.symbol },
                                            selectedKey = flowUnit.name,
                                            onSelect = {
                                                flowUnit = FluidFlowUnit.valueOf(it)
                                                valveIsDirty = true
                                                valveSaved = false
                                            },
                                            testTagPrefix = "valve_flow_unit"
                                        )
                                        KaplanNumberField(
                                            value = flowStr,
                                            onValueChange = { flowStr = it; valveIsDirty = true; valveSaved = false },
                                            label = if (serviceType == ValveServiceType.LIQUID) "Akış Debisi (Q)" else "Normal Gaz Debisi (Qn)",
                                            unitSuffix = flowUnit.symbol,
                                            testTag = "input_valve_flow"
                                        )
                                    }

                                    FluidOptionChipRow(
                                        title = "Sıcaklık Birimi",
                                        options = FluidTemperatureUnit.entries.map { it.name to it.symbol },
                                        selectedKey = tempUnit.name,
                                        onSelect = {
                                            tempUnit = FluidTemperatureUnit.valueOf(it)
                                            valveIsDirty = true
                                            valveSaved = false
                                        },
                                        testTagPrefix = "valve_temp_unit"
                                    )

                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            KaplanNumberField(
                                                value = densityStr,
                                                onValueChange = { densityStr = it; valveIsDirty = true; valveSaved = false },
                                                label = if (serviceType == ValveServiceType.LIQUID) "Yoğunluk (ρ)" else "Normal Yoğunluk (ρₙ)",
                                                unitSuffix = if (serviceType == ValveServiceType.LIQUID) "kg/m³" else "kg/Nm³",
                                                testTag = "input_valve_density",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            KaplanNumberField(
                                                value = tempStr,
                                                onValueChange = { tempStr = it; valveIsDirty = true; valveSaved = false },
                                                label = "Sıcaklık (T)",
                                                unitSuffix = tempUnit.symbol,
                                                testTag = "input_valve_temp",
                                                modifier = mod
                                            )
                                        }
                                    )

                                    if (serviceType == ValveServiceType.GAS) {
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(
                                                    value = gammaStr,
                                                    onValueChange = { gammaStr = it; valveIsDirty = true; valveSaved = false },
                                                    label = "İzentropik Üs (γ)",
                                                    unitSuffix = "-",
                                                    testTag = "input_valve_gamma",
                                                    modifier = mod
                                                )
                                            },
                                            second = { mod ->
                                                KaplanNumberField(
                                                    value = xtStr,
                                                    onValueChange = { xtStr = it; valveIsDirty = true; valveSaved = false },
                                                    label = "Üretici x_T (Opsiyonel)",
                                                    unitSuffix = "0..1",
                                                    testTag = "input_valve_xt",
                                                    modifier = mod
                                                )
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                KaplanOrangeActionButton(
                                    text = if (valveIsDirty) "Valf Hesabını Güncelle" else "Valf Hesapla",
                                    onClick = {
                                        valveResult = ValveAndPneumaticAirCalculator.calculateProportionalValve(buildValveInput())
                                        valveIsDirty = false
                                        valveSaved = false
                                    },
                                    icon = Icons.Default.Calculate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_valve_calculate")
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        FluidStructuredResultPane(
                            isValid = valveResult.isValid,
                            titleTr = "Oransal Valf (${valveResult.fluidDisplayName})",
                            categoryTr = "Oransal Valf (Kv/Cv)",
                            primaryLabel = valveResult.primaryLabel,
                            primaryValue = valveResult.primaryValue,
                            primaryUnit = valveResult.primaryUnit,
                            statusBadgeTr = valveResult.statusBadgeTr,
                            honestyNoticeTr = valveResult.honestyNoticeTr,
                            inputs = valveResult.inputs,
                            results = valveResult.results,
                            formulas = valveResult.formulas,
                            steps = valveResult.steps,
                            assumptionsAndWarnings = valveResult.assumptionsAndWarnings,
                            validationErrors = valveResult.validationErrors,
                            standardReferenceIds = valveResult.standardReferences,
                            unifiedReportProvider = { valveResult.toUnifiedReport() },
                            repository = repository,
                            noteRepository = noteRepository,
                            isSaved = valveSaved,
                            onSavedStateChange = { valveSaved = it },
                            onOpenUnitConverter = onOpenUnitConverter,
                            onAskKaplanAi = onAskKaplanAi
                        )
                    }
                }
            )
        } else {
            ResponsiveCalculatorLayout(
                leftContent = {
                    item {
                        KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Pnömatik Silindir Parametreleri",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                FluidOptionChipRow(
                                    title = "Silindir Tipi",
                                    options = listOf(
                                        "double" to "Çift Etkili Silindir",
                                        "single" to "Tek Etkili Silindir"
                                    ),
                                    selectedKey = if (isDoubleActing) "double" else "single",
                                    onSelect = {
                                        isDoubleActing = (it == "double")
                                        pneuIsDirty = true
                                        pneuSaved = false
                                    },
                                    testTagPrefix = "pneu_acting"
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = pistonDStr,
                                            onValueChange = { pistonDStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Piston Çapı (D)",
                                            unitSuffix = "mm",
                                            testTag = "input_pneu_piston_d",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        if (isDoubleActing) {
                                            KaplanNumberField(
                                                value = rodDStr,
                                                onValueChange = { rodDStr = it; pneuIsDirty = true; pneuSaved = false },
                                                label = "Mil Çapı (d)",
                                                unitSuffix = "mm",
                                                testTag = "input_pneu_rod_d",
                                                modifier = mod
                                            )
                                        }
                                    }
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = strokeStr,
                                            onValueChange = { strokeStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Strok Uzunluğu (s)",
                                            unitSuffix = "mm",
                                            testTag = "input_pneu_stroke",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = cyclesStr,
                                            onValueChange = { cyclesStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Çevrim Sayısı (n)",
                                            unitSuffix = "çev/dk",
                                            testTag = "input_pneu_cycles",
                                            modifier = mod
                                        )
                                    }
                                )

                                FluidOptionChipRow(
                                    title = "Çalışma Basıncı Birimi",
                                    options = FluidPressureUnit.entries.map { it.name to it.symbol },
                                    selectedKey = pneuPressureUnit.name,
                                    onSelect = {
                                        pneuPressureUnit = FluidPressureUnit.valueOf(it)
                                        pneuIsDirty = true
                                        pneuSaved = false
                                    },
                                    testTagPrefix = "pneu_press_unit"
                                )

                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = pneuPressureStr,
                                            onValueChange = { pneuPressureStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Çalışma Basıncı (P)",
                                            unitSuffix = pneuPressureUnit.symbol,
                                            testTag = "input_pneu_pressure",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = qtyStr,
                                            onValueChange = { qtyStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Silindir Adedi",
                                            unitSuffix = "adet",
                                            testTag = "input_pneu_qty",
                                            modifier = mod
                                        )
                                    }
                                )

                                KaplanNumberField(
                                    value = deadVolumePctStr,
                                    onValueChange = { deadVolumePctStr = it; pneuIsDirty = true; pneuSaved = false },
                                    label = "Ölü Hacim / Hortum Payı (Opsiyonel)",
                                    unitSuffix = "%",
                                    testTag = "input_pneu_dead_pct"
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        val nextIndex = extraCylinders.size + 2
                                        val spec = buildActiveCylinderSpec(
                                            id = "cyl_${System.nanoTime()}",
                                            labelOverride = "Ek Silindir #$nextIndex"
                                        )
                                        extraCylinders.add(spec)
                                        pneumaticResult = calculatePneumaticNow()
                                        pneuIsDirty = false
                                        pneuSaved = false
                                    },
                                    border = BorderStroke(1.dp, KaplanMetallicSilver.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_pneu_add_cylinder")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Ek Silindir Ekle", tint = KaplanMetallicSilver, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Çoklu Sistem İçin Ek Silindir Ekle", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    if (extraCylinders.isNotEmpty()) {
                        item {
                            KaplanMetallicCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("extra_cylinders_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Eklenen Silindir Grupları (${extraCylinders.size})",
                                        color = KaplanMetallicSilver,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    extraCylinders.forEachIndexed { idx, cyl ->
                                        val typeStr = if (cyl.isDoubleActing) "Çift Etkili" else "Tek Etkili"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF17191F))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${cyl.label} (${cyl.quantity}× $typeStr)",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp
                                                )
                                                Text(
                                                    text = "Ø${String.format(Locale.US, "%.0f", cyl.pistonDiameterMm)}×${String.format(Locale.US, "%.0f", cyl.strokeMm)} mm @ ${String.format(Locale.US, "%.1f", cyl.workingPressure)} ${cyl.pressureUnit.symbol}, ${String.format(Locale.US, "%.0f", cyl.cyclesPerMinute)} çev/dk",
                                                    color = KaplanDashboardSubtitle,
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    extraCylinders.removeAt(idx)
                                                    pneumaticResult = calculatePneumaticNow()
                                                },
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    .testTag("btn_remove_extra_cyl_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Silindir Grubunu Sil",
                                                    tint = KaplanErrorRed
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Kompresör Kapasitesi Ön Boyutlandırma Faktörleri",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(
                                            value = simultaneityStr,
                                            onValueChange = { simultaneityStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Eşzamanlılık Faktörü (fs)",
                                            unitSuffix = "0..1",
                                            testTag = "input_pneu_simultaneity",
                                            modifier = mod
                                        )
                                    },
                                    second = { mod ->
                                        KaplanNumberField(
                                            value = leakagePctStr,
                                            onValueChange = { leakagePctStr = it; pneuIsDirty = true; pneuSaved = false },
                                            label = "Hat Kaçağı Payı",
                                            unitSuffix = "%",
                                            testTag = "input_pneu_leak_pct",
                                            modifier = mod
                                        )
                                    }
                                )
                                KaplanNumberField(
                                    value = safetyMarginPctStr,
                                    onValueChange = { safetyMarginPctStr = it; pneuIsDirty = true; pneuSaved = false },
                                    label = "Emniyet / Genişleme Payı",
                                    unitSuffix = "%",
                                    testTag = "input_pneu_safety_pct"
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                KaplanOrangeActionButton(
                                    text = if (pneuIsDirty) "Hava Tüketimini Güncelle" else "Hava Tüketimi Hesapla",
                                    onClick = {
                                        pneumaticResult = calculatePneumaticNow()
                                        pneuIsDirty = false
                                        pneuSaved = false
                                    },
                                    icon = Icons.Default.Calculate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_pneu_calculate")
                                )
                            }
                        }
                    }
                },
                rightContent = {
                    item {
                        FluidStructuredResultPane(
                            isValid = pneumaticResult.isValid,
                            titleTr = "Pnömatik Silindir & Kompresör Hava Tüketimi",
                            categoryTr = "Pnömatik Hava Tüketimi",
                            primaryLabel = pneumaticResult.primaryLabel,
                            primaryValue = pneumaticResult.primaryValue,
                            primaryUnit = pneumaticResult.primaryUnit,
                            statusBadgeTr = pneumaticResult.statusBadgeTr,
                            honestyNoticeTr = pneumaticResult.honestyNoticeTr,
                            inputs = pneumaticResult.inputs,
                            results = pneumaticResult.results,
                            formulas = pneumaticResult.formulas,
                            steps = pneumaticResult.steps,
                            assumptionsAndWarnings = pneumaticResult.assumptionsAndWarnings,
                            validationErrors = pneumaticResult.validationErrors,
                            standardReferenceIds = pneumaticResult.standardReferences,
                            cylinderBreakdowns = pneumaticResult.breakdowns,
                            unifiedReportProvider = { pneumaticResult.toUnifiedReport() },
                            repository = repository,
                            noteRepository = noteRepository,
                            isSaved = pneuSaved,
                            onSavedStateChange = { pneuSaved = it },
                            onOpenUnitConverter = onOpenUnitConverter,
                            onAskKaplanAi = onAskKaplanAi
                        )
                    }
                }
            )
        }
        }
    }
}

private fun String.parseFluidDoubleOrNull(): Double? =
    trim().takeIf { it.isNotEmpty() }?.replace(',', '.')?.toDoubleOrNull()
