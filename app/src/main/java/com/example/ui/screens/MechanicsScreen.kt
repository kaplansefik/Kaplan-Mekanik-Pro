package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.data.model.EngineeringMaterial
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.MaterialRepository
import com.example.domain.calculations.MechanicsCalculator
import com.example.domain.calculations.MechanicsCalculator.ShaftCalculationResult
import com.example.domain.calculations.MechanicsCalculator.ShaftLoadingMode
import com.example.domain.calculations.MechanicsCalculator.SteppedShaftGeometry
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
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
import java.util.Locale
import kotlin.math.PI

enum class ShaftScreenView {
    HUB,
    CALCULATOR,
    KEYWAY,
    CRITICAL_SPEED,
    TORSION,
    BENDING,
    STANDARDS,
    MATERIALS,
    CATALOG
}

private data class ShaftInputValidation(
    val errors: List<String> = emptyList(),
    val powerError: Boolean = false,
    val rpmError: Boolean = false,
    val torqueError: Boolean = false,
    val bendingError: Boolean = false,
    val axialError: Boolean = false,
    val safetyError: Boolean = false,
    val materialError: Boolean = false,
    val allowableError: Boolean = false,
    val d1Error: Boolean = false,
    val d2Error: Boolean = false,
    val d3Error: Boolean = false,
    val l1Error: Boolean = false,
    val l2Error: Boolean = false,
    val l3Error: Boolean = false,
    val filletError: Boolean = false,
    val rotorMassError: Boolean = false
)

private fun parseInputDouble(text: String): Double? {
    val normalized = text.trim().replace(",", ".")
    if (normalized.isEmpty()) return null
    val parsed = normalized.toDoubleOrNull() ?: return null
    return if (parsed.isFinite()) parsed else null
}

private fun validateShaftInputs(
    powerKwText: String,
    rpmText: String,
    autoTorqueFromPower: Boolean,
    manualTorqueText: String,
    bendingMomentText: String,
    axialForceText: String,
    safetyFactorText: String,
    selectedMaterial: EngineeringMaterial,
    useCustomAllowable: Boolean,
    customAllowableStressText: String,
    loadingMode: ShaftLoadingMode,
    d1Text: String,
    l1Text: String,
    d2Text: String,
    l2Text: String,
    d3Text: String,
    l3Text: String,
    filletRadiusText: String,
    addedRotorMassText: String
): ShaftInputValidation {
    val errors = mutableListOf<String>()
    val p = parseInputDouble(powerKwText)
    val n = parseInputDouble(rpmText)
    val tManual = parseInputDouble(manualTorqueText)
    val m = parseInputDouble(bendingMomentText)
    val fa = parseInputDouble(axialForceText)
    val s = parseInputDouble(safetyFactorText)
    val verifiedRe = selectedMaterial.verifiedYieldStrengthOrNull()
    val customAllow = parseInputDouble(customAllowableStressText)
    val d1 = parseInputDouble(d1Text)
    val l1 = parseInputDouble(l1Text)
    val d2 = parseInputDouble(d2Text)
    val l2 = parseInputDouble(l2Text)
    val d3 = parseInputDouble(d3Text)
    val l3 = parseInputDouble(l3Text)
    val fillet = parseInputDouble(filletRadiusText)
    val rotorMass = parseInputDouble(addedRotorMassText)

    val rpmErr = n == null || n <= 0.0
    if (rpmErr) errors.add("Devir (n) sıfırdan büyük geçerli bir sayı olmalıdır.")

    val powerRequired = loadingMode != ShaftLoadingMode.BENDING_ONLY && autoTorqueFromPower
    val powerErr = p == null || p < 0.0 || (powerRequired && p <= 0.0)
    if (powerErr) {
        errors.add(
            if (powerRequired) "Aktarılan güç (P) sıfırdan büyük geçerli bir değer olmalıdır."
            else "Geçersiz aktarılan güç (P) değeri."
        )
    }

    val torqueErr = !autoTorqueFromPower &&
        loadingMode != ShaftLoadingMode.BENDING_ONLY &&
        (tManual == null || tManual < 0.0 || (loadingMode == ShaftLoadingMode.TORSION_ONLY && tManual <= 0.0))
    if (torqueErr) {
        errors.add(
            if (loadingMode == ShaftLoadingMode.TORSION_ONLY) "Sadece burulma modunda tork (T) sıfırdan büyük olmalıdır."
            else "Geçerli bir manuel tork (T ≥ 0 N·m) giriniz."
        )
    }

    val bendingErr = m == null || m < 0.0 || (loadingMode == ShaftLoadingMode.BENDING_ONLY && m <= 0.0)
    if (bendingErr) {
        errors.add(
            if (loadingMode == ShaftLoadingMode.BENDING_ONLY) "Sadece eğilme modunda eğilme momenti (M) sıfırdan büyük olmalıdır."
            else "Geçerli bir eğilme momenti (M ≥ 0 N·m) giriniz."
        )
    }

    val axialErr = fa == null
    if (axialErr) errors.add("Geçerli bir eksenel kuvvet (Fa) giriniz.")

    val safetyErr = s == null || s < 1.0
    if (safetyErr) errors.add("Emniyet katsayısı (S) en az 1.00 olmalıdır.")

    val matErr = verifiedRe == null
    if (matErr) errors.add("Seçili malzemenin (${selectedMaterial.name}) doğrulanmış akma dayanımı (Re) eksik.")

    val allowErr = useCustomAllowable && (customAllow == null || customAllow <= 0.0)
    if (allowErr) errors.add("Özel izin verilen gerilme (σ_em) sıfırdan büyük olmalıdır.")

    val d1Err = d1 == null || d1 <= 0.0
    val d2Err = d2 == null || d2 <= 0.0
    val d3Err = d3 == null || d3 <= 0.0
    if (d1Err || d2Err || d3Err) {
        errors.add("Mil çapları (d1, d2, d3) negatif veya sıfır olamaz.")
    }

    val l1Err = l1 == null || l1 <= 0.0
    val l2Err = l2 == null || l2 <= 0.0
    val l3Err = l3 == null || l3 <= 0.0
    if (l1Err || l2Err || l3Err) {
        errors.add("Bölüm uzunlukları (L1, L2, L3) pozitif olmalıdır.")
    }

    val filletErr = fillet == null || fillet <= 0.0
    if (filletErr) errors.add("Geçiş radüsü (r) pozitif olmalıdır.")

    val rotorErr = rotorMass == null || rotorMass < 0.0
    if (rotorErr) errors.add("Rotor kütlesi negatif olamaz.")

    return ShaftInputValidation(
        errors = errors,
        powerError = powerErr,
        rpmError = rpmErr,
        torqueError = torqueErr,
        bendingError = bendingErr,
        axialError = axialErr,
        safetyError = safetyErr,
        materialError = matErr,
        allowableError = allowErr,
        d1Error = d1Err,
        d2Error = d2Err,
        d3Error = d3Err,
        l1Error = l1Err,
        l2Error = l2Err,
        l3Error = l3Err,
        filletError = filletErr,
        rotorMassError = rotorErr
    )
}

