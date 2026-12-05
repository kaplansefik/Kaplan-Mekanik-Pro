package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.domain.calculations.MechanicsCalculator.BendingDesignInput
import com.example.domain.calculations.MechanicsCalculator.BendingDesignResult
import com.example.domain.calculations.MechanicsCalculator.BendingElasticUnit
import com.example.domain.calculations.MechanicsCalculator.BendingForceUnit
import com.example.domain.calculations.MechanicsCalculator.BendingLengthUnit
import com.example.domain.calculations.MechanicsCalculator.BendingLoadType
import com.example.domain.calculations.MechanicsCalculator.BendingShaftSection
import com.example.domain.calculations.MechanicsCalculator.BendingSupportType
import com.example.domain.calculations.MechanicsCalculator.BendingValidationResult
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val P48_PREFS_NAME = "kaplan_p48_bending"
private const val P48_PREFS_KEY_INPUT = "saved_bending_input_v1"

private data class BendingSectionDraft(
    val id: String,
    val diameterText: String,
    val lengthText: String,
    val description: String
)

private fun parseP48Double(text: String): Double? {
    val norm = text.trim().replace(",", ".")
    if (norm.isEmpty()) return null
    val v = norm.toDoubleOrNull() ?: return null
    return if (v.isFinite()) v else null
}

private fun formatP48UnitDisplay(value: Double, unit: BendingLengthUnit): String =
    when (unit) {
        BendingLengthUnit.MM -> p48FmtClean(value)
        BendingLengthUnit.METER -> p48Fmt3(value)
    }

private fun formatP48ForceDisplay(value: Double, unit: BendingForceUnit): String =
    when (unit) {
        BendingForceUnit.NEWTON -> p48FmtClean(value)
        BendingForceUnit.KILONEWTON -> p48Fmt3(value)
    }

private fun formatP48ElasticDisplay(value: Double, unit: BendingElasticUnit): String =
    when (unit) {
        BendingElasticUnit.GPA -> p48Fmt1(value)
        BendingElasticUnit.MPA -> p48FmtClean(value)
    }

