package com.example.ui.screens.manufacturing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.NoteRepository
import com.example.domain.manufacturing.BendingMode
import com.example.domain.manufacturing.ProductionCostCalculator
import com.example.domain.manufacturing.SheetMetalBendingCalculator
import com.example.domain.manufacturing.SheetMetalMaterialPreset
import com.example.domain.manufacturing.WeldJointType
import com.example.domain.manufacturing.WeldMaterialPreset
import com.example.domain.manufacturing.WeldSteelPreset
import com.example.domain.manufacturing.WeldingEngineeringCalculator
import com.example.domain.manufacturing.WeldingProcessType
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MfgSheetBendingContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository?,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    var materialPreset by remember { mutableStateOf(SheetMetalMaterialPreset.S235_LOW_CARBON) }
    var customRmText by remember { mutableStateOf("400") }
    var customDensityText by remember { mutableStateOf("7.85") }
    var bendingMode by remember { mutableStateOf(BendingMode.AIR_BENDING) }
    var thicknessText by remember { mutableStateOf("3.0") }
    var angleText by remember { mutableStateOf("90") }
    var insideRadiusText by remember { mutableStateOf("3.0") }
    var useAutoK by remember { mutableStateOf(true) }
    var manualKText by remember { mutableStateOf("0.40") }
    var flange1Text by remember { mutableStateOf("50") }
    var flange2Text by remember { mutableStateOf("80") }
    var extraFlangesText by remember { mutableStateOf("0") }
    var bendCountText by remember { mutableStateOf("1") }
    var bendLineText by remember { mutableStateOf("1000") }
    var blankWidthText by remember { mutableStateOf("") }
    var blankQuantityText by remember { mutableStateOf("1") }
    var nestingScrapText by remember { mutableStateOf("0") }
    var useAutoVDie by remember { mutableStateOf(true) }
    var manualVDieText by remember { mutableStateOf("24") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun buildRequest(): SheetMetalBendingCalculator.BendingRequest = SheetMetalBendingCalculator.BendingRequest(
        materialPreset = materialPreset,
        customTensileStrengthMpa = parseMfgDouble(customRmText),
        customDensityGcm3 = parseMfgDouble(customDensityText),
        bendingMode = bendingMode,
        thicknessMm = parseMfgDouble(thicknessText),
        bendAngleDeg = parseMfgDouble(angleText),
        insideRadiusMm = parseMfgDouble(insideRadiusText),
        useAutoKFactor = useAutoK,
        manualKFactor = parseMfgDouble(manualKText),
        flange1ExternalMm = parseMfgDouble(flange1Text),
        flange2ExternalMm = parseMfgDouble(flange2Text),
        extraFlangesTotalMm = parseMfgDouble(extraFlangesText),
        bendCount = bendCountText.trim().toIntOrNull() ?: 0,
        bendLineLengthMm = parseMfgDouble(bendLineText),
        blankWidthMm = parseMfgDoubleOrNull(blankWidthText),
        blankQuantity = blankQuantityText.trim().toIntOrNull() ?: 0,
        nestingScrapPercent = parseMfgDouble(nestingScrapText, 0.0),
        useAutoVDie = useAutoVDie,
        manualVDieMm = parseMfgDouble(manualVDieText)
    )

    var result by remember { mutableStateOf(SheetMetalBendingCalculator.calculate(buildRequest())) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "3. Sac İşleme ve Büküm Girdileri",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ManufacturingOptionRow(
                            title = "Sac Malzemesi",
                            options = SheetMetalMaterialPreset.entries.map { it.name to it.labelTr },
                            selectedKey = materialPreset.name,
                            onSelect = { materialPreset = SheetMetalMaterialPreset.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "mfg_sheet_mat"
                        )
                        if (materialPreset == SheetMetalMaterialPreset.CUSTOM) {
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(customRmText, { customRmText = it; isDirty = true; isSaved = false }, "Özel Çekme Dayanımı (Rm)", "MPa", "input_mfg_sheet_rm", modifier = mod) },
                                second = { mod -> KaplanNumberField(customDensityText, { customDensityText = it; isDirty = true; isSaved = false }, "Özel Yoğunluk (ρ)", "g/cm³", "input_mfg_sheet_rho", modifier = mod) }
                            )
                        }

                        ManufacturingOptionRow(
                            title = "Abkant Büküm Yöntemi",
                            options = BendingMode.entries.map { it.name to it.labelTr },
                            selectedKey = bendingMode.name,
                            onSelect = { bendingMode = BendingMode.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "mfg_bend_mode"
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(thicknessText, { thicknessText = it; isDirty = true; isSaved = false }, "Sac Kalınlığı (t)", "mm", "input_mfg_sheet_t", modifier = mod) },
                            second = { mod -> KaplanNumberField(angleText, { angleText = it; isDirty = true; isSaved = false }, "Büküm Açısı (θ)", "°", "input_mfg_sheet_angle", modifier = mod) }
                        )
                        KaplanNumberField(insideRadiusText, { insideRadiusText = it; isDirty = true; isSaved = false }, "İç Büküm Yarıçapı (ri)", "mm", "input_mfg_sheet_ri")

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = useAutoK,
                                onCheckedChange = { useAutoK = it; isDirty = true; isSaved = false },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                            )
                            Text("Otomatik K-Faktörü Tahmini (ri/t ve Malzeme)", color = Color.White, fontSize = 12.sp)
                        }
                        if (!useAutoK) {
                            KaplanNumberField(manualKText, { manualKText = it; isDirty = true; isSaved = false }, "Manuel K-Faktörü", "0..0.5", "input_mfg_sheet_k")
                        }

                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(flange1Text, { flange1Text = it; isDirty = true; isSaved = false }, "Dış Flanş 1 (L1)", "mm", "input_mfg_sheet_l1", modifier = mod) },
                            second = { mod -> KaplanNumberField(flange2Text, { flange2Text = it; isDirty = true; isSaved = false }, "Dış Flanş 2 (L2)", "mm", "input_mfg_sheet_l2", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(extraFlangesText, { extraFlangesText = it; isDirty = true; isSaved = false }, "Ek Flanşlar", "mm", "input_mfg_sheet_lex", modifier = mod) },
                            second = { mod -> KaplanNumberField(bendCountText, { bendCountText = it; isDirty = true; isSaved = false }, "Büküm Adedi", "adet", "input_mfg_sheet_n", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(bendLineText, { bendLineText = it; isDirty = true; isSaved = false }, "Büküm Hattı Boyu (Lb)", "mm", "input_mfg_sheet_lb", modifier = mod) },
                            second = { mod -> KaplanNumberField(blankWidthText, { blankWidthText = it; isDirty = true; isSaved = false }, "Kesim Genişliği W (Boş=Lb)", "mm", "input_mfg_sheet_w", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(blankQuantityText, { blankQuantityText = it; isDirty = true; isSaved = false }, "Sac Kesim Adedi", "adet", "input_mfg_sheet_qty", modifier = mod) },
                            second = { mod -> KaplanNumberField(nestingScrapText, { nestingScrapText = it; isDirty = true; isSaved = false }, "Kesim / Nesting Fire Payı", "%", "input_mfg_sheet_scrap", modifier = mod) }
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = useAutoVDie,
                                onCheckedChange = { useAutoVDie = it; isDirty = true; isSaved = false },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                            )
                            Text("Otomatik Standart V-Kalıp Seçimi (6t–12t)", color = Color.White, fontSize = 12.sp)
                        }
                        if (!useAutoVDie) {
                            KaplanNumberField(manualVDieText, { manualVDieText = it; isDirty = true; isSaved = false }, "Manuel V-Kalıp (V)", "mm", "input_mfg_sheet_v")
                        }

                        ManufacturingCalculateButton(
                            isDirty = isDirty,
                            onClick = {
                                result = SheetMetalBendingCalculator.calculate(buildRequest())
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
                val angleVal = parseMfgDouble(angleText, 90.0).coerceIn(10.0, 170.0)
                val tVal = parseMfgDouble(thicknessText, 3.0).coerceIn(0.5, 25.0)
                SheetBendProfileDiagramCard(bendAngleDeg = angleVal, thicknessMm = tVal)
                Spacer(modifier = Modifier.height(8.dp))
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
private fun SheetBendProfileDiagramCard(
    bendAngleDeg: Double,
    thicknessMm: Double
) {
    KaplanMetallicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mfg_sheet_bend_diagram")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Abkant Büküm Kesit Şeması (θ = ${bendAngleDeg.toInt()}°, t = $thicknessMm mm)",
                color = KaplanMetallicSilver,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(Color(0xFF0B0D11), RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val originX = w * 0.40f
                    val originY = h * 0.72f
                    val rad = Math.toRadians(bendAngleDeg)
                    val arm1Len = w * 0.28f
                    val arm2Len = h * 0.45f
                    val strokePx = (thicknessMm.toFloat() * 2.2f).coerceIn(4f, 16f)

                    val vWidth = w * 0.26f
                    val vDepth = h * 0.18f
                    val diePath = Path().apply {
                        moveTo(originX - vWidth * 0.85f, originY + 8f)
                        lineTo(originX - vWidth * 0.45f, originY + 8f)
                        lineTo(originX, originY + 8f + vDepth)
                        lineTo(originX + vWidth * 0.45f, originY + 8f)
                        lineTo(originX + vWidth * 0.85f, originY + 8f)
                    }
                    drawPath(
                        path = diePath,
                        color = Color(0xFF7D8594),
                        style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val endX2 = originX + (arm2Len * cos(rad)).toFloat()
                    val endY2 = originY - (arm2Len * sin(rad)).toFloat()
                    val sheetPath = Path().apply {
                        moveTo(originX - arm1Len, originY)
                        lineTo(originX, originY)
                        lineTo(endX2, endY2)
                    }
                    drawPath(
                        path = sheetPath,
                        color = KaplanWarningAmber,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    drawLine(
                        color = KaplanMetallicSilver,
                        start = Offset(originX - arm1Len + 6f, originY),
                        end = Offset(originX, originY),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = KaplanMetallicSilver,
                        start = Offset(originX, originY),
                        end = Offset(endX2, endY2),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = KaplanOrangePrimary,
                        start = Offset(originX, h * 0.12f),
                        end = Offset(originX, originY - 10f),
                        strokeWidth = 3f
                    )
                }
            }
        }
    }
}

@Composable
fun MfgWeldingEngineeringContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository?,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    var process by remember { mutableStateOf(WeldingProcessType.GMAW_MIG_MAG) }
    var weldMaterialPreset by remember { mutableStateOf(WeldMaterialPreset.CARBON_STEEL) }
    var customDensityText by remember { mutableStateOf("7.85") }
    var jointType by remember { mutableStateOf(WeldJointType.FILLET) }
    var isIntermittent by remember { mutableStateOf(false) }
    var lengthMmText by remember { mutableStateOf("1000") }
    var stitchCountText by remember { mutableStateOf("10") }
    var stitchLengthText by remember { mutableStateOf("50") }
    var filletSideCountText by remember { mutableStateOf("1") }
    var inputIsThroatA by remember { mutableStateOf(false) }
    var filletSizeText by remember { mutableStateOf("5.0") }
    var plateThicknessText by remember { mutableStateOf("10") }
    var basePlateWidthText by remember { mutableStateOf("") }
    var rootGapText by remember { mutableStateOf("2.0") }
    var bevelAngleText by remember { mutableStateOf("60") }
    var passCountText by remember { mutableStateOf("1") }
    var speedText by remember { mutableStateOf("320") }
    var gasFlowText by remember { mutableStateOf("15") }
    var fillerCostText by remember { mutableStateOf("140") }
    var gasCostText by remember { mutableStateOf("180") }
    var laborCostText by remember { mutableStateOf("650") }

    var includeStructuralCheck by remember { mutableStateOf(false) }
    var steelPreset by remember { mutableStateOf(WeldSteelPreset.NONE_OMITTED) }
    var designForceKnText by remember { mutableStateOf("") }
    var gammaM2Text by remember { mutableStateOf("1.25") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun buildRequest(): WeldingEngineeringCalculator.WeldingRequest = WeldingEngineeringCalculator.WeldingRequest(
        process = process,
        jointType = jointType,
        isIntermittentWeld = isIntermittent,
        continuousLengthMm = parseMfgDouble(lengthMmText),
        intermittentStitchCount = stitchCountText.trim().toIntOrNull() ?: 0,
        intermittentStitchLengthMm = parseMfgDouble(stitchLengthText),
        filletSideCount = filletSideCountText.trim().toIntOrNull() ?: 1,
        filletInputIsThroatA = inputIsThroatA,
        filletSizeMm = parseMfgDouble(filletSizeText),
        plateThicknessMm = parseMfgDouble(plateThicknessText),
        buttRootGapMm = parseMfgDouble(rootGapText),
        buttBevelAngleDeg = parseMfgDouble(bevelAngleText),
        passCount = passCountText.trim().toIntOrNull() ?: 0,
        travelSpeedMmMin = parseMfgDouble(speedText),
        materialPreset = weldMaterialPreset,
        fillerDensityGcm3 = parseMfgDouble(customDensityText),
        basePlateWidthMm = parseMfgDoubleOrNull(basePlateWidthText),
        shieldingGasFlowLMin = parseMfgDouble(gasFlowText),
        fillerCostPerKg = parseMfgDouble(fillerCostText, 0.0),
        gasCostPerM3 = parseMfgDouble(gasCostText, 0.0),
        laborHourlyCost = parseMfgDouble(laborCostText, 0.0),
        includeStructuralCheck = includeStructuralCheck,
        steelPreset = steelPreset,
        designForceKn = parseMfgDoubleOrNull(designForceKnText),
        gammaM2 = parseMfgDoubleOrNull(gammaM2Text)
    )

    var result by remember { mutableStateOf(WeldingEngineeringCalculator.calculate(buildRequest())) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "4. Kaynak Mühendisliği Girdileri",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ManufacturingHonestyBanner(
                            title = "Yapısal Kaynak Güvenliği Kuralı",
                            message = "Malzeme sınıfı (fu, βw), tasarım yükü (F_Ed) ve kısmi güvenlik katsayısı (γM2) eksiksiz sağlanmadan kesin yapısal dayanım onayı verilmez.",
                            accentColor = KaplanWarningOrange,
                            testTag = "mfg_weld_safety_info"
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        ManufacturingOptionRow(
                            title = "Kaynak Yöntemi",
                            options = WeldingProcessType.entries.map { it.name to it.labelTr },
                            selectedKey = process.name,
                            onSelect = {
                                process = WeldingProcessType.valueOf(it)
                                gasFlowText = process.defaultShieldingGasLMin.toString()
                                isDirty = true; isSaved = false
                            },
                            testTagPrefix = "mfg_weld_proc"
                        )
                        ManufacturingOptionRow(
                            title = "Kaynak Malzemesi & Birim Ağırlık Grubu",
                            options = WeldMaterialPreset.entries.map { it.name to it.labelTr },
                            selectedKey = weldMaterialPreset.name,
                            onSelect = {
                                weldMaterialPreset = WeldMaterialPreset.valueOf(it)
                                if (weldMaterialPreset != WeldMaterialPreset.CUSTOM) {
                                    customDensityText = weldMaterialPreset.densityGcm3.toString()
                                }
                                isDirty = true; isSaved = false
                            },
                            testTagPrefix = "mfg_weld_mat"
                        )
                        if (weldMaterialPreset == WeldMaterialPreset.CUSTOM) {
                            KaplanNumberField(customDensityText, { customDensityText = it; isDirty = true; isSaved = false }, "Özel Malzeme / Dolgu Yoğunluğu (ρ)", "g/cm³", "input_mfg_weld_rho")
                        }
                        ManufacturingOptionRow(
                            title = "Birleşim Tipi",
                            options = WeldJointType.entries.map { it.name to it.labelTr },
                            selectedKey = jointType.name,
                            onSelect = { jointType = WeldJointType.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "mfg_weld_joint"
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isIntermittent,
                                onCheckedChange = { isIntermittent = it; isDirty = true; isSaved = false },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanOrangePrimary)
                            )
                            Text("Aralıklı (Zikzak / Dikişli) Kaynak Modu", color = Color.White, fontSize = 12.sp)
                        }
                        if (isIntermittent) {
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(stitchCountText, { stitchCountText = it; isDirty = true; isSaved = false }, "Dikiş Adedi", "adet", "input_mfg_weld_scount", modifier = mod) },
                                second = { mod -> KaplanNumberField(stitchLengthText, { stitchLengthText = it; isDirty = true; isSaved = false }, "Tek Dikiş Boyu", "mm", "input_mfg_weld_slen", modifier = mod) }
                            )
                        } else {
                            KaplanNumberField(lengthMmText, { lengthMmText = it; isDirty = true; isSaved = false }, "Dikiş Uzunluğu (Lw)", "mm", "input_mfg_weld_len")
                        }

                        if (jointType == WeldJointType.FILLET) {
                            ManufacturingOptionRow(
                                title = "Ölçü Giriş Türü",
                                options = listOf("Z_LEG" to "Bacak Ölçüsü (z)", "A_THROAT" to "Boğaz Kalınlığı (a)"),
                                selectedKey = if (inputIsThroatA) "A_THROAT" else "Z_LEG",
                                onSelect = { inputIsThroatA = (it == "A_THROAT"); isDirty = true; isSaved = false },
                                testTagPrefix = "mfg_weld_dim_type"
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(filletSizeText, { filletSizeText = it; isDirty = true; isSaved = false }, if (inputIsThroatA) "Boğaz (a)" else "Bacak (z)", "mm", "input_mfg_weld_size", modifier = mod) },
                                second = { mod -> KaplanNumberField(filletSideCountText, { filletSideCountText = it; isDirty = true; isSaved = false }, "Taraf (1 veya 2)", "taraf", "input_mfg_weld_sides", modifier = mod) }
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(plateThicknessText, { plateThicknessText = it; isDirty = true; isSaved = false }, "Ana Sac Kalınlığı (t)", "mm", "input_mfg_weld_t", modifier = mod) },
                                second = { mod -> KaplanNumberField(basePlateWidthText, { basePlateWidthText = it; isDirty = true; isSaved = false }, "Parça Genişliği W (Ops.)", "mm", "input_mfg_weld_w", modifier = mod) }
                            )
                        } else {
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(plateThicknessText, { plateThicknessText = it; isDirty = true; isSaved = false }, "Sac Kalınlığı (t)", "mm", "input_mfg_weld_t", modifier = mod) },
                                second = { mod -> KaplanNumberField(rootGapText, { rootGapText = it; isDirty = true; isSaved = false }, "Kök Açıklığı (b)", "mm", "input_mfg_weld_gap", modifier = mod) }
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(bevelAngleText, { bevelAngleText = it; isDirty = true; isSaved = false }, "Ağız Açısı (α)", "°", "input_mfg_weld_angle", modifier = mod) },
                                second = { mod -> KaplanNumberField(basePlateWidthText, { basePlateWidthText = it; isDirty = true; isSaved = false }, "Parça Genişliği W (Ops.)", "mm", "input_mfg_weld_w", modifier = mod) }
                            )
                        }

                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(speedText, { speedText = it; isDirty = true; isSaved = false }, "Kaynak Hızı", "mm/dak", "input_mfg_weld_speed", modifier = mod) },
                            second = { mod -> KaplanNumberField(passCountText, { passCountText = it; isDirty = true; isSaved = false }, "Paso Sayısı", "paso", "input_mfg_weld_pass", modifier = mod) }
                        )
                        if (process.requiresShieldingGas) {
                            KaplanNumberField(gasFlowText, { gasFlowText = it; isDirty = true; isSaved = false }, "Koruyucu Gaz Debisi", "L/dak", "input_mfg_weld_gas")
                        }
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(fillerCostText, { fillerCostText = it; isDirty = true; isSaved = false }, "Tel/Elektrot", "₺/kg", "input_mfg_weld_fcost", modifier = mod) },
                            second = { mod -> KaplanNumberField(gasCostText, { gasCostText = it; isDirty = true; isSaved = false }, "Gaz Fiyatı", "₺/m³", "input_mfg_weld_gcost", modifier = mod) }
                        )
                        KaplanNumberField(laborCostText, { laborCostText = it; isDirty = true; isSaved = false }, "İşçilik + Ekipman Saatliği", "₺/saat", "input_mfg_weld_labor")

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = includeStructuralCheck,
                                onCheckedChange = { includeStructuralCheck = it; isDirty = true; isSaved = false },
                                colors = CheckboxDefaults.colors(checkedColor = KaplanWarningOrange)
                            )
                            Text("EN 1993-1-8 Köşe Kaynak Ön Dayanım Kontrolü Ekle", color = Color.White, fontSize = 12.sp)
                        }
                        if (includeStructuralCheck) {
                            ManufacturingOptionRow(
                                title = "Yapısal Çelik Sınıfı",
                                options = WeldSteelPreset.entries.map { it.name to it.labelTr },
                                selectedKey = steelPreset.name,
                                onSelect = { steelPreset = WeldSteelPreset.valueOf(it); isDirty = true; isSaved = false },
                                testTagPrefix = "mfg_weld_steel"
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(designForceKnText, { designForceKnText = it; isDirty = true; isSaved = false }, "Tasarım Yükü (F_Ed)", "kN", "input_mfg_weld_fed", modifier = mod) },
                                second = { mod -> KaplanNumberField(gammaM2Text, { gammaM2Text = it; isDirty = true; isSaved = false }, "Kısmi Katsayı (γM2)", "1.25", "input_mfg_weld_gm2", modifier = mod) }
                            )
                        }

                        ManufacturingCalculateButton(
                            isDirty = isDirty,
                            onClick = {
                                result = WeldingEngineeringCalculator.calculate(buildRequest())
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
fun MfgProductionCostContent(
    repository: CalculationRepository,
    noteRepository: NoteRepository?,
    onOpenUnitConverter: () -> Unit,
    onAskKaplanAi: (String) -> Unit
) {
    var lotQtyText by remember { mutableStateOf("500") }
    var setupTimeText by remember { mutableStateOf("45") }
    var cycleTimeText by remember { mutableStateOf("72") }
    var loadTimeText by remember { mutableStateOf("18") }
    var targetCycleText by remember { mutableStateOf("") }
    var scrapPctText by remember { mutableStateOf("3.0") }
    var matCostText by remember { mutableStateOf("85") }
    var scrapCreditText by remember { mutableStateOf("8") }
    var machineRateText by remember { mutableStateOf("950") }
    var laborRateText by remember { mutableStateOf("450") }
    var opMachinesText by remember { mutableStateOf("1") }
    var shiftHoursText by remember { mutableStateOf("8") }
    var shiftsPerDayText by remember { mutableStateOf("2") }
    var workingDaysText by remember { mutableStateOf("22") }
    var availabilityText by remember { mutableStateOf("0.85") }

    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun buildRequest(): ProductionCostCalculator.ProductionCostRequest = ProductionCostCalculator.ProductionCostRequest(
        lotGoodQuantity = lotQtyText.trim().toIntOrNull() ?: 0,
        setupTimeMin = parseMfgDouble(setupTimeText),
        cycleTimeSec = parseMfgDouble(cycleTimeText),
        loadUnloadTimeSec = parseMfgDouble(loadTimeText),
        targetCycleTimeSec = parseMfgDoubleOrNull(targetCycleText),
        scrapRatePercent = parseMfgDouble(scrapPctText),
        materialCostPerGrossPart = parseMfgDouble(matCostText),
        scrapRecoveryPerPart = parseMfgDouble(scrapCreditText),
        machineHourlyRate = parseMfgDouble(machineRateText),
        laborHourlyRate = parseMfgDouble(laborRateText),
        operatorMachinesCount = opMachinesText.trim().toIntOrNull() ?: 0,
        shiftHours = parseMfgDouble(shiftHoursText),
        shiftsPerDay = shiftsPerDayText.trim().toIntOrNull() ?: 0,
        workingDaysPerMonth = workingDaysText.trim().toIntOrNull() ?: 0,
        availabilityEfficiencyRatio = parseMfgDouble(availabilityText)
    )

    var result by remember { mutableStateOf(ProductionCostCalculator.calculate(buildRequest())) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "5. Üretim ve Maliyet Hesaplama Girdileri",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(lotQtyText, { lotQtyText = it; isDirty = true; isSaved = false }, "Sağlam Sipariş Adedi", "adet", "input_mfg_cost_qty", modifier = mod) },
                            second = { mod -> KaplanNumberField(scrapPctText, { scrapPctText = it; isDirty = true; isSaved = false }, "Fire / Hurda Oranı", "%", "input_mfg_cost_scrap", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(setupTimeText, { setupTimeText = it; isDirty = true; isSaved = false }, "Setup Süresi", "dak", "input_mfg_cost_setup", modifier = mod) },
                            second = { mod -> KaplanNumberField(cycleTimeText, { cycleTimeText = it; isDirty = true; isSaved = false }, "Çevrim Süresi", "sn", "input_mfg_cost_cycle", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(loadTimeText, { loadTimeText = it; isDirty = true; isSaved = false }, "Yükleme / Boşaltma", "sn", "input_mfg_cost_load", modifier = mod) },
                            second = { mod -> KaplanNumberField(targetCycleText, { targetCycleText = it; isDirty = true; isSaved = false }, "Hedef Çevrim (OEE, Ops.)", "sn", "input_mfg_cost_target_cycle", modifier = mod) }
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(matCostText, { matCostText = it; isDirty = true; isSaved = false }, "Brüt Malzeme", "₺/adet", "input_mfg_cost_mat", modifier = mod) },
                            second = { mod -> KaplanNumberField(scrapCreditText, { scrapCreditText = it; isDirty = true; isSaved = false }, "Hurda İadesi", "₺/fire", "input_mfg_cost_credit", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(machineRateText, { machineRateText = it; isDirty = true; isSaved = false }, "Makine Saatlik", "₺/h", "input_mfg_cost_mach", modifier = mod) },
                            second = { mod -> KaplanNumberField(laborRateText, { laborRateText = it; isDirty = true; isSaved = false }, "İşçilik Saatlik", "₺/h", "input_mfg_cost_labor", modifier = mod) }
                        )
                        KaplanNumberField(opMachinesText, { opMachinesText = it; isDirty = true; isSaved = false }, "Operatör Başına Tezgah", "tezgah", "input_mfg_cost_opm")

                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(shiftHoursText, { shiftHoursText = it; isDirty = true; isSaved = false }, "Vardiya Süresi", "saat", "input_mfg_cost_shifth", modifier = mod) },
                            second = { mod -> KaplanNumberField(shiftsPerDayText, { shiftsPerDayText = it; isDirty = true; isSaved = false }, "Günlük Vardiya", "vard.", "input_mfg_cost_shifts", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(workingDaysText, { workingDaysText = it; isDirty = true; isSaved = false }, "Aylık Çalışma Günü", "gün", "input_mfg_cost_days", modifier = mod) },
                            second = { mod -> KaplanNumberField(availabilityText, { availabilityText = it; isDirty = true; isSaved = false }, "Kullanılabilirlik (η)", "0..1", "input_mfg_cost_avail", modifier = mod) }
                        )

                        ManufacturingCalculateButton(
                            isDirty = isDirty,
                            onClick = {
                                result = ProductionCostCalculator.calculate(buildRequest())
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
