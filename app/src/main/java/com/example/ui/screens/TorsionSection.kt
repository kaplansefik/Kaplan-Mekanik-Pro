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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.domain.calculations.MechanicsCalculator.TorsionDesignInput
import com.example.domain.calculations.MechanicsCalculator.TorsionDesignResult
import com.example.domain.calculations.MechanicsCalculator.TorsionSectionType
import com.example.domain.calculations.MechanicsCalculator.TorsionValidationResult
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.sqrt

private const val P47_PREFS_NAME = "kaplan_p47_torsion"
private const val P47_PREFS_KEY_INPUT = "saved_torsion_input_v1"

private fun parseP47Double(text: String): Double? {
    val norm = text.trim().replace(",", ".")
    if (norm.isEmpty()) return null
    val v = norm.toDoubleOrNull() ?: return null
    return if (v.isFinite()) v else null
}

internal fun loadSavedTorsionInput(context: Context): TorsionDesignInput {
    val prefs = context.getSharedPreferences(P47_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(P47_PREFS_KEY_INPUT, null) ?: return TorsionDesignInput()
    return runCatching {
        val obj = JSONObject(raw)
        val secTypeStr = obj.optString("sectionType", TorsionSectionType.SOLID.name)
        TorsionDesignInput(
            autoTorqueFromPower = obj.optBoolean("autoTorqueFromPower", true),
            powerKw = obj.optDouble("powerKw", 15.0),
            rpm = obj.optDouble("rpm", 1450.0),
            manualTorqueNm = obj.optDouble("manualTorqueNm", 98.79),
            sectionType = runCatching { TorsionSectionType.valueOf(secTypeStr) }
                .getOrDefault(TorsionSectionType.SOLID),
            outerDiameterMm = obj.optDouble("outerDiameterMm", 40.0),
            innerDiameterMm = obj.optDouble("innerDiameterMm", 20.0),
            lengthMm = obj.optDouble("lengthMm", 900.0),
            materialId = obj.optString("materialId", "c45"),
            useCustomShearModulus = obj.optBoolean("useCustomShearModulus", false),
            customShearModulusGpa = obj.optDouble("customShearModulusGpa", 81.0),
            targetSafetyFactor = obj.optDouble("targetSafetyFactor", 2.0),
            useCustomAllowableShear = obj.optBoolean("useCustomAllowableShear", false),
            customAllowableShearMpa = obj.optDouble("customAllowableShearMpa", 106.81)
        )
    }.getOrDefault(TorsionDesignInput())
}

internal fun saveTorsionInput(context: Context, input: TorsionDesignInput) {
    val prefs = context.getSharedPreferences(P47_PREFS_NAME, Context.MODE_PRIVATE)
    runCatching {
        val obj = JSONObject().apply {
            put("autoTorqueFromPower", input.autoTorqueFromPower)
            put("powerKw", input.powerKw)
            put("rpm", input.rpm)
            put("manualTorqueNm", input.manualTorqueNm)
            put("sectionType", input.sectionType.name)
            put("outerDiameterMm", input.outerDiameterMm)
            put("innerDiameterMm", input.innerDiameterMm)
            put("lengthMm", input.lengthMm)
            put("materialId", input.materialId)
            put("useCustomShearModulus", input.useCustomShearModulus)
            put("customShearModulusGpa", input.customShearModulusGpa)
            put("targetSafetyFactor", input.targetSafetyFactor)
            put("useCustomAllowableShear", input.useCustomAllowableShear)
            put("customAllowableShearMpa", input.customAllowableShearMpa)
        }
        prefs.edit().putString(P47_PREFS_KEY_INPUT, obj.toString()).apply()
    }
}

@Composable
fun TorsionSection(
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
        val saved = loadSavedTorsionInput(context)
        if (historyPrefillParams.isEmpty() && historyRawSummary.isBlank()) {
            saved
        } else {
            val matchedMat = MaterialRepository.materials.firstOrNull { mat ->
                historyRawSummary.contains(mat.name, ignoreCase = true) ||
                    historyRawSummary.contains(mat.id, ignoreCase = true)
            }
            val parsedD = historyPrefillParams["d"]?.toDoubleOrNull()
                ?: historyPrefillParams["diameter_hint"]?.toDoubleOrNull()
                ?: saved.outerDiameterMm
            val parsedDi = historyPrefillParams["di"]?.toDoubleOrNull()
            val secType = if (parsedDi != null || historyRawSummary.contains("İçi Boş", ignoreCase = true)) {
                TorsionSectionType.HOLLOW
            } else {
                TorsionSectionType.SOLID
            }
            val parsedP = historyPrefillParams["p"]?.toDoubleOrNull() ?: saved.powerKw
            val parsedN = historyPrefillParams["n"]?.toDoubleOrNull() ?: saved.rpm
            val parsedT = historyPrefillParams["t"]?.toDoubleOrNull()
            val parsedL = historyPrefillParams["l"]?.toDoubleOrNull() ?: saved.lengthMm
            val parsedS = historyPrefillParams["s"]?.toDoubleOrNull() ?: saved.targetSafetyFactor
            val parsedG = historyPrefillParams["g"]?.toDoubleOrNull()
            val parsedTauEm = historyPrefillParams["tau_em"]?.toDoubleOrNull()
            saved.copy(
                autoTorqueFromPower = parsedT == null || (historyPrefillParams["p"] != null && historyPrefillParams["n"] != null),
                powerKw = parsedP,
                rpm = parsedN,
                manualTorqueNm = parsedT ?: saved.manualTorqueNm,
                sectionType = secType,
                outerDiameterMm = parsedD,
                innerDiameterMm = parsedDi ?: saved.innerDiameterMm,
                lengthMm = parsedL,
                materialId = matchedMat?.id ?: saved.materialId,
                useCustomShearModulus = parsedG != null,
                customShearModulusGpa = parsedG ?: saved.customShearModulusGpa,
                targetSafetyFactor = parsedS,
                useCustomAllowableShear = parsedTauEm != null,
                customAllowableShearMpa = parsedTauEm ?: saved.customAllowableShearMpa
            )
        }
    }

    // 0: Hesaplama, 1: Çizim, 2: Formüller, 3: Rapor
    var activeTab by remember { mutableIntStateOf(0) }
    var showMaterialDialog by remember { mutableStateOf(false) }

    var autoTorqueFromPower by remember { mutableStateOf(initialInput.autoTorqueFromPower) }
    var powerKwText by remember { mutableStateOf(p47Fmt1(initialInput.powerKw)) }
    var rpmText by remember { mutableStateOf(p47FmtClean(initialInput.rpm)) }
    var manualTorqueText by remember { mutableStateOf(p47Fmt2(initialInput.manualTorqueNm)) }
    var sectionType by remember { mutableStateOf(initialInput.sectionType) }
    var outerDiameterText by remember { mutableStateOf(p47FmtClean(initialInput.outerDiameterMm)) }
    var innerDiameterText by remember { mutableStateOf(p47FmtClean(initialInput.innerDiameterMm)) }
    var lengthText by remember { mutableStateOf(p47FmtClean(initialInput.lengthMm)) }
    var materialId by remember { mutableStateOf(initialInput.materialId) }
    var useCustomShearModulus by remember { mutableStateOf(initialInput.useCustomShearModulus) }
    var customShearModulusText by remember { mutableStateOf(p47Fmt1(initialInput.customShearModulusGpa)) }
    var safetyFactorText by remember { mutableStateOf(p47Fmt1(initialInput.targetSafetyFactor)) }
    var useCustomAllowableShear by remember { mutableStateOf(initialInput.useCustomAllowableShear) }
    var customAllowableShearText by remember { mutableStateOf(p47Fmt2(initialInput.customAllowableShearMpa)) }

    val selectedMaterial: EngineeringMaterial = remember(materialId) {
        MaterialRepository.getById(materialId)
            ?: MaterialRepository.getById("c45")
            ?: MaterialRepository.materials.first()
    }
    val verifiedRe = remember(selectedMaterial) { selectedMaterial.verifiedYieldStrengthOrNull() }
    val verifiedG = remember(selectedMaterial) { selectedMaterial.verifiedShearModulusOrNull() }

    val parsedP = parseP47Double(powerKwText)
    val parsedN = parseP47Double(rpmText)
    val parsedManualT = parseP47Double(manualTorqueText)
    val parsedOuterD = parseP47Double(outerDiameterText)
    val parsedInnerD = parseP47Double(innerDiameterText)
    val parsedLen = parseP47Double(lengthText)
    val parsedCustomG = parseP47Double(customShearModulusText)
    val parsedSafety = parseP47Double(safetyFactorText)
    val parsedCustomAllowShear = parseP47Double(customAllowableShearText)

    val autoTorqueValue: Double? = remember(parsedP, parsedN) {
        if (parsedP != null && parsedP > 0.0 && parsedN != null && parsedN > 0.0) {
            9550.0 * parsedP / parsedN
        } else {
            null
        }
    }
    val displayedTorqueText = if (autoTorqueFromPower) {
        autoTorqueValue?.let { p47Fmt2(it) } ?: ""
    } else {
        manualTorqueText
    }
    val draftTorqueNm = if (autoTorqueFromPower) {
        autoTorqueValue ?: 0.0
    } else {
        (parsedManualT ?: 0.0).coerceAtLeast(0.0)
    }

    val displayedShearModulusText = if (useCustomShearModulus) {
        customShearModulusText
    } else {
        verifiedG?.let { p47Fmt1(it) } ?: ""
    }

    val autoAllowableShearValue: Double? = remember(verifiedRe, parsedSafety) {
        if (verifiedRe != null && parsedSafety != null && parsedSafety >= 1.0) {
            (verifiedRe / sqrt(3.0)) / parsedSafety
        } else {
            null
        }
    }
    val displayedAllowableShearText = if (useCustomAllowableShear) {
        customAllowableShearText
    } else {
        autoAllowableShearValue?.let { p47Fmt2(it) } ?: ""
    }

    val validation: TorsionValidationResult = remember(
        parsedP, parsedN, autoTorqueFromPower, parsedManualT,
        sectionType, parsedOuterD, parsedInnerD, parsedLen,
        useCustomShearModulus, parsedCustomG, verifiedG,
        parsedSafety, useCustomAllowableShear, parsedCustomAllowShear, verifiedRe
    ) {
        MechanicsCalculator.validateTorsionInput(
            powerKw = parsedP,
            rpm = parsedN,
            autoTorqueFromPower = autoTorqueFromPower,
            manualTorqueNm = parsedManualT,
            sectionType = sectionType,
            outerDiameterMm = parsedOuterD,
            innerDiameterMm = parsedInnerD,
            lengthMm = parsedLen,
            useCustomShearModulus = useCustomShearModulus,
            customShearModulusGpa = parsedCustomG,
            materialShearModulusGpa = verifiedG,
            targetSafetyFactor = parsedSafety,
            useCustomAllowableShear = useCustomAllowableShear,
            customAllowableShearMpa = parsedCustomAllowShear,
            materialYieldStrengthMpa = verifiedRe
        )
    }

    // Active computed result: computed on initial valid load and explicitly updated on Hesapla click.
    // Whenever any input changes, old results are immediately invalidated (isCalculationStale = true).
    var computedResult by remember {
        mutableStateOf(
            MechanicsCalculator.calculateTorsionDesign(
                powerKw = parsedP,
                rpm = parsedN,
                autoTorqueFromPower = autoTorqueFromPower,
                manualTorqueNm = parsedManualT,
                sectionType = sectionType,
                outerDiameterMm = parsedOuterD,
                innerDiameterMm = parsedInnerD,
                lengthMm = parsedLen,
                materialId = selectedMaterial.id,
                materialName = selectedMaterial.name,
                materialNorm = selectedMaterial.standardNorm,
                materialYieldStrengthMpa = verifiedRe,
                materialShearModulusGpa = verifiedG,
                useCustomShearModulus = useCustomShearModulus,
                customShearModulusGpa = parsedCustomG,
                targetSafetyFactor = parsedSafety,
                useCustomAllowableShear = useCustomAllowableShear,
                customAllowableShearMpa = parsedCustomAllowShear
            )
        )
    }
    var isCalculationStale by remember { mutableStateOf(computedResult == null) }
    var reportSequence by remember { mutableIntStateOf(1) }
    var reportConfig by remember {
        mutableStateOf(
            PdfReportGenerator.TorsionEngineeringPdfConfig(
                reportNumber = PdfReportGenerator.generateTorsionReportNumber(1)
            )
        )
    }
    var generatedPdf by remember { mutableStateOf<PdfReportGenerator.GeneratedEngineeringPdf?>(null) }
    var showPdfPreviewDialog by remember { mutableStateOf(false) }

    fun markStale() {
        isCalculationStale = true
        generatedPdf = null
        showPdfPreviewDialog = false
    }

    fun executeCalculation() {
        if (!validation.isValid) {
            computedResult = null
            isCalculationStale = true
            Toast.makeText(
                context,
                validation.errors.firstOrNull() ?: "Geçersiz giriş değerleri",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val res = MechanicsCalculator.calculateTorsionDesign(
            powerKw = parsedP,
            rpm = parsedN,
            autoTorqueFromPower = autoTorqueFromPower,
            manualTorqueNm = parsedManualT,
            sectionType = sectionType,
            outerDiameterMm = parsedOuterD,
            innerDiameterMm = parsedInnerD,
            lengthMm = parsedLen,
            materialId = selectedMaterial.id,
            materialName = selectedMaterial.name,
            materialNorm = selectedMaterial.standardNorm,
            materialYieldStrengthMpa = verifiedRe,
            materialShearModulusGpa = verifiedG,
            useCustomShearModulus = useCustomShearModulus,
            customShearModulusGpa = parsedCustomG,
            targetSafetyFactor = parsedSafety,
            useCustomAllowableShear = useCustomAllowableShear,
            customAllowableShearMpa = parsedCustomAllowShear
        )
        computedResult = res
        isCalculationStale = res == null
        if (res != null) {
            Toast.makeText(
                context,
                "τ = ${p47Fmt2(res.shearStressMpa)} MPa • θ = ${p47Fmt3(res.twistAngleDeg)}° (${res.suitabilityText})",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun resetToDefaults() {
        val def = TorsionDesignInput()
        autoTorqueFromPower = def.autoTorqueFromPower
        powerKwText = p47Fmt1(def.powerKw)
        rpmText = p47FmtClean(def.rpm)
        manualTorqueText = p47Fmt2(def.manualTorqueNm)
        sectionType = def.sectionType
        outerDiameterText = p47FmtClean(def.outerDiameterMm)
        innerDiameterText = p47FmtClean(def.innerDiameterMm)
        lengthText = p47FmtClean(def.lengthMm)
        materialId = def.materialId
        useCustomShearModulus = def.useCustomShearModulus
        customShearModulusText = p47Fmt1(def.customShearModulusGpa)
        safetyFactorText = p47Fmt1(def.targetSafetyFactor)
        useCustomAllowableShear = def.useCustomAllowableShear
        customAllowableShearText = p47Fmt2(def.customAllowableShearMpa)
        val defMat = MaterialRepository.getById(def.materialId) ?: selectedMaterial
        computedResult = MechanicsCalculator.calculateTorsionDesign(
            powerKw = def.powerKw,
            rpm = def.rpm,
            autoTorqueFromPower = def.autoTorqueFromPower,
            manualTorqueNm = def.manualTorqueNm,
            sectionType = def.sectionType,
            outerDiameterMm = def.outerDiameterMm,
            innerDiameterMm = def.innerDiameterMm,
            lengthMm = def.lengthMm,
            materialId = defMat.id,
            materialName = defMat.name,
            materialNorm = defMat.standardNorm,
            materialYieldStrengthMpa = defMat.verifiedYieldStrengthOrNull(),
            materialShearModulusGpa = defMat.verifiedShearModulusOrNull(),
            useCustomShearModulus = false,
            customShearModulusGpa = null,
            targetSafetyFactor = def.targetSafetyFactor,
            useCustomAllowableShear = false,
            customAllowableShearMpa = null
        )
        isCalculationStale = computedResult == null
        generatedPdf = null
        showPdfPreviewDialog = false
    }

    // Persist draft inputs across navigation
    LaunchedEffect(
        autoTorqueFromPower, powerKwText, rpmText, manualTorqueText,
        sectionType, outerDiameterText, innerDiameterText, lengthText,
        materialId, useCustomShearModulus, customShearModulusText,
        safetyFactorText, useCustomAllowableShear, customAllowableShearText
    ) {
        saveTorsionInput(
            context,
            TorsionDesignInput(
                autoTorqueFromPower = autoTorqueFromPower,
                powerKw = parsedP ?: initialInput.powerKw,
                rpm = parsedN ?: initialInput.rpm,
                manualTorqueNm = parsedManualT ?: initialInput.manualTorqueNm,
                sectionType = sectionType,
                outerDiameterMm = parsedOuterD ?: initialInput.outerDiameterMm,
                innerDiameterMm = parsedInnerD ?: initialInput.innerDiameterMm,
                lengthMm = parsedLen ?: initialInput.lengthMm,
                materialId = materialId,
                useCustomShearModulus = useCustomShearModulus,
                customShearModulusGpa = parsedCustomG ?: initialInput.customShearModulusGpa,
                targetSafetyFactor = parsedSafety ?: initialInput.targetSafetyFactor,
                useCustomAllowableShear = useCustomAllowableShear,
                customAllowableShearMpa = parsedCustomAllowShear ?: initialInput.customAllowableShearMpa
            )
        )
    }

    val activeResult = if (!isCalculationStale && validation.isValid) computedResult else null

    val currentEntity = remember(activeResult) {
        activeResult?.let { buildTorsionHistoryEntity(it) }
    }
    val calcFavKey = remember(currentEntity) {
        currentEntity?.let { FavoriteKeyBuilder.forCalculation("torsion", it.title, it.inputSummary) } ?: ""
    }
    val isFavorited = calcFavKey.isNotEmpty() && calcFavKey in favoriteKeys

    fun saveAndFavorite() {
        val entity = currentEntity ?: run {
            Toast.makeText(context, "Önce güncel hesaplamayı çalıştırın", Toast.LENGTH_SHORT).show()
            return
        }
        coroutineScope.launch {
            repository.save(entity)
            if (favoriteRepository != null) {
                favoriteRepository.toggleCalculationFavorite(
                    calculation = entity,
                    explicitModuleKey = "torsion",
                    explicitItemType = "Burulma Hesaplama"
                ).onSuccess { added ->
                    Toast.makeText(
                        context,
                        if (added) "Burulma hesabı kaydedildi ve favorilere eklendi" else "Favorilerden çıkarıldı",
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
            Toast.makeText(context, "Önce güncel hesaplamayı çalıştırın", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildTorsionShareReportText(res))
        }
        context.startActivity(Intent.createChooser(intent, "Burulma Raporunu Paylaş"))
    }

    fun generateMultiPagePdf(savePersistent: Boolean): PdfReportGenerator.GeneratedEngineeringPdf? {
        val res = activeResult ?: run {
            Toast.makeText(context, "Önce güncel hesaplamayı çalıştırın", Toast.LENGTH_SHORT).show()
            return null
        }
        if (!reportConfig.sections.anySelected()) {
            Toast.makeText(context, "En az bir rapor bölümü seçiniz", Toast.LENGTH_SHORT).show()
            return null
        }
        val pdf = PdfReportGenerator.createTorsionEngineeringPdf(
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
        val (ok, msg) = PdfReportGenerator.printPdfFile(
            context = context,
            pdfFile = pdf.file,
            jobTitle = reportConfig.reportTitle
        )
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        if (!ok) {
            // Keep generated file available in status banner
            generatedPdf = pdf
        }
    }

    fun exportPdf() {
        openPdfPreview()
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
        // 1. P4.7 Hero Banner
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
                    .testTag("hero_p47_torsion")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(width = 66.dp, height = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0D0E12))
                            .border(1.4.dp, KaplanOrangePrimary, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ShaftTorsionArrowGlyph(modifier = Modifier.size(34.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Burulma Hesaplama",
                                color = Color.White,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "(P4.7)",
                                color = KaplanOrangePrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Milin Tork, Kayma Gerilmesi ve Burulma Açısı Hesabı",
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
                    testTag = "p47_tab_calc"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.ViewInAr,
                    title = "Çizim",
                    isActive = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.weight(1f),
                    testTag = "p47_tab_drawing"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Functions,
                    title = "Formüller",
                    isActive = activeTab == 2,
                    onClick = { activeTab = 2 },
                    modifier = Modifier.weight(1f),
                    testTag = "p47_tab_formulas"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.PictureAsPdf,
                    title = "Rapor",
                    isActive = activeTab == 3,
                    onClick = { activeTab = 3 },
                    modifier = Modifier.weight(1f),
                    testTag = "p47_tab_report"
                )
            }
        }

        when (activeTab) {
            // ==============================================================
            // TAB 0: HESAPLAMA
            // ==============================================================
            0 -> {
                // Card 1: Yük ve Kesit Geometrisi
                item {
                    KaplanMetallicCard(
                        accentColor = KaplanOrangePrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_p47_inputs_geometry")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                                    Text("Giriş Bilgileri", color = KaplanOrangePrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF17191F))
                                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .clickable { resetToDefaults() }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                        .testTag("btn_p47_reset_inputs"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = KaplanOrangePrimary, modifier = Modifier.size(13.dp))
                                    Text("Sıfırla", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            ResponsiveTwoColumnPair(
                                first = { colMod ->
                                    TorsionInputRow(
                                        label = "Aktarılan Güç (P)",
                                        value = powerKwText,
                                        unit = "kW",
                                        isError = validation.powerError,
                                        dimmed = !autoTorqueFromPower,
                                        testTag = "input_p47_power_kw",
                                        modifier = colMod,
                                        onValueChange = { powerKwText = it; markStale() }
                                    )
                                },
                                second = { colMod ->
                                    TorsionInputRow(
                                        label = "Devir Sayısı (n)",
                                        value = rpmText,
                                        unit = "d/d",
                                        isError = validation.rpmError,
                                        dimmed = !autoTorqueFromPower,
                                        testTag = "input_p47_rpm",
                                        modifier = colMod,
                                        onValueChange = { rpmText = it; markStale() }
                                    )
                                }
                            )

                            // Tork (N·m) with Auto (9550*P/n) / Manual toggle
                            TorsionInputRow(
                                label = if (autoTorqueFromPower) "Tork (T = 9550·P/n)" else "Tork (Manuel T)",
                                value = displayedTorqueText,
                                unit = "N·m",
                                isError = validation.torqueError,
                                valueColor = if (autoTorqueFromPower) KaplanSuccessGreen else Color.White,
                                testTag = "input_p47_torque_nm",
                                onValueChange = { txt ->
                                    autoTorqueFromPower = false
                                    manualTorqueText = txt
                                    markStale()
                                },
                                trailingAction = {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (autoTorqueFromPower) KaplanOrangePrimary else Color(0xFF17191F))
                                            .border(1.dp, if (autoTorqueFromPower) Color(0xFFFFE082) else KaplanOrangePrimary.copy(alpha = 0.8f), RoundedCornerShape(7.dp))
                                            .clickable {
                                                if (autoTorqueFromPower) {
                                                    manualTorqueText = autoTorqueValue?.let { p47Fmt2(it) } ?: manualTorqueText
                                                    autoTorqueFromPower = false
                                                } else {
                                                    autoTorqueFromPower = true
                                                }
                                                markStale()
                                            }
                                            .padding(horizontal = 8.dp)
                                            .testTag("btn_p47_auto_torque"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (autoTorqueFromPower) "Oto" else "9550·P/n",
                                            color = if (autoTorqueFromPower) Color(0xFF060709) else KaplanOrangePrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            )

                            // Solid vs Hollow shaft selector
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Mil Yapısı", color = Color(0xFFE5E7EB), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TorsionSectionChoicePill(
                                        label = "Dolu Mil",
                                        selected = sectionType == TorsionSectionType.SOLID,
                                        testTag = "btn_p47_section_solid",
                                        modifier = Modifier.weight(1f),
                                        onClick = { sectionType = TorsionSectionType.SOLID; markStale() }
                                    )
                                    TorsionSectionChoicePill(
                                        label = "İçi Boş Mil",
                                        selected = sectionType == TorsionSectionType.HOLLOW,
                                        testTag = "btn_p47_section_hollow",
                                        modifier = Modifier.weight(1f),
                                        onClick = { sectionType = TorsionSectionType.HOLLOW; markStale() }
                                    )
                                }
                            }

                            ResponsiveTwoColumnPair(
                                first = { colMod ->
                                    TorsionInputRow(
                                        label = if (sectionType == TorsionSectionType.HOLLOW) "Dış Çap (D)" else "Mil Çapı (d)",
                                        value = outerDiameterText,
                                        unit = "mm",
                                        isError = validation.outerDiameterError,
                                        testTag = "input_p47_outer_dia",
                                        modifier = colMod,
                                        onValueChange = { outerDiameterText = it; markStale() }
                                    )
                                },
                                second = { colMod ->
                                    TorsionInputRow(
                                        label = "Mil Uzunluğu (L)",
                                        value = lengthText,
                                        unit = "mm",
                                        isError = validation.lengthError,
                                        testTag = "input_p47_length",
                                        modifier = colMod,
                                        onValueChange = { lengthText = it; markStale() }
                                    )
                                }
                            )

                            AnimatedVisibility(visible = sectionType == TorsionSectionType.HOLLOW) {
                                TorsionInputRow(
                                    label = "İç Çap (d_iç)",
                                    value = innerDiameterText,
                                    unit = "mm",
                                    isError = validation.innerDiameterError,
                                    testTag = "input_p47_inner_dia",
                                    onValueChange = { innerDiameterText = it; markStale() }
                                )
                            }
                        }
                    }
                }

                // Card 2: Malzeme ve Emniyet Parametreleri
                item {
                    KaplanMetallicCard(
                        accentColor = Color(0xFFD4D8DF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_p47_material_safety")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Layers, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                                Text("Malzeme, Kayma Modülü (G) ve Emniyet", color = Color(0xFFD4D8DF), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0D0E12))
                                    .border(
                                        width = if (validation.materialError) 1.3.dp else 0.9.dp,
                                        color = if (validation.materialError) KaplanErrorRed else Color(0xFF3C414D),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { showMaterialDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("btn_p47_material_picker"),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Mil Malzemesi", color = Color(0xFFE5E7EB), fontSize = 11.5.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = selectedMaterial.shaftShortDisplayName(),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("▼", color = KaplanOrangePrimary, fontSize = 10.sp)
                                    }
                                }
                                Text(
                                    text = "Re = ${verifiedRe?.let { "${it.toInt()} MPa" } ?: "—"}  •  G = ${verifiedG?.let { "${p47Fmt1(it)} GPa" } ?: "—"}  •  τ_akma = ${verifiedRe?.let { "${p47Fmt1(it / sqrt(3.0))} MPa" } ?: "—"}",
                                    color = Color(0xFFA1A7B3),
                                    fontSize = 10.sp
                                )
                            }

                            ResponsiveTwoColumnPair(
                                first = { colMod ->
                                    TorsionInputRow(
                                        label = "Kayma Modülü (G)",
                                        value = displayedShearModulusText,
                                        unit = "GPa",
                                        isError = validation.shearModulusError,
                                        valueColor = if (useCustomShearModulus) Color.White else Color(0xFFD4D8DF),
                                        testTag = "input_p47_shear_modulus",
                                        modifier = colMod,
                                        onValueChange = { txt ->
                                            useCustomShearModulus = true
                                            customShearModulusText = txt
                                            markStale()
                                        },
                                        trailingAction = if (useCustomShearModulus && verifiedG != null) {
                                            {
                                                Text(
                                                    text = "Oto",
                                                    color = KaplanOrangePrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(Color(0xFF23262E))
                                                        .clickable { useCustomShearModulus = false; markStale() }
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                        .testTag("btn_p47_reset_g")
                                                )
                                            }
                                        } else null
                                    )
                                },
                                second = { colMod ->
                                    TorsionInputRow(
                                        label = "Emniyet Katsayısı (S)",
                                        value = safetyFactorText,
                                        unit = "",
                                        isError = validation.safetyFactorError,
                                        testTag = "input_p47_safety",
                                        modifier = colMod,
                                        onValueChange = { safetyFactorText = it; markStale() }
                                    )
                                }
                            )

                            TorsionInputRow(
                                label = if (useCustomAllowableShear) "İzin Verilen Kayma Ger. (Özel)" else "İzin Verilen Kayma Gerilmesi (τ_em)",
                                value = displayedAllowableShearText,
                                unit = "MPa",
                                isError = validation.allowableShearError,
                                valueColor = if (useCustomAllowableShear) Color.White else KaplanSuccessGreen,
                                testTag = "input_p47_allowable_shear",
                                onValueChange = { txt ->
                                    useCustomAllowableShear = true
                                    customAllowableShearText = txt
                                    markStale()
                                },
                                trailingAction = if (useCustomAllowableShear && autoAllowableShearValue != null) {
                                    {
                                        Text(
                                            text = "Oto",
                                            color = KaplanOrangePrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(0xFF23262E))
                                                .clickable { useCustomAllowableShear = false; markStale() }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("btn_p47_reset_tau")
                                        )
                                    }
                                } else null
                            )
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
                                .testTag("card_p47_validation_errors")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(16.dp))
                                    Text("Geçersiz Giriş Verileri", color = KaplanErrorRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                validation.errors.forEach { err ->
                                    Text("• $err", color = Color(0xFFFCA5A5), fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                // Card 3: Live 2D Teknik Çizim Önizlemesi (Always synchronized with draft inputs)
                item {
                    KaplanMetallicCard(
                        accentColor = Color(0xFF525866),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_p47_drawing_preview")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Straighten, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(16.dp))
                                    Text("Teknik Çizim (${sectionType.shortLabelTr})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                }
                                Text(
                                    text = "Tam Çizim ›",
                                    color = KaplanOrangePrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { activeTab = 1 }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("btn_p47_open_full_drawing")
                                )
                            }
                            TorsionShaftTechnicalCanvas(
                                sectionType = sectionType,
                                outerDiameterMm = (parsedOuterD ?: 40.0).coerceAtLeast(1.0),
                                innerDiameterMm = (parsedInnerD ?: 20.0).coerceAtLeast(0.5),
                                lengthMm = (parsedLen ?: 900.0).coerceAtLeast(1.0),
                                torqueNm = draftTorqueNm,
                                twistAngleDeg = activeResult?.twistAngleDeg,
                                isSuitable = activeResult?.isSuitable ?: true,
                                showCrossSectionDetail = true,
                                modifier = Modifier.testTag("canvas_p47_preview")
                            )
                        }
                    }
                }

                // Card 4: Stale Warning OR Up-to-Date Hesaplama Sonuçları
                if (validation.isValid && isCalculationStale) {
                    item {
                        TorsionStaleWarningCard(onRecalculateClick = { executeCalculation() })
                    }
                } else if (activeResult != null) {
                    item {
                        TorsionResultsCard(result = activeResult)
                    }
                }

                // Card 5: Bottom Action Bar
                item {
                    TorsionActionBar(
                        enabledActions = activeResult != null && !isCalculationStale,
                        onCalculateClick = { executeCalculation() },
                        onPdfClick = { exportPdf() },
                        onSaveClick = { saveAndFavorite() },
                        onShareClick = { shareReport() }
                    )
                }
            }

            // ==============================================================
            // TAB 1: TEKNİK ÇİZİM VE MÜHENDİSLİK DOĞRULAMA
            // ==============================================================
            1 -> {
                item {
                    val safeD = (parsedOuterD ?: 40.0).coerceAtLeast(1.0)
                    val safeDi = (parsedInnerD ?: 20.0).coerceAtLeast(0.5)
                    val safeL = (parsedLen ?: 900.0).coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_p47_drawing_full")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Teknik Çizim (${sectionType.labelTr})", color = KaplanOrangePrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "Boyuna mil görünüşü, iki uçta tork yön okları, çap/boy ölçüleri ve mil kesiti giriş verileriniz değiştikçe anlık güncellenir.",
                                    color = Color(0xFFA1A7B3),
                                    fontSize = 11.5.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TorsionSectionChoicePill(
                                        label = "Dolu Mil",
                                        selected = sectionType == TorsionSectionType.SOLID,
                                        testTag = "btn_p47_drawing_solid",
                                        modifier = Modifier.weight(1f),
                                        onClick = { sectionType = TorsionSectionType.SOLID; markStale() }
                                    )
                                    TorsionSectionChoicePill(
                                        label = "İçi Boş Mil",
                                        selected = sectionType == TorsionSectionType.HOLLOW,
                                        testTag = "btn_p47_drawing_hollow",
                                        modifier = Modifier.weight(1f),
                                        onClick = { sectionType = TorsionSectionType.HOLLOW; markStale() }
                                    )
                                }

                                TorsionShaftTechnicalCanvas(
                                    sectionType = sectionType,
                                    outerDiameterMm = safeD,
                                    innerDiameterMm = safeDi,
                                    lengthMm = safeL,
                                    torqueNm = draftTorqueNm,
                                    twistAngleDeg = activeResult?.twistAngleDeg,
                                    isSuitable = activeResult?.isSuitable ?: true,
                                    showCrossSectionDetail = true,
                                    modifier = Modifier.testTag("canvas_p47_full")
                                )

                                // Geometric spec summary synced directly from live draft inputs
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0B0C0F))
                                        .border(0.9.dp, Color(0xFF3C414D), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Geometrik Kesit Verileri", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("• Kesit: ${sectionType.labelTr}", color = Color.White, fontSize = 11.5.sp)
                                    Text(
                                        text = if (sectionType == TorsionSectionType.HOLLOW) {
                                            "• Dış Çap (D): ${p47FmtClean(safeD)} mm • İç Çap (d_iç): ${p47FmtClean(safeDi)} mm • Et Kalınlığı: ${p47Fmt2((safeD - safeDi).coerceAtLeast(0.0) / 2.0)} mm"
                                        } else {
                                            "• Mil Çapı (d): ${p47FmtClean(safeD)} mm • Mil Uzunluğu (L): ${p47FmtClean(safeL)} mm"
                                        },
                                        color = Color(0xFFE5E7EB),
                                        fontSize = 11.5.sp
                                    )
                                    if (activeResult != null) {
                                        Text("• Kesit Alanı (A): ${p47Fmt1(activeResult.crossSectionAreaMm2)} mm²", color = Color(0xFFD4D8DF), fontSize = 11.5.sp)
                                        Text("• Kutupsal Atalet Momenti (J): ${p47FmtGrouped(activeResult.polarInertiaMm4)} mm⁴", color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (!validation.isValid) {
                            KaplanMetallicCard(
                                accentColor = KaplanErrorRed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_p47_drawing_validation_error")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Geçersiz Giriş Verileri", color = KaplanErrorRed, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    validation.errors.forEach { Text("• $it", color = Color(0xFFFCA5A5), fontSize = 11.5.sp) }
                                }
                            }
                        } else if (isCalculationStale || activeResult == null) {
                            TorsionStaleWarningCard(onRecalculateClick = { executeCalculation() })
                        } else {
                            TorsionEngineeringVerificationTableCard(result = activeResult)
                        }
                    }
                }
            }

            // ==============================================================
            // TAB 2: FORMÜLLER VE MÜHENDİSLİK DOĞRULAMA
            // ==============================================================
            2 -> {
                item {
                    TorsionFormulasTabContent(
                        draftSectionType = sectionType,
                        draftOuterDiaMm = (parsedOuterD ?: 40.0).coerceAtLeast(1.0),
                        draftInnerDiaMm = (parsedInnerD ?: 20.0).coerceAtLeast(0.5),
                        draftLengthMm = (parsedLen ?: 900.0).coerceAtLeast(1.0),
                        draftTorqueNm = draftTorqueNm,
                        result = activeResult,
                        validation = validation,
                        isCalculationStale = isCalculationStale,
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
                    TorsionReportTabContent(
                        result = activeResult,
                        validation = validation,
                        isCalculationStale = isCalculationStale,
                        isFavorited = isFavorited,
                        config = reportConfig,
                        onConfigChange = { updated ->
                            reportConfig = updated
                            generatedPdf = null
                        },
                        generatedPdf = generatedPdf,
                        onRefreshReportNumber = {
                            reportSequence += 1
                            val nowText = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date())
                            reportConfig = reportConfig.copy(
                                reportNumber = PdfReportGenerator.generateTorsionReportNumber(reportSequence),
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
                useCustomShearModulus = false
                useCustomAllowableShear = false
                markStale()
            },
            onDismiss = { showMaterialDialog = false }
        )
    }

    val previewPdf = generatedPdf
    val previewResult = activeResult
    if (showPdfPreviewDialog && previewResult != null && previewPdf != null) {
        TorsionPdfPreviewDialog(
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
private fun TorsionResultsCard(result: TorsionDesignResult) {
    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
    KaplanMetallicCard(
        accentColor = statusColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_p47_results")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Hesaplama Sonuçları", color = KaplanOrangePrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .border(1.dp, statusColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = result.suitabilityText,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("text_p47_suitability")
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF2D3139))

            TorsionResultRow("Aktarılan Tork (T)", "${p47Fmt2(result.torqueNm)} N·m", Color(0xFFE5E7EB), "text_p47_torque")
            TorsionResultRow("Burulma Kayma Gerilmesi (τ)", "${p47Fmt2(result.shearStressMpa)} MPa", statusColor, "text_p47_shear_stress")
            TorsionResultRow("İzin Verilen Gerilme (τ_em)", "${p47Fmt2(result.allowableShearStressMpa)} MPa", Color.White, "text_p47_allowable_shear")
            TorsionResultRow("Kutupsal Atalet Momenti (J)", "${p47FmtGrouped(result.polarInertiaMm4)} mm⁴", Color.White, "text_p47_polar_inertia")
            TorsionResultRow("Burulma Açısı (θ)", "${p47Fmt3(result.twistAngleDeg)}° (${p47Fmt5(result.twistAngleRad)} rad)", Color(0xFFD4D8DF), "text_p47_twist_angle")
            TorsionResultRow("Birim Boy Burulma (θ/L)", "${p47Fmt3(result.twistAngleDegPerMeter)} °/m", Color.White, "text_p47_twist_per_meter")
            TorsionResultRow("Gerekli Min. Mil Çapı (d_min)", "${p47Fmt2(result.requiredMinDiameterMm)} mm (Std. Ø${p47FmtClean(result.recommendedStandardDiameterMm)})", KaplanOrangePrimary, "text_p47_min_diameter")
            TorsionResultRow("Emniyet Katsayısı (S_hesap)", "${p47Fmt2(result.calculatedSafetyFactor)} (Hedef ${p47Fmt2(result.targetSafetyFactor)})", statusColor, "text_p47_safety_factor")
            TorsionResultRow(
                label = "İzin Verilen Gerilme Kontrolü",
                value = if (result.isStressSafe) "τ ≤ ${p47Fmt2(result.allowableShearStressMpa)} MPa (Uygun)" else "τ > ${p47Fmt2(result.allowableShearStressMpa)} MPa (Aşıldı)",
                valueColor = statusColor,
                testTag = "text_p47_stress_check"
            )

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
                    modifier = Modifier.testTag("text_p47_reason")
                )
            }
        }
    }
}

@Composable
private fun TorsionResultRow(
    label: String,
    value: String,
    valueColor: Color,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFA1A7B3), fontSize = 11.5.sp, modifier = Modifier.weight(0.95f))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1.05f)
                .testTag(testTag)
        )
    }
}

@Composable
private fun TorsionSectionChoicePill(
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
                    Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0E1014)))
                }
            )
            .border(
                width = 1.1.dp,
                color = if (selected) Color(0xFFFFE082) else Color(0xFF3C414D),
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF060709) else Color(0xFFE5E7EB),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TorsionInputRow(
    label: String,
    value: String,
    unit: String,
    isError: Boolean = false,
    dimmed: Boolean = false,
    valueColor: Color = Color.White,
    testTag: String,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
    onValueChange: (String) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            color = if (dimmed) Color(0xFF7D8594) else Color(0xFFE5E7EB),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (dimmed) Color(0xFF0A0B0E) else Color(0xFF0D0E12))
                .border(
                    width = if (isError) 1.4.dp else 1.dp,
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                cursorBrush = SolidColor(KaplanOrangePrimary),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(unit, color = Color(0xFFA1A7B3), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingAction()
            }
        }
    }
}

@Composable
private fun TorsionActionBar(
    enabledActions: Boolean,
    onCalculateClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KaplanOrangeActionButton(
            text = "Hesapla",
            icon = Icons.Default.Calculate,
            onClick = onCalculateClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_p47_calculate")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPdfClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF17191F),
                    disabledContainerColor = Color(0xFF0E1014)
                ),
                border = BorderStroke(1.dp, if (enabledActions) KaplanOrangePrimary else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p47_pdf")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onSaveClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF17191F),
                    disabledContainerColor = Color(0xFF0E1014)
                ),
                border = BorderStroke(1.dp, if (enabledActions) KaplanSuccessGreen else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p47_save")
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Kaydet", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onShareClick,
                enabled = enabledActions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF17191F),
                    disabledContainerColor = Color(0xFF0E1014)
                ),
                border = BorderStroke(1.dp, if (enabledActions) Color(0xFFD4D8DF) else Color(0xFF2D3139)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_p47_share")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Paylaş", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