internal fun loadSavedBendingInput(context: Context): BendingDesignInput {
    val prefs = context.getSharedPreferences(P48_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(P48_PREFS_KEY_INPUT, null) ?: return BendingDesignInput()
    return runCatching {
        val obj = JSONObject(raw)
        val sectionsJson = obj.optJSONArray("sections")
        val parsedSections = if (sectionsJson != null && sectionsJson.length() > 0) {
            (0 until sectionsJson.length()).mapNotNull { idx ->
                val item = sectionsJson.optJSONObject(idx) ?: return@mapNotNull null
                BendingShaftSection(
                    id = item.optString("id", "bsec_${idx + 1}"),
                    diameterMm = item.optDouble("diameterMm", 50.0),
                    lengthMm = item.optDouble("lengthMm", 300.0),
                    description = item.optString("description", "Kademe ${idx + 1}")
                )
            }
        } else {
            MechanicsCalculator.defaultBendingSteppedSections()
        }
        BendingDesignInput(
            materialId = obj.optString("materialId", "c45"),
            isStepped = obj.optBoolean("isStepped", false),
            uniformDiameterMm = obj.optDouble("uniformDiameterMm", 50.0),
            uniformLengthMm = obj.optDouble("uniformLengthMm", 1000.0),
            sections = parsedSections.ifEmpty { MechanicsCalculator.defaultBendingSteppedSections() },
            supportType = runCatching {
                BendingSupportType.valueOf(obj.optString("supportType", BendingSupportType.SIMPLY_SUPPORTED.name))
            }.getOrDefault(BendingSupportType.SIMPLY_SUPPORTED),
            bearingAPosMm = obj.optDouble("bearingAPosMm", 0.0),
            bearingBPosMm = obj.optDouble("bearingBPosMm", 1000.0),
            loadType = runCatching {
                BendingLoadType.valueOf(obj.optString("loadType", BendingLoadType.POINT.name))
            }.getOrDefault(BendingLoadType.POINT),
            forceN = obj.optDouble("forceN", 5000.0),
            loadPositionMm = obj.optDouble("loadPositionMm", 500.0),
            useCustomElasticModulus = obj.optBoolean("useCustomElasticModulus", false),
            customElasticModulusGpa = obj.optDouble("customElasticModulusGpa", 210.0),
            targetSafetyFactor = obj.optDouble("targetSafetyFactor", 2.0),
            useCustomAllowableBending = obj.optBoolean("useCustomAllowableBending", false),
            customAllowableBendingMpa = obj.optDouble("customAllowableBendingMpa", 185.0)
        )
    }.getOrDefault(BendingDesignInput())
}

internal fun saveBendingInput(context: Context, input: BendingDesignInput) {
    val prefs = context.getSharedPreferences(P48_PREFS_NAME, Context.MODE_PRIVATE)
    runCatching {
        val arr = JSONArray()
        input.sections.forEach { sec ->
            arr.put(
                JSONObject().apply {
                    put("id", sec.id)
                    put("diameterMm", sec.diameterMm)
                    put("lengthMm", sec.lengthMm)
                    put("description", sec.description)
                }
            )
        }
        val obj = JSONObject().apply {
            put("materialId", input.materialId)
            put("isStepped", input.isStepped)
            put("uniformDiameterMm", input.uniformDiameterMm)
            put("uniformLengthMm", input.uniformLengthMm)
            put("sections", arr)
            put("supportType", input.supportType.name)
            put("bearingAPosMm", input.bearingAPosMm)
            put("bearingBPosMm", input.bearingBPosMm)
            put("loadType", input.loadType.name)
            put("forceN", input.forceN)
            put("loadPositionMm", input.loadPositionMm)
            put("useCustomElasticModulus", input.useCustomElasticModulus)
            put("customElasticModulusGpa", input.customElasticModulusGpa)
            put("targetSafetyFactor", input.targetSafetyFactor)
            put("useCustomAllowableBending", input.useCustomAllowableBending)
            put("customAllowableBendingMpa", input.customAllowableBendingMpa)
        }
        prefs.edit().putString(P48_PREFS_KEY_INPUT, obj.toString()).apply()
    }
}

@Composable
fun BendingSection(
    repository: CalculationRepository,
    historyPrefillParams: Map<String, String> = emptyMap(),
    historyRawSummary: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current
    val favoriteRepository = LocalFavoriteRepository.current

    val favoriteKeys by remember(favoriteRepository) {
        favoriteRepository?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    val initialInput = remember(historyPrefillParams, historyRawSummary) {
        val saved = loadSavedBendingInput(context)
        if (historyPrefillParams.isEmpty() && historyRawSummary.isBlank()) {
            saved
        } else {
            val matchedMat = MaterialRepository.materials.firstOrNull { mat ->
                historyRawSummary.contains(mat.name, ignoreCase = true) ||
                    historyRawSummary.contains(mat.id, ignoreCase = true)
            }
            val parsedD = historyPrefillParams["d"]?.toDoubleOrNull()
                ?: historyPrefillParams["diameter_hint"]?.toDoubleOrNull()
                ?: saved.uniformDiameterMm
            val parsedL = historyPrefillParams["l"]?.toDoubleOrNull() ?: saved.uniformLengthMm
            val parsedXa = historyPrefillParams["xa"]?.toDoubleOrNull() ?: saved.bearingAPosMm
            val parsedXb = historyPrefillParams["xb"]?.toDoubleOrNull() ?: saved.bearingBPosMm
            val parsedF = historyPrefillParams["f"]?.toDoubleOrNull() ?: saved.forceN
            val parsedXf = historyPrefillParams["xf"]?.toDoubleOrNull() ?: saved.loadPositionMm
            val parsedE = historyPrefillParams["e"]?.toDoubleOrNull()
            val parsedS = historyPrefillParams["s"]?.toDoubleOrNull() ?: saved.targetSafetyFactor
            val parsedSigma = historyPrefillParams["sigma_em"]?.toDoubleOrNull()
            val isSteppedHint = historyRawSummary.contains("kademeli", ignoreCase = true)
            val loadTypeHint = if (historyRawSummary.contains("yayılı", ignoreCase = true)) {
                BendingLoadType.UNIFORM
            } else {
                BendingLoadType.POINT
            }
            val supportHint = when {
                historyRawSummary.contains("Konsol", ignoreCase = true) -> BendingSupportType.CANTILEVER
                historyRawSummary.contains("Ankastre", ignoreCase = true) -> BendingSupportType.FIXED_FIXED
                else -> saved.supportType
            }
            saved.copy(
                materialId = matchedMat?.id ?: saved.materialId,
                isStepped = isSteppedHint,
                uniformDiameterMm = parsedD,
                uniformLengthMm = parsedL,
                supportType = supportHint,
                bearingAPosMm = parsedXa,
                bearingBPosMm = parsedXb,
                loadType = loadTypeHint,
                forceN = parsedF,
                loadPositionMm = parsedXf,
                useCustomElasticModulus = parsedE != null,
                customElasticModulusGpa = parsedE ?: saved.customElasticModulusGpa,
                targetSafetyFactor = parsedS,
                useCustomAllowableBending = parsedSigma != null,
                customAllowableBendingMpa = parsedSigma ?: saved.customAllowableBendingMpa
            )
        }
    }

    // 0: Hesaplama, 1: Çizim, 2: Formüller, 3: Rapor
    var activeTab by remember { mutableIntStateOf(0) }
    var showMaterialDialog by remember { mutableStateOf(false) }
    var showLoadTypeMenu by remember { mutableStateOf(false) }
    var showSupportTypeMenu by remember { mutableStateOf(false) }
    var infoPopupTitle by remember { mutableStateOf<String?>(null) }
    var infoPopupText by remember { mutableStateOf<String?>(null) }

    var forceUnit by remember { mutableStateOf(BendingForceUnit.NEWTON) }
    var lengthUnit by remember { mutableStateOf(BendingLengthUnit.MM) }
    var elasticUnit by remember { mutableStateOf(BendingElasticUnit.GPA) }

    var materialId by remember { mutableStateOf(initialInput.materialId) }
    var isStepped by remember { mutableStateOf(initialInput.isStepped) }
    var uniformDiameterText by remember { mutableStateOf(p48FmtClean(initialInput.uniformDiameterMm)) }
    var uniformLengthText by remember { mutableStateOf(p48FmtClean(initialInput.uniformLengthMm)) }
    var steppedDrafts by remember {
        mutableStateOf(
            initialInput.sections.map {
                BendingSectionDraft(
                    id = it.id,
                    diameterText = p48FmtClean(it.diameterMm),
                    lengthText = p48FmtClean(it.lengthMm),
                    description = it.description
                )
            }
        )
    }

    var supportType by remember { mutableStateOf(initialInput.supportType) }
    val initialSpanMm = if (initialInput.supportType.requiresTwoBearings) {
        (initialInput.bearingBPosMm - initialInput.bearingAPosMm).coerceAtLeast(10.0)
    } else {
        (initialInput.totalLengthMm - initialInput.bearingAPosMm).coerceAtLeast(10.0)
    }
    var bearingSpanText by remember { mutableStateOf(p48FmtClean(initialSpanMm)) }
    var loadType by remember { mutableStateOf(initialInput.loadType) }
    var forceText by remember { mutableStateOf(p48FmtClean(initialInput.forceN)) }
    var loadPosText by remember { mutableStateOf(p48FmtClean(initialInput.loadPositionMm)) }

    var useCustomElasticModulus by remember { mutableStateOf(initialInput.useCustomElasticModulus) }
    var customElasticText by remember { mutableStateOf(p48Fmt1(initialInput.customElasticModulusGpa)) }
    var safetyFactorText by remember { mutableStateOf(p48Fmt1(initialInput.targetSafetyFactor)) }
    var useCustomAllowableBending by remember { mutableStateOf(initialInput.useCustomAllowableBending) }
    var customAllowableText by remember { mutableStateOf(p48Fmt2(initialInput.customAllowableBendingMpa)) }

    val selectedMaterial: EngineeringMaterial = remember(materialId) {
        MaterialRepository.getById(materialId)
            ?: MaterialRepository.getById("c45")
            ?: MaterialRepository.materials.first()
    }
    val verifiedRe = remember(selectedMaterial) { selectedMaterial.verifiedYieldStrengthOrNull() }
    val verifiedEGpa = remember(selectedMaterial) { selectedMaterial.verifiedElasticModulusOrNull() }

    val parsedUniformD = parseP48Double(uniformDiameterText)
    val parsedUniformL = parseP48Double(uniformLengthText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
    val parsedSpanMm = parseP48Double(bearingSpanText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
    val parsedForceN = parseP48Double(forceText)?.let { MechanicsCalculator.convertForceToNewton(it, forceUnit) }
    val parsedLoadPosMm = parseP48Double(loadPosText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
    val parsedCustomEGpa = parseP48Double(customElasticText)?.let { MechanicsCalculator.convertElasticToGpa(it, elasticUnit) }
    val parsedSafety = parseP48Double(safetyFactorText)
    val parsedCustomAllowMpa = parseP48Double(customAllowableText)

    val parsedSteppedSections: List<BendingShaftSection> = remember(steppedDrafts) {
        steppedDrafts.mapIndexed { idx, draft ->
            BendingShaftSection(
                id = draft.id,
                diameterMm = parseP48Double(draft.diameterText) ?: 0.0,
                lengthMm = parseP48Double(draft.lengthText) ?: 0.0,
                description = draft.description.ifBlank { "Kademe ${idx + 1}" }
            )
        }
    }

    val computedTotalLenRaw = if (isStepped) {
        parsedSteppedSections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
    } else {
        parsedUniformL ?: -1.0
    }

    // Derive canonical A & B positions symmetrically from Mesnetler Arası Mesafe (bearingSpanText)
    val derivedBearingPair: Pair<Double, Double> = remember(supportType, computedTotalLenRaw, parsedSpanMm) {
        val span = parsedSpanMm ?: -1.0
        if (span <= 0.0 || computedTotalLenRaw <= 0.0) {
            -1.0 to -1.0
        } else if (supportType.requiresTwoBearings) {
            if (span > computedTotalLenRaw) {
                0.0 to span // deliberately triggers validation bearingPosError (> totalL)
            } else {
                val xA = ((computedTotalLenRaw - span) * 0.5).coerceAtLeast(0.0)
                xA to (xA + span)
            }
        } else {
            val xA = computedTotalLenRaw - span
            xA to computedTotalLenRaw
        }
    }

    val draftInputForValidation = remember(
        materialId, isStepped, parsedUniformD, parsedUniformL, parsedSteppedSections,
        supportType, derivedBearingPair, loadType, parsedForceN, parsedLoadPosMm,
        useCustomElasticModulus, parsedCustomEGpa, parsedSafety, useCustomAllowableBending, parsedCustomAllowMpa
    ) {
        BendingDesignInput(
            materialId = materialId,
            isStepped = isStepped,
            uniformDiameterMm = parsedUniformD ?: -1.0,
            uniformLengthMm = parsedUniformL ?: -1.0,
            sections = parsedSteppedSections,
            supportType = supportType,
            bearingAPosMm = derivedBearingPair.first,
            bearingBPosMm = derivedBearingPair.second,
            loadType = loadType,
            forceN = parsedForceN ?: -1.0,
            loadPositionMm = parsedLoadPosMm ?: -1.0,
            useCustomElasticModulus = useCustomElasticModulus,
            customElasticModulusGpa = parsedCustomEGpa ?: -1.0,
            targetSafetyFactor = parsedSafety ?: -1.0,
            useCustomAllowableBending = useCustomAllowableBending,
            customAllowableBendingMpa = parsedCustomAllowMpa ?: -1.0
        )
    }

    // Safe preview input for live CAD blueprint even while typing partial numbers
    val safePreviewInput = remember(draftInputForValidation, initialInput) {
        val safeSec = parsedSteppedSections.mapIndexed { idx, s ->
            s.copy(
                diameterMm = if (s.diameterMm > 0.0) s.diameterMm else 40.0,
                lengthMm = if (s.lengthMm > 0.0) s.lengthMm else 250.0,
                description = s.description.ifBlank { "Kademe ${idx + 1}" }
            )
        }.ifEmpty { MechanicsCalculator.defaultBendingSteppedSections() }
        val safeUniformL = (parsedUniformL ?: initialInput.uniformLengthMm).coerceAtLeast(20.0)
        val totalL = if (isStepped) safeSec.sumOf { it.lengthMm } else safeUniformL
        val safeSpan = (parsedSpanMm ?: totalL).coerceIn(10.0, totalL)
        val safeXa = if (supportType.requiresTwoBearings) ((totalL - safeSpan) * 0.5).coerceAtLeast(0.0) else (totalL - safeSpan).coerceAtLeast(0.0)
        val safeXb = if (supportType.requiresTwoBearings) (safeXa + safeSpan).coerceAtMost(totalL) else totalL
        val safeXf = (parsedLoadPosMm ?: (totalL * 0.5)).coerceIn(0.0, totalL)
        BendingDesignInput(
            materialId = materialId,
            isStepped = isStepped,
            uniformDiameterMm = (parsedUniformD ?: initialInput.uniformDiameterMm).coerceAtLeast(5.0),
            uniformLengthMm = safeUniformL,
            sections = safeSec,
            supportType = supportType,
            bearingAPosMm = safeXa,
            bearingBPosMm = safeXb,
            loadType = loadType,
            forceN = (parsedForceN ?: initialInput.forceN).coerceAtLeast(1.0),
            loadPositionMm = safeXf,
            useCustomElasticModulus = useCustomElasticModulus,
            customElasticModulusGpa = (parsedCustomEGpa ?: verifiedEGpa ?: 210.0).coerceAtLeast(1.0),
            targetSafetyFactor = (parsedSafety ?: 2.0).coerceAtLeast(1.0),
            useCustomAllowableBending = useCustomAllowableBending,
            customAllowableBendingMpa = (parsedCustomAllowMpa ?: 185.0).coerceAtLeast(1.0)
        )
    }

    val displayedElasticText = if (useCustomElasticModulus) {
        customElasticText
    } else {
        verifiedEGpa?.let { formatP48ElasticDisplay(MechanicsCalculator.convertGpaToElasticUnit(it, elasticUnit), elasticUnit) } ?: ""
    }

    val autoAllowableBendingValue: Double? = remember(verifiedRe, parsedSafety) {
        if (verifiedRe != null && parsedSafety != null && parsedSafety >= 1.0) {
            verifiedRe / parsedSafety
        } else {
            null
        }
    }
    val displayedAllowableBendingText = if (useCustomAllowableBending) {
        customAllowableText
    } else {
        autoAllowableBendingValue?.let { p48Fmt2(it) } ?: ""
    }

    val validation: BendingValidationResult = remember(draftInputForValidation, verifiedEGpa, verifiedRe) {
        MechanicsCalculator.validateBendingInput(
            input = draftInputForValidation,
            materialElasticModulusGpa = verifiedEGpa,
            materialYieldStrengthMpa = verifiedRe
        )
    }

    // Strict P4.8.1 rule: NO result or UYGUN badge shown until user explicitly calculates,
    // and any input change immediately invalidates previous results.
    var computedResult by remember { mutableStateOf<BendingDesignResult?>(null) }
    var hasCalculatedOnce by remember { mutableStateOf(false) }
    var isCalculationStale by remember { mutableStateOf(false) }

    var reportSequence by remember { mutableIntStateOf(1) }
    var reportConfig by remember {
        mutableStateOf(
            PdfReportGenerator.BendingEngineeringPdfConfig(
                reportNumber = PdfReportGenerator.generateBendingReportNumber(1)
            )
        )
    }
    var generatedPdf by remember { mutableStateOf<PdfReportGenerator.GeneratedEngineeringPdf?>(null) }
    var showPdfPreviewDialog by remember { mutableStateOf(false) }

    fun markStale() {
        computedResult = null
        if (hasCalculatedOnce) {
            isCalculationStale = true
        }
        generatedPdf = null
        showPdfPreviewDialog = false
    }

    fun executeCalculation() {
        if (!validation.isValid) {
            computedResult = null
            isCalculationStale = hasCalculatedOnce
            Toast.makeText(
                context,
                validation.errors.firstOrNull() ?: "Geçersiz giriş değerleri",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val res = MechanicsCalculator.calculateBendingDesign(
            input = draftInputForValidation,
            materialName = selectedMaterial.name,
            materialNorm = selectedMaterial.standardNorm,
            materialElasticModulusGpa = verifiedEGpa,
            materialYieldStrengthMpa = verifiedRe
        )
        computedResult = res
        hasCalculatedOnce = res != null
        isCalculationStale = res == null
        if (res != null) {
            Toast.makeText(
                context,
                "σ = ${p48Fmt2(res.maxBendingStressMpa)} MPa • δ = ${p48Fmt3(res.maxDeflectionMm)} mm (${res.suitabilityText})",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun resetToDefaults() {
        val def = BendingDesignInput()
        forceUnit = BendingForceUnit.NEWTON
        lengthUnit = BendingLengthUnit.MM
        elasticUnit = BendingElasticUnit.GPA
        materialId = def.materialId
        isStepped = def.isStepped
        uniformDiameterText = p48FmtClean(def.uniformDiameterMm)
        uniformLengthText = p48FmtClean(def.uniformLengthMm)
        steppedDrafts = def.sections.map {
            BendingSectionDraft(
                id = it.id,
                diameterText = p48FmtClean(it.diameterMm),
                lengthText = p48FmtClean(it.lengthMm),
                description = it.description
            )
        }
        supportType = def.supportType
        bearingSpanText = p48FmtClean(def.bearingBPosMm - def.bearingAPosMm)
        loadType = def.loadType
        forceText = p48FmtClean(def.forceN)
        loadPosText = p48FmtClean(def.loadPositionMm)
        useCustomElasticModulus = def.useCustomElasticModulus
        customElasticText = p48Fmt1(def.customElasticModulusGpa)
        safetyFactorText = p48Fmt1(def.targetSafetyFactor)
        useCustomAllowableBending = def.useCustomAllowableBending
        customAllowableText = p48Fmt2(def.customAllowableBendingMpa)
        computedResult = null
        hasCalculatedOnce = false
        isCalculationStale = false
        generatedPdf = null
        showPdfPreviewDialog = false
    }

    LaunchedEffect(safePreviewInput) {
        saveBendingInput(context, safePreviewInput)
    }

    val activeResult = if (hasCalculatedOnce && !isCalculationStale && validation.isValid) computedResult else null

    val currentEntity = remember(activeResult) {
        activeResult?.let { buildBendingHistoryEntity(it) }
    }
    val calcFavKey = remember(currentEntity) {
        currentEntity?.let { FavoriteKeyBuilder.forCalculation("bending", it.title, it.inputSummary) } ?: ""
    }
    val isFavorited = calcFavKey.isNotEmpty() && calcFavKey in favoriteKeys

    fun saveAndFavorite() {
        val entity = currentEntity ?: run {
            Toast.makeText(context, "Önce Hesapla butonuna basınız", Toast.LENGTH_SHORT).show()
            return
        }
        coroutineScope.launch {
            repository.save(entity)
            if (favoriteRepository != null) {
                favoriteRepository.toggleCalculationFavorite(
                    calculation = entity,
                    explicitModuleKey = "bending",
                    explicitItemType = "Eğilme Hesaplama"
                ).onSuccess { added ->
                    Toast.makeText(
                        context,
                        if (added) "Eğilme hesabı kaydedildi ve favorilere eklendi" else "Favorilerden çıkarıldı",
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
        val res = activeResult ?: run {
            Toast.makeText(context, "Önce Hesapla butonuna basınız", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildBendingShareReportText(res))
        }
        context.startActivity(Intent.createChooser(intent, "Eğilme Raporunu Paylaş"))
    }

    fun generateMultiPagePdf(savePersistent: Boolean): PdfReportGenerator.GeneratedEngineeringPdf? {
        val res = activeResult ?: run {
            Toast.makeText(context, "Önce Hesapla butonuna basınız", Toast.LENGTH_SHORT).show()
            return null
        }
        if (!reportConfig.sections.anySelected()) {
            Toast.makeText(context, "En az bir rapor bölümü seçiniz", Toast.LENGTH_SHORT).show()
            return null
        }
        val pdf = PdfReportGenerator.createBendingEngineeringPdf(
            context = context,
            result = res,
            config = reportConfig,
            saveToPersistentFiles = savePersistent
        )
        if (pdf != null) {
            generatedPdf = pdf
        } else {
            Toast.makeText(context, "PDF raporu oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
        return pdf
    }

    fun openPdfPreview() {
        val pdf = generateMultiPagePdf(savePersistent = false) ?: return
        generatedPdf = pdf
        showPdfPreviewDialog = true
    }

    fun savePdfFile() {
        val pdf = generateMultiPagePdf(savePersistent = true) ?: return
        Toast.makeText(
            context,
            "PDF kaydedildi (${pdf.pageCount} Sayfa): ${pdf.file.name}",
            Toast.LENGTH_LONG
        ).show()
    }

    fun sharePdfReport() {
        val pdf = generateMultiPagePdf(savePersistent = true) ?: return
        PdfReportGenerator.sharePdfFile(
            context = context,
            pdfFile = pdf.file,
            subject = "KAPLAN MEKANİK PRO - ${reportConfig.reportTitle}",
            bodyText = "Rapor No: ${reportConfig.reportNumber} (${pdf.pageCount} Sayfa A4 PDF)"
        )
    }

    fun printPdfReport() {
        val pdf = generateMultiPagePdf(savePersistent = true) ?: return
        val (_, msg) = PdfReportGenerator.printPdfFile(
            context = context,
            pdfFile = pdf.file,
            jobTitle = reportConfig.reportTitle
        )
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
        // 1. P4.8 Hero Banner (Matched to Reference Design)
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
                    .testTag("hero_p48_bending")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(width = 66.dp, height = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF08090C))
                            .border(1.4.dp, KaplanOrangePrimary, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ShaftBendingBeamGlyph(modifier = Modifier.size(34.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Eğilme Hesaplama",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "(P4.8)",
                                color = KaplanOrangePrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Mil ve Şaftlarda Eğilme Gerilmesi ve Sehim",
                            color = Color(0xFFD4D8DF),
                            fontSize = 11.2.sp,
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
                    testTag = "p48_tab_calc"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.ViewInAr,
                    title = "Çizim",
                    isActive = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.weight(1f),
                    testTag = "p48_tab_drawing"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Functions,
                    title = "Formüller",
                    isActive = activeTab == 2,
                    onClick = { activeTab = 2 },
                    modifier = Modifier.weight(1f),
                    testTag = "p48_tab_formulas"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.PictureAsPdf,
                    title = "Rapor",
                    isActive = activeTab == 3,
                    onClick = { activeTab = 3 },
                    modifier = Modifier.weight(1f),
                    testTag = "p48_tab_report"
                )
            }
        }

        when (activeTab) {
            // ==============================================================
            // TAB 0: HESAPLAMA (Unified Giriş Bilgileri + Hesaplama Sonuçları + 4-Button Bar)
            // ==============================================================
            0 -> {
                item {
                    KaplanMetallicCard(
                        accentColor = KaplanOrangePrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_p48_inputs_geometry")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            // Card Header + Sıfırla
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(17.dp))
                                    Text("Giriş Bilgileri", color = KaplanOrangePrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF17191F))
                                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                                        .clickable { resetToDefaults() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("btn_p48_reset_inputs"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = KaplanOrangePrimary, modifier = Modifier.size(14.dp))
                                    Text("Sıfırla", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = Color(0xFF2D3139))

                            // 1. Yük Tipi Dropdown Row
                            Box {
                                BendingTableSelectorRow(
                                    label = "Yük Tipi",
                                    displayValue = loadType.labelTr,
                                    testTag = "dropdown_p48_load_type",
                                    onClick = { showLoadTypeMenu = true },
                                    onInfoClick = {
                                        infoPopupTitle = "Yük Tipi"
                                        infoPopupText = "Noktasal Yük (Tekil): Kuvvet belirlenen a konumuna etkir (Basit mesnette orta nokta için Mmax = F·L/4).\nYayılı Yük (q): Toplam kuvvet açıklık boyunca düzgün yayılır (q = F/L, Mmax = q·L²/8)."
                                    }
                                )
                                DropdownMenu(
                                    expanded = showLoadTypeMenu,
                                    onDismissRequest = { showLoadTypeMenu = false },
                                    modifier = Modifier.background(Color(0xFF111317))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Noktasal Yük (Tekil)", color = Color.White, fontSize = 13.sp) },
                                        modifier = Modifier.testTag("btn_p48_load_point"),
                                        onClick = {
                                            loadType = BendingLoadType.POINT
                                            showLoadTypeMenu = false
                                            markStale()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Yayılı Yük (q)", color = Color.White, fontSize = 13.sp) },
                                        modifier = Modifier.testTag("btn_p48_load_uniform"),
                                        onClick = {
                                            loadType = BendingLoadType.UNIFORM
                                            showLoadTypeMenu = false
                                            markStale()
                                        }
                                    )
                                }
                            }

                            // 2. Yatak Tipi Dropdown Row
                            Box {
                                BendingTableSelectorRow(
                                    label = "Yatak Tipi",
                                    displayValue = supportType.labelTr,
                                    testTag = "dropdown_p48_support_type",
                                    onClick = { showSupportTypeMenu = true },
                                    onInfoClick = {
                                        infoPopupTitle = "Yatak / Mesnet Tipi"
                                        infoPopupText = "Basit Mesnetli (A–B): İki uçta dönmeye serbest mesnet.\nİki Uçtan Ankastre: İki uçta dönme ve çökme engelli mesnet (Mmax = F·L/8).\nKonsol: Bir ucu ankastre, diğer ucu serbest (Mmax = F·a)."
                                    }
                                )
                                DropdownMenu(
                                    expanded = showSupportTypeMenu,
                                    onDismissRequest = { showSupportTypeMenu = false },
                                    modifier = Modifier.background(Color(0xFF111317))
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Basit Mesnetli (A–B)", color = Color.White, fontSize = 13.sp) },
                                        modifier = Modifier.testTag("btn_p48_support_simply"),
                                        onClick = {
                                            supportType = BendingSupportType.SIMPLY_SUPPORTED
                                            showSupportTypeMenu = false
                                            markStale()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("İki Uçtan Ankastre", color = Color.White, fontSize = 13.sp) },
                                        modifier = Modifier.testTag("btn_p48_support_fixed"),
                                        onClick = {
                                            supportType = BendingSupportType.FIXED_FIXED
                                            showSupportTypeMenu = false
                                            markStale()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Konsol (Tek Uç Ankastre)", color = Color.White, fontSize = 13.sp) },
                                        modifier = Modifier.testTag("btn_p48_support_cantilever"),
                                        onClick = {
                                            supportType = BendingSupportType.CANTILEVER
                                            val totalL = safePreviewInput.totalLengthMm
                                            loadPosText = formatP48UnitDisplay(
                                                MechanicsCalculator.convertMmToLengthUnit(totalL, lengthUnit),
                                                lengthUnit
                                            )
                                            showSupportTypeMenu = false
                                            markStale()
                                        }
                                    )
                                }
                            }

                            // 3. Kuvvet (F) with N / kN unit toggle
                            BendingTableInputRow(
                                label = if (loadType == BendingLoadType.POINT) "Kuvvet (F)" else "Toplam Yük (F)",
                                value = forceText,
                                unit = forceUnit.symbol,
                                isError = validation.forceError,
                                testTag = "input_p48_force",
                                onValueChange = { forceText = it; markStale() },
                                onUnitClick = {
                                    val nextUnit = if (forceUnit == BendingForceUnit.NEWTON) BendingForceUnit.KILONEWTON else BendingForceUnit.NEWTON
                                    val currentN = parseP48Double(forceText)?.let { MechanicsCalculator.convertForceToNewton(it, forceUnit) }
                                    forceUnit = nextUnit
                                    if (currentN != null) {
                                        forceText = formatP48ForceDisplay(MechanicsCalculator.convertNewtonToForceUnit(currentN, nextUnit), nextUnit)
                                    }
                                },
                                unitTestTag = "btn_p48_force_unit",
                                onInfoClick = {
                                    infoPopupTitle = "Uygulanan Kuvvet (F)"
                                    infoPopupText = "Mile dik etkiyen radyal yük büyüklüğü. Birim etiketine (N / kN) dokunarak birim dönüştürebilirsiniz."
                                }
                            )

                            // 4. Mesnetler Arası Mesafe (mm / m)
                            BendingTableInputRow(
                                label = if (supportType.requiresTwoBearings) "Mesnetler Arası Mesafe (L_m)" else "Konsol Açıklığı (L_k)",
                                value = bearingSpanText,
                                unit = lengthUnit.symbol,
                                isError = validation.bearingPosError,
                                testTag = "input_p48_bearing_span",
                                onValueChange = { bearingSpanText = it; markStale() },
                                onUnitClick = {
                                    val nextUnit = if (lengthUnit == BendingLengthUnit.MM) BendingLengthUnit.METER else BendingLengthUnit.MM
                                    val lenMm = parseP48Double(uniformLengthText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                    val spanMm = parseP48Double(bearingSpanText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                    val xfMm = parseP48Double(loadPosText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                    lengthUnit = nextUnit
                                    if (lenMm != null) uniformLengthText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(lenMm, nextUnit), nextUnit)
                                    if (spanMm != null) bearingSpanText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(spanMm, nextUnit), nextUnit)
                                    if (xfMm != null) loadPosText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(xfMm, nextUnit), nextUnit)
                                },
                                unitTestTag = "btn_p48_span_unit",
                                onInfoClick = {
                                    infoPopupTitle = "Mesnetler Arası Mesafe"
                                    infoPopupText = "A ve B yatakları arasındaki açıklık. Mil toplam uzunluğundan büyük olamaz; mil içinde simetrik konumlandırılır."
                                }
                            )

                            // 5. Kuvvet Konumu (a) — or Yayılı Yük q readout
                            if (loadType == BendingLoadType.POINT) {
                                BendingTableInputRow(
                                    label = "Kuvvet Konumu (a)",
                                    value = loadPosText,
                                    unit = lengthUnit.symbol,
                                    isError = validation.loadPositionError,
                                    testTag = "input_p48_load_pos",
                                    onValueChange = { loadPosText = it; markStale() },
                                    extraActionLabel = if (supportType.requiresTwoBearings) "Orta" else "Uç",
                                    extraActionTestTag = "btn_p48_load_midspan",
                                    onExtraAction = {
                                        val midMm = if (supportType.requiresTwoBearings) {
                                            (safePreviewInput.bearingAPosMm + safePreviewInput.bearingBPosMm) * 0.5
                                        } else {
                                            safePreviewInput.totalLengthMm
                                        }
                                        loadPosText = formatP48UnitDisplay(
                                            MechanicsCalculator.convertMmToLengthUnit(midMm, lengthUnit),
                                            lengthUnit
                                        )
                                        markStale()
                                    },
                                    onInfoClick = {
                                        infoPopupTitle = "Kuvvet Uygulama Konumu (a)"
                                        infoPopupText = "Milin sol ucundan ölçülen kuvvet uygulama mesafesi (0 ≤ a ≤ L). 'Orta' tuşu kuvveti tam mesnet açıklığı ortasına yerleştirir."
                                    }
                                )
                            } else {
                                val loadSpan = if (supportType.requiresTwoBearings) {
                                    (safePreviewInput.bearingBPosMm - safePreviewInput.bearingAPosMm).coerceAtLeast(10.0)
                                } else {
                                    (safePreviewInput.totalLengthMm - safePreviewInput.bearingAPosMm).coerceAtLeast(10.0)
                                }
                                val qEst = safePreviewInput.forceN / loadSpan
                                BendingTableReadOnlyRow(
                                    label = "Yayılı Yük (q = F / L_m)",
                                    valueText = "${p48Fmt2(qEst)} N/mm",
                                    valueColor = Color(0xFFD4D8DF),
                                    onInfoClick = {
                                        infoPopupTitle = "Birim Yayılı Yük (q)"
                                        infoPopupText = "Toplam kuvvetin aktif mesnet açıklığına bölünmesiyle elde edilen çizgisel yük yoğunluğu."
                                    }
                                )
                            }

                            // 6 & 7. Mil Çapı (d) & Mil Uzunluğu (L) — when Sabit Çaplı
                            if (!isStepped) {
                                BendingTableInputRow(
                                    label = "Mil Çapı (d)",
                                    value = uniformDiameterText,
                                    unit = "mm",
                                    isError = validation.diameterError,
                                    testTag = "input_p48_diameter",
                                    onValueChange = { uniformDiameterText = it; markStale() },
                                    onInfoClick = {
                                        infoPopupTitle = "Mil Çapı (d)"
                                        infoPopupText = "Dolu dairesel kesit çapı (I = π·d⁴/64, W = π·d³/32)."
                                    }
                                )
                                BendingTableInputRow(
                                    label = "Mil Uzunluğu (L)",
                                    value = uniformLengthText,
                                    unit = lengthUnit.symbol,
                                    isError = validation.lengthError,
                                    testTag = "input_p48_length",
                                    onValueChange = { newTxt ->
                                        val prevL = parsedUniformL
                                        val prevSpan = parsedSpanMm
                                        uniformLengthText = newTxt
                                        val nextL = parseP48Double(newTxt)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                        if (prevL != null && prevSpan != null && nextL != null && kotlin.math.abs(prevSpan - prevL) < 1e-3) {
                                            bearingSpanText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(nextL, lengthUnit), lengthUnit)
                                        }
                                        markStale()
                                    },
                                    onUnitClick = {
                                        val nextUnit = if (lengthUnit == BendingLengthUnit.MM) BendingLengthUnit.METER else BendingLengthUnit.MM
                                        val lenMm = parseP48Double(uniformLengthText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                        val spanMm = parseP48Double(bearingSpanText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                        val xfMm = parseP48Double(loadPosText)?.let { MechanicsCalculator.convertLengthToMm(it, lengthUnit) }
                                        lengthUnit = nextUnit
                                        if (lenMm != null) uniformLengthText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(lenMm, nextUnit), nextUnit)
                                        if (spanMm != null) bearingSpanText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(spanMm, nextUnit), nextUnit)
                                        if (xfMm != null) loadPosText = formatP48UnitDisplay(MechanicsCalculator.convertMmToLengthUnit(xfMm, nextUnit), nextUnit)
                                    },
                                    unitTestTag = "btn_p48_length_unit",
                                    onInfoClick = {
                                        infoPopupTitle = "Toplam Mil Uzunluğu (L)"
                                        infoPopupText = "Milin toplam boyu. Birim etiketine (mm / m) dokunarak birim değiştirebilirsiniz."
                                    }
                                )
                            }

                            // 8. Malzeme Dropdown Row
                            BendingTableSelectorRow(
                                label = "Malzeme",
                                displayValue = "${selectedMaterial.shaftShortDisplayName()} (E = ${verifiedEGpa?.let { "${it.toInt()} GPa" } ?: "—"})",
                                isError = validation.materialError,
                                testTag = "btn_p48_material_picker",
                                onClick = { showMaterialDialog = true },
                                onInfoClick = {
                                    infoPopupTitle = "Mil Malzemesi"
                                    infoPopupText = "Doğrulanmış akma dayanımı (Re) ve elastisite modülü (E) malzeme kütüphanesinden çekilir; eksikse özel değer girilmelidir."
                                }
                            )

                            // 9. Elastisite Modülü (E)
                            BendingTableInputRow(
                                label = "Elastisite Modülü (E)",
                                value = displayedElasticText,
                                unit = elasticUnit.symbol,
                                isError = validation.elasticModulusError,
                                valueColor = if (useCustomElasticModulus) Color.White else Color(0xFFD4D8DF),
                                testTag = "input_p48_elastic_modulus",
                                onValueChange = { txt ->
                                    useCustomElasticModulus = true
                                    customElasticText = txt
                                    markStale()
                                },
                                onUnitClick = {
                                    val nextUnit = if (elasticUnit == BendingElasticUnit.GPA) BendingElasticUnit.MPA else BendingElasticUnit.GPA
                                    val curGpa = if (useCustomElasticModulus) {
                                        parseP48Double(customElasticText)?.let { MechanicsCalculator.convertElasticToGpa(it, elasticUnit) }
                                    } else verifiedEGpa
                                    elasticUnit = nextUnit
                                    if (useCustomElasticModulus && curGpa != null) {
                                        customElasticText = formatP48ElasticDisplay(MechanicsCalculator.convertGpaToElasticUnit(curGpa, nextUnit), nextUnit)
                                    }
                                },
                                unitTestTag = "btn_p48_elastic_unit",
                                extraActionLabel = if (useCustomElasticModulus && verifiedEGpa != null) "Oto" else null,
                                extraActionTestTag = "btn_p48_reset_e",
                                onExtraAction = if (useCustomElasticModulus && verifiedEGpa != null) {
                                    { useCustomElasticModulus = false; markStale() }
                                } else null,
                                onInfoClick = {
                                    infoPopupTitle = "Elastisite Modülü (E)"
                                    infoPopupText = "Sehim (δ) ve eğim (θ) hesabında kullanılan Young modülü (çelik için ~210 GPa = 210.000 MPa)."
                                }
                            )

                            // 10. Emniyet Katsayısı (S)
                            BendingTableInputRow(
                                label = "Emniyet Katsayısı (S)",
                                value = safetyFactorText,
                                unit = "",
                                isError = validation.safetyFactorError,
                                testTag = "input_p48_safety_factor",
                                onValueChange = { safetyFactorText = it; markStale() },
                                onInfoClick = {
                                    infoPopupTitle = "Emniyet Katsayısı (S)"
                                    infoPopupText = "Tasarım emniyet katsayısı (S ≥ 1.0). İzin verilen gerilme otomatik modda σ_em = Re / S olarak hesaplanır."
                                }
                            )

                            // 11. İzin Verilen Eğilme Gerilmesi (σ_em)
                            BendingTableInputRow(
                                label = "İzin Verilen Gerilme (σ_em)",
                                value = displayedAllowableBendingText,
                                unit = "MPa",
                                isError = validation.allowableBendingError,
                                valueColor = if (useCustomAllowableBending) Color.White else KaplanSuccessGreen,
                                testTag = "input_p48_allowable_stress",
                                onValueChange = { txt ->
                                    useCustomAllowableBending = true
                                    customAllowableText = txt
                                    markStale()
                                },
                                extraActionLabel = if (useCustomAllowableBending && autoAllowableBendingValue != null) "Oto" else null,
                                extraActionTestTag = "btn_p48_reset_sigma",
                                onExtraAction = if (useCustomAllowableBending && autoAllowableBendingValue != null) {
                                    { useCustomAllowableBending = false; markStale() }
                                } else null,
                                onInfoClick = {
                                    infoPopupTitle = "İzin Verilen Eğilme Gerilmesi (σ_em)"
                                    infoPopupText = "Malzeme akma dayanımı / emniyet katsayısı (Re/S) veya kullanıcı tanımlı özel gerilme sınırı."
                                }
                            )

                            // 12. Mil Tipi Toggle Row (Sabit Çaplı / Kademeli Mil)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mil Tipi", color = Color(0xFFE5E7EB), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BendingRadioPill(
                                        label = "Sabit Çaplı",
                                        selected = !isStepped,
                                        testTag = "btn_p48_shaft_uniform",
                                        onClick = {
                                            if (isStepped) {
                                                isStepped = false
                                                markStale()
                                            }
                                        }
                                    )
                                    BendingRadioPill(
                                        label = "Kademeli Mil",
                                        selected = isStepped,
                                        testTag = "btn_p48_shaft_stepped",
                                        onClick = {
                                            if (!isStepped) {
                                                isStepped = true
                                                val totalStepL = parsedSteppedSections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
                                                if (totalStepL > 20.0) {
                                                    bearingSpanText = formatP48UnitDisplay(
                                                        MechanicsCalculator.convertMmToLengthUnit(totalStepL, lengthUnit),
                                                        lengthUnit
                                                    )
                                                    loadPosText = formatP48UnitDisplay(
                                                        MechanicsCalculator.convertMmToLengthUnit(totalStepL * 0.5, lengthUnit),
                                                        lengthUnit
                                                    )
                                                }
                                                markStale()
                                            }
                                        }
                                    )
                                }
                            }

                            // Stepped Sections Editor (shown when Kademeli Mil is selected)
                            AnimatedVisibility(visible = isStepped) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = Color(0xFF2D3139))
                                    val totalStepL = parsedSteppedSections.sumOf { it.lengthMm.coerceAtLeast(0.0) }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Toplam Boy: ${p48FmtClean(totalStepL)} mm (${steppedDrafts.size} Kademe)",
                                            color = KaplanOrangePrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.testTag("text_p48_stepped_total_len")
                                        )
                                        Row(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(KaplanOrangePrimary.copy(alpha = 0.16f))
                                                .border(1.dp, KaplanOrangePrimary, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val newIdx = steppedDrafts.size + 1
                                                    steppedDrafts = steppedDrafts + BendingSectionDraft(
                                                        id = "bsec_${System.currentTimeMillis()}_$newIdx",
                                                        diameterText = "45",
                                                        lengthText = "200",
                                                        description = "Kademe $newIdx"
                                                    )
                                                    markStale()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("btn_p48_sec_add"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Bölüm Ekle", tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                                            Text("Bölüm Ekle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    steppedDrafts.forEachIndexed { idx, draft ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(Color(0xFF0A0B0E))
                                                .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(9.dp))
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Kademe ${idx + 1}: ${draft.description}",
                                                    color = KaplanOrangePrimary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (steppedDrafts.size > 1) {
                                                    IconButton(
                                                        onClick = {
                                                            steppedDrafts = steppedDrafts.filterIndexed { i, _ -> i != idx }
                                                            markStale()
                                                        },
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .testTag("btn_p48_sec_delete_$idx")
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Kademeyi Sil", tint = KaplanErrorRed, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            ResponsiveTwoColumnPair(
                                                first = { colMod ->
                                                    BendingCompactInputBox(
                                                        label = "Çap d${idx + 1}",
                                                        value = draft.diameterText,
                                                        unit = "mm",
                                                        isError = (parseP48Double(draft.diameterText) ?: -1.0) <= 0.0,
                                                        testTag = "input_p48_sec_dia_$idx",
                                                        modifier = colMod,
                                                        onValueChange = { newVal ->
                                                            steppedDrafts = steppedDrafts.mapIndexed { i, item ->
                                                                if (i == idx) item.copy(diameterText = newVal) else item
                                                            }
                                                            markStale()
                                                        }
                                                    )
                                                },
                                                second = { colMod ->
                                                    BendingCompactInputBox(
                                                        label = "Uzunluk L${idx + 1}",
                                                        value = draft.lengthText,
                                                        unit = "mm",
                                                        isError = (parseP48Double(draft.lengthText) ?: -1.0) <= 0.0,
                                                        testTag = "input_p48_sec_len_$idx",
                                                        modifier = colMod,
                                                        onValueChange = { newVal ->
                                                            steppedDrafts = steppedDrafts.mapIndexed { i, item ->
                                                                if (i == idx) item.copy(lengthText = newVal) else item
                                                            }
                                                            markStale()
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Validation Errors Card when invalid
                if (!validation.isValid) {
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanErrorRed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_p48_validation_errors")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(16.dp))
                                    Text("Geçersiz veya Eksik Giriş", color = KaplanErrorRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                validation.errors.forEach { err ->
                                    Text("• $err", color = Color(0xFFFCA5A5), fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                // Result Card State:
                // 1) Stale after edits -> Stale Warning Card (NO UYGUN badge)
                // 2) Calculated & Fresh -> Hesaplama Sonuçları (Reference two-column style)
                // 3) Never calculated yet -> Pending prompt card (NO UYGUN badge)
                if (validation.isValid && isCalculationStale) {
                    item {
                        BendingStaleWarningCard(onRecalculateClick = { executeCalculation() })
                    }
                } else if (activeResult != null) {
                    item {
                        BendingResultsCard(result = activeResult)
                    }
                } else if (validation.isValid) {
                    item {
                        BendingPendingCalculationCard()
                    }
                }

                // Bottom 4-Button Action Bar (Matched to Reference Design)
                item {
                    BendingActionBar(
                        enabledActions = activeResult != null && !isCalculationStale,
                        onCalculateClick = { executeCalculation() },
                        onSaveClick = { saveAndFavorite() },
                        onShareClick = { shareReport() },
                        onPdfClick = { openPdfPreview() }
                    )
                }
            }

            // ==============================================================
            // TAB 1: TEKNİK ÇİZİM VE MÜHENDİSLİK DOĞRULAMA
            // ==============================================================
            1 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_p48_drawing_full")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Teknik Çizim, Moment ve Sehim Diyagramı", color = KaplanOrangePrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "Milin boyuna görünüşü, A ve B mesnetleri, yük yön okları, Eğilme Momenti Diyagramı M(x) ve Sehim Eğrisi δ(x) giriş değerlerinize göre anlık güncellenir.",
                                    color = Color(0xFFA1A7B3),
                                    fontSize = 11.5.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BendingChoicePill(
                                        label = "Basit",
                                        selected = supportType == BendingSupportType.SIMPLY_SUPPORTED,
                                        testTag = "btn_p48_drawing_simply",
                                        modifier = Modifier.weight(1f),
                                        onClick = { supportType = BendingSupportType.SIMPLY_SUPPORTED; markStale() }
                                    )
                                    BendingChoicePill(
                                        label = "Ankastre",
                                        selected = supportType == BendingSupportType.FIXED_FIXED,
                                        testTag = "btn_p48_drawing_fixed",
                                        modifier = Modifier.weight(1f),
                                        onClick = { supportType = BendingSupportType.FIXED_FIXED; markStale() }
                                    )
                                    BendingChoicePill(
                                        label = "Konsol",
                                        selected = supportType == BendingSupportType.CANTILEVER,
                                        testTag = "btn_p48_drawing_cantilever",
                                        modifier = Modifier.weight(1f),
                                        onClick = { supportType = BendingSupportType.CANTILEVER; markStale() }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BendingChoicePill(
                                        label = "Noktasal Yük",
                                        selected = loadType == BendingLoadType.POINT,
                                        testTag = "btn_p48_drawing_point",
                                        modifier = Modifier.weight(1f),
                                        onClick = { loadType = BendingLoadType.POINT; markStale() }
                                    )
                                    BendingChoicePill(
                                        label = "Yayılı Yük",
                                        selected = loadType == BendingLoadType.UNIFORM,
                                        testTag = "btn_p48_drawing_uniform",
                                        modifier = Modifier.weight(1f),
                                        onClick = { loadType = BendingLoadType.UNIFORM; markStale() }
                                    )
                                }

                                BendingShaftTechnicalCanvas(
                                    draftInput = safePreviewInput,
                                    result = activeResult,
                                    showDiagrams = true,
                                    modifier = Modifier.testTag("canvas_p48_full")
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF08090C))
                                        .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Geometri ve Mesnet Özeti", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (safePreviewInput.isStepped) {
                                            "• Mil Yapısı: Kademeli Mil (${safePreviewInput.sections.size} Kademe) • L = ${p48FmtClean(safePreviewInput.totalLengthMm)} mm"
                                        } else {
                                            "• Mil Yapısı: Sabit Çap Ø${p48FmtClean(safePreviewInput.uniformDiameterMm)} mm • L = ${p48FmtClean(safePreviewInput.uniformLengthMm)} mm"
                                        },
                                        color = Color.White,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        text = "• Mesnet: ${safePreviewInput.supportType.labelTr} • A = ${p48FmtClean(safePreviewInput.bearingAPosMm)} mm" +
                                            if (safePreviewInput.supportType.requiresTwoBearings) ", B = ${p48FmtClean(safePreviewInput.bearingBPosMm)} mm" else "",
                                        color = Color(0xFFE5E7EB),
                                        fontSize = 11.5.sp
                                    )
                                    if (activeResult != null) {
                                        Text(
                                            text = "• Mesnet Tepkileri: R_A = ${p48Fmt1(activeResult.reactionAN)} N, R_B = ${p48Fmt1(activeResult.reactionBN)} N",
                                            color = KaplanOrangePrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (!validation.isValid) {
                            KaplanMetallicCard(
                                accentColor = KaplanErrorRed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_p48_drawing_validation_error")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Geçersiz Giriş Verileri", color = KaplanErrorRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    validation.errors.forEach { Text("• $it", color = Color(0xFFFCA5A5), fontSize = 11.5.sp) }
                                }
                            }
                        } else if (activeResult == null || isCalculationStale) {
                            BendingStaleWarningCard(onRecalculateClick = { executeCalculation() })
                        } else {
                            BendingEngineeringVerificationTableCard(result = activeResult)
                        }
                    }
                }
            }

            // ==============================================================
            // TAB 2: FORMÜLLER VE MÜHENDİSLİK DOĞRULAMA
            // ==============================================================
            2 -> {
                item {
                    BendingFormulasTabContent(
                        draftInput = safePreviewInput,
                        result = activeResult,
                        validation = validation,
                        isCalculationStale = isCalculationStale || activeResult == null,
                        onRecalculateClick = { executeCalculation() },
                        onBackToInputs = { activeTab = 0 }
                    )
                }
            }

            // ==============================================================
            // TAB 3: RAPOR
            // ==============================================================
            else -> {
                item {
                    BendingReportTabContent(
                        result = activeResult,
                        validation = validation,
                        isCalculationStale = isCalculationStale || activeResult == null,
                        isFavorited = isFavorited,
                        config = reportConfig,
                        onConfigChange = { updated ->
                            reportConfig = updated
                            generatedPdf = null
                        },
                        generatedPdf = generatedPdf,
                        onRefreshReportNumber = {
                            reportSequence += 1
                            val nowText = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
                            reportConfig = reportConfig.copy(
                                reportNumber = PdfReportGenerator.generateBendingReportNumber(reportSequence),
                                dateTimeText = nowText
                            )
                            generatedPdf = null
                        },
                        onRecalculateClick = { executeCalculation() },
                        onPreviewPdf = { openPdfPreview() },
                        onSavePdf = { savePdfFile() },
                        onSharePdf = { sharePdfReport() },
                        onPrintPdf = { printPdfReport() },
                        onSaveFavorite = { saveAndFavorite() },
                        onBackToInputs = { activeTab = 0 }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showMaterialDialog) {
        ShaftMaterialPickerDialog(
            selectedMaterialId = selectedMaterial.id,
            onSelectMaterial = { mat ->
                materialId = mat.id
                useCustomElasticModulus = false
                useCustomAllowableBending = false
                markStale()
            },
            onDismiss = { showMaterialDialog = false }
        )
    }

    if (infoPopupTitle != null && infoPopupText != null) {
        AlertDialog(
            onDismissRequest = {
                infoPopupTitle = null
                infoPopupText = null
            },
            containerColor = Color(0xFF111317),
            title = {
                Text(
                    text = infoPopupTitle.orEmpty(),
                    color = KaplanOrangePrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = infoPopupText.orEmpty(),
                    color = Color(0xFFE5E7EB),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        infoPopupTitle = null
                        infoPopupText = null
                    }
                ) {
                    Text("Tamam", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val previewPdf = generatedPdf
    val previewResult = activeResult
    if (showPdfPreviewDialog && previewResult != null && previewPdf != null) {
        BendingPdfPreviewDialog(
            result = previewResult,
            config = reportConfig,
            generatedPdf = previewPdf,
            onDismiss = { showPdfPreviewDialog = false },
            onSavePdf = { savePdfFile() },
            onSharePdf = { sharePdfReport() },
            onPrintPdf = { printPdfReport() }
        )
    }
}

@Composable
private fun BendingPendingCalculationCard() {
    KaplanMetallicCard(
        accentColor = KaplanOrangePrimary,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_p48_pending_calculation")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Calculate,
                contentDescription = null,
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Hesaplama Bekleniyor",
                    color = KaplanOrangePrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Eğilme momenti, gerilme, sehim ve emniyet katsayısını hesaplamak için aşağıdan 'Hesapla' butonuna basın.",
                    color = Color(0xFFD4D8DF),
                    fontSize = 11.2.sp,
                    lineHeight = 15.5.sp
                )
            }
        }
    }
}

@Composable
private fun BendingResultsCard(result: BendingDesignResult) {
    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    KaplanMetallicCard(
        accentColor = statusColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_p48_results")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = null,
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hesaplama Sonuçları",
                    color = KaplanOrangePrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 310.dp

                val metricsTable: @Composable (Modifier) -> Unit = { tblMod ->
                    Column(
                        modifier = tblMod
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0B0E))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BendingMetricTableRow("Maks. Eğilme Momenti (M_max)", "${p48FmtGrouped(result.maxMomentNmm)} N·mm", KaplanSuccessGreen, "text_p48_max_moment")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Kesit Modülü (W)", "${p48FmtGrouped(result.sectionModulusMm3)} mm³", KaplanSuccessGreen, "text_p48_section_modulus")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Eğilme Gerilmesi (σ)", "${p48Fmt2(result.maxBendingStressMpa)} MPa", if (result.isStressSafe) KaplanSuccessGreen else KaplanErrorRed, "text_p48_max_stress")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Maks. Sehim (δ_maks)", "${p48Fmt3(result.maxDeflectionMm)} mm", if (result.isDeflectionSafe) KaplanSuccessGreen else KaplanErrorRed, "text_p48_max_deflection")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Eğilme Açısı (θ)", "${p48Fmt4(result.maxSlopeDeg)}°", Color(0xFFD4D8DF), "text_p48_max_slope")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Gerekli Min. Çap (d_min)", "${p48Fmt1(result.requiredMinDiameterMm)} mm", if (result.isDiameterSafe) KaplanSuccessGreen else KaplanErrorRed, "text_p48_min_diameter")
                        HorizontalDivider(color = Color(0xFF23262E), thickness = 0.7.dp)
                        BendingMetricTableRow("Emniyet Katsayısı (S_hesap)", p48Fmt2(result.calculatedSafetyFactor), if (result.isSafetyFactorSafe) KaplanSuccessGreen else KaplanErrorRed, "text_p48_safety_factor")
                    }
                }

                val statusPanel: @Composable (Modifier) -> Unit = { statMod ->
                    Column(
                        modifier = statMod,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.16f))
                                .border(2.dp, statusColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                contentDescription = result.suitabilityText,
                                tint = statusColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = result.suitabilityText,
                            color = statusColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("text_p48_suitability")
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A0B0E))
                                .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "σ = ${p48Fmt2(result.maxBendingStressMpa)} MPa",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "σ_em = ${p48Fmt1(result.allowableBendingStressMpa)} MPa",
                                color = Color(0xFFD4D8DF),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "S = ${p48Fmt2(result.calculatedSafetyFactor)}",
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        metricsTable(Modifier.weight(1f))
                        statusPanel(Modifier.width(102.dp))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metricsTable(Modifier.fillMaxWidth())
                        statusPanel(Modifier.fillMaxWidth())
                    }
                }
            }

            if (result.input.isStepped && result.steppedChecks.isNotEmpty()) {
                HorizontalDivider(color = Color(0xFF2D3139))
                Text("Kademe Bazlı Gerilme Kontrolü", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                result.steppedChecks.forEach { sec ->
                    val secColor = if (sec.isSafe) KaplanSuccessGreen else KaplanErrorRed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0A0B0E))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "K${sec.index} (Ø${p48FmtClean(sec.diameterMm)} × ${p48FmtClean(sec.lengthMm)} mm)",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "σ=${p48Fmt2(sec.bendingStressMpa)} MPa • ${if (sec.isSafe) "UYGUN" else "YETERSİZ"}",
                            color = secColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.10f))
                    .border(0.9.dp, statusColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = result.suitabilityReason,
                    color = Color(0xFFE5E7EB),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.testTag("text_p48_reason")
                )
            }
        }
    }
}

@Composable
private fun BendingMetricTableRow(
    label: String,
    value: String,
    valueColor: Color,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.05f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 11.2.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun BendingTableSelectorRow(
    label: String,
    displayValue: String,
    isError: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.88f)
        )
        Row(
            modifier = Modifier
                .weight(1.22f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E))
                .border(
                    width = if (isError) 1.3.dp else 1.dp,
                    color = if (isError) KaplanErrorRed else Color(0xFF3C414D),
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 9.dp, vertical = 6.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayValue,
                color = Color.White,
                fontSize = 11.2.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("▼", color = KaplanOrangePrimary, fontSize = 10.sp)
        }
        BendingInfoCircleIcon(label = label, onClick = onInfoClick)
    }
}

@Composable
private fun BendingTableInputRow(
    label: String,
    value: String,
    unit: String,
    isError: Boolean = false,
    valueColor: Color = Color.White,
    testTag: String,
    onValueChange: (String) -> Unit,
    onUnitClick: (() -> Unit)? = null,
    unitTestTag: String? = null,
    extraActionLabel: String? = null,
    extraActionTestTag: String? = null,
    onExtraAction: (() -> Unit)? = null,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFFE5E7EB),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.88f)
        )
        Row(
            modifier = Modifier
                .weight(1.22f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E))
                .border(
                    width = if (isError) 1.3.dp else 1.dp,
                    color = if (isError) KaplanErrorRed else Color(0xFF3C414D),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = if (isError) KaplanErrorRed else valueColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            if (extraActionLabel != null && onExtraAction != null) {
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF17191F))
                        .border(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .clickable(onClick = onExtraAction)
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                        .let { if (extraActionTestTag != null) it.testTag(extraActionTestTag) else it },
                    contentAlignment = Alignment.Center
                ) {
                    Text(extraActionLabel, color = KaplanOrangePrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (unit.isNotEmpty()) {
                val unitMod = if (onUnitClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF17191F))
                        .border(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                        .clickable(onClick = onUnitClick)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .let { if (unitTestTag != null) it.testTag(unitTestTag) else it }
                } else {
                    Modifier.padding(start = 3.dp)
                }
                Text(
                    text = unit,
                    color = if (onUnitClick != null) KaplanOrangePrimary else Color(0xFFA1A7B3),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = unitMod
                )
            }
        }
        BendingInfoCircleIcon(label = label, onClick = onInfoClick)
    }
}

@Composable
private fun BendingTableReadOnlyRow(
    label: String,
    valueText: String,
    valueColor: Color,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFFA1A7B3),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.88f)
        )
        Box(
            modifier = Modifier
                .weight(1.22f)
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF08090C))
                .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(valueText, color = valueColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        BendingInfoCircleIcon(label = label, onClick = onInfoClick)
    }
}

@Composable
private fun BendingInfoCircleIcon(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "$label bilgisi",
            tint = Color(0xFFA1A7B3),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BendingRadioPill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFF17191F) else Color(0xFF0A0B0E))
            .border(
                width = 1.dp,
                color = if (selected) KaplanOrangePrimary else Color(0xFF2D3139),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .border(1.4.dp, if (selected) KaplanOrangePrimary else Color(0xFF7D8594), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(KaplanOrangePrimary)
                )
            }
        }
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFA1A7B3),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun BendingChoicePill(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Color(0xFFFFB703), Color(0xFFE65100)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F)))
                }
            )
            .border(
                width = 1.1.dp,
                color = if (selected) Color(0xFFFFE082) else Color(0xFF3C414D),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF08090C) else Color(0xFFE5E7EB),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BendingCompactInputBox(
    label: String,
    value: String,
    unit: String,
    isError: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color(0xFFE5E7EB), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0B0E))
                .border(
                    width = if (isError) 1.3.dp else 1.dp,
                    color = if (isError) KaplanErrorRed else Color(0xFF3C414D),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = if (isError) KaplanErrorRed else Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(unit, color = Color(0xFFA1A7B3), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BendingActionBar(
    enabledActions: Boolean,
    onCalculateClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onPdfClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compactSingleRow = maxWidth >= 340.dp
        val calcBtn: @Composable (Modifier) -> Unit = { mod ->
            Button(
                onClick = onCalculateClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color(0xFF08090C)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = mod
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFB703), Color(0xFFE65100))))
                    .border(1.dp, Color(0xFFFFE082), RoundedCornerShape(10.dp))
                    .testTag("btn_p48_calculate")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Hesapla", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
        val saveBtn: @Composable (Modifier) -> Unit = { mod ->
            Button(
                onClick = onSaveClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111317), disabledContainerColor = Color(0xFF0A0B0E)),
                border = BorderStroke(1.dp, if (enabledActions) KaplanSuccessGreen else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = mod
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_save")
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Kaydet", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        val shareBtn: @Composable (Modifier) -> Unit = { mod ->
            Button(
                onClick = onShareClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111317), disabledContainerColor = Color(0xFF0A0B0E)),
                border = BorderStroke(1.dp, if (enabledActions) Color(0xFFD4D8DF) else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = mod
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_share")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Paylaş", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        val pdfBtn: @Composable (Modifier) -> Unit = { mod ->
            Button(
                onClick = onPdfClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111317), disabledContainerColor = Color(0xFF0A0B0E)),
                border = BorderStroke(1.dp, if (enabledActions) KaplanOrangePrimary else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = mod
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p48_pdf")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("PDF", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        if (compactSingleRow) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                calcBtn(Modifier.weight(1.2f))
                saveBtn(Modifier.weight(1f))
                shareBtn(Modifier.weight(1f))
                pdfBtn(Modifier.weight(0.9f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                calcBtn(Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    saveBtn(Modifier.weight(1f))
                    shareBtn(Modifier.weight(1f))
                    pdfBtn(Modifier.weight(1f))
                }
            }
        }
    }
}
