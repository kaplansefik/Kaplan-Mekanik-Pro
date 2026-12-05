package com.example.ui.screens.manufacturing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.manufacturing.CncMachiningCalculator
import com.example.domain.manufacturing.CuttingToolCalculator
import com.example.domain.manufacturing.CuttingToolMaterialType
import com.example.domain.manufacturing.IsoWorkpieceGroup
import com.example.domain.manufacturing.MachiningOperationMode
import com.example.domain.manufacturing.MachiningSolveTarget
import com.example.domain.manufacturing.MachiningUnitSystem
import com.example.domain.manufacturing.MillingOperationKind
import com.example.domain.manufacturing.TaylorSolveMode
import com.example.domain.manufacturing.ToolCoatingType
import com.example.domain.manufacturing.ToolSelectionSubMode
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary

@Composable
fun MfgCncMachiningContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository?,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    var opMode by remember { mutableStateOf(MachiningOperationMode.MILLING) }
    var solveTarget by remember { mutableStateOf(MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) }
    var unitSystem by remember { mutableStateOf(MachiningUnitSystem.METRIC) }

    var diameterText by remember { mutableStateOf("50") }
    var vcText by remember { mutableStateOf("180") }
    var rpmText by remember { mutableStateOf("1146") }
    var fluteCountText by remember { mutableStateOf("4") }
    var fzOrFnText by remember { mutableStateOf("0.08") }
    var vfText by remember { mutableStateOf("367") }
    var apText by remember { mutableStateOf("2.0") }
    var aeText by remember { mutableStateOf("20.0") }
    var cutLengthText by remember { mutableStateOf("150") }
    var approachText by remember { mutableStateOf("5") }
    var overrunText by remember { mutableStateOf("5") }
    var passesText by remember { mutableStateOf("2") }
    var includePower by remember { mutableStateOf(true) }
    var kcText by remember { mutableStateOf("2100") }
    var etaText by remember { mutableStateOf("0.85") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun buildRequest(): CncMachiningCalculator.MachiningRequest = CncMachiningCalculator.MachiningRequest(
        operationMode = opMode,
        solveTarget = solveTarget,
        unitSystem = unitSystem,
        diameterInput = parseMfgDouble(diameterText),
        cuttingSpeedInput = parseMfgDouble(vcText),
        rpmInput = parseMfgDouble(rpmText),
        fluteCount = fluteCountText.trim().toIntOrNull() ?: 0,
        feedPerToothOrRevInput = parseMfgDouble(fzOrFnText),
        tableFeedRateInput = parseMfgDouble(vfText),
        depthOfCutApInput = parseMfgDouble(apText),
        widthOfCutAeInput = parseMfgDouble(aeText),
        cutLengthInput = parseMfgDouble(cutLengthText),
        approachLengthInput = parseMfgDouble(approachText),
        overrunLengthInput = parseMfgDouble(overrunText),
        numberOfPasses = passesText.trim().toIntOrNull() ?: 0,
        specificCuttingForceKcMpa = if (includePower) parseMfgDouble(kcText) else null,
        spindleEfficiencyEta = parseMfgDouble(etaText, 0.85)
    )

    var result by remember { mutableStateOf(CncMachiningCalculator.calculate(buildRequest())) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "1. CNC ve Talaşlı İmalat Girdileri",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ManufacturingOptionRow(
                            title = "İşleme Operasyonu",
                            options = MachiningOperationMode.entries.map { it.name to it.labelTr },
                            selectedKey = opMode.name,
                            onSelect = {
                                opMode = MachiningOperationMode.valueOf(it)
                                if (opMode == MachiningOperationMode.TURNING && fzOrFnText == "0.08") {
                                    fzOrFnText = "0.25"
                                } else if (opMode == MachiningOperationMode.MILLING && fzOrFnText == "0.25") {
                                    fzOrFnText = "0.08"
                                }
                                isDirty = true
                                isSaved = false
                            },
                            testTagPrefix = "mfg_cnc_op"
                        )
                        ManufacturingOptionRow(
                            title = "Hesaplama Yönü",
                            options = MachiningSolveTarget.entries.map { it.name to it.labelTr },
                            selectedKey = solveTarget.name,
                            onSelect = {
                                solveTarget = MachiningSolveTarget.valueOf(it)
                                isDirty = true
                                isSaved = false
                            },
                            testTagPrefix = "mfg_cnc_solve"
                        )
                        ManufacturingOptionRow(
                            title = "Birim Sistemi",
                            options = MachiningUnitSystem.entries.map { it.name to it.labelTr },
                            selectedKey = unitSystem.name,
                            onSelect = {
                                unitSystem = MachiningUnitSystem.valueOf(it)
                                isDirty = true
                                isSaved = false
                            },
                            testTagPrefix = "mfg_cnc_unit"
                        )

                        KaplanNumberField(
                            value = diameterText,
                            onValueChange = { diameterText = it; isDirty = true; isSaved = false },
                            label = if (opMode == MachiningOperationMode.MILLING) "Kesici Takım Çapı (D)" else "İş Parçası Çapı (D)",
                            unitSuffix = unitSystem.lengthUnit,
                            testTag = "input_mfg_cnc_diameter"
                        )

                        if (solveTarget == MachiningSolveTarget.SOLVE_RPM_AND_FEED_FROM_VC) {
                            KaplanNumberField(
                                value = vcText,
                                onValueChange = { vcText = it; isDirty = true; isSaved = false },
                                label = "Kesme Hızı (Vc)",
                                unitSuffix = unitSystem.speedUnit,
                                testTag = "input_mfg_cnc_vc"
                            )
                            KaplanNumberField(
                                value = fzOrFnText,
                                onValueChange = { fzOrFnText = it; isDirty = true; isSaved = false },
                                label = if (opMode == MachiningOperationMode.MILLING) "Diş Başına İlerleme (fz)" else "Devir Başına İlerleme (fn)",
                                unitSuffix = unitSystem.feedPerRevUnit,
                                testTag = "input_mfg_cnc_fz"
                            )
                        } else {
                            KaplanNumberField(
                                value = rpmText,
                                onValueChange = { rpmText = it; isDirty = true; isSaved = false },
                                label = "İş Mili Devri (n)",
                                unitSuffix = "rpm",
                                testTag = "input_mfg_cnc_rpm"
                            )
                            KaplanNumberField(
                                value = vfText,
                                onValueChange = { vfText = it; isDirty = true; isSaved = false },
                                label = "İlerleme Hızı (Vf)",
                                unitSuffix = unitSystem.feedRateUnit,
                                testTag = "input_mfg_cnc_vf"
                            )
                        }

                        if (opMode == MachiningOperationMode.MILLING) {
                            KaplanNumberField(
                                value = fluteCountText,
                                onValueChange = { fluteCountText = it; isDirty = true; isSaved = false },
                                label = "Kesici Diş / Ağız Sayısı (z)",
                                unitSuffix = "adet",
                                testTag = "input_mfg_cnc_flutes"
                            )
                        }

                        if (opMode == MachiningOperationMode.MILLING) {
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = apText,
                                        onValueChange = { apText = it; isDirty = true; isSaved = false },
                                        label = "Talaş Derinliği (ap)",
                                        unitSuffix = unitSystem.lengthUnit,
                                        testTag = "input_mfg_cnc_ap",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = aeText,
                                        onValueChange = { aeText = it; isDirty = true; isSaved = false },
                                        label = "Talaş Genişliği (ae)",
                                        unitSuffix = unitSystem.lengthUnit,
                                        testTag = "input_mfg_cnc_ae",
                                        modifier = mod
                                    )
                                }
                            )
                        } else {
                            KaplanNumberField(
                                value = apText,
                                onValueChange = { apText = it; isDirty = true; isSaved = false },
                                label = "Talaş Derinliği (ap)",
                                unitSuffix = unitSystem.lengthUnit,
                                testTag = "input_mfg_cnc_ap"
                            )
                        }

                        KaplanNumberField(
                            value = cutLengthText,
                            onValueChange = { cutLengthText = it; isDirty = true; isSaved = false },
                            label = "İşleme Kesme Mesafesi (L_kesme)",
                            unitSuffix = unitSystem.lengthUnit,
                            testTag = "input_mfg_cnc_cutlen"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                KaplanNumberField(
                                    value = approachText,
                                    onValueChange = { approachText = it; isDirty = true; isSaved = false },
                                    label = "Yaklaşma Payı",
                                    unitSuffix = unitSystem.lengthUnit,
                                    testTag = "input_mfg_cnc_approach",
                                    modifier = mod
                                )
                            },
                            second = { mod ->
                                KaplanNumberField(
                                    value = overrunText,
                                    onValueChange = { overrunText = it; isDirty = true; isSaved = false },
                                    label = "Çıkış Payı",
                                    unitSuffix = unitSystem.lengthUnit,
                                    testTag = "input_mfg_cnc_overrun",
                                    modifier = mod
                                )
                            }
                        )
                        KaplanNumberField(
                            value = passesText,
                            onValueChange = { passesText = it; isDirty = true; isSaved = false },
                            label = "Paso Sayısı",
                            unitSuffix = "paso",
                            testTag = "input_mfg_cnc_passes"
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includePower,
                                onCheckedChange = { includePower = it; isDirty = true; isSaved = false },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                            )
                            Text(
                                text = "Özgül Kesme Gücü (kc) & Tork Hesapla",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (includePower) {
                            ResponsiveTwoColumnPair(
                                first = { mod ->
                                    KaplanNumberField(
                                        value = kcText,
                                        onValueChange = { kcText = it; isDirty = true; isSaved = false },
                                        label = "Özgül Kesme Kuvveti (kc)",
                                        unitSuffix = "MPa",
                                        testTag = "input_mfg_cnc_kc",
                                        modifier = mod
                                    )
                                },
                                second = { mod ->
                                    KaplanNumberField(
                                        value = etaText,
                                        onValueChange = { etaText = it; isDirty = true; isSaved = false },
                                        label = "İş Mili Verimi (η)",
                                        unitSuffix = "0..1",
                                        testTag = "input_mfg_cnc_eta",
                                        modifier = mod
                                    )
                                }
                            )
                        }

                        ManufacturingCalculateButton(
                            isDirty = isDirty,
                            onClick = {
                                result = CncMachiningCalculator.calculate(buildRequest())
                                isDirty = false
                                isSaved = false
                            }
                        )
                    }
                }
            }
        },
        rightContent = {
            item {
                ManufacturingResultPane(
                    result = result,
                    repository = repository,
                    noteRepository = noteRepository,
                    isSaved = isSaved,
                    onSavedStateChange = { isSaved = it },
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
    )
}

@Composable
fun MfgCuttingToolsContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository?,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    var subMode by remember { mutableStateOf(ToolSelectionSubMode.DRILL_AND_MILL) }

    // SubMode 1: Drill & Mill
    var drillDiaText by remember { mutableStateOf("12") }
    var drillAngleText by remember { mutableStateOf("118") }
    var drillVcText by remember { mutableStateOf("70") }
    var drillFnText by remember { mutableStateOf("0.18") }
    var holeDepthText by remember { mutableStateOf("36") }
    var holeCountText by remember { mutableStateOf("10") }
    var millDiaText by remember { mutableStateOf("16") }
    var millKind by remember { mutableStateOf(MillingOperationKind.SHOULDER_ROUGH) }

    // SubMode 2: ISO 1832 Insert
    var isoCodeText by remember { mutableStateOf("CNMG120408") }
    var insertFeedText by remember { mutableStateOf("0.25") }
    var overrideRadiusText by remember { mutableStateOf("") }

    // SubMode 3: Material & Coating
    var wpGroup by remember { mutableStateOf(IsoWorkpieceGroup.ISO_P) }
    var toolMat by remember { mutableStateOf(CuttingToolMaterialType.CARBIDE) }
    var coating by remember { mutableStateOf(ToolCoatingType.TIALN) }
    var guideDiaText by remember { mutableStateOf("20") }

    // SubMode 4: Taylor Life
    var taylorSolveMode by remember { mutableStateOf(TaylorSolveMode.LIFE_FROM_VC) }
    var taylorVcText by remember { mutableStateOf("180") }
    var taylorCText by remember { mutableStateOf("320") }
    var taylorNText by remember { mutableStateOf("0.25") }
    var taylorVc2Text by remember { mutableStateOf("210") }
    var taylorTargetLifeText by remember { mutableStateOf("30") }
    var expVc1Text by remember { mutableStateOf("180") }
    var expT1Text by remember { mutableStateOf("40") }
    var expVc2Text by remember { mutableStateOf("240") }
    var expT2Text by remember { mutableStateOf("12") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun computeCurrent(): com.example.domain.manufacturing.ManufacturingCalculationResult = when (subMode) {
        ToolSelectionSubMode.DRILL_AND_MILL -> CuttingToolCalculator.calculateDrillAndMill(
            CuttingToolCalculator.DrillAndMillRequest(
                drillDiameterMm = parseMfgDouble(drillDiaText),
                drillPointAngleDeg = parseMfgDouble(drillAngleText),
                drillCuttingSpeedMMin = parseMfgDouble(drillVcText),
                drillFeedPerRevMm = parseMfgDouble(drillFnText),
                holeDepthMm = parseMfgDouble(holeDepthText),
                holeCount = holeCountText.trim().toIntOrNull() ?: 0,
                millingCutterDiameterMm = parseMfgDouble(millDiaText),
                millingOperationKind = millKind
            )
        )
        ToolSelectionSubMode.ISO_1832_INSERT -> CuttingToolCalculator.calculateInsertGeometry(
            CuttingToolCalculator.InsertGeometryRequest(
                isoCode = isoCodeText,
                feedPerRevMm = parseMfgDouble(insertFeedText),
                overrideNoseRadiusMm = parseMfgDoubleOrNull(overrideRadiusText)
            )
        )
        ToolSelectionSubMode.TOOL_MATERIAL_COATING -> CuttingToolCalculator.calculateMaterialAndCoatingGuide(
            CuttingToolCalculator.ToolRecommendationRequest(
                workpieceGroup = wpGroup,
                toolMaterial = toolMat,
                coating = coating,
                toolDiameterMm = parseMfgDouble(guideDiaText)
            )
        )
        ToolSelectionSubMode.TAYLOR_TOOL_LIFE -> CuttingToolCalculator.calculateTaylorToolLife(
            CuttingToolCalculator.TaylorLifeRequest(
                solveMode = taylorSolveMode,
                cuttingSpeedMMin = parseMfgDouble(taylorVcText),
                taylorConstantC = parseMfgDouble(taylorCText),
                taylorExponentN = parseMfgDouble(taylorNText),
                compareNewCuttingSpeedMMin = parseMfgDoubleOrNull(taylorVc2Text),
                targetToolLifeMin = parseMfgDouble(taylorTargetLifeText),
                expVc1MMin = parseMfgDouble(expVc1Text),
                expLife1Min = parseMfgDouble(expT1Text),
                expVc2MMin = parseMfgDouble(expVc2Text),
                expLife2Min = parseMfgDouble(expT2Text)
            )
        )
    }

    var result by remember { mutableStateOf(computeCurrent()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "2. Kesici Takım ve Takım Seçimi",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ManufacturingHonestyBanner(
                            title = "Katalog & Parametre Şeffaflığı",
                            message = "Markaya özel ticari uç kalitesi/talaş kırıcı katalog tabloları çevrimdışı pakette yer almaz. Öneriler genel ISO sınıfı başlangıç aralıklarıdır; kesin üretimde takım üreticisi kataloğu esas alınmalıdır.",
                            testTag = "mfg_cutting_catalog_banner"
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        ManufacturingOptionRow(
                            title = "Alt Araç Seçimi",
                            options = ToolSelectionSubMode.entries.map { it.name to it.labelTr },
                            selectedKey = subMode.name,
                            onSelect = {
                                subMode = ToolSelectionSubMode.valueOf(it)
                                result = computeCurrent()
                                isDirty = false
                                isSaved = false
                            },
                            testTagPrefix = "mfg_tool_sub"
                        )

                        when (subMode) {
                            ToolSelectionSubMode.DRILL_AND_MILL -> {
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(drillDiaText, { drillDiaText = it; isDirty = true; isSaved = false }, "Matkap Çapı (D)", "mm", "input_mfg_drill_d", modifier = mod)
                                    },
                                    second = { mod ->
                                        KaplanNumberField(drillAngleText, { drillAngleText = it; isDirty = true; isSaved = false }, "Matkap Uç Açısı (κ)", "°", "input_mfg_drill_ang", modifier = mod)
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(drillVcText, { drillVcText = it; isDirty = true; isSaved = false }, "Matkap Vc", "m/dak", "input_mfg_drill_vc", modifier = mod)
                                    },
                                    second = { mod ->
                                        KaplanNumberField(drillFnText, { drillFnText = it; isDirty = true; isSaved = false }, "Matkap fn", "mm/dev", "input_mfg_drill_fn", modifier = mod)
                                    }
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(holeDepthText, { holeDepthText = it; isDirty = true; isSaved = false }, "Delik Derinliği", "mm", "input_mfg_drill_depth", modifier = mod)
                                    },
                                    second = { mod ->
                                        KaplanNumberField(holeCountText, { holeCountText = it; isDirty = true; isSaved = false }, "Delik Adedi", "adet", "input_mfg_drill_cnt", modifier = mod)
                                    }
                                )
                                KaplanNumberField(millDiaText, { millDiaText = it; isDirty = true; isSaved = false }, "Freze Çapı (D_freze)", "mm", "input_mfg_mill_d")
                                ManufacturingOptionRow(
                                    title = "Freze Operasyon Stratejisi",
                                    options = MillingOperationKind.entries.map { it.name to it.labelTr },
                                    selectedKey = millKind.name,
                                    onSelect = { millKind = MillingOperationKind.valueOf(it); isDirty = true; isSaved = false },
                                    testTagPrefix = "mfg_mill_kind"
                                )
                            }
                            ToolSelectionSubMode.ISO_1832_INSERT -> {
                                ManufacturingOptionRow(
                                    title = "Hızlı ISO 1832 Uç Örnekleri",
                                    options = listOf(
                                        "CNMG120408" to "CNMG120408",
                                        "WNMG080408" to "WNMG080408",
                                        "DNMG150604" to "DNMG150604",
                                        "CCMT09T304" to "CCMT09T304",
                                        "VNMG160404" to "VNMG160404"
                                    ),
                                    selectedKey = isoCodeText.uppercase(),
                                    onSelect = { isoCodeText = it; isDirty = true; isSaved = false },
                                    testTagPrefix = "mfg_iso_preset"
                                )
                                ManufacturingTextInputField(
                                    value = isoCodeText,
                                    onValueChange = { isoCodeText = it; isDirty = true; isSaved = false },
                                    label = "ISO 1832 Uç Kodu (örn. CNMG120408)",
                                    unitSuffix = "kod",
                                    testTag = "input_mfg_iso_code"
                                )
                                ResponsiveTwoColumnPair(
                                    first = { mod ->
                                        KaplanNumberField(insertFeedText, { insertFeedText = it; isDirty = true; isSaved = false }, "İlerleme (fn)", "mm/dev", "input_mfg_iso_fn", modifier = mod)
                                    },
                                    second = { mod ->
                                        KaplanNumberField(overrideRadiusText, { overrideRadiusText = it; isDirty = true; isSaved = false }, "Manuel Radyüs rε (Ops.)", "mm", "input_mfg_iso_re", modifier = mod)
                                    }
                                )
                            }
                            ToolSelectionSubMode.TOOL_MATERIAL_COATING -> {
                                ManufacturingOptionRow(
                                    title = "İş Parçası ISO Malzeme Grubu",
                                    options = IsoWorkpieceGroup.entries.map { it.name to "${it.code} – ${it.labelTr.substringAfter("– ")}" },
                                    selectedKey = wpGroup.name,
                                    onSelect = { wpGroup = IsoWorkpieceGroup.valueOf(it); isDirty = true; isSaved = false },
                                    testTagPrefix = "mfg_iso_grp"
                                )
                                ManufacturingOptionRow(
                                    title = "Kesici Takım Malzemesi",
                                    options = CuttingToolMaterialType.entries.map { it.name to it.labelTr },
                                    selectedKey = toolMat.name,
                                    onSelect = { toolMat = CuttingToolMaterialType.valueOf(it); isDirty = true; isSaved = false },
                                    testTagPrefix = "mfg_tool_mat"
                                )
                                ManufacturingOptionRow(
                                    title = "Kaplama Türü",
                                    options = ToolCoatingType.entries.map { it.name to it.labelTr },
                                    selectedKey = coating.name,
                                    onSelect = { coating = ToolCoatingType.valueOf(it); isDirty = true; isSaved = false },
                                    testTagPrefix = "mfg_coating"
                                )
                                KaplanNumberField(guideDiaText, { guideDiaText = it; isDirty = true; isSaved = false }, "Takım / İş Parçası Çapı (D)", "mm", "input_mfg_guide_d")
                            }
                            ToolSelectionSubMode.TAYLOR_TOOL_LIFE -> {
                                Text(
                                    text = "Taylor Denklemi (ISO 3685): Vc · Tⁿ = C (Deneysel C ve n parametreleri malzeme-uç çiftine göre değişir)",
                                    color = KaplanMetallicSilver,
                                    fontSize = 11.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ManufacturingOptionRow(
                                    title = "Taylor Çözüm Modu",
                                    options = TaylorSolveMode.entries.map { it.name to it.labelTr },
                                    selectedKey = taylorSolveMode.name,
                                    onSelect = {
                                        taylorSolveMode = TaylorSolveMode.valueOf(it)
                                        isDirty = true
                                        isSaved = false
                                    },
                                    testTagPrefix = "mfg_taylor_mode"
                                )
                                when (taylorSolveMode) {
                                    TaylorSolveMode.LIFE_FROM_VC -> {
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(taylorVcText, { taylorVcText = it; isDirty = true; isSaved = false }, "Mevcut Kesme Hızı (Vc1)", "m/dak", "input_mfg_taylor_vc1", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(taylorCText, { taylorCText = it; isDirty = true; isSaved = false }, "Taylor Sabiti (C)", "m/dak", "input_mfg_taylor_c", modifier = mod)
                                            }
                                        )
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(taylorNText, { taylorNText = it; isDirty = true; isSaved = false }, "Taylor Üssü (n)", "0..1", "input_mfg_taylor_n", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(taylorVc2Text, { taylorVc2Text = it; isDirty = true; isSaved = false }, "Karşılaştırma Vc2 (Ops.)", "m/dak", "input_mfg_taylor_vc2", modifier = mod)
                                            }
                                        )
                                    }
                                    TaylorSolveMode.VC_FOR_TARGET_LIFE -> {
                                        KaplanNumberField(taylorTargetLifeText, { taylorTargetLifeText = it; isDirty = true; isSaved = false }, "Hedef Takım Ömrü (T_hedef)", "dakika", "input_mfg_taylor_target_t")
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(taylorCText, { taylorCText = it; isDirty = true; isSaved = false }, "Taylor Sabiti (C)", "m/dak", "input_mfg_taylor_c", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(taylorNText, { taylorNText = it; isDirty = true; isSaved = false }, "Taylor Üssü (n)", "0..1", "input_mfg_taylor_n", modifier = mod)
                                            }
                                        )
                                    }
                                    TaylorSolveMode.CALIBRATE_FROM_TWO_TESTS -> {
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(expVc1Text, { expVc1Text = it; isDirty = true; isSaved = false }, "Deney 1 Kesme Hızı (Vc1)", "m/dak", "input_mfg_taylor_exp_vc1", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(expT1Text, { expT1Text = it; isDirty = true; isSaved = false }, "Deney 1 Ömrü (T1)", "dakika", "input_mfg_taylor_exp_t1", modifier = mod)
                                            }
                                        )
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(expVc2Text, { expVc2Text = it; isDirty = true; isSaved = false }, "Deney 2 Kesme Hızı (Vc2)", "m/dak", "input_mfg_taylor_exp_vc2", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(expT2Text, { expT2Text = it; isDirty = true; isSaved = false }, "Deney 2 Ömrü (T2)", "dakika", "input_mfg_taylor_exp_t2", modifier = mod)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        ManufacturingCalculateButton(
                            isDirty = isDirty,
                            onClick = {
                                result = computeCurrent()
                                isDirty = false
                                isSaved = false
                            }
                        )
                    }
                }
            }
        },
        rightContent = {
            item {
                ManufacturingResultPane(
                    result = result,
                    repository = repository,
                    noteRepository = noteRepository,
                    isSaved = isSaved,
                    onSavedStateChange = { isSaved = it },
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
    )
}