@Composable
fun MechanicsScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    keywayRepository: KeywayStandardRepository? = null,
    initialTab: Int = 0,
    initialShaftDiameterMm: Double? = null,
    onOpenGuide: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val favoriteRepository = LocalFavoriteRepository.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    val historyPrefill = remember { HistoryPrefillBus.consumeForAnyRoutes("mechanics", "keyway", "critical_speed", "torsion", "bending") }
    val pMap = historyPrefill?.params.orEmpty()

    val favoriteKeys by remember(favoriteRepository) {
        favoriteRepository?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    val startInKeyway = initialTab == 4 || historyPrefill?.mechanicsTabHint == 4
    val startInCriticalSpeed = initialTab == 5 || historyPrefill?.mechanicsTabHint == 5
    val startInTorsion = initialTab == 6 || historyPrefill?.mechanicsTabHint == 6
    val startInBending = initialTab == 7 || historyPrefill?.mechanicsTabHint == 7
    val startInCalc = !startInKeyway && !startInCriticalSpeed && !startInTorsion && !startInBending && (
        initialTab in 1..3 ||
            initialShaftDiameterMm != null ||
            historyPrefill != null
        )

    var activeView by remember(initialTab, initialShaftDiameterMm) {
        mutableStateOf(
            when {
                startInKeyway -> ShaftScreenView.KEYWAY
                startInCriticalSpeed -> ShaftScreenView.CRITICAL_SPEED
                startInTorsion -> ShaftScreenView.TORSION
                startInBending -> ShaftScreenView.BENDING
                startInCalc -> ShaftScreenView.CALCULATOR
                else -> ShaftScreenView.HUB
            }
        )
    }
    // 0: Giriş Verileri, 1: Sonuçlar, 2: Çizim, 3: Rapor
    var activeCalcTab by remember { mutableIntStateOf(0) }
    var activeToolTitle by remember { mutableStateOf("Mil Çapı Hesaplama") }

    // Core Shaft Parameters (matching P4 Reference Screen 2 defaults & HistoryPrefill)
    var powerKwText by remember { mutableStateOf(pMap["p"] ?: "15.00") }
    var rpmText by remember { mutableStateOf(pMap["n"] ?: "1450") }
    var autoTorqueFromPower by remember { mutableStateOf(pMap["t"] == null) }
    var manualTorqueText by remember { mutableStateOf(pMap["t"] ?: "") }
    var bendingMomentText by remember { mutableStateOf(pMap["mb"] ?: "420.00") }
    var axialForceText by remember { mutableStateOf(pMap["fa"] ?: pMap["f"] ?: "0") }
    var safetyFactorText by remember { mutableStateOf(pMap["s"] ?: "2.00") }

    var selectedMaterial by remember {
        val rawSummary = historyPrefill?.rawInputSummary.orEmpty()
        val matched = if (rawSummary.isNotBlank()) {
            MaterialRepository.materials.firstOrNull { mat ->
                rawSummary.contains(mat.name, ignoreCase = true) || rawSummary.contains(mat.id, ignoreCase = true)
            }
        } else null
        val defaultMat = matched ?: MaterialRepository.getById("c45") ?: MaterialRepository.materials.first()
        mutableStateOf(defaultMat)
    }
    var useCustomAllowableStress by remember { mutableStateOf(false) }
    var customAllowableStressText by remember { mutableStateOf("185.00") }
    var loadingMode by remember {
        val titleHint = historyPrefill?.title.orEmpty().lowercase(Locale("tr", "TR"))
        val initialMode = when {
            titleHint.contains("sadece burulma") -> ShaftLoadingMode.TORSION_ONLY
            titleHint.contains("sadece eğilme") -> ShaftLoadingMode.BENDING_ONLY
            else -> ShaftLoadingMode.COMBINED_BENDING_TORSION
        }
        mutableStateOf(initialMode)
    }

    // Stepped shaft geometry (d1/L1, d2/L2, d3/L3, fillet r) & Rotor mass for critical speed
    var useSteppedSections by remember { mutableStateOf(false) }
    var focusCriticalSpeed by remember { mutableStateOf(false) }
    var d1Text by remember {
        mutableStateOf(pMap["d1"] ?: initialShaftDiameterMm?.let { fmtClean(it * 0.8) } ?: "25.00")
    }
    var l1Text by remember { mutableStateOf(pMap["l1"] ?: "60.00") }
    var d2Text by remember {
        mutableStateOf(
            pMap["d2"] ?: pMap["d"] ?: pMap["diameter_hint"] ?: initialShaftDiameterMm?.let { fmtClean(it) } ?: "30.00"
        )
    }
    var l2Text by remember { mutableStateOf(pMap["l2"] ?: "80.00") }
    var d3Text by remember {
        mutableStateOf(pMap["d3"] ?: initialShaftDiameterMm?.let { fmtClean(it * 0.8) } ?: "25.00")
    }
    var l3Text by remember { mutableStateOf(pMap["l3"] ?: "60.00") }
    var filletRadiusText by remember { mutableStateOf("2.5") }
    var addedRotorMassText by remember { mutableStateOf("12.0") }

    // Keyway linked inputs
    var keywayShaftDiameterText by remember(initialShaftDiameterMm) {
        mutableStateOf(
            pMap["d"] ?: pMap["diameter_hint"] ?: initialShaftDiameterMm?.let { fmtClean(it) } ?: "45"
        )
    }
    var keywayTorqueText by remember { mutableStateOf(pMap["t"] ?: "300") }

    var showMaterialDialog by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }
    var showValidationErrors by remember { mutableStateOf(false) }

    val inputValidation = remember(
        powerKwText, rpmText, autoTorqueFromPower, manualTorqueText,
        bendingMomentText, axialForceText, safetyFactorText,
        selectedMaterial, useCustomAllowableStress, customAllowableStressText,
        loadingMode, d1Text, l1Text, d2Text, l2Text, d3Text, l3Text,
        filletRadiusText, addedRotorMassText
    ) {
        validateShaftInputs(
            powerKwText = powerKwText,
            rpmText = rpmText,
            autoTorqueFromPower = autoTorqueFromPower,
            manualTorqueText = manualTorqueText,
            bendingMomentText = bendingMomentText,
            axialForceText = axialForceText,
            safetyFactorText = safetyFactorText,
            selectedMaterial = selectedMaterial,
            useCustomAllowable = useCustomAllowableStress,
            customAllowableStressText = customAllowableStressText,
            loadingMode = loadingMode,
            d1Text = d1Text,
            l1Text = l1Text,
            d2Text = d2Text,
            l2Text = l2Text,
            d3Text = d3Text,
            l3Text = l3Text,
            filletRadiusText = filletRadiusText,
            addedRotorMassText = addedRotorMassText
        )
    }

    // Parse inputs using T = 9550 * P / n formula for automatic torque
    val parsedPower = parseInputDouble(powerKwText)
    val parsedRpm = parseInputDouble(rpmText)
    val autoComputedTorqueNm: Double? = remember(parsedPower, parsedRpm) {
        if (parsedPower != null && parsedPower >= 0.0 && parsedRpm != null && parsedRpm > 0.0) {
            (9550.0 * parsedPower) / parsedRpm
        } else {
            null
        }
    }
    val displayedTorqueText = if (autoTorqueFromPower) {
        autoComputedTorqueNm?.let { String.format(Locale.US, "%.2f", it) } ?: ""
    } else {
        manualTorqueText
    }
    val powerVal = (parsedPower ?: 0.0).coerceAtLeast(0.0)
    val rpmVal = (parsedRpm ?: 1.0).coerceAtLeast(1.0)
    val torqueVal = if (autoTorqueFromPower) {
        autoComputedTorqueNm ?: 0.0
    } else {
        (parseInputDouble(manualTorqueText) ?: 0.0).coerceAtLeast(0.0)
    }
    val bendingVal = (parseInputDouble(bendingMomentText) ?: 0.0).coerceAtLeast(0.0)
    val axialVal = parseInputDouble(axialForceText) ?: 0.0
    val safetyVal = (parseInputDouble(safetyFactorText) ?: 2.0).coerceAtLeast(1.0)
    val customAllowVal = if (useCustomAllowableStress) {
        parseInputDouble(customAllowableStressText)
    } else null

    val steppedGeometry = remember(d1Text, l1Text, d2Text, l2Text, d3Text, l3Text, filletRadiusText) {
        SteppedShaftGeometry(
            d1Mm = (parseInputDouble(d1Text) ?: 25.0).coerceAtLeast(1.0),
            l1Mm = (parseInputDouble(l1Text) ?: 60.0).coerceAtLeast(1.0),
            d2Mm = (parseInputDouble(d2Text) ?: 30.0).coerceAtLeast(1.0),
            l2Mm = (parseInputDouble(l2Text) ?: 80.0).coerceAtLeast(1.0),
            d3Mm = (parseInputDouble(d3Text) ?: 25.0).coerceAtLeast(1.0),
            l3Mm = (parseInputDouble(l3Text) ?: 60.0).coerceAtLeast(1.0),
            filletRadiusMm = (parseInputDouble(filletRadiusText) ?: 2.5).coerceAtLeast(0.2)
        )
    }
    val rotorMassVal = (parseInputDouble(addedRotorMassText) ?: 0.0).coerceAtLeast(0.0)

    val verifiedYieldMpa = selectedMaterial.verifiedYieldStrengthOrNull()
    val shaftResult: ShaftCalculationResult = remember(
        powerVal, rpmVal, torqueVal, bendingVal, axialVal, safetyVal,
        selectedMaterial, verifiedYieldMpa, customAllowVal, loadingMode, steppedGeometry,
        useSteppedSections, rotorMassVal
    ) {
        MechanicsCalculator.calculateShaftDesign(
            powerKw = powerVal,
            rpm = rpmVal,
            torqueNm = torqueVal,
            bendingMomentNm = bendingVal,
            axialForceN = axialVal,
            targetSafetyFactor = safetyVal,
            yieldStrengthMpa = verifiedYieldMpa ?: 1.0,
            allowableStressOverrideMpa = customAllowVal,
            elasticModulusGpa = selectedMaterial.verifiedElasticModulusOrNull() ?: 210.0,
            shearModulusGpa = selectedMaterial.verifiedShearModulusOrNull() ?: 81.0,
            densityKgM3 = selectedMaterial.verifiedDensityOrNull() ?: 7850.0,
            materialName = selectedMaterial.name,
            materialNorm = selectedMaterial.standardNorm,
            loadingMode = loadingMode,
            steppedGeometry = steppedGeometry,
            useSteppedSections = useSteppedSections,
            addedRotorMassKg = rotorMassVal
        )
    }

    val displayedAllowableText = if (useCustomAllowableStress) {
        customAllowableStressText
    } else if (verifiedYieldMpa != null) {
        String.format(Locale.US, "%.2f", shaftResult.allowableNormalStressMpa)
    } else {
        ""
    }

    val isKeywayActive = activeView == ShaftScreenView.KEYWAY
    val isCriticalSpeedActive = activeView == ShaftScreenView.CRITICAL_SPEED
    val isTorsionActive = activeView == ShaftScreenView.TORSION
    val isBendingActive = activeView == ShaftScreenView.BENDING
    val toolFavKey = when {
        isKeywayActive -> "TOOL|keyway"
        isCriticalSpeedActive -> "TOOL|critical_speed"
        isTorsionActive -> "TOOL|torsion"
        isBendingActive -> "TOOL|bending"
        else -> "TOOL|mechanics"
    }
    val isToolFavorited = toolFavKey in favoriteKeys

    val currentCalcEntity = remember(shaftResult, steppedGeometry) {
        buildShaftHistoryEntity(result = shaftResult, steppedGeometry = steppedGeometry)
    }

    val calcFavKey = remember(currentCalcEntity) {
        FavoriteKeyBuilder.forCalculation("mechanics", currentCalcEntity.title, currentCalcEntity.inputSummary)
    }
    val isCalcFavorited = calcFavKey in favoriteKeys || isSaved

    fun saveAndFavoriteShaft() {
        coroutineScope.launch {
            repository.save(currentCalcEntity)
            val favRepo = favoriteRepository
            if (favRepo != null) {
                favRepo.toggleCalculationFavorite(
                    calculation = currentCalcEntity,
                    explicitModuleKey = "mechanics",
                    explicitItemType = "Mil ve Şaft Hesaplama"
                ).onSuccess { nowFav ->
                    isSaved = nowFav
                    Toast.makeText(
                        context,
                        if (nowFav) "Mil hesabı favorilere eklendi ve geçmişe kaydedildi" else "Favorilerden çıkarıldı",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    isSaved = true
                    Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
                }
            } else {
                isSaved = true
                Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareShaftReport() {
        val reportText = buildShaftShareReportText(
            toolTitle = activeToolTitle,
            result = shaftResult,
            steppedGeometry = steppedGeometry
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, reportText)
        }
        context.startActivity(Intent.createChooser(intent, "Mil ve Şaft Raporunu Paylaş"))
    }

    fun exportShaftPdfReport() {
        val payload = buildShaftPdfReportPayload(
            result = shaftResult,
            steppedGeometry = steppedGeometry,
            useSteppedSections = useSteppedSections,
            autoTorqueFromPower = autoTorqueFromPower
        )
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

    fun openCalculatorMode(
        title: String,
        mode: ShaftLoadingMode = loadingMode,
        stepped: Boolean = useSteppedSections,
        criticalFocus: Boolean = false,
        calcTab: Int = 0
    ) {
        activeToolTitle = title
        loadingMode = mode
        useSteppedSections = stepped
        focusCriticalSpeed = criticalFocus
        activeCalcTab = calcTab
        activeView = ShaftScreenView.CALCULATOR
        isSaved = false
    }

    BackHandler(enabled = activeView != ShaftScreenView.HUB && !startInKeyway && !startInCriticalSpeed && !startInTorsion && !startInBending) {
        activeView = ShaftScreenView.HUB
    }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ==========================================
            // TOP HEADER (Consistent Kaplan Branding)
            // ==========================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF07080A))))
                    .statusBarsPadding()
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (activeView != ShaftScreenView.HUB && !startInKeyway && !startInCriticalSpeed && !startInTorsion && !startInBending) {
                                activeView = ShaftScreenView.HUB
                            } else {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_navigate_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Image(
                        painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                        contentDescription = "Kaplan Mekanik Pro",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "KAPLAN",
                            style = TextStyle(
                                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE5E7EB), Color(0xFF9CA3AF))),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                        Text(
                            text = "MEKANİK PRO",
                            color = KaplanOrangePrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            favoriteRepository?.toggleBookmark(
                                uniqueKey = toolFavKey,
                                itemType = "Araç",
                                moduleKey = when {
                                    isKeywayActive -> "keyway"
                                    isCriticalSpeedActive -> "critical_speed"
                                    isTorsionActive -> "torsion"
                                    isBendingActive -> "bending"
                                    else -> "mechanics"
                                },
                                title = when {
                                    isKeywayActive -> "Kama Hesaplama"
                                    isCriticalSpeedActive -> "Kritik Devir Kontrolü"
                                    isTorsionActive -> "Burulma Hesaplama"
                                    isBendingActive -> "Eğilme Hesaplama"
                                    else -> "Mil ve Şaft Hesaplama"
                                },
                                subtitle = when {
                                    isKeywayActive -> "Mil – Göbek Bağlantısı (DIN 6885)"
                                    isCriticalSpeedActive -> "Mil – Rotor Sistemlerinin Kritik Devir Hesabı (P4.6)"
                                    isTorsionActive -> "Tork, Burulma Gerilmesi ve Açı Hesabı (P4.7)"
                                    isBendingActive -> "Eğilme Momenti, Gerilme, Sehim ve Eğim Analizi (P4.8)"
                                    else -> "Çap, mukavemet, burulma, eğilme ve kritik devir"
                                }
                            )?.onSuccess { added ->
                                Toast.makeText(
                                    context,
                                    if (added) {
                                        when {
                                            isKeywayActive -> "Kama modülü favorilere eklendi"
                                            isCriticalSpeedActive -> "Kritik devir modülü favorilere eklendi"
                                            isTorsionActive -> "Burulma modülü favorilere eklendi"
                                            isBendingActive -> "Eğilme modülü favorilere eklendi"
                                            else -> "Mil ve Şaft modülü favorilere eklendi"
                                        }
                                    } else {
                                        "Favorilerden çıkarıldı"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_top_favorite")
                ) {
                    Icon(
                        imageVector = if (isToolFavorited) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favori",
                        tint = if (isToolFavorited) KaplanOrangePrimary else Color(0xFFD4D8DF),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xFF525866).copy(alpha = 0.55f),
                                KaplanOrangePrimary.copy(alpha = 0.65f),
                                Color(0xFF525866).copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
            }

            // ==========================================
            // MAIN VIEWPORT
            // ==========================================
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxSize()
                ) {
                    when (activeView) {
                        ShaftScreenView.HUB -> ShaftHubContent(
                            onOpenCalculation = {
                                openCalculatorMode(
                                    title = "Mil Çapı Hesaplama",
                                    mode = ShaftLoadingMode.COMBINED_BENDING_TORSION,
                                    stepped = false,
                                    criticalFocus = false,
                                    calcTab = 0
                                )
                            },
                            onOpenStandards = { activeView = ShaftScreenView.STANDARDS },
                            onOpenMaterials = { activeView = ShaftScreenView.MATERIALS },
                            onOpenCatalog = { activeView = ShaftScreenView.CATALOG },
                            onOpenGuide = {
                                if (onOpenGuide != null) {
                                    onOpenGuide()
                                } else {
                                    activeView = ShaftScreenView.STANDARDS
                                }
                            },
                            onOpenSteppedDesign = {
                                openCalculatorMode(
                                    title = "Şaft (Kademeli Mil) Tasarımı",
                                    mode = ShaftLoadingMode.COMBINED_BENDING_TORSION,
                                    stepped = true,
                                    criticalFocus = false,
                                    calcTab = 0
                                )
                            },
                            onOpenTorsion = {
                                activeView = ShaftScreenView.TORSION
                            },
                            onOpenBending = {
                                activeView = ShaftScreenView.BENDING
                            },
                            onOpenCombined = {
                                openCalculatorMode(
                                    title = "Kombine Yük Hesaplama",
                                    mode = ShaftLoadingMode.COMBINED_BENDING_TORSION,
                                    stepped = false,
                                    criticalFocus = false,
                                    calcTab = 0
                                )
                            },
                            onOpenCriticalSpeed = {
                                activeView = ShaftScreenView.CRITICAL_SPEED
                            },
                            onOpenKeyway = {
                                keywayShaftDiameterText = fmtClean(shaftResult.recommendedStandardDiameterMm)
                                keywayTorqueText = fmt2(shaftResult.effectiveTorqueNm)
                                activeView = ShaftScreenView.KEYWAY
                            },
                            onOpenPdfReportTab = {
                                openCalculatorMode(
                                    title = "Tasarım Raporu (PDF)",
                                    mode = loadingMode,
                                    stepped = useSteppedSections,
                                    criticalFocus = false,
                                    calcTab = 3
                                )
                            }
                        )

                        ShaftScreenView.CALCULATOR -> ShaftCalculatorWorkflow(
                            toolTitle = activeToolTitle,
                            activeTab = activeCalcTab,
                            onTabChange = { targetTab ->
                                if (targetTab == 0 || inputValidation.errors.isEmpty()) {
                                    if (targetTab != 0) showValidationErrors = false
                                    activeCalcTab = targetTab
                                } else {
                                    showValidationErrors = true
                                    Toast.makeText(
                                        context,
                                        inputValidation.errors.first(),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            powerKwText = powerKwText,
                            onPowerChange = { powerKwText = it; isSaved = false },
                            rpmText = rpmText,
                            onRpmChange = { rpmText = it; isSaved = false },
                            torqueText = displayedTorqueText,
                            autoTorqueFromPower = autoTorqueFromPower,
                            onToggleAutoTorque = {
                                if (autoTorqueFromPower) {
                                    manualTorqueText = autoComputedTorqueNm?.let { String.format(Locale.US, "%.2f", it) } ?: ""
                                    autoTorqueFromPower = false
                                } else {
                                    if (autoComputedTorqueNm != null) {
                                        autoTorqueFromPower = true
                                    } else {
                                        showValidationErrors = true
                                        Toast.makeText(
                                            context,
                                            "Otomatik tork için geçerli Güç (P) ve Devir (n > 0) giriniz.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                isSaved = false
                            },
                            onTorqueChange = {
                                autoTorqueFromPower = false
                                manualTorqueText = it
                                isSaved = false
                            },
                            bendingMomentText = bendingMomentText,
                            onBendingChange = { bendingMomentText = it; isSaved = false },
                            axialForceText = axialForceText,
                            onAxialChange = { axialForceText = it; isSaved = false },
                            safetyFactorText = safetyFactorText,
                            onSafetyChange = { safetyFactorText = it; isSaved = false },
                            selectedMaterial = selectedMaterial,
                            onOpenMaterialPicker = { showMaterialDialog = true },
                            allowableStressText = displayedAllowableText,
                            useCustomAllowable = useCustomAllowableStress,
                            onAllowableChange = {
                                useCustomAllowableStress = true
                                customAllowableStressText = it
                                isSaved = false
                            },
                            onResetAllowableToMaterial = {
                                useCustomAllowableStress = false
                                isSaved = false
                            },
                            loadingMode = loadingMode,
                            onLoadingModeChange = { loadingMode = it; isSaved = false },
                            useSteppedSections = useSteppedSections,
                            onSteppedToggle = { useSteppedSections = it; isSaved = false },
                            focusCriticalSpeed = focusCriticalSpeed,
                            d1Text = d1Text, onD1Change = { d1Text = it; isSaved = false },
                            l1Text = l1Text, onL1Change = { l1Text = it; isSaved = false },
                            d2Text = d2Text, onD2Change = { d2Text = it; isSaved = false },
                            l2Text = l2Text, onL2Change = { l2Text = it; isSaved = false },
                            d3Text = d3Text, onD3Change = { d3Text = it; isSaved = false },
                            l3Text = l3Text, onL3Change = { l3Text = it; isSaved = false },
                            filletRadiusText = filletRadiusText, onFilletChange = { filletRadiusText = it; isSaved = false },
                            addedRotorMassText = addedRotorMassText, onRotorMassChange = { addedRotorMassText = it; isSaved = false },
                            steppedGeometry = steppedGeometry,
                            result = shaftResult,
                            validation = inputValidation,
                            showValidationErrors = showValidationErrors,
                            isFavorited = isCalcFavorited,
                            onCalculateClick = {
                                if (inputValidation.errors.isEmpty()) {
                                    showValidationErrors = false
                                    activeCalcTab = 1
                                } else {
                                    showValidationErrors = true
                                    Toast.makeText(
                                        context,
                                        inputValidation.errors.first(),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onSaveFavorite = { saveAndFavoriteShaft() },
                            onShare = { shareShaftReport() },
                            onGeneratePdf = { exportShaftPdfReport() },
                            onGoToKeyway = {
                                keywayShaftDiameterText = fmtClean(shaftResult.recommendedStandardDiameterMm)
                                keywayTorqueText = fmt2(shaftResult.effectiveTorqueNm)
                                activeView = ShaftScreenView.KEYWAY
                            }
                        )

                        ShaftScreenView.KEYWAY -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = layoutInfo.horizontalPadding,
                                end = layoutInfo.horizontalPadding,
                                top = 10.dp,
                                bottom = 36.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                KeywaySection(
                                    repository = repository,
                                    keywayRepository = keywayRepository,
                                    shaftDiameterText = keywayShaftDiameterText,
                                    onShaftDiameterChange = { keywayShaftDiameterText = it },
                                    torqueText = keywayTorqueText,
                                    onTorqueChange = { keywayTorqueText = it }
                                )
                            }
                        }

                        ShaftScreenView.CRITICAL_SPEED -> CriticalSpeedSection(
                            repository = repository,
                            modifier = Modifier.fillMaxSize()
                        )

                        ShaftScreenView.TORSION -> TorsionSection(
                            repository = repository,
                            historyPrefillParams = pMap,
                            historyRawSummary = historyPrefill?.rawInputSummary.orEmpty(),
                            modifier = Modifier.fillMaxSize()
                        )

                        ShaftScreenView.BENDING -> BendingSection(
                            repository = repository,
                            historyPrefillParams = pMap,
                            historyRawSummary = historyPrefill?.rawInputSummary.orEmpty(),
                            modifier = Modifier.fillMaxSize()
                        )

                        ShaftScreenView.STANDARDS -> ShaftStandardsContent()

                        ShaftScreenView.MATERIALS -> ShaftMaterialsSelectionContent(
                            selectedMaterialId = selectedMaterial.id,
                            onSelectMaterial = { mat ->
                                selectedMaterial = mat
                                useCustomAllowableStress = false
                                isSaved = false
                                Toast.makeText(context, "${mat.name} seçildi (Re=${mat.yieldStrength.toInt()} MPa)", Toast.LENGTH_SHORT).show()
                                activeView = ShaftScreenView.CALCULATOR
                                activeCalcTab = 0
                            }
                        )

                        ShaftScreenView.CATALOG -> ShaftCatalogContent(
                            onSelectDiameterForShaft = { chosenD ->
                                d2Text = fmtClean(chosenD)
                                d1Text = fmtClean((chosenD * 0.85).coerceAtLeast(6.0))
                                d3Text = fmtClean((chosenD * 0.85).coerceAtLeast(6.0))
                                useSteppedSections = true
                                activeToolTitle = "Şaft (Kademeli Mil) Tasarımı"
                                activeView = ShaftScreenView.CALCULATOR
                                activeCalcTab = 0
                            },
                            onSelectDiameterForKeyway = { chosenD ->
                                keywayShaftDiameterText = fmtClean(chosenD)
                                activeView = ShaftScreenView.KEYWAY
                            }
                        )
                    }
                }
            }
        }
    }

    if (showMaterialDialog) {
        ShaftMaterialPickerDialog(
            selectedMaterialId = selectedMaterial.id,
            onSelectMaterial = { mat ->
                selectedMaterial = mat
                useCustomAllowableStress = false
                isSaved = false
            },
            onDismiss = { showMaterialDialog = false }
        )
    }
}

// =========================================================================
// SCREEN 1: MİL VE ŞAFT ANA EKRANI (HUB)
// =========================================================================

@Composable
private fun ShaftHubContent(
    onOpenCalculation: () -> Unit,
    onOpenStandards: () -> Unit,
    onOpenMaterials: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSteppedDesign: () -> Unit,
    onOpenTorsion: () -> Unit,
    onOpenBending: () -> Unit,
    onOpenCombined: () -> Unit,
    onOpenCriticalSpeed: () -> Unit,
    onOpenKeyway: () -> Unit,
    onOpenPdfReportTab: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Hero Banner Card (Neon orange glowing metallic frame matching reference)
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
                            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                    .border(
                        BorderStroke(
                            1.6.dp,
                            Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8C00), Color(0xFFFF6D00), Color(0xFFFFB74D)))
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Shaft3DMetallicIllustration(modifier = Modifier.size(width = 92.dp, height = 68.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mil ve Şaft Hesaplama",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Çap, mukavemet, burulma, eğilme ve kombine yük hesaplamaları",
                            color = Color(0xFFD4D8DF),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 5 Quick Tabs: [Hesaplama] [Standartlar (ISO/DIN/TS)] [Malzemeler] [Katalog] [Rehber]
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ShaftQuickTabPill(
                    icon = Icons.Default.Calculate,
                    title = "Hesaplama",
                    isActive = true,
                    onClick = onOpenCalculation,
                    modifier = Modifier.weight(1f),
                    testTag = "shaft_hub_tab_calc"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Public,
                    title = "Standartlar\n(ISO/DIN/TS)",
                    isActive = false,
                    onClick = onOpenStandards,
                    modifier = Modifier.weight(1.22f),
                    testTag = "shaft_hub_tab_standards"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Layers,
                    title = "Malzemeler",
                    isActive = false,
                    onClick = onOpenMaterials,
                    modifier = Modifier.weight(1.02f),
                    testTag = "shaft_hub_tab_materials"
                )
                ShaftQuickTabPill(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "Katalog",
                    isActive = false,
                    onClick = onOpenCatalog,
                    modifier = Modifier.weight(0.92f),
                    testTag = "shaft_hub_tab_catalog"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Build,
                    title = "Rehber",
                    isActive = false,
                    highlightOrangeBorder = true,
                    onClick = onOpenGuide,
                    modifier = Modifier.weight(0.90f),
                    testTag = "shaft_hub_tab_guide"
                )
            }
        }

        // 9 Functional Menu Rows (exact reference order, artwork icons, titles & subtitles)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftPinMenuArtwork(modifier = Modifier.size(width = 46.dp, height = 34.dp))
                    },
                    title = "Mil Çapı Hesaplama",
                    subtitle = "Taşıma gücü ve emniyetli çap hesabı",
                    testTag = "menu_shaft_diameter",
                    onClick = onOpenCalculation
                )
                ShaftMenuRowCard(
                    iconContent = {
                        Shaft3DMetallicIllustration(modifier = Modifier.size(width = 46.dp, height = 34.dp), tiltDegrees = -22f)
                    },
                    title = "Şaft (Kademeli Mil) Tasarımı",
                    subtitle = "Kademeli çap ve geçiş radüsleri",
                    testTag = "menu_shaft_stepped",
                    onClick = onOpenSteppedDesign
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftTorsionArrowGlyph(modifier = Modifier.size(34.dp))
                    },
                    title = "Burulma (Tork) Hesaplama",
                    subtitle = "Tork, burulma gerilmesi ve açı hesabı",
                    testTag = "menu_shaft_torsion",
                    onClick = onOpenTorsion
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftBendingBeamGlyph(modifier = Modifier.size(width = 42.dp, height = 32.dp))
                    },
                    title = "Eğilme Hesaplama",
                    subtitle = "Eğilme momenti ve normal gerilme",
                    testTag = "menu_shaft_bending",
                    onClick = onOpenBending
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftCombinedGearGlyph(modifier = Modifier.size(34.dp))
                    },
                    title = "Kombine Yük Hesaplama",
                    subtitle = "Eğilme + burulma birlikte değerlendirme",
                    testTag = "menu_shaft_combined",
                    onClick = onOpenCombined
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftVibrationWaveGlyph(modifier = Modifier.size(width = 42.dp, height = 30.dp))
                    },
                    title = "Kritik Devir Kontrolü",
                    subtitle = "Titreşim ve kritik devir analizi",
                    testTag = "menu_shaft_critical_speed",
                    onClick = onOpenCriticalSpeed
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftSteelIngotsArtwork(modifier = Modifier.size(width = 44.dp, height = 34.dp))
                    },
                    title = "Malzeme Seçimi",
                    subtitle = "Mil/şaft için uygun malzeme seçimi",
                    testTag = "menu_shaft_material",
                    onClick = onOpenMaterials
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftParallelKeyArtwork(modifier = Modifier.size(width = 44.dp, height = 32.dp))
                    },
                    title = "Kama ve Mil Bağlantısı",
                    subtitle = "Kama ölçüleri, kanal ve uygunluk hesabı",
                    testTag = "menu_shaft_keyway",
                    onClick = onOpenKeyway
                )
                ShaftMenuRowCard(
                    iconContent = {
                        ShaftPdfDocumentGlyph(modifier = Modifier.size(width = 36.dp, height = 34.dp))
                    },
                    title = "Tasarım Raporu (PDF)",
                    subtitle = "Hesap sonuçları, çizimler ve teknik rapor",
                    testTag = "menu_shaft_pdf_report",
                    onClick = onOpenPdfReportTab
                )
            }
        }

        item { Spacer(modifier = Modifier.height(22.dp)) }
    }
}

