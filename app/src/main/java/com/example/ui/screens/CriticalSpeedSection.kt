package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EngineeringMaterial
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.CriticalCalculationMethod
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedDesignInput
import com.example.domain.calculations.MechanicsCalculator.CriticalSpeedDesignResult
import com.example.domain.calculations.MechanicsCalculator.CriticalSupportType
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val P46_PREFS_NAME = "kaplan_p46_critical_speed"
private const val P46_PREFS_KEY_INPUT = "saved_critical_speed_input_v1"

internal fun loadSavedCriticalSpeedInput(context: Context): CriticalSpeedDesignInput {
    val prefs = context.getSharedPreferences(P46_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(P46_PREFS_KEY_INPUT, null) ?: return CriticalSpeedDesignInput()
    return runCatching {
        val obj = JSONObject(raw)
        val sectionsArr = obj.optJSONArray("sections")
        val loadedSections = buildList {
            if (sectionsArr != null) {
                for (i in 0 until sectionsArr.length()) {
                    val sObj = sectionsArr.getJSONObject(i)
                    add(
                        MechanicsCalculator.CriticalShaftSection(
                            id = sObj.optString("id", "sec_${i + 1}"),
                            diameterMm = sObj.optDouble("diameterMm", 30.0),
                            lengthMm = sObj.optDouble("lengthMm", 200.0),
                            description = sObj.optString("description", "")
                        )
                    )
                }
            }
        }.ifEmpty { MechanicsCalculator.defaultCriticalSteppedSections() }

        val methodStr = obj.optString("method", CriticalCalculationMethod.RAYLEIGH.name)
        val supportStr = obj.optString("supportType", CriticalSupportType.SIMPLY_SUPPORTED.name)

        CriticalSpeedDesignInput(
            method = runCatching { CriticalCalculationMethod.valueOf(methodStr) }
                .getOrDefault(CriticalCalculationMethod.RAYLEIGH),
            materialId = obj.optString("materialId", "c45"),
            isStepped = obj.optBoolean("isStepped", true),
            uniformDiameterMm = obj.optDouble("uniformDiameterMm", 30.0),
            uniformLengthMm = obj.optDouble("uniformLengthMm", 900.0),
            sections = loadedSections,
            supportType = runCatching { CriticalSupportType.valueOf(supportStr) }
                .getOrDefault(CriticalSupportType.SIMPLY_SUPPORTED),
            bearingAPosMm = obj.optDouble("bearingAPosMm", 0.0),
            bearingBPosMm = obj.optDouble("bearingBPosMm", 900.0),
            diskMassKg = obj.optDouble("diskMassKg", 25.0),
            diskPositionMm = obj.optDouble("diskPositionMm", 500.0),
            diskDiameterMm = obj.optDouble("diskDiameterMm", 300.0),
            diskWidthMm = obj.optDouble("diskWidthMm", 80.0),
            operatingRpm = obj.optDouble("operatingRpm", 1450.0),
            includeShaftWeight = obj.optBoolean("includeShaftWeight", true)
        )
    }.getOrDefault(CriticalSpeedDesignInput())
}

internal fun saveCriticalSpeedInput(context: Context, input: CriticalSpeedDesignInput) {
    val prefs = context.getSharedPreferences(P46_PREFS_NAME, Context.MODE_PRIVATE)
    runCatching {
        val sectionsArr = JSONArray().apply {
            input.sections.forEach { sec ->
                put(
                    JSONObject().apply {
                        put("id", sec.id)
                        put("diameterMm", sec.diameterMm)
                        put("lengthMm", sec.lengthMm)
                        put("description", sec.description)
                    }
                )
            }
        }
        val root = JSONObject().apply {
            put("method", input.method.name)
            put("materialId", input.materialId)
            put("isStepped", input.isStepped)
            put("uniformDiameterMm", input.uniformDiameterMm)
            put("uniformLengthMm", input.uniformLengthMm)
            put("sections", sectionsArr)
            put("supportType", input.supportType.name)
            put("bearingAPosMm", input.bearingAPosMm)
            put("bearingBPosMm", input.bearingBPosMm)
            put("diskMassKg", input.diskMassKg)
            put("diskPositionMm", input.diskPositionMm)
            put("diskDiameterMm", input.diskDiameterMm)
            put("diskWidthMm", input.diskWidthMm)
            put("operatingRpm", input.operatingRpm)
            put("includeShaftWeight", input.includeShaftWeight)
        }
        prefs.edit().putString(P46_PREFS_KEY_INPUT, root.toString()).apply()
    }
}

@Composable
fun CriticalSpeedSection(
    repository: CalculationRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current
    val favoriteRepository = LocalFavoriteRepository.current

    val favoriteKeys by remember(favoriteRepository) {
        favoriteRepository?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    // 0: Hesaplama, 1: Çizim, 2: Formüller, 3: Rapor
    var activeTab by remember { mutableIntStateOf(0) }
    var draftInput by remember { mutableStateOf(loadSavedCriticalSpeedInput(context)) }
    var showMaterialDialog by remember { mutableStateOf(false) }

    val selectedMaterial: EngineeringMaterial = remember(draftInput.materialId) {
        MaterialRepository.getById(draftInput.materialId)
            ?: MaterialRepository.getById("c45")
            ?: MaterialRepository.materials.first()
    }
    val verifiedE = remember(selectedMaterial) { selectedMaterial.verifiedElasticModulusOrNull() }
    val verifiedDensity = remember(selectedMaterial) { selectedMaterial.verifiedDensityOrNull() }

    val validation = remember(draftInput, verifiedE, verifiedDensity) {
        MechanicsCalculator.validateCriticalSpeedInput(
            input = draftInput,
            elasticModulusGpa = verifiedE,
            densityKgM3 = verifiedDensity
        )
    }

    // Active computed result — initially computed from valid saved/default input; invalidated whenever draftInput edits occur until Hesapla is pressed
    var computedResult by remember {
        mutableStateOf(
            MechanicsCalculator.calculateCriticalSpeedDesign(
                input = draftInput,
                materialName = selectedMaterial.name,
                materialNorm = selectedMaterial.standardNorm,
                elasticModulusGpa = verifiedE,
                densityKgM3 = verifiedDensity
            )
        )
    }
    var isCalculationStale by remember { mutableStateOf(computedResult == null) }

    fun updateDraftInput(newInput: CriticalSpeedDesignInput) {
        draftInput = newInput
        saveCriticalSpeedInput(context, newInput)
        isCalculationStale = true
    }

    fun executeCalculation() {
        if (!validation.isValid) {
            Toast.makeText(context, validation.errors.first(), Toast.LENGTH_SHORT).show()
            computedResult = null
            isCalculationStale = true
            return
        }
        val res = MechanicsCalculator.calculateCriticalSpeedDesign(
            input = draftInput,
            materialName = selectedMaterial.name,
            materialNorm = selectedMaterial.standardNorm,
            elasticModulusGpa = verifiedE,
            densityKgM3 = verifiedDensity
        )
        computedResult = res
        isCalculationStale = res == null
        saveCriticalSpeedInput(context, draftInput)
    }

    val activeResult = computedResult
    val currentEntity = remember(activeResult) {
        activeResult?.let { buildCriticalSpeedHistoryEntity(it) }
    }
    val calcFavKey = remember(currentEntity) {
        currentEntity?.let { FavoriteKeyBuilder.forCalculation("mechanics", it.title, it.inputSummary) } ?: ""
    }
    val isFavorited = calcFavKey.isNotEmpty() && calcFavKey in favoriteKeys

    fun saveAndFavorite() {
        val entity = currentEntity ?: return
        coroutineScope.launch {
            repository.save(entity)
            if (favoriteRepository != null) {
                favoriteRepository.toggleCalculationFavorite(
                    calculation = entity,
                    explicitModuleKey = "critical_speed",
                    explicitItemType = "Kritik Devir Kontrolü"
                ).onSuccess { added ->
                    Toast.makeText(
                        context,
                        if (added) "Kritik devir hesabı kaydedildi ve favorilere eklendi" else "Favorilerden çıkarıldı",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareReport() {
        val res = activeResult ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildCriticalSpeedShareText(res))
        }
        context.startActivity(Intent.createChooser(intent, "Kritik Devir Raporunu Paylaş"))
    }

    fun exportPdf() {
        val res = activeResult ?: return
        val payload = buildCriticalSpeedPdfPayload(res)
        PdfReportGenerator.generateAndShareReport(
            context = context,
            calculationTitle = payload.calculationTitle,
            category = payload.category,
            inputs = payload.inputs,
            formulas = payload.formulas,
            steps = payload.steps,
            results = payload.results,
            technicalNotes = payload.technicalNotes
        )
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = layoutInfo.horizontalPadding,
            end = layoutInfo.horizontalPadding,
            top = 8.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. P4.6 Hero Banner (matches reference glowing orange frame + cyan waveform icon)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0xFFFF9800).copy(alpha = 0.28f),
                                    Color(0xFFFF6D00).copy(alpha = 0.14f),
                                    Color(0xFFFF9800).copy(alpha = 0.28f)
                                )
                            ),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(width = 5.dp.toPx())
                        )
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8C00), Color(0xFFFF6D00), Color(0xFFFFB74D)))
                        ),
                        RoundedCornerShape(15.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("hero_p46_critical_speed")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(width = 74.dp, height = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF08090C))
                            .border(1.4.dp, KaplanOrangePrimary, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CriticalSpeedWaveformIcon(modifier = Modifier.size(width = 58.dp, height = 30.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Kritik Devir Kontrolü",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "(P4.6)",
                                color = Color(0xFFD4D8DF),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Mil – Rotor Sistemlerinin Kritik Devir Hesabı",
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. 4 Tabs: [Hesaplama] [Çizim] [Formüller] [Rapor]
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShaftQuickTabPill(
                    icon = Icons.Default.Calculate,
                    title = "Hesaplama",
                    isActive = activeTab == 0,
                    onClick = { activeTab = 0 },
                    modifier = Modifier.weight(1f),
                    testTag = "p46_tab_calc"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.ViewInAr,
                    title = "Çizim",
                    isActive = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.weight(1f),
                    testTag = "p46_tab_drawing"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Settings,
                    title = "Formüller",
                    isActive = activeTab == 2,
                    onClick = { activeTab = 2 },
                    modifier = Modifier.weight(1f),
                    testTag = "p46_tab_formulas"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.PictureAsPdf,
                    title = "Rapor",
                    isActive = activeTab == 3,
                    onClick = { activeTab = 3 },
                    modifier = Modifier.weight(1f),
                    testTag = "p46_tab_report"
                )
            }
        }

        // 3. Tab Content
        when (activeTab) {
            0 -> item {
                CriticalSpeedCalcTabContent(
                    input = draftInput,
                    selectedMaterial = selectedMaterial,
                    verifiedElasticGpa = verifiedE,
                    validation = validation,
                    result = activeResult,
                    isCalculationStale = isCalculationStale,
                    onUpdateInput = { updateDraftInput(it) },
                    onOpenMaterialPicker = { showMaterialDialog = true },
                    onGoToDrawing = { activeTab = 1 },
                    onCalculateClick = { executeCalculation() },
                    onPdfClick = { exportPdf() },
                    onSaveClick = { saveAndFavorite() },
                    onShareClick = { shareReport() }
                )
            }

            1 -> item {
                CriticalSpeedDrawingTabContent(
                    input = draftInput,
                    validation = validation,
                    isCalculationStale = isCalculationStale,
                    onUpdateInput = { updateDraftInput(it) },
                    onApplyAndCalculate = {
                        executeCalculation()
                        if (validation.isValid) {
                            Toast.makeText(context, "Geometri uygulandı ve kritik devir güncellendi", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            2 -> item {
                CriticalSpeedFormulasTabContent(
                    result = activeResult,
                    validation = validation,
                    isCalculationStale = isCalculationStale,
                    onRecalculateClick = { executeCalculation() }
                )
            }

            else -> item {
                CriticalSpeedReportTabContent(
                    result = activeResult,
                    validation = validation,
                    isCalculationStale = isCalculationStale,
                    isFavorited = isFavorited,
                    onRecalculateClick = { executeCalculation() },
                    onGeneratePdf = { exportPdf() },
                    onSaveFavorite = { saveAndFavorite() },
                    onShare = { shareReport() }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showMaterialDialog) {
        ShaftMaterialPickerDialog(
            selectedMaterialId = selectedMaterial.id,
            onSelectMaterial = { mat ->
                updateDraftInput(draftInput.copy(materialId = mat.id))
            },
            onDismiss = { showMaterialDialog = false }
        )
    }
}

@Composable
private fun CriticalSpeedCalcTabContent(
    input: CriticalSpeedDesignInput,
    selectedMaterial: EngineeringMaterial,
    verifiedElasticGpa: Double?,
    validation: MechanicsCalculator.CriticalSpeedValidationResult,
    result: CriticalSpeedDesignResult?,
    isCalculationStale: Boolean,
    onUpdateInput: (CriticalSpeedDesignInput) -> Unit,
    onOpenMaterialPicker: () -> Unit,
    onGoToDrawing: () -> Unit,
    onCalculateClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit
) {
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var supportMenuExpanded by remember { mutableStateOf(false) }

    val refDiaValue = remember(input) {
        if (!input.isStepped) {
            input.uniformDiameterMm
        } else {
            val active = input.activeSections()
            val pos = input.diskPositionMm
            var cur = 0.0
            var matched = active.firstOrNull()?.diameterMm ?: 30.0
            for (s in active) {
                cur += s.lengthMm
                if (pos <= cur + 1e-6) {
                    matched = s.diameterMm
                    break
                }
            }
            matched
        }
    }

    var diaText by remember(refDiaValue, input.isStepped) { mutableStateOf(p46FmtClean(refDiaValue)) }
    var lenText by remember(input.totalLengthMm, input.isStepped) { mutableStateOf(p46FmtClean(input.totalLengthMm)) }
    var diskMassText by remember(input.diskMassKg) { mutableStateOf(p46Fmt1(input.diskMassKg)) }
    var diskPosText by remember(input.diskPositionMm) { mutableStateOf(p46FmtClean(input.diskPositionMm)) }
    var rpmText by remember(input.operatingRpm) { mutableStateOf(p46FmtClean(input.operatingRpm)) }
    var bearingAText by remember(input.bearingAPosMm) { mutableStateOf(p46FmtClean(input.bearingAPosMm)) }
    var bearingBText by remember(input.bearingBPosMm) { mutableStateOf(p46FmtClean(input.bearingBPosMm)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Card 1: Sistem ve Giriş Bilgileri
        KaplanMetallicCard(
            accentColor = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_system_inputs")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    Text("Sistem ve Giriş Bilgileri", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                // Hesap Yöntemi
                LabeledSelectorRow(
                    label = "Hesap Yöntemi",
                    value = input.method.labelTr,
                    tag = "dropdown_p46_method",
                    onClick = { methodMenuExpanded = true }
                ) {
                    DropdownMenu(
                        expanded = methodMenuExpanded,
                        onDismissRequest = { methodMenuExpanded = false },
                        containerColor = Color(0xFF111317)
                    ) {
                        CriticalCalculationMethod.entries.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.labelTr, color = Color.White, fontSize = 12.sp) },
                                onClick = {
                                    methodMenuExpanded = false
                                    onUpdateInput(input.copy(method = m))
                                }
                            )
                        }
                    }
                }

                // Mil Malzemesi
                val matText = if (verifiedElasticGpa != null) {
                    "${selectedMaterial.name} (E = ${verifiedElasticGpa.toInt()} GPa)"
                } else {
                    "${selectedMaterial.name} (E doğrulanmamış!)"
                }
                LabeledSelectorRow(
                    label = "Mil Malzemesi",
                    value = matText,
                    tag = "btn_p46_material_picker",
                    onClick = onOpenMaterialPicker
                )

                // Mil Yapısı: ( ) Sabit Çaplı  (o) Kademeli Mil
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mil Yapısı", color = Color(0xFFE5E7EB), fontSize = 11.5.sp, modifier = Modifier.weight(0.36f))
                    Row(
                        modifier = Modifier.weight(0.64f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onUpdateInput(input.copy(isStepped = false)) }
                                .testTag("radio_p46_calc_uniform")
                        ) {
                            RadioButton(
                                selected = !input.isStepped,
                                onClick = { onUpdateInput(input.copy(isStepped = false)) },
                                colors = RadioButtonDefaults.colors(selectedColor = KaplanOrangePrimary, unselectedColor = Color(0xFFA1A7B3))
                            )
                            Text("Sabit Çaplı", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onUpdateInput(input.copy(isStepped = true)) }
                                .testTag("radio_p46_calc_stepped")
                        ) {
                            RadioButton(
                                selected = input.isStepped,
                                onClick = { onUpdateInput(input.copy(isStepped = true)) },
                                colors = RadioButtonDefaults.colors(selectedColor = KaplanOrangePrimary, unselectedColor = Color(0xFFA1A7B3))
                            )
                            Text("Kademeli Mil", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Yatak Tipi
                LabeledSelectorRow(
                    label = "Yatak Tipi",
                    value = input.supportType.labelTr,
                    tag = "dropdown_p46_support",
                    onClick = { supportMenuExpanded = true }
                ) {
                    DropdownMenu(
                        expanded = supportMenuExpanded,
                        onDismissRequest = { supportMenuExpanded = false },
                        containerColor = Color(0xFF111317)
                    ) {
                        CriticalSupportType.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.labelTr, color = Color.White, fontSize = 12.sp) },
                                onClick = {
                                    supportMenuExpanded = false
                                    onUpdateInput(input.copy(supportType = st))
                                }
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Geometri ve Yükler
        KaplanMetallicCard(
            accentColor = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_p46_geometry_loads")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Text("Geometri ve Yükler", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (input.isStepped) {
                        Text(
                            text = "Kademeleri Düzenle ›",
                            color = KaplanOrangePrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onGoToDrawing() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("link_p46_edit_sections")
                        )
                    }
                }

                CriticalSpeedSchematicCanvas(
                    input = input,
                    showSectionDiameters = true,
                    showSubViews = false,
                    amberBearings = true,
                    modifier = Modifier.testTag("canvas_p46_calc_schematic")
                )

                ResponsiveTwoColumnPair(
                    first = { colMod ->
                        Column(modifier = colMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CalcSmallInputRow(
                                label = if (input.isStepped) "Disk Böl. Çapı (d)" else "Mil Çapı (d)",
                                value = diaText,
                                unit = "mm",
                                testTag = "input_p46_shaft_dia",
                                onValueChange = { txt ->
                                    diaText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { d ->
                                        if (!input.isStepped) {
                                            onUpdateInput(input.copy(uniformDiameterMm = d))
                                        } else {
                                            // Update disk-bearing section diameter cleanly
                                            val secs = input.sections.toMutableList()
                                            var cur = 0.0
                                            var targetIdx = 0
                                            for (i in secs.indices) {
                                                cur += secs[i].lengthMm
                                                if (input.diskPositionMm <= cur + 1e-6) {
                                                    targetIdx = i
                                                    break
                                                }
                                            }
                                            if (targetIdx in secs.indices) {
                                                secs[targetIdx] = secs[targetIdx].copy(diameterMm = d)
                                                onUpdateInput(input.copy(sections = secs))
                                            }
                                        }
                                    }
                                }
                            )
                            CalcSmallInputRow(
                                label = "Toplam Boy (L)",
                                value = lenText,
                                unit = "mm",
                                testTag = "input_p46_total_len",
                                onValueChange = { txt ->
                                    lenText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { newLen ->
                                        if (newLen > 0.0) {
                                            val oldLen = input.totalLengthMm.coerceAtLeast(1.0)
                                            if (!input.isStepped) {
                                                onUpdateInput(
                                                    input.copy(
                                                        uniformLengthMm = newLen,
                                                        bearingBPosMm = if (input.bearingBPosMm == oldLen || input.bearingBPosMm > newLen) newLen else input.bearingBPosMm,
                                                        diskPositionMm = input.diskPositionMm.coerceAtMost(newLen)
                                                    )
                                                )
                                            } else {
                                                val scale = newLen / oldLen
                                                val scaled = input.sections.map { s -> s.copy(lengthMm = s.lengthMm * scale) }
                                                onUpdateInput(
                                                    input.copy(
                                                        sections = scaled,
                                                        bearingBPosMm = if (input.bearingBPosMm == oldLen || input.bearingBPosMm > newLen) newLen else input.bearingBPosMm,
                                                        diskPositionMm = (input.diskPositionMm * scale).coerceAtMost(newLen)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                            CalcSmallInputRow(
                                label = "Disk/Kasnak Kütlesi (m)",
                                value = diskMassText,
                                unit = "kg",
                                testTag = "input_p46_disk_mass",
                                onValueChange = { txt ->
                                    diskMassText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { m ->
                                        onUpdateInput(input.copy(diskMassKg = m))
                                    }
                                }
                            )
                        }
                    },
                    second = { colMod ->
                        Column(modifier = colMod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CalcSmallInputRow(
                                label = "Disk Konumu (A'dan)",
                                value = diskPosText,
                                unit = "mm",
                                testTag = "input_p46_disk_pos",
                                onValueChange = { txt ->
                                    diskPosText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { pos ->
                                        onUpdateInput(input.copy(diskPositionMm = pos))
                                    }
                                }
                            )
                            CalcSmallInputRow(
                                label = "Çalışma Devri (n)",
                                value = rpmText,
                                unit = "d/d",
                                testTag = "input_p46_operating_rpm",
                                onValueChange = { txt ->
                                    rpmText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { rpm ->
                                        onUpdateInput(input.copy(operatingRpm = rpm))
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { onUpdateInput(input.copy(includeShaftWeight = !input.includeShaftWeight)) }
                                    .testTag("checkbox_p46_shaft_weight"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ek Yük (Mil Ağırlığı)",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 10.8.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = input.includeShaftWeight,
                                        onCheckedChange = { checked ->
                                            onUpdateInput(input.copy(includeShaftWeight = checked))
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = KaplanOrangePrimary,
                                            uncheckedColor = Color(0xFFA1A7B3),
                                            checkmarkColor = Color(0xFF08090C)
                                        )
                                    )
                                    Text("Dahil Et", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                )

                // Bearing quick coordinates row
                ResponsiveTwoColumnPair(
                    first = { colMod ->
                        CalcSmallInputRow(
                            label = "A Yatak Konumu",
                            value = bearingAText,
                            unit = "mm",
                            testTag = "input_p46_calc_bearing_a",
                            modifier = colMod,
                            onValueChange = { txt ->
                                bearingAText = txt
                                txt.replace(',', '.').toDoubleOrNull()?.let { a ->
                                    onUpdateInput(input.copy(bearingAPosMm = a))
                                }
                            }
                        )
                    },
                    second = { colMod ->
                        if (input.supportType.requiresTwoBearings) {
                            CalcSmallInputRow(
                                label = "B Yatak Konumu",
                                value = bearingBText,
                                unit = "mm",
                                testTag = "input_p46_calc_bearing_b",
                                modifier = colMod,
                                onValueChange = { txt ->
                                    bearingBText = txt
                                    txt.replace(',', '.').toDoubleOrNull()?.let { b ->
                                        onUpdateInput(input.copy(bearingBPosMm = b))
                                    }
                                }
                            )
                        } else {
                            Box(
                                modifier = colMod
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("Konsol ankastre A konumunda", color = Color(0xFFA1A7B3), fontSize = 11.sp)
                            }
                        }
                    }
                )
            }
        }

        // Card 3: Hesaplama Sonuçları + Semi-circular Gauge
        CriticalSpeedResultsCard(
            result = result,
            validation = validation,
            isCalculationStale = isCalculationStale
        )

        // Card 4: Bottom Action Bar [Hesapla] [PDF Rapor] [Kaydet] [Paylaş]
        CriticalSpeedBottomActionBar(
            enabledCalculate = validation.isValid,
            hasValidResult = result != null && validation.isValid && !isCalculationStale,
            onCalculateClick = onCalculateClick,
            onPdfClick = onPdfClick,
            onSaveClick = onSaveClick,
            onShareClick = onShareClick
        )
    }
}

@Composable
private fun LabeledSelectorRow(
    label: String,
    value: String,
    tag: String,
    onClick: () -> Unit,
    dropdownContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 11.5.sp,
            modifier = Modifier.weight(0.36f)
        )
        Box(modifier = Modifier.weight(0.64f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0A0B0E))
                    .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag(tag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 11.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = label, tint = Color(0xFFD4D8DF))
            }
            dropdownContent?.invoke()
        }
    }
}

@Composable
private fun CalcSmallInputRow(
    label: String,
    value: String,
    unit: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 10.6.sp,
            maxLines = 2,
            lineHeight = 13.sp,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.95f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Row(
            modifier = Modifier
                .weight(1.05f)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E))
                .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(8.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(unit, color = Color(0xFFA1A7B3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CriticalSpeedWaveformIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f
        val path = Path().apply {
            moveTo(w * 0.04f, cy)
            lineTo(w * 0.22f, cy)
            lineTo(w * 0.32f, h * 0.14f)
            lineTo(w * 0.43f, h * 0.88f)
            lineTo(w * 0.54f, h * 0.10f)
            lineTo(w * 0.65f, h * 0.84f)
            lineTo(w * 0.75f, h * 0.34f)
            lineTo(w * 0.82f, cy)
            lineTo(w * 0.96f, cy)
        }
        drawPath(
            path = path,
            color = KaplanOrangePrimary,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
