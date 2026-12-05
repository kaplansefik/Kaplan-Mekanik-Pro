package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.db.KeywayStandardEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.KeywayStandardRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.KeywayCalculationResult
import com.example.domain.calculations.KeywayCalculator
import com.example.domain.calculations.KeywayOperatingCondition
import com.example.domain.calculations.KeywaySafetyTier
import com.example.domain.calculations.KeywayType
import com.example.domain.drawing.KeywayTechnicalDrawingGenerator
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywaySection(
    repository: CalculationRepository,
    keywayRepository: KeywayStandardRepository?,
    shaftDiameterText: String,
    onShaftDiameterChange: (String) -> Unit,
    torqueText: String,
    onTorqueChange: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current
    val favoriteRepo = LocalFavoriteRepository.current

    // 0: Hesaplama, 1: Standartlar, 2: Çizim, 3: Rapor
    var activeKeywayTab by remember { mutableIntStateOf(0) }

    var isManualMode by remember { mutableStateOf(false) }
    var selectedManualStandard by remember { mutableStateOf<KeywayStandardEntity?>(null) }
    var selectedManualLength by remember { mutableStateOf<Double?>(null) }
    var customManualLengthText by remember { mutableStateOf("") }

    var selectedKeyType by remember { mutableStateOf(KeywayType.PARALLEL_FORM_A) }
    var selectedOperatingCondition by remember { mutableStateOf(KeywayOperatingCondition.STEADY) }

    // Editable b & h dimensions auto-synced from DIN 6885-1 unless explicitly overridden by user
    var customWidthBText by remember { mutableStateOf("14") }
    var customHeightHText by remember { mutableStateOf("9") }
    var hasCustomWidthOverride by remember { mutableStateOf(false) }
    var hasCustomHeightOverride by remember { mutableStateOf(false) }

    var hubLengthText by remember { mutableStateOf("65") }
    var selectedShaftMaterialId by remember { mutableStateOf("c45") }
    var selectedHubMaterialId by remember { mutableStateOf("s355j2") }
    var selectedKeyMaterialId by remember { mutableStateOf("c45") }
    var useCustomStress by remember { mutableStateOf(false) }
    var customShearMpa by remember { mutableStateOf("") }
    var customCrushingMpa by remember { mutableStateOf("") }
    var includeStressCalculation by remember { mutableStateOf(true) }

    // User-configurable Safety Acceptance Criteria
    var minShearSafetyText by remember { mutableStateOf("1.0") }
    var minCrushingSafetyText by remember { mutableStateOf("1.0") }
    var lowMarginPercent by remember { mutableStateOf(5.0) }

    var showFormulaSteps by remember { mutableStateOf(false) }
    var showVerificationSuite by remember { mutableStateOf(false) }
    var dbMatchedStandard by remember { mutableStateOf<KeywayStandardEntity?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val dMm = shaftDiameterText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val torqueNmVal = torqueText.replace(',', '.').toDoubleOrNull()
    val hubLenVal = hubLengthText.replace(',', '.').toDoubleOrNull()
    val minShearSVal = (minShearSafetyText.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
    val minCrushingSVal = (minCrushingSafetyText.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)

    // Query Room DB whenever diameter changes
    LaunchedEffect(dMm, keywayRepository) {
        if (keywayRepository != null) {
            dbMatchedStandard = keywayRepository.findForDiameter(dMm)
        }
    }

    val matchedDbForCurrentD = dbMatchedStandard?.takeIf { std ->
        if (std.minDiameterMm <= 6.0) dMm in std.minDiameterMm..std.maxDiameterMm
        else dMm > std.minDiameterMm && dMm <= std.maxDiameterMm
    }
    val activeAutoOrManualStd = if (isManualMode) {
        selectedManualStandard ?: matchedDbForCurrentD ?: KeywayStandardRepository.findInMemory(dMm)
    } else {
        matchedDbForCurrentD ?: KeywayStandardRepository.findInMemory(dMm)
    }

    // Auto-populate b and h when shaft diameter or manual standard changes (unless user explicitly customized b/h)
    LaunchedEffect(activeAutoOrManualStd, hasCustomWidthOverride, hasCustomHeightOverride) {
        if (activeAutoOrManualStd != null) {
            if (!hasCustomWidthOverride) {
                customWidthBText = fmtKClean(activeAutoOrManualStd.keyWidthB_Mm)
            }
            if (!hasCustomHeightOverride) {
                customHeightHText = fmtKClean(activeAutoOrManualStd.keyHeightH_Mm)
            }
        }
    }

    // Resolve verified material stresses from MaterialRepository for Shaft + Hub + Key
    val shaftMatStress = remember(selectedShaftMaterialId) {
        KeywayCalculator.resolveAllowableStresses(selectedShaftMaterialId)
    }
    val keyMatStress = remember(selectedKeyMaterialId) {
        KeywayCalculator.resolveAllowableStresses(selectedKeyMaterialId)
    }
    val hubMatStress = remember(selectedHubMaterialId) {
        KeywayCalculator.resolveAllowableStresses(selectedHubMaterialId)
    }
    val verifiedTriplet = remember(selectedShaftMaterialId, selectedHubMaterialId, selectedKeyMaterialId) {
        KeywayCalculator.resolveShaftKeyHubAllowableStresses(
            shaftMaterialId = selectedShaftMaterialId,
            hubMaterialId = selectedHubMaterialId,
            keyMaterialId = selectedKeyMaterialId
        )
    }

    val missingMaterialReason = remember(selectedShaftMaterialId, selectedHubMaterialId, selectedKeyMaterialId) {
        listOfNotNull(
            KeywayCalculator.getUnverifiedMaterialReason(selectedShaftMaterialId)?.let { "Mil: $it" },
            KeywayCalculator.getUnverifiedMaterialReason(selectedHubMaterialId)?.let { "Göbek: $it" },
            KeywayCalculator.getUnverifiedMaterialReason(selectedKeyMaterialId)?.let { "Kama: $it" }
        ).firstOrNull()
    }

    val isMissingMaterialData = !useCustomStress && verifiedTriplet == null
    val requiresManualStressInput = includeStressCalculation && (useCustomStress || isMissingMaterialData)

    val effShearMpa: Double? = when {
        !includeStressCalculation -> null
        requiresManualStressInput -> customShearMpa.replace(',', '.').toDoubleOrNull()
        else -> verifiedTriplet?.first
    }
    val effCrushingMpa: Double? = when {
        !includeStressCalculation -> null
        requiresManualStressInput -> customCrushingMpa.replace(',', '.').toDoubleOrNull()
        else -> verifiedTriplet?.second
    }

    val shaftNote = remember(shaftMatStress, selectedShaftMaterialId) {
        shaftMatStress?.let { "${it.materialName} (Re=${it.yieldStrengthMpa.toInt()} MPa)" }
            ?: if (selectedShaftMaterialId == KeywayCalculator.UNKNOWN_MATERIAL_ID) "Özel / Veri Yok" else selectedShaftMaterialId
    }
    val hubNote = remember(hubMatStress, selectedHubMaterialId) {
        hubMatStress?.let { "${it.materialName} (Re=${it.yieldStrengthMpa.toInt()} MPa)" }
            ?: KeywayCalculator.hubMaterialCatalog.firstOrNull { it.id == selectedHubMaterialId }?.let { "${it.name} (Re doğrulanmadı)" }
            ?: "Özel / Veri Yok"
    }

    val materialNote = remember(shaftMatStress, keyMatStress, hubMatStress, useCustomStress, isMissingMaterialData) {
        when {
            useCustomStress -> "Kullanıcı tarafından girilen özel izin verilen gerilmeler"
            isMissingMaterialData -> "Seçilen malzeme için doğrulanmış veri yok — kullanıcı girişi gerekli"
            shaftMatStress != null && keyMatStress != null && hubMatStress != null ->
                "Mil: ${shaftMatStress.materialName} | Göbek: ${hubMatStress.materialName} | Kama: ${keyMatStress.materialName} (τ_izin=${fmtKDec(keyMatStress.allowableShearMpa, 1)}, p_em=${fmtKDec(minOf(shaftMatStress.allowableCrushingMpa, hubMatStress.allowableCrushingMpa, keyMatStress.allowableCrushingMpa), 1)} MPa)"
            else -> null
        }
    }

    val activeManualStd = if (isManualMode) {
        selectedManualStandard ?: dbMatchedStandard ?: KeywayStandardRepository.findInMemory(dMm)
    } else null
    val activeManualLen = if (isManualMode) {
        customManualLengthText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 } ?: selectedManualLength
    } else null

    val customBVal = if (hasCustomWidthOverride) customWidthBText.replace(',', '.').toDoubleOrNull() else null
    val customHVal = if (hasCustomHeightOverride) customHeightHText.replace(',', '.').toDoubleOrNull() else null

    val result = remember(
        dMm,
        activeManualStd,
        activeManualLen,
        selectedKeyType,
        selectedOperatingCondition,
        torqueNmVal,
        effShearMpa,
        effCrushingMpa,
        hubLenVal,
        includeStressCalculation,
        materialNote,
        shaftNote,
        hubNote,
        minShearSVal,
        minCrushingSVal,
        lowMarginPercent,
        customBVal,
        customHVal,
        requiresManualStressInput
    ) {
        KeywayCalculator.calculate(
            shaftDiameterMm = dMm,
            manualStandard = activeManualStd,
            manualLengthMm = activeManualLen,
            keyType = selectedKeyType,
            torqueNm = if (includeStressCalculation) torqueNmVal else null,
            allowableShearMpa = effShearMpa,
            allowableCrushingMpa = effCrushingMpa,
            hubLengthMm = hubLenVal,
            materialSourceNote = materialNote,
            minShearSafetyFactor = minShearSVal,
            minCrushingSafetyFactor = minCrushingSVal,
            lowMarginPercent = lowMarginPercent,
            customWidthB_Mm = customBVal,
            customHeightH_Mm = customHVal,
            isCustomStressSource = requiresManualStressInput,
            operatingCondition = selectedOperatingCondition,
            deductRoundedEnds = true,
            shaftMaterialNote = shaftNote,
            hubMaterialNote = hubNote
        )
    }

    val favoriteKeys by remember(favoriteRepo) {
        favoriteRepo?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    val keywayCalc = remember(result, dMm, torqueNmVal, hubLenVal) {
        CalculationEntity(
            title = "Kama Hesaplama (${result.keyType.shortCode}): Ø${fmtKClean(dMm)} mm -> ${fmtKClean(result.keyWidthB_Mm)}×${fmtKClean(result.keyHeightH_Mm)}",
            category = "Kama Hesaplama",
            inputSummary = "d=${fmtKClean(dMm)} mm, T=${torqueNmVal?.let { fmtKClean(it) } ?: "-"} Nm, L_göbek=${hubLenVal?.let { fmtKClean(it) } ?: "-"} mm, K_A=${fmtKDec(result.applicationFactorKa, 2)}",
            resultSummary = "Kama: ${fmtKClean(result.keyWidthB_Mm)}×${fmtKClean(result.keyHeightH_Mm)}×${result.recommendedStandardLengthMm?.let { fmtKClean(it) } ?: "-"} mm (L_etkin=${result.effectiveContactLengthMm?.let { fmtKDec(it, 1) } ?: "-"} mm) | Durum: ${result.safetyStatusLabel}",
            formulaUsed = "${result.keyType.shortCode} | T_tas=T·K_A | τ=2·T_tas/(d·b·L_etkin), p=4·T_tas/(d·h·L_etkin)",
            calculationSteps = result.formulaSteps
        )
    }

    val isKeywayFav = remember(keywayCalc, favoriteKeys) {
        FavoriteKeyBuilder.forCalculation(
            moduleKey = "keyway",
            title = keywayCalc.title,
            inputSummary = keywayCalc.inputSummary
        ) in favoriteKeys
    }

    val saveHistoryAction: () -> Unit = {
        coroutineScope.launch {
            repository.save(keywayCalc)
            isSaved = true
            Toast.makeText(context, "Kama hesabı geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
        }
    }

    val toggleFavoriteAction: () -> Unit = {
        coroutineScope.launch {
            repository.save(keywayCalc)
            val favRepoLocal = favoriteRepo
            if (favRepoLocal != null) {
                favRepoLocal.toggleCalculationFavorite(
                    calculation = keywayCalc,
                    explicitModuleKey = "keyway",
                    explicitItemType = "Kama Hesaplama"
                ).onSuccess { nowFav ->
                    isSaved = true
                    Toast.makeText(
                        context,
                        if (nowFav) "Kama hesabı favorilere eklendi" else "Kama hesabı favorilerden çıkarıldı",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        "Favori kaydedilemedi: ${err.localizedMessage ?: "Veritabanı hatası"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                isSaved = true
                Toast.makeText(context, "Kama hesabı geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val shareAction: () -> Unit = {
        val shareText = KeywayTechnicalDrawingGenerator.buildKeywayShareText(result)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Kama Hesaplama Raporunu Paylaş"))
    }

    val exportPdfAction: () -> Unit = {
        val savedFile = KeywayTechnicalDrawingGenerator.generateKeywayPdf(context, result)
        if (savedFile != null) {
            Toast.makeText(context, "PDF Raporu oluşturuldu: ${savedFile.name}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "PDF için geçerli mil çapı (6–200 mm) giriniz", Toast.LENGTH_SHORT).show()
        }
    }

    val exportPngAction: () -> Unit = {
        KeywayTechnicalDrawingGenerator.exportDrawingPng(context, result)
    }

    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {

        // ============================================================
        // P4.5 HERO BANNER CARD (Neon Orange Glowing Frame)
        // ============================================================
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
                Keyway3DMetallicHeroIcon(modifier = Modifier.size(width = 74.dp, height = 46.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kama Hesaplama",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("text_keyway_hero_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Mil – Göbek Bağlantısı (DIN 6885)",
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ============================================================
        // 4 WORKING TABS: Hesaplama | Standartlar | Çizim | Rapor
        // ============================================================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ShaftQuickTabPill(
                icon = Icons.Default.Calculate,
                title = "Hesaplama",
                isActive = activeKeywayTab == 0,
                onClick = { activeKeywayTab = 0 },
                modifier = Modifier.weight(1f),
                testTag = "keyway_tab_calc"
            )
            ShaftQuickTabPill(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = "Standartlar",
                isActive = activeKeywayTab == 1,
                onClick = { activeKeywayTab = 1 },
                modifier = Modifier.weight(1f),
                testTag = "keyway_tab_standards"
            )
            ShaftQuickTabPill(
                icon = Icons.Default.ViewInAr,
                title = "Çizim",
                isActive = activeKeywayTab == 2,
                onClick = { activeKeywayTab = 2 },
                modifier = Modifier.weight(1f),
                testTag = "keyway_tab_drawing"
            )
            ShaftQuickTabPill(
                icon = Icons.Default.PictureAsPdf,
                title = "Rapor",
                isActive = activeKeywayTab == 3,
                onClick = { activeKeywayTab = 3 },
                modifier = Modifier.weight(1f),
                testTag = "keyway_tab_report"
            )
        }

        // ============================================================
        // TAB CONTENT ROUTING
        // ============================================================
        when (activeKeywayTab) {
            0 -> {
                // ====================================================
                // CARD 1: GİRİŞ VERİLERİ (Orange Neon Frame)
                // ====================================================
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Giriş Verileri", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                                    Text("DIN 6885-1 Kesit + Roloff/Matek Gerilme", color = Color(0xFFA1A7B3), fontSize = 10.sp)
                                }
                            }

                            // Auto vs Manual Mode Pill Toggle
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (!isManualMode) KaplanOrangePrimary else Color.Transparent)
                                        .clickable {
                                            isManualMode = false
                                            selectedManualStandard = null
                                            selectedManualLength = null
                                            customManualLengthText = ""
                                            hasCustomWidthOverride = false
                                            hasCustomHeightOverride = false
                                            isSaved = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("btn_keyway_mode_auto"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Otomatik",
                                        color = if (!isManualMode) Color(0xFF060709) else Color(0xFFA1A7B3),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isManualMode) KaplanOrangePrimary else Color.Transparent)
                                        .clickable {
                                            isManualMode = true
                                            if (selectedManualStandard == null) {
                                                selectedManualStandard = result.matchedStandard
                                            }
                                            isSaved = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("btn_keyway_mode_manual"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Manuel",
                                        color = if (isManualMode) Color(0xFF060709) else Color(0xFFA1A7B3),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Shaft Diameter (d), Hub Length (L_göbek)
                        ResponsiveTwoColumnPair(
                            first = { m ->
                                KaplanNumberField(
                                    value = shaftDiameterText,
                                    onValueChange = {
                                        onShaftDiameterChange(it)
                                        isSaved = false
                                    },
                                    label = "Mil Çapı (d)",
                                    unitSuffix = "mm",
                                    testTag = "input_keyway_shaft_d",
                                    modifier = m
                                )
                            },
                            second = { m ->
                                KaplanNumberField(
                                    value = hubLengthText,
                                    onValueChange = {
                                        hubLengthText = it
                                        isSaved = false
                                    },
                                    label = "Göbek Uzunluğu (L_göbek)",
                                    unitSuffix = "mm",
                                    testTag = "input_keyway_hub_len",
                                    modifier = m
                                )
                            }
                        )

                        // Quick Diameter Pills
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("20", "25", "30", "40", "45", "50", "65").forEach { presetD ->
                                val active = shaftDiameterText.trim() == presetD
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) KaplanOrangePrimary.copy(alpha = 0.22f) else Color(0xFF0B0C0F))
                                        .border(
                                            1.dp,
                                            if (active) KaplanOrangePrimary else Color(0xFF2D3139),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onShaftDiameterChange(presetD)
                                            isSaved = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("chip_keyway_d_$presetD")
                                ) {
                                    Text(
                                        text = "Ø$presetD mm",
                                        color = if (active) KaplanOrangePrimary else Color(0xFFA1A7B3),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Transmitted Torque & Strength Mode Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("İletilecek Tork & Mukavemet", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (includeStressCalculation) KaplanOrangePrimary.copy(alpha = 0.20f) else Color(0xFF0B0C0F))
                                    .border(
                                        1.dp,
                                        if (includeStressCalculation) KaplanOrangePrimary.copy(alpha = 0.78f) else Color(0xFF3C414D),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        includeStressCalculation = !includeStressCalculation
                                        isSaved = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("btn_toggle_keyway_stress")
                            ) {
                                Text(
                                    text = if (includeStressCalculation) "Hesap Aktif" else "Sadece Kesit",
                                    color = if (includeStressCalculation) KaplanOrangePrimary else Color(0xFFA1A7B3),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (includeStressCalculation) {
                            KaplanNumberField(
                                value = torqueText,
                                onValueChange = { onTorqueChange(it); isSaved = false },
                                label = "İletilecek Tork (T)",
                                unitSuffix = "N·m",
                                testTag = "input_keyway_torque",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Kama Tipi: DIN 6885-A / B / C
                        Text("Kama Tipi:", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val typeSpecs = listOf(
                                Triple(KeywayType.PARALLEL_FORM_A, "DIN 6885-A\nPrizmatik", "btn_key_type_a"),
                                Triple(KeywayType.PARALLEL_FORM_B, "DIN 6885-B\nDüz Alın", "btn_key_type_b"),
                                Triple(KeywayType.PARALLEL_FORM_C, "DIN 6885-C\nTek Yuvarlak", "btn_key_type_c")
                            )
                            typeSpecs.forEach { (kType, label, tag) ->
                                val sel = selectedKeyType == kType
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) Color(0xFF281706) else Color(0xFF0B0C0F))
                                        .border(
                                            1.dp,
                                            if (sel) KaplanOrangePrimary else Color(0xFF2D3139),
                                            RoundedCornerShape(9.dp)
                                        )
                                        .clickable { selectedKeyType = kType; isSaved = false }
                                        .padding(horizontal = 6.dp, vertical = 7.dp)
                                        .testTag(tag),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (sel) KaplanOrangePrimary else Color(0xFFD4D8DF),
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedKeyType.geometryNote,
                            color = Color(0xFFA1A7B3),
                            fontSize = 10.sp,
                            lineHeight = 13.5.sp
                        )

                        // Editable Key Cross-Section b & h (Auto-suggested from DIN 6885-1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Kama Kesiti (b × h) — Otomatik / Düzenlenebilir:",
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasCustomWidthOverride || hasCustomHeightOverride) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF23262E))
                                        .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.75f), RoundedCornerShape(7.dp))
                                        .clickable {
                                            hasCustomWidthOverride = false
                                            hasCustomHeightOverride = false
                                            activeAutoOrManualStd?.let { std ->
                                                customWidthBText = fmtKClean(std.keyWidthB_Mm)
                                                customHeightHText = fmtKClean(std.keyHeightH_Mm)
                                            }
                                            isSaved = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("btn_keyway_reset_standard")
                                ) {
                                    Text("Standarta Sıfırla", color = KaplanOrangePrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        ResponsiveTwoColumnPair(
                            first = { m ->
                                KaplanNumberField(
                                    value = customWidthBText,
                                    onValueChange = {
                                        customWidthBText = it
                                        hasCustomWidthOverride = true
                                        isSaved = false
                                    },
                                    label = "Genişlik (b)",
                                    unitSuffix = "mm",
                                    testTag = "input_keyway_width_b",
                                    modifier = m
                                )
                            },
                            second = { m ->
                                KaplanNumberField(
                                    value = customHeightHText,
                                    onValueChange = {
                                        customHeightHText = it
                                        hasCustomHeightOverride = true
                                        isSaved = false
                                    },
                                    label = "Yükseklik (h)",
                                    unitSuffix = "mm",
                                    testTag = "input_keyway_height_h",
                                    modifier = m
                                )
                            }
                        )

                        if (hasCustomWidthOverride || hasCustomHeightOverride) {
                            val mismatchReasons = result.standardVerification.nonStandardReasons
                            if (mismatchReasons.isNotEmpty()) {
                                Text(
                                    text = "Standart Dışı Uyarı: ${mismatchReasons.first()}",
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("text_keyway_nonstandard_hint")
                                )
                            }
                        }

                        // Manual Standard Section & Length Picker (visible in Manuel mode)
                        if (isManualMode) {
                            HorizontalDivider(color = KaplanBorderGray)
                            Text("Manuel Kama Kesiti (DIN 6885-1):", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(KeywayStandardRepository.din6885Table) { std ->
                                    val sel = activeManualStd?.keyWidthB_Mm == std.keyWidthB_Mm &&
                                        activeManualStd.keyHeightH_Mm == std.keyHeightH_Mm
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) KaplanOrangePrimary else Color(0xFF0B0C0F))
                                            .border(1.dp, if (sel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedManualStandard = std
                                                hasCustomWidthOverride = false
                                                hasCustomHeightOverride = false
                                                isSaved = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${std.keyWidthB_Mm.toInt()}×${std.keyHeightH_Mm.toInt()} (Ø${std.minDiameterMm.toInt()}–${std.maxDiameterMm.toInt()})",
                                            color = if (sel) Color(0xFF060709) else Color(0xFFA1A7B3),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Text("Manuel Kama Uzunluğu (L):", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(KeywayStandardRepository.standardKeyLengthsMm.filter { it in 14.0..200.0 }) { len ->
                                    val sel = activeManualLen == len
                                    val overHub = hubLenVal != null && hubLenVal > 0.0 && len > hubLenVal
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    sel -> KaplanOrangePrimary
                                                    overHub -> Color(0xFF450A0A)
                                                    else -> Color(0xFF0B0C0F)
                                                }
                                            )
                                            .clickable {
                                                if (overHub) {
                                                    Toast.makeText(
                                                        context,
                                                        "Göbek uzunluğunu (${hubLenVal?.toInt()} mm) aşan kama önerilemez!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    selectedManualLength = if (sel) null else len
                                                    customManualLengthText = ""
                                                    isSaved = false
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = "${len.toInt()} mm",
                                            color = when {
                                                sel -> Color(0xFF060709)
                                                overHub -> Color(0xFFFCA5A5)
                                                else -> Color(0xFFD4D8DF)
                                            },
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            KaplanNumberField(
                                value = customManualLengthText,
                                onValueChange = {
                                    customManualLengthText = it
                                    isSaved = false
                                },
                                label = "Özel / Standart Dışı Boy (L, boş bırakılabilir)",
                                unitSuffix = "mm",
                                testTag = "input_keyway_custom_len",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Operating Condition (K_A) & Safety Factor & Materials
                        if (includeStressCalculation) {
                            HorizontalDivider(color = KaplanBorderGray)

                            // Operating condition (Çalışma Koşulu K_A)
                            Text("Çalışma Koşulu (K_A):", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val condPairs = listOf(
                                    KeywayOperatingCondition.STEADY to "btn_key_cond_steady",
                                    KeywayOperatingCondition.LIGHT_SHOCK to "btn_key_cond_light",
                                    KeywayOperatingCondition.MODERATE_SHOCK to "btn_key_cond_moderate",
                                    KeywayOperatingCondition.HEAVY_SHOCK to "btn_key_cond_heavy"
                                )
                                condPairs.forEach { (cond, tag) ->
                                    val sel = selectedOperatingCondition == cond
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) Color(0xFF281706) else Color(0xFF0B0C0F))
                                            .border(
                                                1.dp,
                                                if (sel) KaplanOrangePrimary else Color(0xFF2D3139),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { selectedOperatingCondition = cond; isSaved = false }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag(tag)
                                    ) {
                                        Text(
                                            text = cond.shortLabel,
                                            color = if (sel) KaplanOrangePrimary else Color(0xFFD4D8DF),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${selectedOperatingCondition.label} — ${selectedOperatingCondition.description}",
                                color = Color(0xFFA1A7B3),
                                fontSize = 10.sp
                            )

                            // Shaft Material Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mil Malzemesi:", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = shaftMatStress?.let { "Re=${it.yieldStrengthMpa.toInt()} MPa" } ?: "Veri Yok",
                                    color = if (shaftMatStress != null) KaplanOrangePrimary else KaplanWarningAmber,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KeywayCalculator.shaftMaterialPresets.forEach { preset ->
                                    val sel = !useCustomStress && selectedShaftMaterialId == preset.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) Color(0xFF281706) else Color(0xFF0B0C0F))
                                            .border(1.dp, if (sel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                            .clickable {
                                                useCustomStress = false
                                                selectedShaftMaterialId = preset.id
                                                isSaved = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("chip_shaft_mat_${preset.id}")
                                    ) {
                                        Text(preset.name, color = if (sel) KaplanOrangePrimary else Color(0xFFD4D8DF), fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }

                            // Hub Material Selector (includes GG-25 with honest missing-data handling)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Göbek Malzemesi:", color = Color(0xFFD4D8DF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = when {
                                        useCustomStress -> "Özel Giriş"
                                        hubMatStress != null -> "p_em=${fmtKDec(hubMatStress.allowableCrushingMpa, 1)} MPa"
                                        else -> "Re Doğrulanmadı"
                                    },
                                    color = if (hubMatStress == null && !useCustomStress) KaplanWarningAmber else KaplanOrangePrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KeywayCalculator.hubMaterialCatalog.forEach { preset ->
                                    val sel = !useCustomStress && selectedHubMaterialId == preset.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    sel && !preset.isVerified -> KaplanWarningAmber.copy(alpha = 0.25f)
                                                    sel -> Color(0xFF281706)
                                                    else -> Color(0xFF0B0C0F)
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                when {
                                                    sel && !preset.isVerified -> KaplanWarningAmber
                                                    sel -> KaplanOrangePrimary
                                                    else -> Color(0xFF2D3139)
                                                },
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                useCustomStress = false
                                                selectedHubMaterialId = preset.id
                                                isSaved = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("chip_hub_mat_${preset.id}")
                                    ) {
                                        Text(
                                            text = if (preset.isVerified) preset.name else "${preset.name} (!)",
                                            color = when {
                                                sel && !preset.isVerified -> KaplanWarningAmber
                                                sel -> KaplanOrangePrimary
                                                else -> Color(0xFFD4D8DF)
                                            },
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                                val selNoData = !useCustomStress && selectedHubMaterialId == KeywayCalculator.UNKNOWN_MATERIAL_ID
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selNoData) KaplanWarningAmber.copy(alpha = 0.28f) else Color(0xFF0B0C0F))
                                        .border(1.dp, if (selNoData) KaplanWarningAmber else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .clickable {
                                            useCustomStress = false
                                            selectedHubMaterialId = KeywayCalculator.UNKNOWN_MATERIAL_ID
                                            isSaved = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("chip_hub_mat_no_data")
                                ) {
                                    Text("Veri Yok / Diğer", color = if (selNoData) KaplanWarningAmber else Color(0xFFD4D8DF), fontSize = 10.5.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (useCustomStress) KaplanWarningAmber.copy(alpha = 0.25f) else Color(0xFF0B0C0F))
                                        .border(1.dp, if (useCustomStress) KaplanWarningAmber else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .clickable { useCustomStress = true; isSaved = false }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("chip_custom_stress")
                                ) {
                                    Text("Özel τ/σc Gir", color = if (useCustomStress) KaplanWarningAmber else Color(0xFFD4D8DF), fontSize = 10.5.sp)
                                }
                            }

                            // Key Material Selector (kept for key shear strength accuracy & legacy test compatibility)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Kama Çeliği:", color = Color(0xFFA1A7B3), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = when {
                                        useCustomStress -> "Özel Değer"
                                        isMissingMaterialData -> "Veri Bekleniyor"
                                        else -> "τ_em=${fmtKDec(effShearMpa ?: 0.0, 1)} / p_em=${fmtKDec(effCrushingMpa ?: 0.0, 1)} MPa"
                                    },
                                    color = if (isMissingMaterialData) KaplanWarningAmber else KaplanSuccessGreen,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KeywayCalculator.keyMaterialPresets.forEach { preset ->
                                    val sel = !useCustomStress && selectedKeyMaterialId == preset.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (sel) Color(0xFF281706) else Color(0xFF0B0C0F))
                                            .border(1.dp, if (sel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                            .clickable {
                                                useCustomStress = false
                                                selectedKeyMaterialId = preset.id
                                                isSaved = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("chip_key_mat_${preset.id}")
                                    ) {
                                        Text(preset.name, color = if (sel) KaplanOrangePrimary else Color(0xFFD4D8DF), fontSize = 10.5.sp)
                                    }
                                }
                                val selNoData = !useCustomStress && selectedKeyMaterialId == KeywayCalculator.UNKNOWN_MATERIAL_ID
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selNoData) KaplanWarningAmber.copy(alpha = 0.28f) else Color(0xFF0B0C0F))
                                        .border(1.dp, if (selNoData) KaplanWarningAmber else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .clickable {
                                            useCustomStress = false
                                            selectedKeyMaterialId = KeywayCalculator.UNKNOWN_MATERIAL_ID
                                            isSaved = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("chip_key_mat_no_data")
                                ) {
                                    Text("Veri Yok / Diğer", color = if (selNoData) KaplanWarningAmber else Color(0xFFD4D8DF), fontSize = 10.5.sp)
                                }
                            }

                            // Missing Material Data Warning OR Verified Source Box
                            if (isMissingMaterialData && !useCustomStress) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF451A03).copy(alpha = 0.65f))
                                        .border(1.dp, KaplanWarningAmber.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                        .testTag("banner_missing_material_data")
                                ) {
                                    Text(
                                        text = missingMaterialReason
                                            ?: "Seçilen malzeme için doğrulanmış dayanım verisi bulunamadı. Varsayılan uydurulmaz — lütfen aşağıya izin verilen τ_izin ve σc_izin değerlerini giriniz.",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else if (!useCustomStress && shaftMatStress != null && keyMatStress != null && hubMatStress != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0B0C0F))
                                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                        .padding(9.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Doğrulanmış Malzeme Kaynağı (MaterialRepository):", color = KaplanOrangePrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text("• Mil: ${shaftMatStress.sourceNote}", color = Color(0xFFD4D8DF), fontSize = 10.sp)
                                        Text("• Göbek: ${hubMatStress.sourceNote} → p_em = ${fmtKDec(effCrushingMpa ?: 0.0, 2)} MPa", color = Color(0xFFD4D8DF), fontSize = 10.sp)
                                        Text("• Kama: ${keyMatStress.sourceNote} → τ_em = ${fmtKDec(effShearMpa ?: 0.0, 2)} MPa", color = Color(0xFFD4D8DF), fontSize = 10.sp)
                                    }
                                }
                            }

                            if (requiresManualStressInput) {
                                ResponsiveTwoColumnPair(
                                    first = { m ->
                                        KaplanNumberField(
                                            value = customShearMpa,
                                            onValueChange = { customShearMpa = it; isSaved = false },
                                            label = "İzin Kesme (τ_izin)",
                                            unitSuffix = "MPa",
                                            testTag = "input_keyway_shear_allow",
                                            modifier = m
                                        )
                                    },
                                    second = { m ->
                                        KaplanNumberField(
                                            value = customCrushingMpa,
                                            onValueChange = { customCrushingMpa = it; isSaved = false },
                                            label = "İzin Ezilme (σc_izin)",
                                            unitSuffix = "MPa",
                                            testTag = "input_keyway_crush_allow",
                                            modifier = m
                                        )
                                    }
                                )
                            }

                            // User-Editable Safety Factors (S_τ,kabul & S_c,kabul)
                            HorizontalDivider(color = KaplanBorderGray)
                            Text("Emniyet Katsayısı (S) & Düşük Marj Eşiği:", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            ResponsiveTwoColumnPair(
                                first = { m ->
                                    KaplanNumberField(
                                        value = minShearSafetyText,
                                        onValueChange = { minShearSafetyText = it; isSaved = false },
                                        label = "Min. Kesme (S_τ,kabul)",
                                        unitSuffix = "",
                                        testTag = "input_keyway_min_shear_s",
                                        modifier = m
                                    )
                                },
                                second = { m ->
                                    KaplanNumberField(
                                        value = minCrushingSafetyText,
                                        onValueChange = { minCrushingSafetyText = it; isSaved = false },
                                        label = "Min. Ezilme (S_c,kabul)",
                                        unitSuffix = "",
                                        testTag = "input_keyway_min_crush_s",
                                        modifier = m
                                    )
                                }
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Düşük Emniyet Marjı Uyarı Eşiği:", color = Color(0xFFA1A7B3), fontSize = 10.5.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(5.0, 15.0, 25.0).forEach { pct ->
                                        val active = abs(lowMarginPercent - pct) < 0.01
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (active) KaplanWarningAmber.copy(alpha = 0.25f) else Color(0xFF0B0C0F))
                                                .border(
                                                    1.dp,
                                                    if (active) KaplanWarningAmber else KaplanBorderGray,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable { lowMarginPercent = pct; isSaved = false }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                                .testTag("chip_margin_${pct.toInt()}")
                                        ) {
                                            Text(
                                                text = "+%${pct.toInt()}",
                                                color = if (active) KaplanWarningAmber else Color(0xFFD4D8DF),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = result.safetyBasisNote,
                                color = Color(0xFFA1A7B3),
                                fontSize = 9.5.sp,
                                lineHeight = 13.5.sp
                            )
                        }

                        // Isolated Verification Drawer (does NOT alter user inputs)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF14161B))
                                .border(1.dp, Color(0xFF525866), RoundedCornerShape(10.dp))
                                .clickable { showVerificationSuite = !showVerificationSuite }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("btn_keyway_test_scenario"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Doğrulama Test Senaryoları", tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Mühendislik Doğrulama Senaryoları", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("Ø40 / Ø50 mm • Sınır Değer • Aşırı Yük Matrisi", color = Color(0xFFD4D8DF), fontSize = 10.sp)
                                }
                            }
                            Icon(
                                imageVector = if (showVerificationSuite) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showVerificationSuite) "Gizle" else "Göster",
                                tint = KaplanOrangePrimary
                            )
                        }
                        AnimatedVisibility(visible = showVerificationSuite) {
                            IsolatedKeywayVerificationPanel(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .testTag("panel_keyway_isolated_tests")
                            )
                        }
                    }
                }

                // ====================================================
                // ALERT BANNERS (3-TIER STATUS)
                // ====================================================
                val hasFailedChecks = result.failedChecks.isNotEmpty() || result.safetyTier == KeywaySafetyTier.UNSAFE_RED
                if (hasFailedChecks) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF450A0A)),
                        border = BorderStroke(1.5.dp, KaplanErrorRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("banner_keyway_error")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Error, contentDescription = "Kontrol Hatası", tint = Color(0xFFFCA5A5), modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(7.dp))
                                Text("KONTROL BAŞARISIZ — ${result.safetyStatusLabel}", color = Color(0xFFFCA5A5), fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                            }
                            result.failedChecks.forEach { err ->
                                Text("• $err", color = Color(0xFFFEE2E2), fontSize = 11.sp)
                            }
                        }
                    }
                } else if (result.safetyTier == KeywaySafetyTier.LOW_MARGIN_YELLOW) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF451A03)),
                        border = BorderStroke(1.5.dp, KaplanWarningAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("banner_keyway_low_margin")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = "Düşük Emniyet Marjı", tint = KaplanWarningAmber, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(7.dp))
                                Text("DÜŞÜK EMNİYET MARJI (+%${result.lowMarginPercent.toInt()} ALTI)", color = KaplanWarningAmber, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                            }
                            Text(result.statusMessage, color = Color(0xFFFDE68A), fontSize = 11.sp)
                        }
                    }
                }

                // ====================================================
                // CARD 2: HESAPLAMA SONUÇLARI (Reference 2-Column Layout)
                // ====================================================
                val resultFrameColor = when (result.safetyTier) {
                    KeywaySafetyTier.UNSAFE_RED -> KaplanErrorRed
                    KeywaySafetyTier.LOW_MARGIN_YELLOW, KeywaySafetyTier.INCOMPLETE_YELLOW -> KaplanWarningAmber
                    KeywaySafetyTier.SAFE_GREEN -> KaplanOrangePrimary
                }
                KaplanMetallicCard(
                    accentColor = resultFrameColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        // Title + Status Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Assessment, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Hesaplama Sonuçları", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                                    Text(
                                        text = if (result.matchedStandard != null) {
                                            "${fmtKClean(result.keyWidthB_Mm)} × ${fmtKClean(result.keyHeightH_Mm)} mm" +
                                                (result.recommendedStandardLengthMm?.let { " × ${fmtKClean(it)} mm" } ?: "")
                                        } else {
                                            "Aralık Dışı (6–200 mm)"
                                        },
                                        color = if (result.standardVerification.isFullyStandard) KaplanSuccessGreen else Color(0xFFFCA5A5),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.testTag("text_keyway_recommended_size")
                                    )
                                }
                            }
                            KeywayStatusBadgePill(result = result, modifier = Modifier.testTag("badge_keyway_status"))
                        }

                        // Reference Split: Left Dark #0B0C0F Summary Box | Right 3D Assembly + Hatched Section Diagram
                        val summaryBox: @Composable (Modifier) -> Unit = { mod ->
                            Column(
                                modifier = mod
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                KeywayRefSummaryRow(
                                    label = "Kama Ölçüsü (b × h)",
                                    value = if (result.matchedStandard != null) "${fmtKClean(result.keyWidthB_Mm)} × ${fmtKClean(result.keyHeightH_Mm)} mm" else "-",
                                    valueColor = if (result.standardVerification.isWidthBStandard && result.standardVerification.isHeightHStandard) KaplanSuccessGreen else Color(0xFFFCA5A5)
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "Kama Boyu (L / L_etkin)",
                                    value = result.recommendedStandardLengthMm?.let { l ->
                                        "${fmtKClean(l)} / ${result.effectiveContactLengthMm?.let { fmtKDec(it, 1) } ?: "-"} mm"
                                    } ?: "Veri bekleniyor",
                                    valueColor = if (result.isHubCheckPassed != false) KaplanSuccessGreen else Color(0xFFFCA5A5)
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "Yüzey Basıncı (p)",
                                    value = result.actualCrushingStressMpa?.let { "${fmtKDec(it, 1)} MPa" } ?: "-",
                                    valueColor = if (result.isCrushingSafe == false) Color(0xFFFCA5A5) else KaplanSuccessGreen
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "Kesme Gerilmesi (τ)",
                                    value = result.actualShearStressMpa?.let { "${fmtKDec(it, 1)} MPa" } ?: "-",
                                    valueColor = if (result.isShearSafe == false) Color(0xFFFCA5A5) else KaplanSuccessGreen
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "İzin Basınç (p_em)",
                                    value = result.allowableCrushingMpa?.let { "${fmtKDec(it, 1)} MPa" } ?: "-",
                                    valueColor = KaplanSuccessGreen
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "İzin Kesme (τ_em)",
                                    value = result.allowableShearMpa?.let { "${fmtKDec(it, 1)} MPa" } ?: "-",
                                    valueColor = KaplanSuccessGreen
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                KeywayRefSummaryRow(
                                    label = "Emniyet (S)",
                                    value = result.overallSafetyFactor?.let { fmtKDec(it, 2) } ?: "-",
                                    valueColor = when {
                                        hasFailedChecks -> Color(0xFFFCA5A5)
                                        result.isLowSafetyMargin -> KaplanWarningAmber
                                        else -> KaplanSuccessGreen
                                    }
                                )
                                HorizontalDivider(color = Color(0xFF22252C))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Uygunluk", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (hasFailedChecks) Icons.Default.Error else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (hasFailedChecks) Color(0xFFFCA5A5) else if (result.isAllChecksPassed) KaplanSuccessGreen else KaplanWarningAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (result.isAllChecksPassed && result.overallSafetyFactor != null) {
                                                "Uygun (S=${fmtKDec(result.overallSafetyFactor, 2)})"
                                            } else {
                                                result.safetyStatusLabel
                                            },
                                            color = if (hasFailedChecks) Color(0xFFFCA5A5) else if (result.isAllChecksPassed) KaplanSuccessGreen else KaplanWarningAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        val graphicsColumn: @Composable (Modifier) -> Unit = { mod ->
                            Column(
                                modifier = mod,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KeywayAssembly3DArtwork(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp)
                                )
                                KeywayCrossSectionMiniCanvas(
                                    bMm = result.keyWidthB_Mm.coerceAtLeast(2.0),
                                    hMm = result.keyHeightH_Mm.coerceAtLeast(2.0),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(98.dp)
                                )
                            }
                        }

                        if (layoutInfo.isNarrowPhone) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                summaryBox(Modifier.fillMaxWidth())
                                graphicsColumn(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                summaryBox(Modifier.weight(1.38f))
                                graphicsColumn(Modifier.weight(0.92f))
                            }
                        }

                        Text(
                            text = result.statusMessage,
                            color = when {
                                hasFailedChecks -> Color(0xFFFCA5A5)
                                result.isAllChecksPassed -> Color(0xFF86EFAC)
                                else -> KaplanWarningAmber
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (result.matchedStandard != null) {
                            // Individual DIN 6885-1 Compliance Badges
                            val stdVer = result.standardVerification
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val checks = listOfNotNull(
                                    "Çap d" to stdVer.isDiameterInStandardRange,
                                    "Genişlik b" to stdVer.isWidthBStandard,
                                    "Yükseklik h" to stdVer.isHeightHStandard,
                                    "Kanal t₁" to stdVer.isShaftDepthT1Standard,
                                    "Kanal t₂" to stdVer.isHubDepthT2Standard,
                                    "Tolerans" to stdVer.isToleranceStandard,
                                    if (stdVer.isLengthEvaluated) ("Boy L" to stdVer.isLengthStandard) else null
                                )
                                items(checks) { (label, ok) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (ok) KaplanSuccessGreen.copy(alpha = 0.16f) else KaplanErrorRed.copy(alpha = 0.22f))
                                            .border(
                                                1.dp,
                                                if (ok) KaplanSuccessGreen.copy(alpha = 0.6f) else KaplanErrorRed,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$label: ${if (ok) "Standart" else "Standart Dışı"}",
                                            color = if (ok) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Detailed Shear & Crushing Stress Verification Cards
                            if (result.isLengthFinalized) {
                                ResponsiveTwoColumnPair(
                                    first = { m ->
                                        StressVerificationCard(
                                            title = "Kama Kesme (τ)",
                                            actualText = "${fmtKDec(result.actualShearStressMpa ?: 0.0)} MPa",
                                            allowableText = "${fmtKDec(result.allowableShearMpa ?: 0.0)} MPa",
                                            safetyFactorText = "${fmtKDec(result.shearSafetyFactor ?: 0.0)} (≥${fmtKDec(result.minRequiredShearSafety)})",
                                            isSafe = result.isShearSafe == true,
                                            isLowMargin = result.isShearMarginLow,
                                            modifier = m.testTag("card_keyway_shear_stress")
                                        )
                                    },
                                    second = { m ->
                                        StressVerificationCard(
                                            title = "Yüzey Basıncı (p / σc)",
                                            actualText = "${fmtKDec(result.actualCrushingStressMpa ?: 0.0)} MPa",
                                            allowableText = "${fmtKDec(result.allowableCrushingMpa ?: 0.0)} MPa",
                                            safetyFactorText = "${fmtKDec(result.crushingSafetyFactor ?: 0.0)} (≥${fmtKDec(result.minRequiredCrushingSafety)})",
                                            isSafe = result.isCrushingSafe == true,
                                            isLowMargin = result.isCrushingMarginLow,
                                            modifier = m.testTag("card_keyway_crushing_stress")
                                        )
                                    }
                                )

                                // Standard Length Comparison Strip
                                if (result.din6885ComparisonLengths.isNotEmpty()) {
                                    Text("DIN 6885 Standart Uzunluk Karşılaştırması:", color = Color(0xFFA1A7B3), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(result.din6885ComparisonLengths) { stdL ->
                                            val isChosen = result.recommendedStandardLengthMm == stdL
                                            val overHub = result.hubLengthMm != null && stdL > result.hubLengthMm
                                            val underMin = result.requiredMinLengthMm != null && stdL < result.requiredMinLengthMm
                                            val bgColor = when {
                                                isChosen && result.isAllChecksPassed -> KaplanSuccessGreen.copy(alpha = 0.25f)
                                                isChosen && hasFailedChecks -> KaplanErrorRed.copy(alpha = 0.28f)
                                                overHub -> Color(0xFF450A0A)
                                                underMin -> Color(0xFF0B0C0F)
                                                else -> Color(0xFF17191F)
                                            }
                                            val borderColor = when {
                                                isChosen && result.isAllChecksPassed -> KaplanSuccessGreen
                                                isChosen && hasFailedChecks -> KaplanErrorRed
                                                overHub -> KaplanErrorRed.copy(alpha = 0.6f)
                                                else -> KaplanBorderGray
                                            }
                                            val subTag = when {
                                                isChosen -> "SEÇİLEN"
                                                overHub -> "> GÖBEK"
                                                underMin -> "< L_min"
                                                else -> "UYGUN"
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(bgColor)
                                                    .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text("${stdL.toInt()} mm", color = if (overHub) Color(0xFFFCA5A5) else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                Text(
                                                    text = subTag,
                                                    color = when {
                                                        isChosen && result.isAllChecksPassed -> KaplanSuccessGreen
                                                        overHub || (isChosen && hasFailedChecks) -> Color(0xFFFCA5A5)
                                                        underMin -> Color(0xFF7D8594)
                                                        else -> Color(0xFFD4D8DF)
                                                    },
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Collapsible Formula & Step-by-Step Accordion
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, KaplanBorderGray, RoundedCornerShape(10.dp))
                                    .clickable { showFormulaSteps = !showFormulaSteps }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("btn_keyway_toggle_steps"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Formüller, Toleranslar (t₁/t₂) ve İşlem Adımları", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Icon(
                                    imageVector = if (showFormulaSteps) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showFormulaSteps) "Formülleri Gizle" else "Formülleri Göster",
                                    tint = KaplanOrangePrimary
                                )
                            }

                            AnimatedVisibility(visible = showFormulaSteps) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0B0C0F))
                                        .border(1.dp, KaplanBorderGray, RoundedCornerShape(10.dp))
                                        .padding(11.dp)
                                        .testTag("panel_keyway_formula_steps")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Kanal & Tolerans (DIN 6885-1): t₁=${fmtKClean(result.shaftDepthT1_Mm)} mm (${result.matchedStandard.depthToleranceT1}), t₂=${fmtKClean(result.hubDepthT2_Mm)} mm (${result.matchedStandard.depthToleranceT2}) • Tolerans: ${result.tolerancesText}",
                                            color = KaplanOrangePrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Mukavemet (Roloff/Matek & DIN 6892-1):\n• T_tasarım = T × K_A | F_t = 2·T_tasarım / d\n• τ = F_t / (b · L_etkin) ≤ τ_em\n• p = F_t / (h_temas · L_etkin) = 4·T_tasarım / (d · h · L_etkin) ≤ p_em",
                                            color = Color(0xFFE5E7EB),
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 15.sp
                                        )
                                        HorizontalDivider(color = KaplanBorderGray)
                                        Text(
                                            text = result.formulaSteps.trim(),
                                            color = Color(0xFFD4D8DF),
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Missing Inputs Warning Card
                        if (result.missingInputs.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF451A03).copy(alpha = 0.65f))
                                    .border(1.dp, KaplanWarningAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                                    .testTag("card_keyway_missing_inputs")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Eksik Veriler — Hesaplama İçin Gereken Bilgiler:", color = KaplanWarningAmber, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    result.missingInputs.forEach { item ->
                                        Text("• $item", color = Color(0xFFFDE68A), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // ====================================================
                // METALLIC / ORANGE STANDARD INFO BAR ("Kullanılan Standart: DIN 6885-A")
                // ====================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF17191F), Color(0xFF0E1014), Color(0xFF17191F))
                            )
                        )
                        .border(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        .clickable { activeKeywayTab = 1 }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("banner_keyway_used_standard")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(19.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kullanılan Standart: ${result.keyType.shortCode}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "Ölçü/Tolerans: DIN 6885-1 / ISO 773 • Mukavemet: Roloff/Matek & DIN 6892-1",
                                color = Color(0xFFD4D8DF),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // ====================================================
                // BOTTOM ACTION ROW (Favorilere Ekle | Paylaş | PDF Rapor + Kaydet | PNG)
                // ====================================================
                KeywayReferenceActionRow(
                    isFavorite = isKeywayFav,
                    isSaved = isSaved,
                    canExport = result.matchedStandard != null,
                    onToggleFavorite = toggleFavoriteAction,
                    onShare = shareAction,
                    onGeneratePdf = exportPdfAction,
                    onSaveHistory = saveHistoryAction,
                    onExportPng = exportPngAction
                )
            }

            1 -> {
                KeywayStandardsTabContent(
                    currentDiameterMm = dMm,
                    selectedKeyType = selectedKeyType,
                    onSelectKeyType = {
                        selectedKeyType = it
                        isSaved = false
                    },
                    onApplyStandardDiameter = { newD ->
                        onShaftDiameterChange(fmtKClean(newD))
                        hasCustomWidthOverride = false
                        hasCustomHeightOverride = false
                        isSaved = false
                        activeKeywayTab = 0
                    }
                )
            }

            2 -> {
                KeywayDrawingTabContent(
                    result = result,
                    onExportPng = exportPngAction,
                    onExportPdf = exportPdfAction
                )
            }

            else -> {
                KeywayReportTabContent(
                    result = result,
                    isSaved = isSaved,
                    isFavorite = isKeywayFav,
                    onSaveHistory = saveHistoryAction,
                    onToggleFavorite = toggleFavoriteAction,
                    onShare = shareAction,
                    onGeneratePdf = exportPdfAction
                )
            }
        }
    }
}

@Composable
private fun IsolatedKeywayVerificationPanel(modifier: Modifier = Modifier) {
    val scenarios = remember {
        val c45s355 = KeywayCalculator.resolvePairAllowableStresses("c45", "s355j2")
        val tauC45 = c45s355?.first ?: 74.0
        val sigS355 = c45s355?.second ?: 113.6
        val alPair = KeywayCalculator.resolvePairAllowableStresses("c35", "al6061t6")
        listOf(
            "1) Ø40 mm Mil • 65 mm Göbek • 300 N·m (C45 / S355J2)" to KeywayCalculator.calculate(
                shaftDiameterMm = 40.0,
                torqueNm = 300.0,
                allowableShearMpa = tauC45,
                allowableCrushingMpa = sigS355,
                hubLengthMm = 65.0
            ),
            "2) Ø50 mm Mil • 65 mm Göbek • 300 N·m (C45 / S355J2)" to KeywayCalculator.calculate(
                shaftDiameterMm = 50.0,
                torqueNm = 300.0,
                allowableShearMpa = tauC45,
                allowableCrushingMpa = sigS355,
                hubLengthMm = 65.0
            ),
            "3) Sınır Değer Ø30 mm vs Al6061 Göbek • 180 N·m" to KeywayCalculator.calculate(
                shaftDiameterMm = 30.0,
                torqueNm = 180.0,
                allowableShearMpa = alPair?.first ?: 64.0,
                allowableCrushingMpa = alPair?.second ?: 88.32,
                hubLengthMm = 45.0
            ),
            "4) Aşırı Yük Başarısızlık Senaryosu (Ø40 mm • 1800 N·m)" to KeywayCalculator.calculate(
                shaftDiameterMm = 40.0,
                torqueNm = 1800.0,
                allowableShearMpa = tauC45,
                allowableCrushingMpa = sigS355,
                hubLengthMm = 65.0
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B0C0F))
            .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Kullanıcı girişlerinden bağımsız mühendislik doğrulama matrisi:", color = Color(0xFFA1A7B3), fontSize = 10.sp)
        scenarios.forEach { (title, res) ->
            val accent = when (res.safetyTier) {
                KeywaySafetyTier.SAFE_GREEN -> KaplanSuccessGreen
                KeywaySafetyTier.LOW_MARGIN_YELLOW, KeywaySafetyTier.INCOMPLETE_YELLOW -> KaplanWarningAmber
                KeywaySafetyTier.UNSAFE_RED -> KaplanErrorRed
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF111317))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(res.safetyStatusLabel, color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    text = "Kesit: ${res.keyWidthB_Mm.toInt()}×${res.keyHeightH_Mm.toInt()}×${res.recommendedStandardLengthMm?.toInt() ?: "-"} mm | S_τ=${fmtKDec(res.shearSafetyFactor ?: 0.0)} | S_c=${fmtKDec(res.crushingSafetyFactor ?: 0.0)}",
                    color = KaplanOrangePrimary,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun StressVerificationCard(
    title: String,
    actualText: String,
    allowableText: String,
    safetyFactorText: String,
    isSafe: Boolean,
    isLowMargin: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        !isSafe -> KaplanErrorRed
        isLowMargin -> KaplanWarningAmber
        else -> KaplanSuccessGreen
    }
    val statusBadge = when {
        !isSafe -> "YETERSİZ"
        isLowMargin -> "DÜŞÜK MARJ"
        else -> "UYGUN"
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B0C0F))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, color = Color(0xFFA1A7B3), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Hesaplanan:", color = Color(0xFFD4D8DF), fontSize = 10.5.sp)
            Text(actualText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("İzin Verilen:", color = Color(0xFFD4D8DF), fontSize = 10.5.sp)
            Text(allowableText, color = Color(0xFFD4D8DF), fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Emniyet (S):", color = Color(0xFFD4D8DF), fontSize = 10.5.sp)
            Text(
                text = "$safetyFactorText • $statusBadge",
                color = if (!isSafe) Color(0xFFFCA5A5) else accentColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp
            )
        }
    }
}