// =========================================================================
// SCREEN 2 & 3: GİRİŞ PARAMETRELERİ, SONUÇLAR, ÇİZİM, RAPOR
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShaftCalculatorWorkflow(
    toolTitle: String,
    activeTab: Int,
    onTabChange: (Int) -> Unit,
    powerKwText: String,
    onPowerChange: (String) -> Unit,
    rpmText: String,
    onRpmChange: (String) -> Unit,
    torqueText: String,
    autoTorqueFromPower: Boolean,
    onToggleAutoTorque: () -> Unit,
    onTorqueChange: (String) -> Unit,
    bendingMomentText: String,
    onBendingChange: (String) -> Unit,
    axialForceText: String,
    onAxialChange: (String) -> Unit,
    safetyFactorText: String,
    onSafetyChange: (String) -> Unit,
    selectedMaterial: EngineeringMaterial,
    onOpenMaterialPicker: () -> Unit,
    allowableStressText: String,
    useCustomAllowable: Boolean,
    onAllowableChange: (String) -> Unit,
    onResetAllowableToMaterial: () -> Unit,
    loadingMode: ShaftLoadingMode,
    onLoadingModeChange: (ShaftLoadingMode) -> Unit,
    useSteppedSections: Boolean,
    onSteppedToggle: (Boolean) -> Unit,
    focusCriticalSpeed: Boolean,
    d1Text: String, onD1Change: (String) -> Unit,
    l1Text: String, onL1Change: (String) -> Unit,
    d2Text: String, onD2Change: (String) -> Unit,
    l2Text: String, onL2Change: (String) -> Unit,
    d3Text: String, onD3Change: (String) -> Unit,
    l3Text: String, onL3Change: (String) -> Unit,
    filletRadiusText: String, onFilletChange: (String) -> Unit,
    addedRotorMassText: String, onRotorMassChange: (String) -> Unit,
    steppedGeometry: SteppedShaftGeometry,
    result: ShaftCalculationResult,
    validation: ShaftInputValidation,
    showValidationErrors: Boolean,
    isFavorited: Boolean,
    onCalculateClick: () -> Unit,
    onSaveFavorite: () -> Unit,
    onShare: () -> Unit,
    onGeneratePdf: () -> Unit,
    onGoToKeyway: () -> Unit
) {
    var expandInputs by remember { mutableStateOf(true) }
    var expandLoading by remember { mutableStateOf(true) }
    var expandGeometry by remember(useSteppedSections, focusCriticalSpeed) { mutableStateOf(true) }
    var expandDetails by remember { mutableStateOf(true) }

    val heroSubtitle = remember(toolTitle) {
        when (toolTitle) {
            "Mil Çapı Hesaplama" -> "Taşıma gücü, burulma, eğilme ve emniyetli çap hesabı"
            "Şaft (Kademeli Mil) Tasarımı" -> "Kademeli çap, omuz geçişleri ve kritik devir kontrolü"
            "Burulma (Tork) Hesaplama" -> "Tork, kayma gerilmesi ve burulma açısı hesabı"
            "Eğilme Hesaplama" -> "Eğilme momenti ve normal gerilme hesabı"
            "Kombine Yük Hesaplama" -> "Von Mises eşdeğer gerilme ve kombine yük hesabı"
            "Kritik Devir Kontrolü" -> "Rayleigh doğal frekans ve rezonans emniyeti"
            else -> "Taşıma gücü, burulma, eğilme ve emniyetli çap hesabı"
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTab) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-header Hero Banner (Glowing Neon-Orange Frame matching reference P4.2)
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
                            cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8C00), Color(0xFFFF6D00), Color(0xFFFFB74D)))
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Shaft3DMetallicIllustration(modifier = Modifier.size(width = 86.dp, height = 52.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (activeTab == 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Hesaplama Sonuçları",
                                    color = Color.White,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("text_results_hero_title")
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "$toolTitle – ${result.loadingMode.labelTr}",
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = toolTitle,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = heroSubtitle,
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4 Navigation Tabs: [Giriş Verileri] [Sonuçlar] [Çizim] [Rapor]
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShaftQuickTabPill(
                    icon = Icons.Default.Calculate,
                    title = "Giriş Verileri",
                    isActive = activeTab == 0,
                    onClick = { onTabChange(0) },
                    modifier = Modifier.weight(1f),
                    testTag = "shaft_tab_inputs"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.Assessment,
                    title = "Sonuçlar",
                    isActive = activeTab == 1,
                    onClick = { onTabChange(1) },
                    modifier = Modifier.weight(1f),
                    testTag = "shaft_tab_results"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.ViewInAr,
                    title = "Çizim",
                    isActive = activeTab == 2,
                    onClick = { onTabChange(2) },
                    modifier = Modifier.weight(1f),
                    testTag = "shaft_tab_drawing"
                )
                ShaftQuickTabPill(
                    icon = Icons.Default.PictureAsPdf,
                    title = "Rapor",
                    isActive = activeTab == 3,
                    onClick = { onTabChange(3) },
                    modifier = Modifier.weight(1f),
                    testTag = "shaft_tab_report"
                )
            }
        }

        when (activeTab) {
            // ==============================================================
            // TAB 0: GİRİŞ VERİLERİ (Screen 2 of Reference)
            // ==============================================================
            0 -> {
                // Card 1: Yük ve Çalışma Parametreleri
                item {
                    KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandInputs = !expandInputs }
                                    .testTag("btn_toggle_inputs_section"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yük ve Çalışma Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Icon(
                                    imageVector = if (expandInputs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandInputs) "Daralt" else "Genişlet",
                                    tint = KaplanOrangePrimary
                                )
                            }

                            AnimatedVisibility(visible = expandInputs) {
                                val torqueDisabledByMode = loadingMode == ShaftLoadingMode.BENDING_ONLY
                                val bendingDisabledByMode = loadingMode == ShaftLoadingMode.TORSION_ONLY
                                val verifiedRe = selectedMaterial.verifiedYieldStrengthOrNull()
                                val verifiedRm = selectedMaterial.verifiedTensileStrengthOrNull()
                                val verifiedE = selectedMaterial.verifiedElasticModulusOrNull()

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ShaftCleanInputRow(
                                        label = "Aktarılan Güç (P)",
                                        value = powerKwText,
                                        unit = "kW",
                                        onValueChange = onPowerChange,
                                        isError = showValidationErrors && validation.powerError,
                                        dimmed = torqueDisabledByMode,
                                        subCaption = if (torqueDisabledByMode) "Sadece eğilme modunda tork hesaba katılmaz" else null,
                                        testTag = "input_shaft_power_kw"
                                    )
                                    ShaftCleanInputRow(
                                        label = "Devir (n)",
                                        value = rpmText,
                                        unit = "rpm",
                                        onValueChange = onRpmChange,
                                        isError = showValidationErrors && validation.rpmError,
                                        testTag = "input_shaft_rpm"
                                    )
                                    ShaftCleanInputRow(
                                        label = "Tork (T)",
                                        value = torqueText,
                                        unit = "N·m",
                                        onValueChange = onTorqueChange,
                                        readOnly = false,
                                        isError = showValidationErrors && validation.torqueError,
                                        dimmed = torqueDisabledByMode,
                                        valueColor = when {
                                            showValidationErrors && validation.torqueError -> KaplanErrorRed
                                            autoTorqueFromPower -> KaplanSuccessGreen
                                            else -> Color.White
                                        },
                                        subCaption = when {
                                            torqueDisabledByMode -> "Sadece eğilme modunda etkisiz (T = 0)"
                                            autoTorqueFromPower -> "Otomatik: T = 9550 × P / n"
                                            else -> "Manuel giriş (Otomatik için sağ butona dokunun)"
                                        },
                                        testTag = "input_shaft_torque_nm",
                                        trailingAction = {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (autoTorqueFromPower) {
                                                            Brush.verticalGradient(listOf(Color(0xFFFFB703), Color(0xFFE65100)))
                                                        } else {
                                                            Brush.verticalGradient(listOf(Color(0xFF23262E), Color(0xFF14161B)))
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (autoTorqueFromPower) Color(0xFFFFE082) else KaplanOrangePrimary.copy(alpha = 0.7f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { onToggleAutoTorque() }
                                                    .testTag("btn_shaft_auto_torque"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Calculate,
                                                    contentDescription = if (autoTorqueFromPower) "Otomatik tork aktif (Manuel moda geç)" else "T = 9550 × P / n otomatik hesapla",
                                                    tint = if (autoTorqueFromPower) Color(0xFF060709) else KaplanOrangePrimary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    )
                                    ShaftCleanInputRow(
                                        label = "Eğilme Momenti (M)",
                                        value = bendingMomentText,
                                        unit = "N·m",
                                        onValueChange = onBendingChange,
                                        isError = showValidationErrors && validation.bendingError,
                                        dimmed = bendingDisabledByMode,
                                        subCaption = if (bendingDisabledByMode) "Sadece burulma modunda etkisiz (M = 0)" else null,
                                        testTag = "input_shaft_bending_nm"
                                    )
                                    ShaftCleanInputRow(
                                        label = "Eksenel Kuvvet (Fa)",
                                        value = axialForceText,
                                        unit = "N",
                                        onValueChange = onAxialChange,
                                        isError = showValidationErrors && validation.axialError,
                                        testTag = "input_shaft_axial_n"
                                    )
                                    ShaftCleanInputRow(
                                        label = "Emniyet Katsayısı (S)",
                                        value = safetyFactorText,
                                        unit = "",
                                        onValueChange = onSafetyChange,
                                        isError = showValidationErrors && validation.safetyError,
                                        testTag = "input_shaft_safety"
                                    )

                                    // Material selector row backed by MaterialRepository verified database
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0E1014))
                                            .border(
                                                width = if (showValidationErrors && validation.materialError) 1.3.dp else 0.8.dp,
                                                color = if (showValidationErrors && validation.materialError) KaplanErrorRed else Color(0xFF2D3139),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { onOpenMaterialPicker() }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("btn_shaft_material_picker"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Malzeme", color = Color(0xFFE5E7EB), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Color(0xFF07080A))
                                                    .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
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
                                        }
                                        Text(
                                            text = if (verifiedRe != null) {
                                                "Doğrulanmış: Re=${verifiedRe.toInt()} MPa" +
                                                    (verifiedRm?.let { " • Rm=${it.toInt()} MPa" } ?: "") +
                                                    (verifiedE?.let { " • E=${it.toInt()} GPa" } ?: "")
                                            } else {
                                                "Uyarı: Akma dayanımı (Re) doğrulanmamış"
                                            },
                                            color = if (verifiedRe != null) Color(0xFFA1A7B3) else KaplanWarningAmber,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    ShaftCleanInputRow(
                                        label = if (useCustomAllowable) "İzin Verilen Gerilme (Özel)" else "İzin Verilen Gerilme (σ_em)",
                                        value = allowableStressText,
                                        unit = "MPa",
                                        onValueChange = onAllowableChange,
                                        isError = showValidationErrors && validation.allowableError,
                                        valueColor = if (useCustomAllowable) Color.White else KaplanSuccessGreen,
                                        subCaption = if (!useCustomAllowable && verifiedRe != null) "Malzeme Re / S = ${verifiedRe.toInt()} / ${fmt2(result.targetSafetyFactor)}" else null,
                                        testTag = "input_shaft_allowable_mpa",
                                        trailingAction = if (useCustomAllowable) {
                                            {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF23262E))
                                                        .clickable { onResetAllowableToMaterial() }
                                                        .padding(horizontal = 7.dp, vertical = 5.dp)
                                                ) {
                                                    Text("Oto", color = KaplanOrangePrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        } else null
                                    )
                                    Text(
                                        text = "Von Mises kayma sınırı: τ_em = σ_em / √3 = ${fmt2(result.allowableShearStressMpa)} MPa",
                                        color = Color(0xFFA1A7B3),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Yükleme Durumu
                item {
                    KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandLoading = !expandLoading }
                                    .testTag("btn_toggle_loading_section"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yükleme Durumu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Icon(
                                    imageVector = if (expandLoading) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandLoading) "Daralt" else "Genişlet",
                                    tint = KaplanOrangePrimary
                                )
                            }
                            AnimatedVisibility(visible = expandLoading) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ShaftLoadingModeSelectorRow(
                                        selectedMode = loadingMode,
                                        onModeSelected = onLoadingModeChange
                                    )
                                    val formulaHint = when (loadingMode) {
                                        ShaftLoadingMode.TORSION_ONLY ->
                                            "Aktif formül: τ = 16·T / (π·d³) ≤ τ_em  •  Eğilme (M) devre dışı"
                                        ShaftLoadingMode.BENDING_ONLY ->
                                            "Aktif formül: σ = 32·M / (π·d³) + Fa/A ≤ σ_em  •  Tork (T) devre dışı"
                                        ShaftLoadingMode.COMBINED_BENDING_TORSION ->
                                            "Aktif formül: σ_eq = √((σ_b + σ_a)² + 3·τ²) ≤ σ_em"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0D0E12))
                                            .border(0.8.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = formulaHint,
                                            color = KaplanOrangePrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("text_shaft_active_formula")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 3: Mil Geometrisi (Kademeli Mil — Collapsible & Live CAD Drawing)
                item {
                    KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandGeometry = !expandGeometry }
                                    .testTag("btn_toggle_geometry_section"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Straighten, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = if (focusCriticalSpeed) "Mil Geometrisi & Kritik Devir" else "Mil Geometrisi (Kademeli Mil)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                        Text(
                                            text = "d1/d2/d3 çapları • L1/L2/L3 uzunlukları",
                                            color = Color(0xFFA1A7B3),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = useSteppedSections,
                                        onCheckedChange = onSteppedToggle,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF060709),
                                            checkedTrackColor = KaplanOrangePrimary
                                        ),
                                        modifier = Modifier.testTag("switch_stepped_shaft")
                                    )
                                    Icon(
                                        imageVector = if (expandGeometry) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (expandGeometry) "Daralt" else "Genişlet",
                                        tint = KaplanOrangePrimary
                                    )
                                }
                            }

                            AnimatedVisibility(visible = expandGeometry) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val sideBySide = maxWidth >= 340.dp
                                        if (sideBySide) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ShaftDynamicSteppedDiagram(
                                                    geometry = steppedGeometry,
                                                    loadingMode = loadingMode,
                                                    torqueNm = result.effectiveTorqueNm,
                                                    bendingMomentNm = result.effectiveBendingMomentNm,
                                                    axialForceN = result.axialForceN,
                                                    recommendedDiameterMm = result.recommendedStandardDiameterMm,
                                                    useSteppedSections = useSteppedSections,
                                                    modifier = Modifier
                                                        .weight(1.04f)
                                                        .height(138.dp)
                                                )
                                                Row(
                                                    modifier = Modifier.weight(1.06f),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        ShaftCompactDimensionInput("d1", d1Text, "mm", onD1Change, "input_shaft_d1", showValidationErrors && validation.d1Error)
                                                        ShaftCompactDimensionInput("d2", d2Text, "mm", onD2Change, "input_shaft_d2", showValidationErrors && validation.d2Error)
                                                        ShaftCompactDimensionInput("d3", d3Text, "mm", onD3Change, "input_shaft_d3", showValidationErrors && validation.d3Error)
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        ShaftCompactDimensionInput("L1", l1Text, "mm", onL1Change, "input_shaft_l1", showValidationErrors && validation.l1Error)
                                                        ShaftCompactDimensionInput("L2", l2Text, "mm", onL2Change, "input_shaft_l2", showValidationErrors && validation.l2Error)
                                                        ShaftCompactDimensionInput("L3", l3Text, "mm", onL3Change, "input_shaft_l3", showValidationErrors && validation.l3Error)
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                ShaftDynamicSteppedDiagram(
                                                    geometry = steppedGeometry,
                                                    loadingMode = loadingMode,
                                                    torqueNm = result.effectiveTorqueNm,
                                                    bendingMomentNm = result.effectiveBendingMomentNm,
                                                    axialForceN = result.axialForceN,
                                                    recommendedDiameterMm = result.recommendedStandardDiameterMm,
                                                    useSteppedSections = useSteppedSections,
                                                    modifier = Modifier.height(128.dp)
                                                )
                                                ResponsiveTwoColumnPair(
                                                    first = { m -> Box(modifier = m) { ShaftCompactDimensionInput("d1", d1Text, "mm", onD1Change, "input_shaft_d1", showValidationErrors && validation.d1Error) } },
                                                    second = { m -> Box(modifier = m) { ShaftCompactDimensionInput("L1", l1Text, "mm", onL1Change, "input_shaft_l1", showValidationErrors && validation.l1Error) } }
                                                )
                                                ResponsiveTwoColumnPair(
                                                    first = { m -> Box(modifier = m) { ShaftCompactDimensionInput("d2", d2Text, "mm", onD2Change, "input_shaft_d2", showValidationErrors && validation.d2Error) } },
                                                    second = { m -> Box(modifier = m) { ShaftCompactDimensionInput("L2", l2Text, "mm", onL2Change, "input_shaft_l2", showValidationErrors && validation.l2Error) } }
                                                )
                                                ResponsiveTwoColumnPair(
                                                    first = { m -> Box(modifier = m) { ShaftCompactDimensionInput("d3", d3Text, "mm", onD3Change, "input_shaft_d3", showValidationErrors && validation.d3Error) } },
                                                    second = { m -> Box(modifier = m) { ShaftCompactDimensionInput("L3", l3Text, "mm", onL3Change, "input_shaft_l3", showValidationErrors && validation.l3Error) } }
                                                )
                                            }
                                        }
                                    }

                                    ResponsiveTwoColumnPair(
                                        first = { m ->
                                            Box(modifier = m) {
                                                ShaftCleanInputRow(
                                                    label = "Geçiş Radüsü (r)",
                                                    value = filletRadiusText,
                                                    unit = "mm",
                                                    onValueChange = onFilletChange,
                                                    isError = showValidationErrors && validation.filletError,
                                                    testTag = "input_shaft_fillet_r"
                                                )
                                            }
                                        },
                                        second = { m ->
                                            Box(modifier = m) {
                                                ShaftCleanInputRow(
                                                    label = "Rotor Kütlesi",
                                                    value = addedRotorMassText,
                                                    unit = "kg",
                                                    onValueChange = onRotorMassChange,
                                                    isError = showValidationErrors && validation.rotorMassError,
                                                    testTag = "input_shaft_rotor_mass"
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Validation Error Card (shown when inputs fail verification)
                if (showValidationErrors && validation.errors.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2D0A0A))
                                .border(1.3.dp, KaplanErrorRed, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                                .testTag("card_shaft_validation_error")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hesaplama Öncesi Giriş Doğrulama Hatası",
                                        color = KaplanErrorRed,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                validation.errors.forEach { errMsg ->
                                    Text(
                                        text = "• $errMsg",
                                        color = Color(0xFFFECACA),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Glowing Neon-Orange Calculate Button
                item {
                    KaplanOrangeActionButton(
                        text = "Hesapla",
                        icon = Icons.Default.Calculate,
                        onClick = onCalculateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_shaft_calculate")
                    )
                }
            }

            // ==============================================================
            // TAB 1: HESAPLAMA SONUÇLARI (P4.3 Reference Screen)
            // ==============================================================
            1 -> {
                // Card 1: Hesaplama Sonuçları + Cross Section + 3D Artwork (Glowing Neon Orange Frame)
                item {
                    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
                    val critColor = if (result.criticalSpeed.isResonanceSafe) KaplanSuccessGreen else KaplanWarningAmber
                    val suitabilityLabel = result.suitabilityText
                    val cardGlowBrush = if (result.isSuitable) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFF9800).copy(alpha = 0.30f),
                                Color(0xFFFF6D00).copy(alpha = 0.14f),
                                Color(0xFFFF9800).copy(alpha = 0.30f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                KaplanErrorRed.copy(alpha = 0.30f),
                                KaplanErrorRed.copy(alpha = 0.14f),
                                KaplanErrorRed.copy(alpha = 0.30f)
                            )
                        )
                    }
                    val cardBorderBrush = if (result.isSuitable) {
                        Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFFF8C00), Color(0xFFFF6D00), Color(0xFFFFB74D)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFFCA5A5), KaplanErrorRed, Color(0xFFDC2626)))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawRoundRect(
                                    brush = cardGlowBrush,
                                    cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                                    style = Stroke(width = 6.dp.toPx())
                                )
                            }
                            .clip(RoundedCornerShape(15.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                            .border(1.6.dp, cardBorderBrush, RoundedCornerShape(15.dp))
                            .testTag("card_shaft_results")
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ShaftTargetCrosshairGlyph(
                                    modifier = Modifier.size(19.dp),
                                    color = if (result.isSuitable) KaplanOrangePrimary else KaplanErrorRed
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "Hesaplama Sonuçları",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left framed dark metric table with hairline dividers
                                Column(
                                    modifier = Modifier
                                        .weight(1.36f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF07080A).copy(alpha = 0.85f))
                                        .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    ShaftResultMetricRow(
                                        label = "Gerekli Mil Çapı (dmin)",
                                        value = "${fmt2(result.requiredMinDiameterMm)} mm",
                                        valueTestTag = "text_result_d_min"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Önerilen Standart Çap",
                                        value = "${fmt2(result.recommendedStandardDiameterMm)} mm",
                                        valueTestTag = "text_result_d_std"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Burulma Gerilmesi (τ)",
                                        value = "${fmt2(result.torsionStressMpa)} MPa",
                                        valueTestTag = "text_result_tau"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Eğilme Gerilmesi (σ)",
                                        value = "${fmt2(result.bendingStressMpa)} MPa",
                                        valueTestTag = "text_result_sigma"
                                    )
                                    if (result.axialForceN > 0.0) {
                                        HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                        ShaftResultMetricRow(
                                            label = "Eksenel Gerilme (σa)",
                                            value = "${fmt2(result.axialStressMpa)} MPa",
                                            valueTestTag = "text_result_sigma_a"
                                        )
                                    }
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Eşdeğer Gerilme (σeq)",
                                        value = "${fmt2(result.equivalentStressMpa)} MPa",
                                        valueTestTag = "text_result_sigma_eq"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Emniyet Katsayısı (Shesap)",
                                        value = fmt2(result.calculatedSafetyFactor),
                                        valueColor = statusColor,
                                        valueTestTag = "text_result_safety"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow(
                                        label = "Uygunluk Durumu",
                                        value = suitabilityLabel,
                                        valueColor = statusColor,
                                        valueTestTag = "text_result_suitability",
                                        leadingValueIcon = if (result.isSuitable) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        leadingValueIconTint = statusColor
                                    )
                                }

                                // Right graphic column: Hatched cross-section + 3D shaft illustration
                                Column(
                                    modifier = Modifier.weight(0.64f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ShaftHatchedCrossSectionCanvas(
                                        diameterLabel = "d",
                                        useWhiteCenterlines = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(106.dp)
                                            .testTag("canvas_shaft_cross_section")
                                    )
                                    Shaft3DMetallicIllustration(
                                        tiltDegrees = -26f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(76.dp)
                                            .testTag("canvas_shaft_result_3d")
                                    )
                                }
                            }

                            // Show high-priority resonance / critical speed alert inside Card 1 only when needed
                            if (!result.criticalSpeed.isResonanceSafe || focusCriticalSpeed) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0B0C0F))
                                        .border(0.9.dp, critColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Kritik Devir (nk): ${fmt0(result.criticalSpeed.criticalSpeedRpm)} rpm (n/nk = ${fmt2(result.criticalSpeed.speedRatio)}) • ${result.criticalSpeed.statusText}",
                                        color = critColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Stepped Shaft Multi-Section Breakdown (when stepped mode is active)
                if (useSteppedSections) {
                    item {
                        KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Kademeli Mil Bölüm Kontrolleri", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                result.steppedChecks.forEach { sec ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF0E1014))
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${sec.sectionName}: Ø${fmtClean(sec.diameterMm)} × ${sec.lengthMm.toInt()} mm",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "τ=${fmt1(sec.torsionStressMpa)} • σ_b=${fmt1(sec.bendingStressMpa)} • σ_eq=${fmt1(sec.equivalentStressMpa)} MPa",
                                                color = Color(0xFFA1A7B3),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Text(
                                            text = "S=${fmt2(sec.safetyFactor)} ${if (sec.isSafe) "✓" else "✕"}",
                                            color = if (sec.isSafe) KaplanSuccessGreen else KaplanErrorRed,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Hesaplama Detayları (Formüller) — Collapsible + Glowing Orange Neon Frame
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFFF9800).copy(alpha = 0.28f),
                                            Color(0xFFFF6D00).copy(alpha = 0.13f),
                                            Color(0xFFFF9800).copy(alpha = 0.28f)
                                        )
                                    ),
                                    cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                                    style = Stroke(width = 5.5.dp.toPx())
                                )
                            }
                            .clip(RoundedCornerShape(15.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFFF8C00), Color(0xFFFF6D00), Color(0xFFFFB74D))),
                                RoundedCornerShape(15.dp)
                            )
                            .testTag("card_shaft_formulas")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clickable { expandDetails = !expandDetails }
                                    .testTag("btn_toggle_details_section"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Σ", color = KaplanOrangePrimary, fontSize = 19.sp, fontWeight = FontWeight.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Hesaplama Detayları (Formüller)",
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Icon(
                                    imageVector = if (expandDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandDetails) "Formülleri Daralt" else "Formülleri Genişlet",
                                    tint = KaplanOrangePrimary
                                )
                            }

                            AnimatedVisibility(visible = expandDetails) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftStackedFormulaDetailRow(
                                        title = "Tork Hesabı",
                                        prefix = "T = 9550 ·",
                                        numerator = "P",
                                        denominator = "n",
                                        resultText = "T = ${fmt2(result.effectiveTorqueNm)} N·m",
                                        resultTestTag = "text_formula_torque"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftStackedFormulaDetailRow(
                                        title = "Burulma Gerilmesi",
                                        prefix = "τ = 16 ·",
                                        numerator = "T",
                                        denominator = "π · d³",
                                        resultText = "τ = ${fmt2(result.torsionStressMpa)} MPa",
                                        resultTestTag = "text_formula_torsion"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftStackedFormulaDetailRow(
                                        title = "Eğilme Gerilmesi",
                                        prefix = "σ = 32 ·",
                                        numerator = "M",
                                        denominator = "π · d³",
                                        resultText = "σ = ${fmt2(result.bendingStressMpa)} MPa",
                                        resultTestTag = "text_formula_bending"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftStackedFormulaDetailRow(
                                        title = "Eşdeğer Gerilme (von Mises)",
                                        prefix = "",
                                        inlineFormula = "σeq = √(σ² + 3 · τ²)",
                                        resultText = "σeq = ${fmt2(result.equivalentStressMpa)} MPa",
                                        resultTestTag = "text_formula_vonmises"
                                    )
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftStackedFormulaDetailRow(
                                        title = "Emniyet Katsayısı",
                                        prefix = "S =",
                                        numerator = if (useCustomAllowable) "σem · S₀" else "Re",
                                        denominator = "σeq",
                                        resultText = "S = ${fmt2(result.calculatedSafetyFactor)}",
                                        resultColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed,
                                        resultTestTag = "text_formula_safety"
                                    )
                                    if (result.axialForceN > 0.0) {
                                        HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                        ShaftStackedFormulaDetailRow(
                                            title = "Eksenel Gerilme",
                                            prefix = "σa =",
                                            numerator = "Fa",
                                            denominator = "A",
                                            resultText = "σa = ${fmt2(result.axialStressMpa)} MPa"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Critical Speed, Twist Angle & Fillet Summary Strip
                item {
                    val critColor = if (result.criticalSpeed.isResonanceSafe) KaplanSuccessGreen else KaplanWarningAmber
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E1014))
                            .border(0.9.dp, critColor.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                            .testTag("card_shaft_critical_summary")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Kritik Devir (nk): ${fmt0(result.criticalSpeed.criticalSpeedRpm)} rpm (n/nk = ${fmt2(result.criticalSpeed.speedRatio)}) • Burulma Açısı (θ): ${fmt3(result.twistAngleDegPerMeter)} °/m",
                                color = critColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${result.criticalSpeed.statusText} • ${result.filletRadiusRatioNote}",
                                color = Color(0xFFA1A7B3),
                                fontSize = 10.sp,
                                lineHeight = 13.5.sp
                            )
                        }
                    }
                }

                // Card 3: Kullanılan Standartlar ve Malzeme (Carbon Metallic Card — NO ISO 281 misattribution!)
                item {
                    val silverAccent = Color(0xFFD4D8DF)
                    val elasticModMpa = (selectedMaterial.verifiedElasticModulusOrNull() ?: 210.0) * 1000.0
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            KaplanOrangePrimary.copy(alpha = 0.18f),
                                            Color(0xFF525866).copy(alpha = 0.14f),
                                            KaplanOrangePrimary.copy(alpha = 0.18f)
                                        )
                                    ),
                                    cornerRadius = CornerRadius(17.dp.toPx(), 17.dp.toPx()),
                                    style = Stroke(width = 5.dp.toPx())
                                )
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F), Color(0xFF101216))))
                            .border(
                                width = 1.3.dp,
                                brush = Brush.linearGradient(listOf(Color(0xFFD4D8DF), Color(0xFF525866), KaplanOrangePrimary.copy(alpha = 0.72f), Color(0xFFD4D8DF))),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(12.dp)
                            .testTag("card_shaft_standards")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(KaplanOrangePrimary)
                                        .border(1.dp, Color(0xFFFFD54F), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("i", color = Color(0xFF060709), fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Kullanılan Standartlar ve Malzeme",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.95f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Standart:",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "DIN 743, von Mises, DIN 6885-1, ISO 286",
                                        color = Color(0xFFE5E7EB),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "Malzeme: ${selectedMaterial.shaftShortDisplayName()}",
                                        color = KaplanOrangePrimary,
                                        fontSize = 10.8.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(60.dp)
                                        .background(Color(0xFF3C414D).copy(alpha = 0.85f))
                                )

                                Column(
                                    modifier = Modifier.weight(1.15f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "— Akma Dayanımı (Re): ${result.yieldStrengthMpa.toInt()} MPa",
                                        color = silverAccent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "— İzin Verilen Gerilme (σem): ${fmtClean(result.allowableNormalStressMpa)} MPa",
                                        color = silverAccent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Elastisite Modülü (E): ${fmt0(elasticModMpa)} MPa",
                                        color = silverAccent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Link to Keyway with recommended shaft diameter
                item {
                    OutlinedButton(
                        onClick = onGoToKeyway,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_shaft_goto_keyway"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = "Ø${fmtClean(result.recommendedStandardDiameterMm)} mm için DIN 6885 Kama Kontrolüne Geç ›",
                            color = KaplanOrangePrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Bottom 3 Action Buttons Dock: [Favorilere Ekle] [Paylaş] [PDF Rapor]
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF17191F), Color(0xFF0B0C0F))))
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF7D8594).copy(alpha = 0.75f),
                                        Color(0xFF2D3139),
                                        Color(0xFF7D8594).copy(alpha = 0.6f)
                                    )
                                ),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(8.dp)
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isUltraNarrow = maxWidth < 316.dp
                            val orangeMetallicBorder = Brush.linearGradient(
                                listOf(Color(0xFFFFD54F).copy(alpha = 0.85f), KaplanOrangePrimary, Color(0xFFD97706))
                            )
                            if (isUltraNarrow) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onSaveFavorite,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF111317)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_favorite"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(if (isFavorited) 1.5.dp else 1.1.dp, orangeMetallicBorder)
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (isFavorited) "Favoride" else "Favorilere Ekle",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onShare,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF111317)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_share"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.1.dp, orangeMetallicBorder)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Paylaş", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    Button(
                                        onClick = onGeneratePdf,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111317)),
                                        border = BorderStroke(1.1.dp, orangeMetallicBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_pdf")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("PDF Rapor", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onSaveFavorite,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF111317)),
                                        modifier = Modifier
                                            .weight(1.22f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_favorite"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(if (isFavorited) 1.5.dp else 1.1.dp, orangeMetallicBorder)
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isFavorited) "Favoride" else "Favorilere Ekle",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onShare,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF111317)),
                                        modifier = Modifier
                                            .weight(0.84f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_share"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.1.dp, orangeMetallicBorder)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Paylaş", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    Button(
                                        onClick = onGeneratePdf,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111317)),
                                        border = BorderStroke(1.1.dp, orangeMetallicBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(0.98f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_shaft_pdf")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("PDF Rapor", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==============================================================
            // TAB 2: DİNAMİK TEKNİK ÇİZİM (Central Session Synchronized)
            // ==============================================================
            2 -> {
                item {
                    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
                    KaplanMetallicCard(accentColor = KaplanOrangePrimary, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Dinamik Kademeli Mil Teknik Çizimi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = "Girdiğiniz çaplar (d1/d2/d3), boylar (L1/L2/L3) ve yükleme durumu üzerinden anlık üretilir.",
                                color = Color(0xFFA1A7B3),
                                fontSize = 11.5.sp
                            )
                            ShaftDynamicSteppedDiagram(
                                geometry = steppedGeometry,
                                loadingMode = loadingMode,
                                torqueNm = result.effectiveTorqueNm,
                                bendingMomentNm = result.effectiveBendingMomentNm,
                                axialForceN = result.axialForceN,
                                recommendedDiameterMm = result.recommendedStandardDiameterMm,
                                useSteppedSections = useSteppedSections,
                                modifier = Modifier.height(210.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShaftHatchedCrossSectionCanvas(
                                    diameterLabel = "Ø ${fmt2(result.evaluationDiameterMm)} mm",
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(126.dp)
                                        .testTag("canvas_drawing_cross_section")
                                )
                                Column(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Geometrik ve Tasarım Özeti", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "• Çaplar (d1/d2/d3): ${fmtClean(steppedGeometry.d1Mm)} / ${fmtClean(steppedGeometry.d2Mm)} / ${fmtClean(steppedGeometry.d3Mm)} mm",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("text_drawing_diameters")
                                    )
                                    Text(
                                        text = "• Boylar (L1/L2/L3): ${fmtClean(steppedGeometry.l1Mm)} / ${fmtClean(steppedGeometry.l2Mm)} / ${fmtClean(steppedGeometry.l3Mm)} mm (${steppedGeometry.totalLengthMm.toInt()} mm)",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        modifier = Modifier.testTag("text_drawing_lengths")
                                    )
                                    Text(
                                        text = "• Omuz Radüsü (r): ${fmt1(steppedGeometry.filletRadiusMm)} mm • Sehim: ${fmt3(result.criticalSpeed.maxStaticDeflectionMm)} mm",
                                        color = Color(0xFFD4D8DF),
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "• Gerekli / Std. Çap: ${fmt2(result.requiredMinDiameterMm)} mm / ${fmt2(result.recommendedStandardDiameterMm)} mm",
                                        color = Color(0xFFD4D8DF),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("text_drawing_diameter_summary")
                                    )
                                    Text(
                                        text = "• ${result.loadingMode.labelTr} • ${result.materialName}",
                                        color = Color(0xFFE5E7EB),
                                        fontSize = 10.5.sp,
                                        modifier = Modifier.testTag("text_drawing_context")
                                    )
                                    Text(
                                        text = "• Shesap: ${fmt2(result.calculatedSafetyFactor)} (Hedef ${fmt2(result.targetSafetyFactor)}) • ${result.suitabilityText}",
                                        color = statusColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.testTag("text_drawing_suitability")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==============================================================
            // TAB 3: TASARIM RAPORU (PDF & ÖZET — Central Session Synchronized)
            // ==============================================================
            else -> {
                item {
                    val statusColor = if (result.isSuitable) KaplanSuccessGreen else KaplanErrorRed
                    KaplanMetallicCard(
                        accentColor = if (result.isSuitable) KaplanOrangePrimary else KaplanErrorRed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_report_summary")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Mühendislik Tasarım Raporu Özeti", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        text = "$toolTitle • ${result.loadingMode.labelTr}",
                                        color = Color(0xFFD4D8DF),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("text_report_loading_mode")
                                    )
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
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.testTag("text_report_suitability")
                                    )
                                }
                            }

                            // 1. Giriş Parametreleri, Malzeme & Geometri
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                                    .testTag("card_report_inputs"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("1. GİRİŞ PARAMETRELERİ, MALZEME VE GEOMETRİ", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "• Güç / Devir: ${fmt2(result.powerKw)} kW @ ${result.rpm.toInt()} rpm",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "• Aktif Yükler: T = ${fmt2(result.effectiveTorqueNm)} N·m • M = ${fmt2(result.effectiveBendingMomentNm)} N·m • Fa = ${fmt0(result.axialForceN)} N",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = "• Malzeme: ${result.materialName} (${result.materialNorm}) • Re = ${result.yieldStrengthMpa.toInt()} MPa",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.testTag("text_report_material")
                                )
                                Text(
                                    text = "• Hedef Emniyet (S): ${fmt2(result.targetSafetyFactor)} • İzin Verilen Gerilme (σem): ${fmt2(result.allowableNormalStressMpa)} MPa",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.testTag("text_report_target_safety")
                                )
                                Text(
                                    text = "• Geometri: d1=${fmtClean(steppedGeometry.d1Mm)}, d2=${fmtClean(steppedGeometry.d2Mm)}, d3=${fmtClean(steppedGeometry.d3Mm)} mm | L1=${fmtClean(steppedGeometry.l1Mm)}, L2=${fmtClean(steppedGeometry.l2Mm)}, L3=${fmtClean(steppedGeometry.l3Mm)} mm | r=${fmt1(steppedGeometry.filletRadiusMm)} mm",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 11.sp,
                                    modifier = Modifier.testTag("text_report_geometry")
                                )
                            }

                            // 2. Hesaplama Sonuçları (Identical to Tab 1 & PDF)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(0.9.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("card_report_results")
                            ) {
                                Text("2. MERKEZİ HESAPLAMA SONUÇLARI", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(modifier = Modifier.height(3.dp))
                                ShaftResultMetricRow("Gerekli Mil Çapı (dmin)", "${fmt2(result.requiredMinDiameterMm)} mm", valueTestTag = "text_report_d_min")
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow("Önerilen Standart Çap", "${fmt2(result.recommendedStandardDiameterMm)} mm", valueTestTag = "text_report_d_std")
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow("Burulma Gerilmesi (τ)", "${fmt2(result.torsionStressMpa)} MPa", valueTestTag = "text_report_tau")
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow("Eğilme Gerilmesi (σ)", "${fmt2(result.bendingStressMpa)} MPa", valueTestTag = "text_report_sigma")
                                if (result.axialForceN > 0.0) {
                                    HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                    ShaftResultMetricRow("Eksenel Gerilme (σa)", "${fmt2(result.axialStressMpa)} MPa", valueTestTag = "text_report_sigma_a")
                                }
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow("Eşdeğer Gerilme (σeq)", "${fmt2(result.equivalentStressMpa)} MPa", valueTestTag = "text_report_sigma_eq")
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow(
                                    label = "Emniyet Katsayısı (Shesap)",
                                    value = fmt2(result.calculatedSafetyFactor),
                                    valueColor = statusColor,
                                    valueTestTag = "text_report_safety"
                                )
                                HorizontalDivider(color = Color(0xFF22252C), thickness = 0.7.dp)
                                ShaftResultMetricRow(
                                    label = "Uygunluk Durumu",
                                    value = result.suitabilityText,
                                    valueColor = statusColor,
                                    valueTestTag = "text_report_suitability_value"
                                )
                            }

                            // 3. Mühendislik Adımları & Kritik Devir
                            Text(result.formulaSteps, color = Color(0xFFE5E7EB), fontSize = 11.sp, lineHeight = 16.sp)
                            HorizontalDivider(color = Color(0xFF2D3139))
                            Text("Kritik Devir & Geometri Notları:", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("• ${result.criticalSpeed.statusText} (n_k = ${fmt0(result.criticalSpeed.criticalSpeedRpm)} rpm)", color = Color.White, fontSize = 11.5.sp)
                            Text("• ${result.filletRadiusRatioNote}", color = Color(0xFFA1A7B3), fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            KaplanOrangeActionButton(
                                text = "PDF Tasarım Raporu Oluştur ve Paylaş",
                                icon = Icons.Default.PictureAsPdf,
                                onClick = onGeneratePdf,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_shaft_report_tab_pdf")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSaveFavorite,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("btn_shaft_report_save"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, KaplanOrangePrimary)
                                ) {
                                    Text(if (isFavorited) "Favorilerde Kayıtlı" else "Kaydet & Favorile", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onGoToKeyway,
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFD4D8DF))
                                ) {
                                    Text("Kama Hesabına Git", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

internal data class ShaftPdfReportPayload(
    val calculationTitle: String,
    val category: String,
    val inputs: List<Pair<String, String>>,
    val formulas: List<String>,
    val steps: List<String>,
    val results: List<Pair<String, String>>,
    val technicalNotes: String
)

internal fun buildShaftPdfReportPayload(
    result: ShaftCalculationResult,
    steppedGeometry: SteppedShaftGeometry,
    useSteppedSections: Boolean,
    autoTorqueFromPower: Boolean = true
): ShaftPdfReportPayload {
    val torqueFormula = when {
        result.loadingMode == ShaftLoadingMode.BENDING_ONLY -> "T = 0 N·m (Sadece Eğilme Modu)"
        autoTorqueFromPower -> "T = 9550 · P / n"
        else -> "Manuel T = ${fmt2(result.effectiveTorqueNm)} N·m"
    }
    return ShaftPdfReportPayload(
        calculationTitle = "Mil ve Şaft Tasarım Raporu (Ø${fmtClean(result.recommendedStandardDiameterMm)} mm)",
        category = "Makine ve Mekanik Sistemler",
        inputs = listOf(
            Pair("Yükleme Durumu", result.loadingMode.labelTr),
            Pair("Aktarılan Güç / Devir", "${fmt2(result.powerKw)} kW @ ${result.rpm.toInt()} rpm"),
            Pair("Tork (T) / Eğilme (M)", "${fmt2(result.effectiveTorqueNm)} N·m / ${fmt2(result.effectiveBendingMomentNm)} N·m"),
            Pair("Eksenel Kuvvet (Fa)", "${fmt0(result.axialForceN)} N"),
            Pair("Malzeme", "${result.materialName} (${result.materialNorm})"),
            Pair("Hedef Emniyet (S) / σ_em", "${fmt2(result.targetSafetyFactor)} / ${fmt2(result.allowableNormalStressMpa)} MPa"),
            Pair(
                "Kademeli Geometri",
                "d1=${fmtClean(steppedGeometry.d1Mm)}, d2=${fmtClean(steppedGeometry.d2Mm)}, d3=${fmtClean(steppedGeometry.d3Mm)} mm | L1=${fmtClean(steppedGeometry.l1Mm)}, L2=${fmtClean(steppedGeometry.l2Mm)}, L3=${fmtClean(steppedGeometry.l3Mm)} mm | r=${fmt1(steppedGeometry.filletRadiusMm)} mm"
            ),
            Pair(
                "Değerlendirme Çapı",
                "${fmt2(result.evaluationDiameterMm)} mm (${if (useSteppedSections) "Kademeli Min." else "Önerilen Std."})"
            )
        ),
        formulas = listOf(
            torqueFormula,
            "τ = 16·T / (π·d³)",
            "σ = 32·M / (π·d³) + Fa / A",
            "σ_eq = √(σ² + 3·τ²) (von Mises)",
            "n_k = (30/π) · √(g·Σm·y / Σm·y²) (Rayleigh)"
        ),
        steps = result.formulaSteps.lines().filter { it.isNotBlank() } + listOf(result.filletRadiusRatioNote),
        results = listOf(
            Pair("Gerekli Min. Mil Çapı (d_min)", "${fmt2(result.requiredMinDiameterMm)} mm"),
            Pair("Önerilen Standart Çap", "${fmt2(result.recommendedStandardDiameterMm)} mm"),
            Pair("Burulma Gerilmesi (τ)", "${fmt2(result.torsionStressMpa)} MPa"),
            Pair("Eğilme Gerilmesi (σ_b)", "${fmt2(result.bendingStressMpa)} MPa"),
            Pair("Eksenel Gerilme (σ_a)", "${fmt2(result.axialStressMpa)} MPa"),
            Pair("Von Mises Eşdeğer Gerilme (σ_eq)", "${fmt2(result.equivalentStressMpa)} MPa"),
            Pair("Emniyet Katsayısı (S_hesap)", fmt2(result.calculatedSafetyFactor)),
            Pair("Burulma Açısı (θ)", "${fmt3(result.twistAngleDegPerMeter)} °/m"),
            Pair("Kritik Devir (Rayleigh n_k)", "${fmt0(result.criticalSpeed.criticalSpeedRpm)} rpm"),
            Pair("Uygunluk Değerlendirmesi", result.suitabilityText)
        ),
        technicalNotes = "Standartlar: DIN 743, von Mises, DIN 6885-1, ISO 286. ${result.criticalSpeed.assumptionNote}"
    )
}

internal fun buildShaftShareReportText(
    toolTitle: String,
    result: ShaftCalculationResult,
    steppedGeometry: SteppedShaftGeometry
): String = """
    KAPLAN MEKANİK PRO - MİL VE ŞAFT HESAPLAMA RAPORU
    Araç: $toolTitle (${result.loadingMode.labelTr})
    ---------------------------------------------------
    GİRİŞ PARAMETRELERİ:
    • Güç / Devir: ${fmt2(result.powerKw)} kW @ ${result.rpm.toInt()} rpm
    • Aktif Tork (T): ${fmt2(result.effectiveTorqueNm)} N·m
    • Eğilme Momenti (M): ${fmt2(result.effectiveBendingMomentNm)} N·m
    • Eksenel Kuvvet (Fa): ${fmt0(result.axialForceN)} N
    • Malzeme: ${result.materialName} (Re = ${result.yieldStrengthMpa.toInt()} MPa)
    • Hedef Emniyet (S): ${fmt2(result.targetSafetyFactor)}
    • Geometri: d1=${fmtClean(steppedGeometry.d1Mm)}, d2=${fmtClean(steppedGeometry.d2Mm)}, d3=${fmtClean(steppedGeometry.d3Mm)} mm | L1=${fmtClean(steppedGeometry.l1Mm)}, L2=${fmtClean(steppedGeometry.l2Mm)}, L3=${fmtClean(steppedGeometry.l3Mm)} mm
    ---------------------------------------------------
    HESAPLAMA SONUÇLARI (DIN 743 / von Mises):
    • Gerekli Min. Mil Çapı (d_min): ${fmt2(result.requiredMinDiameterMm)} mm
    • Önerilen Standart Çap: ${fmt2(result.recommendedStandardDiameterMm)} mm
    • Burulma Gerilmesi (τ): ${fmt2(result.torsionStressMpa)} MPa
    • Eğilme Gerilmesi (σ_b): ${fmt2(result.bendingStressMpa)} MPa
    • Eşdeğer Gerilme (σ_eq): ${fmt2(result.equivalentStressMpa)} MPa
    • Hesaplanan Emniyet (S_hesap): ${fmt2(result.calculatedSafetyFactor)} (${result.suitabilityText})
    • Kritik Devir (n_k): ${fmt0(result.criticalSpeed.criticalSpeedRpm)} rpm (${result.criticalSpeed.statusText})
""".trimIndent()

internal fun buildShaftHistoryEntity(
    result: ShaftCalculationResult,
    steppedGeometry: SteppedShaftGeometry
): CalculationEntity = CalculationEntity(
    title = "Mil ve Şaft: Ø${fmtClean(result.recommendedStandardDiameterMm)} mm (${result.loadingMode.labelTr})",
    category = "Mukavemet",
    inputSummary = "P=${fmt2(result.powerKw)} kW, n=${result.rpm.toInt()} rpm, T=${fmt2(result.effectiveTorqueNm)} Nm, Mb=${fmt2(result.effectiveBendingMomentNm)} Nm, Fa=${String.format(Locale.US, "%.0f", result.axialForceN)} N, S=${fmt2(result.targetSafetyFactor)}, d1=${fmtClean(steppedGeometry.d1Mm)} mm, d2=${fmtClean(steppedGeometry.d2Mm)} mm, d3=${fmtClean(steppedGeometry.d3Mm)} mm, L1=${fmtClean(steppedGeometry.l1Mm)} mm, L2=${fmtClean(steppedGeometry.l2Mm)} mm, L3=${fmtClean(steppedGeometry.l3Mm)} mm, ${result.materialName}",
    resultSummary = "d_min=${fmt2(result.requiredMinDiameterMm)} mm, d_std=${fmt2(result.recommendedStandardDiameterMm)} mm, τ=${fmt2(result.torsionStressMpa)} MPa, σ=${fmt2(result.bendingStressMpa)} MPa, σ_eq=${fmt2(result.equivalentStressMpa)} MPa, S=${fmt2(result.calculatedSafetyFactor)}, ${result.suitabilityText}",
    formulaUsed = "T=9550·P/n, σ_eq=√((σ_b+σ_a)²+3τ²), Rayleigh n_k",
    calculationSteps = result.formulaSteps
)

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
private fun fmtClean(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
