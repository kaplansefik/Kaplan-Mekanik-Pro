package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.SealCatalogEntity
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.data.repository.SealCatalogSeedData
import com.example.domain.calculations.SealApplicationType
import com.example.domain.calculations.SealDimensionMatchItem
import com.example.domain.calculations.SealDimensionSearchResult
import com.example.domain.calculations.SealDimensionUnit
import com.example.domain.calculations.SealEnvironment
import com.example.domain.calculations.SealFluidType
import com.example.domain.calculations.SealMaterialFilter
import com.example.domain.calculations.SealOperatingConditionInput
import com.example.domain.calculations.SealOperatingSuitability
import com.example.domain.calculations.SealSearchEngine
import com.example.domain.calculations.SealShaftSurface
import com.example.domain.calculations.SealSuitabilityLevel
import com.example.domain.calculations.SealTypeFilter
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.components.responsiveGridItems
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.launch

enum class SealCatalogTab(val label: String) {
    DIMENSION("Ölçüden Bul"),
    CODE("Keçe Koduna Göre Ara"),
    BRAND_AND_TYPE("Marka ve Tip"),
    OPERATING_CONDITION("Çalışma Koşuluna Göre Seç"),
    FAVORITES("Favoriler")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SealCatalogScreen(
    sealRepository: SealCatalogRepository,
    favoriteRepository: FavoriteRepository? = LocalFavoriteRepository.current,
    onNavigateBack: () -> Unit,
    initialTab: SealCatalogTab = SealCatalogTab.DIMENSION,
    initialSelectedSealCode: String? = null,
    initialSelectedManufacturer: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        sealRepository.syncVerifiedCatalog()
        favoriteRepository?.syncLegacyFavoritesSafe()
    }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    // Caliper dimension inputs (Tab 1)
    var inputD by remember { mutableStateOf("35") }
    var inputOuterD by remember { mutableStateOf("52") }
    var inputB by remember { mutableStateOf("7") }
    var selectedDimUnit by remember { mutableStateOf(SealDimensionUnit.MM) }
    var committedDText by remember { mutableStateOf("35") }
    var committedOuterDText by remember { mutableStateOf("52") }
    var committedBText by remember { mutableStateOf("7") }
    var selectedToleranceMm by remember { mutableStateOf(0.5) }
    var evaluateOpInDimensionTab by remember { mutableStateOf(false) }

    // Code & Brand/Type/Material filters (Tabs 2 & 3)
    var codeQuery by remember { mutableStateOf("") }
    var selectedManufacturer by remember { mutableStateOf("Tüm Üreticiler") }
    var selectedTypeFilter by remember { mutableStateOf(SealTypeFilter.ALL) }
    var selectedMaterialFilter by remember { mutableStateOf(SealMaterialFilter.ALL) }

    // Operating condition inputs (Tab 4 & optional overlay in Tab 1)
    var opRpm by remember { mutableStateOf("1500") }
    var opTempC by remember { mutableStateOf("80") }
    var opPressureBar by remember { mutableStateOf("0.4") }
    var opFluid by remember { mutableStateOf(SealFluidType.MINERAL_OIL) }
    var opSurface by remember { mutableStateOf(SealShaftSurface.GROUND_HARDENED_45) }
    var opEnv by remember { mutableStateOf(SealEnvironment.CLEAN_INDOOR) }
    var opApplicationType by remember { mutableStateOf(SealApplicationType.ROTARY_SHAFT) }
    var opOnlySuitable by remember { mutableStateOf(false) }
    var opOptD by remember { mutableStateOf("") }
    var opOptOuterD by remember { mutableStateOf("") }

    // Offline Room Flows
    val allSeals by sealRepository.allSeals.collectAsState(initial = emptyList())
    val favoriteSeals by sealRepository.favoriteSeals.collectAsState(initial = emptyList())

    val liveDOutcome = remember(inputD, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(inputD, "İç çap (d)", selectedDimUnit)
    }
    val liveOuterDOutcome = remember(inputOuterD, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(inputOuterD, "Dış çap (D)", selectedDimUnit)
    }
    val liveBOutcome = remember(inputB, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(inputB, "Genişlik (b)", selectedDimUnit)
    }

    val committedDOutcome = remember(committedDText, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(committedDText, "İç çap (d)", selectedDimUnit)
    }
    val committedOuterDOutcome = remember(committedOuterDText, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(committedOuterDText, "Dış çap (D)", selectedDimUnit)
    }
    val committedBOutcome = remember(committedBText, selectedDimUnit) {
        SealSearchEngine.parseDimensionField(committedBText, "Genişlik (b)", selectedDimUnit)
    }
    val committedFieldErrors = remember(committedDOutcome, committedOuterDOutcome, committedBOutcome) {
        listOfNotNull(
            committedDOutcome.errorMessage,
            committedOuterDOutcome.errorMessage,
            committedBOutcome.errorMessage
        )
    }

    // Mode 1: Query Room offline DB candidates
    var dbCandidates by remember { mutableStateOf<List<SealCatalogEntity>>(emptyList()) }
    fun triggerDimensionSearch(
        dRaw: String = inputD,
        outerDRaw: String = inputOuterD,
        bRaw: String = inputB
    ) {
        committedDText = dRaw
        committedOuterDText = outerDRaw
        committedBText = bRaw
    }

    LaunchedEffect(
        committedDOutcome,
        committedOuterDOutcome,
        committedFieldErrors,
        selectedToleranceMm,
        selectedManufacturer,
        selectedMaterialFilter,
        activeTab,
        allSeals.size
    ) {
        val dMm = committedDOutcome.valueMm
        val outerDMm = committedOuterDOutcome.valueMm
        if (activeTab == SealCatalogTab.DIMENSION && committedFieldErrors.isEmpty() && (dMm != null || outerDMm != null)) {
            val wideWindow = maxOf(selectedToleranceMm, 6.0)
            dbCandidates = sealRepository.queryDimensionCandidates(
                d = dMm,
                outerD = outerDMm,
                b = null, // keep width open so near-width suggestions are included cleanly
                searchWindowMm = wideWindow,
                manufacturer = selectedManufacturer,
                material = selectedMaterialFilter.dbValue
            )
        } else {
            dbCandidates = emptyList()
        }
    }

    val operatingConditionInput = remember(opRpm, opTempC, opPressureBar, opFluid, opSurface, opEnv, opApplicationType) {
        fun parseOrFlagInvalid(raw: String): Double? {
            if (raw.isBlank()) return null
            return SealSearchEngine.parseNumericInput(raw) ?: Double.NaN
        }
        SealOperatingConditionInput(
            rpm = parseOrFlagInvalid(opRpm),
            temperatureC = parseOrFlagInvalid(opTempC),
            pressureBar = parseOrFlagInvalid(opPressureBar),
            fluid = opFluid,
            shaftSurface = opSurface,
            environment = opEnv,
            applicationType = opApplicationType
        )
    }

    val dimensionResult: SealDimensionSearchResult? = remember(
        activeTab,
        dbCandidates,
        committedDOutcome,
        committedOuterDOutcome,
        committedBOutcome,
        committedFieldErrors,
        selectedToleranceMm,
        selectedTypeFilter,
        evaluateOpInDimensionTab,
        operatingConditionInput
    ) {
        if (activeTab != SealCatalogTab.DIMENSION) null
        else if (committedFieldErrors.isNotEmpty()) {
            SealDimensionSearchResult(
                hasValidSearchRequest = false,
                missingInputs = emptyList(),
                validationErrors = committedFieldErrors,
                widthProvided = !committedBOutcome.isEmpty,
                toleranceMm = selectedToleranceMm,
                exactMatches = emptyList(),
                nearMatches = emptyList(),
                statusMessage = committedFieldErrors.joinToString(" ")
            )
        } else {
            val filteredCandidates = dbCandidates.filter { SealSearchEngine.matchesSealType(it, selectedTypeFilter) }
            SealSearchEngine.searchByDimensions(
                catalog = filteredCandidates,
                innerDiameterMm = committedDOutcome.valueMm,
                outerDiameterMm = committedOuterDOutcome.valueMm,
                widthMm = committedBOutcome.valueMm,
                toleranceMm = selectedToleranceMm,
                evaluateConditions = evaluateOpInDimensionTab,
                conditions = operatingConditionInput
            )
        }
    }

    // Tabs 2 & 3 filtered list from offline Room snapshot
    val codeAndBrandResults = remember(allSeals, activeTab, codeQuery, selectedManufacturer, selectedTypeFilter, selectedMaterialFilter) {
        allSeals.filter { seal ->
            SealSearchEngine.matchesAllFilters(
                seal = seal,
                manufacturer = selectedManufacturer,
                typeFilter = selectedTypeFilter,
                materialFilter = selectedMaterialFilter,
                query = if (activeTab == SealCatalogTab.CODE) codeQuery else null
            )
        }
    }

    val opFilterValidationError = remember(opOptD, opOptOuterD) {
        val dParsed = SealSearchEngine.parseNumericInput(opOptD)
        val outerParsed = SealSearchEngine.parseNumericInput(opOptOuterD)
        when {
            opOptD.isNotBlank() && (dParsed == null || dParsed <= 0.0) ->
                "Opsiyonel iç çap (d) 0'dan büyük geçerli bir sayı olmalıdır."
            opOptOuterD.isNotBlank() && (outerParsed == null || outerParsed <= 0.0) ->
                "Opsiyonel dış çap (D) 0'dan büyük geçerli bir sayı olmalıdır."
            dParsed != null && outerParsed != null && dParsed >= outerParsed ->
                "Opsiyonel iç çap (d), dış çaptan (D) küçük olmalıdır."
            else -> null
        }
    }

    // Tab 4 Operating Condition evaluation list
    val operatingConditionResults: List<Pair<SealCatalogEntity, SealOperatingSuitability>> = remember(
        allSeals,
        activeTab,
        operatingConditionInput,
        opOnlySuitable,
        opOptD,
        opOptOuterD,
        opFilterValidationError,
        selectedManufacturer,
        selectedTypeFilter,
        selectedMaterialFilter
    ) {
        if (activeTab != SealCatalogTab.OPERATING_CONDITION || opFilterValidationError != null) emptyList()
        else {
            val filterD = SealSearchEngine.parseNumericInput(opOptD)
            val filterOuterD = SealSearchEngine.parseNumericInput(opOptOuterD)
            allSeals.asSequence()
                .filter { seal ->
                    SealSearchEngine.matchesAllFilters(
                        seal = seal,
                        manufacturer = selectedManufacturer,
                        typeFilter = selectedTypeFilter,
                        materialFilter = selectedMaterialFilter
                    )
                }
                .filter { seal ->
                    (filterD == null || kotlin.math.abs(seal.innerDiameterMm - filterD) <= 0.05) &&
                        (filterOuterD == null || kotlin.math.abs(seal.outerDiameterMm - filterOuterD) <= 0.05)
                }
                .map { seal -> seal to SealSearchEngine.evaluateOperatingSuitability(seal, operatingConditionInput) }
                .filter { (_, suit) ->
                    !opOnlySuitable || suit.level == SealSuitabilityLevel.SUITABLE || suit.level == SealSuitabilityLevel.SUITABLE_WITH_NOTES
                }
                .sortedWith(
                    compareBy<Pair<SealCatalogEntity, SealOperatingSuitability>> { it.second.level.ordinal }
                        .thenBy { it.first.innerDiameterMm }
                        .thenBy { it.first.manufacturer }
                )
                .toList()
        }
    }

    // Comparison & Detail states
    val comparisonList = remember { mutableStateListOf<SealCatalogEntity>() }
    var showComparisonModal by remember { mutableStateOf(false) }
    var detailSeal by remember { mutableStateOf<SealCatalogEntity?>(null) }

    LaunchedEffect(initialSelectedSealCode, initialSelectedManufacturer) {
        if (!initialSelectedSealCode.isNullOrBlank()) {
            sealRepository.syncVerifiedCatalog()
            detailSeal = sealRepository.getByManufacturerAndCode(
                manufacturer = initialSelectedManufacturer,
                code = initialSelectedSealCode
            )
        }
    }

    val manufacturers = listOf(
        "Tüm Üreticiler",
        "SKF",
        "Freudenberg / Simrit",
        "NOK",
        "Trelleborg",
        "Corteco",
        "Dichtomatik"
    )
    val toleranceOptions = listOf(0.0, 0.5, 1.0, 2.0, 5.0)

    fun toggleCompare(seal: SealCatalogEntity) {
        val exists = comparisonList.any { it.id == seal.id }
        if (exists) {
            comparisonList.removeAll { it.id == seal.id }
        } else if (comparisonList.size >= 4) {
            Toast.makeText(context, "En fazla 4 keçe karşılaştırılabilir.", Toast.LENGTH_SHORT).show()
        } else {
            comparisonList.add(seal)
        }
    }

    fun toggleFavorite(seal: SealCatalogEntity) {
        scope.launch {
            if (favoriteRepository != null) {
                favoriteRepository.toggleSealFavorite(seal)
                    .onSuccess { nowFav ->
                        if (detailSeal?.id == seal.id) {
                            detailSeal = seal.copy(isFavorite = nowFav)
                        }
                        Toast.makeText(
                            context,
                            if (nowFav) "Keçe favorilere eklendi" else "Keçe favorilerden çıkarıldı",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(
                            context,
                            "Favori kaydedilemedi: ${err.localizedMessage ?: "Veritabanı hatası"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            } else {
                try {
                    val nowFav = !seal.isFavorite
                    sealRepository.setFavorite(seal.id, nowFav)
                    if (detailSeal?.id == seal.id) {
                        detailSeal = seal.copy(isFavorite = nowFav)
                    }
                } catch (e: Throwable) {
                    Toast.makeText(context, "Favori kaydedilemedi: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "KAPLAN MEKANİK PRO",
                subtitle = "PROFESYONEL KEÇE KATALOĞU & AKILLI KEÇE BULUCU",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            val layoutInfo = LocalKaplanLayoutInfo.current
            val columnCount = layoutInfo.cardGridColumns

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Offline Room DB status card
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = "Çevrimdışı Keçe DB", tint = KaplanSuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Çevrimdışı Keçe Veritabanı • ${allSeals.size} Doğrulanmış Keçe",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Güncelleme: ${SealCatalogSeedData.CATALOG_LAST_UPDATED}",
                                    color = KaplanOrangePrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Kaynak: ${SealCatalogSeedData.CATALOG_SOURCES_SUMMARY}",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }

                    // 5 Horizontal Scrollable Navigation Tabs
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SealCatalogTab.values()) { tab ->
                                val selected = activeTab == tab
                                val icon = when (tab) {
                                    SealCatalogTab.DIMENSION -> Icons.Default.Straighten
                                    SealCatalogTab.CODE -> Icons.Default.Search
                                    SealCatalogTab.BRAND_AND_TYPE -> Icons.Default.Category
                                    SealCatalogTab.OPERATING_CONDITION -> Icons.Default.SettingsInputComponent
                                    SealCatalogTab.FAVORITES -> Icons.Default.Bookmark
                                }
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) KaplanOrangePrimary else Color(0xFF17191F))
                                        .border(1.dp, if (selected) KaplanOrangePrimary else Color(0xFF3C414D), RoundedCornerShape(10.dp))
                                        .clickable { activeTab = tab }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("tab_seal_${tab.name}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) Color(0xFF060709) else KaplanOrangePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val badgeSuffix = if (tab == SealCatalogTab.FAVORITES && favoriteSeals.isNotEmpty()) " (${favoriteSeals.size})" else ""
                                    Text(
                                        text = "${tab.label}$badgeSuffix",
                                        color = if (selected) Color(0xFF060709) else Color(0xFFD4D8DF),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // TAB 1: ÖLÇÜDEN BUL (CALIPER DIMENSION FINDER)
                    // =========================================================================
                    if (activeTab == SealCatalogTab.DIMENSION) {
                        item {
                            KaplanMetallicCard(
                                accentColor = KaplanOrangePrimary,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Ölçüden Keçe Bulma (Kumpas Modu)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "İç çap (d), dış çap (D) ve isteğe bağlı genişlik (b) giriniz",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (inputD.isNotBlank() || inputOuterD.isNotBlank() || inputB.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                inputD = ""; inputOuterD = ""; inputB = ""
                                                triggerDimensionSearch("", "", "")
                                            }
                                        ) {
                                            Text("Temizle", color = KaplanWarningOrange, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Dimension unit selector (mm / cm / in / um)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Ölçü Birimi:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(SealDimensionUnit.values()) { unit ->
                                            val isSel = selectedDimUnit == unit
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedDimUnit = unit },
                                                label = { Text(unit.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = Color(0xFFD4D8DF)
                                                ),
                                                modifier = Modifier.testTag("seal_unit_${unit.name}")
                                            )
                                        }
                                    }
                                }

                                if (layoutInfo.isCompact) {
                                    ResponsiveTwoColumnPair(
                                        first = { mod ->
                                            KaplanNumberField(
                                                value = inputD,
                                                onValueChange = { inputD = it },
                                                label = "İç Çap (d)",
                                                unitSuffix = selectedDimUnit.unitSymbol,
                                                isError = liveDOutcome.isInvalid,
                                                testTag = "seal_input_d",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            KaplanNumberField(
                                                value = inputOuterD,
                                                onValueChange = { inputOuterD = it },
                                                label = "Dış Çap (D)",
                                                unitSuffix = selectedDimUnit.unitSymbol,
                                                isError = liveOuterDOutcome.isInvalid,
                                                testTag = "seal_input_outer_d",
                                                modifier = mod
                                            )
                                        }
                                    )
                                    KaplanNumberField(
                                        value = inputB,
                                        onValueChange = { inputB = it },
                                        label = "Genişlik (b)*",
                                        unitSuffix = selectedDimUnit.unitSymbol,
                                        isError = liveBOutcome.isInvalid,
                                        testTag = "seal_input_b",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KaplanNumberField(
                                            value = inputD,
                                            onValueChange = { inputD = it },
                                            label = "İç Çap (d)",
                                            unitSuffix = selectedDimUnit.unitSymbol,
                                            isError = liveDOutcome.isInvalid,
                                            testTag = "seal_input_d",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KaplanNumberField(
                                            value = inputOuterD,
                                            onValueChange = { inputOuterD = it },
                                            label = "Dış Çap (D)",
                                            unitSuffix = selectedDimUnit.unitSymbol,
                                            isError = liveOuterDOutcome.isInvalid,
                                            testTag = "seal_input_outer_d",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KaplanNumberField(
                                            value = inputB,
                                            onValueChange = { inputB = it },
                                            label = "Genişlik (b)*",
                                            unitSuffix = selectedDimUnit.unitSymbol,
                                            isError = liveBOutcome.isInvalid,
                                            testTag = "seal_input_b",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                if (selectedDimUnit != SealDimensionUnit.MM) {
                                    val convertedParts = buildList {
                                        liveDOutcome.valueMm?.let { add("d = ${SealSearchEngine.formatDim(it)} mm") }
                                        liveOuterDOutcome.valueMm?.let { add("D = ${SealSearchEngine.formatDim(it)} mm") }
                                        liveBOutcome.valueMm?.let { add("b = ${SealSearchEngine.formatDim(it)} mm") }
                                    }
                                    if (convertedParts.isNotEmpty()) {
                                        Text(
                                            text = "Milimetre karşılığı: ${convertedParts.joinToString(" • ")}",
                                            color = KaplanOrangePrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.testTag("seal_unit_conversion_preview")
                                        )
                                    }
                                }

                                Text(
                                    text = "* Genişlik (b) bilinmiyorsa boş bırakınız; iç & dış çapa uyan tüm olası keçeler listelenir.",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 10.5.sp
                                )

                                // Quick sample dimensions + Search CTA Button
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val presets = listOf(
                                            Triple("35", "52", "7") to "35×52×7",
                                            Triple("35", "52", "") to "35×52 (b boş)",
                                            Triple("25", "47", "7") to "25×47×7",
                                            Triple("40", "62", "7") to "40×62×7",
                                            Triple("50", "72", "8") to "50×72×8"
                                        )
                                        items(presets) { (dims, label) ->
                                            val active = selectedDimUnit == SealDimensionUnit.MM &&
                                                inputD == dims.first && inputOuterD == dims.second && inputB == dims.third
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (active) KaplanOrangePrimary else Color(0xFF17191F))
                                                    .border(1.dp, if (active) KaplanOrangePrimary else Color(0xFF3C414D), RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        selectedDimUnit = SealDimensionUnit.MM
                                                        inputD = dims.first
                                                        inputOuterD = dims.second
                                                        inputB = dims.third
                                                        triggerDimensionSearch(dims.first, dims.second, dims.third)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (active) Color(0xFF060709) else Color(0xFFE5E7EB),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    KaplanOrangeActionButton(
                                        text = "Keçe Ara",
                                        onClick = { triggerDimensionSearch() },
                                        icon = Icons.Default.Search,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("btn_seal_dimension_search")
                                    )
                                }

                                // Tolerance chips
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Ölçüm Toleransı (± mm):", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(toleranceOptions) { tol ->
                                            val isSel = selectedToleranceMm == tol
                                            val label = if (tol == 0.0) "Tam (0 mm)" else "±${tol} mm"
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { selectedToleranceMm = tol },
                                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = KaplanOrangePrimary,
                                                    selectedLabelColor = Color(0xFF060709),
                                                    containerColor = Color(0xFF17191F),
                                                    labelColor = Color(0xFFD4D8DF)
                                                )
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = KaplanBorderGray)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Çalışma Koşulu Uygunluğunu Birlikte Göster",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Ölçü eşleşmesini çalışma şartlarından ayrı olarak değerlendirir",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.sp
                                        )
                                    }
                                    Switch(
                                        checked = evaluateOpInDimensionTab,
                                        onCheckedChange = { evaluateOpInDimensionTab = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF060709),
                                            checkedTrackColor = KaplanOrangePrimary,
                                            uncheckedThumbColor = Color(0xFFD4D8DF),
                                            uncheckedTrackColor = Color(0xFF23262E)
                                        )
                                    )
                                }

                                AnimatedVisibility(visible = evaluateOpInDimensionTab) {
                                    val dimRpmParsed = SealSearchEngine.parseNumericInput(opRpm)
                                    val dimTempParsed = SealSearchEngine.parseNumericInput(opTempC)
                                    val dimPressureParsed = SealSearchEngine.parseNumericInput(opPressureBar)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(
                                                    value = opRpm,
                                                    onValueChange = { opRpm = it },
                                                    label = "Devir",
                                                    unitSuffix = "RPM",
                                                    isError = opRpm.isNotBlank() && (dimRpmParsed == null || dimRpmParsed < 0.0),
                                                    testTag = "seal_dim_op_rpm",
                                                    modifier = mod
                                                )
                                            },
                                            second = { mod ->
                                                KaplanNumberField(
                                                    value = opTempC,
                                                    onValueChange = { opTempC = it },
                                                    label = "Sıcaklık",
                                                    unitSuffix = "°C",
                                                    isError = opTempC.isNotBlank() && dimTempParsed == null,
                                                    testTag = "seal_dim_op_temp",
                                                    modifier = mod
                                                )
                                            }
                                        )
                                        KaplanNumberField(
                                            value = opPressureBar,
                                            onValueChange = { opPressureBar = it },
                                            label = "Basınç",
                                            unitSuffix = "bar",
                                            isError = opPressureBar.isNotBlank() && (dimPressureParsed == null || dimPressureParsed < 0.0),
                                            testTag = "seal_dim_op_pressure",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // TAB 2: KEÇE KODUNA GÖRE ARA
                // =========================================================================
                if (activeTab == SealCatalogTab.CODE) {
                    item {
                        OutlinedTextField(
                            value = codeQuery,
                            onValueChange = { codeQuery = it },
                            placeholder = {
                                Text(
                                    text = "Keçe kodu, seri, standart veya marka ara (Örn: HMS5, BASL, TC 35, DIN 3760, Varilip)...",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 12.sp
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                if (codeQuery.isNotEmpty()) {
                                    IconButton(onClick = { codeQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_seal_code_input")
                        )
                    }
                }

                // =========================================================================
                // TAB 4: ÇALIŞMA KOŞULUNA GÖRE SEÇ
                // =========================================================================
                if (activeTab == SealCatalogTab.OPERATING_CONDITION) {
                    item {
                        SealOperatingConditionsFormCard(
                            rpmInput = opRpm,
                            onRpmChange = { opRpm = it },
                            tempInput = opTempC,
                            onTempChange = { opTempC = it },
                            pressureInput = opPressureBar,
                            onPressureChange = { opPressureBar = it },
                            selectedFluid = opFluid,
                            onFluidChange = { opFluid = it },
                            selectedSurface = opSurface,
                            onSurfaceChange = { opSurface = it },
                            selectedEnvironment = opEnv,
                            onEnvironmentChange = { opEnv = it },
                            onlySuitable = opOnlySuitable,
                            onOnlySuitableChange = { opOnlySuitable = it },
                            optionalDInput = opOptD,
                            onOptionalDChange = { opOptD = it },
                            optionalOuterDInput = opOptOuterD,
                            onOptionalOuterDChange = { opOptOuterD = it },
                            selectedApplicationType = opApplicationType,
                            onApplicationTypeChange = { opApplicationType = it }
                        )
                    }
                }

                // =========================================================================
                // BRAND, TYPE & MATERIAL FILTER CARD (Shown on Tabs 1, 2, 3, 4)
                // =========================================================================
                if (activeTab != SealCatalogTab.FAVORITES) {
                    item {
                        KaplanMetallicCard(
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Marka (6 Üretici):", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(manufacturers) { man ->
                                        val isSel = selectedManufacturer == man
                                        val badgeColor = sealBrandColor(man)
                                        Card(
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSel) KaplanOrangePrimary else Color(0xFF17191F)
                                            ),
                                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) KaplanOrangePrimary else Color(0xFF3C414D)),
                                            modifier = Modifier
                                                .clickable { selectedManufacturer = man }
                                                .testTag("seal_brand_chip_$man")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isSel) Color(0xFF060709) else badgeColor))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = man,
                                                    color = if (isSel) Color(0xFF060709) else Color(0xFFD4D8DF),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.sp
                                                )
                                                if (isSel) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF060709), modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                Text("Keçe Tipi (DIN 3760 / DIN 3761 / ISO 6194):", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SealTypeFilter.values()) { tFilter ->
                                        val isSel = selectedTypeFilter == tFilter
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedTypeFilter = tFilter },
                                            label = { Text(tFilter.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = KaplanOrangePrimary,
                                                selectedLabelColor = Color(0xFF060709),
                                                containerColor = Color(0xFF17191F),
                                                labelColor = Color(0xFFD4D8DF)
                                            ),
                                            modifier = Modifier.testTag("seal_type_${tFilter.name}")
                                        )
                                    }
                                }

                                Text("Malzeme Filtresi:", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SealMaterialFilter.values()) { mFilter ->
                                        val isSel = selectedMaterialFilter == mFilter
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedMaterialFilter = mFilter },
                                            label = { Text(mFilter.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = KaplanOrangePrimary,
                                                selectedLabelColor = Color(0xFF060709),
                                                containerColor = Color(0xFF17191F),
                                                labelColor = Color(0xFFD4D8DF)
                                            ),
                                            modifier = Modifier.testTag("seal_material_${mFilter.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeTab == SealCatalogTab.BRAND_AND_TYPE) {
                        item {
                            SealStatusBanner(
                                text = "Katalog Kapsamı: Döner mil (radyal) keçeleri (DIN 3760 / DIN 3761 / ISO 6194) ve özel döner endüstriyel keçeler. O-ring, hidrolik piston/mil keçesi, bağımsız toz/sıyırıcı keçe, V-ring ve statik conta verileri bu katalogda bulunmamaktadır (üretici verisi doğrulanmadı).",
                                isWarning = true,
                                modifier = Modifier.testTag("banner_seal_catalog_scope")
                            )
                        }
                    }

                    if (activeTab == SealCatalogTab.BRAND_AND_TYPE || activeTab == SealCatalogTab.OPERATING_CONDITION) {
                        item {
                            SealMaterialReferenceDrawer()
                        }
                    }
                }

                // =========================================================================
                // RESULTS LISTING PER ACTIVE TAB
                // =========================================================================
                when (activeTab) {
                    SealCatalogTab.DIMENSION -> {
                        val res = dimensionResult
                        if (res != null) {
                            if (!res.hasValidSearchRequest) {
                                item {
                                    SealStatusBanner(
                                        text = res.statusMessage,
                                        isWarning = true,
                                        modifier = Modifier.testTag("banner_seal_missing_input")
                                    )
                                }
                            } else {
                                item {
                                    SealStatusBanner(
                                        text = res.statusMessage,
                                        isWarning = res.exactMatches.isEmpty(),
                                        modifier = Modifier.testTag("banner_seal_dim_status")
                                    )
                                }

                                if (res.exactMatches.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = if (res.widthProvided) {
                                                "Tam Ölçü Eşleşmeleri (${res.exactMatches.size})"
                                            } else {
                                                "Girilen Çaplara Uyan Keçeler (${res.exactMatches.size})"
                                            },
                                            color = KaplanSuccessGreen,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.testTag("header_seal_exact_matches")
                                        )
                                    }
                                    responsiveGridItems(
                                        items = res.exactMatches,
                                        columns = columnCount,
                                        horizontalSpacing = 10.dp
                                    ) { m ->
                                        SealResultCard(
                                            seal = m.seal,
                                            isCompared = comparisonList.any { it.id == m.seal.id },
                                            matchInfo = m,
                                            onFavoriteToggle = { toggleFavorite(m.seal) },
                                            onCompareToggle = { toggleCompare(m.seal) },
                                            onOpenDetails = { detailSeal = m.seal }
                                        )
                                    }
                                }

                                if (res.exactMatches.isEmpty() && res.nearMatches.isEmpty()) {
                                    item {
                                        SealEmptyStateCard(
                                            title = "Katalogda Uygun Ölçü Bulunamadı",
                                            message = "Girilen ölçüler ve aktif marka/tip/malzeme filtreleri için doğrulanmış keçe kaydı yok. Yeni keçe kodu üretilmez."
                                        )
                                    }
                                }

                                if (res.nearMatches.isNotEmpty()) {
                                    item {
                                        Column(modifier = Modifier.padding(top = 4.dp)) {
                                            Text(
                                                text = "Yakın Ölçü Eşleşmeleri — Tam Eşleşme Değildir (${res.nearMatches.size})",
                                                color = KaplanWarningAmber,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.testTag("header_seal_near_matches")
                                            )
                                            Text(
                                                text = "Tolerans içi veya yakın ölçülü ürünlerdir; montaj öncesi Δd / ΔD / Δb farklarını kontrol ediniz.",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    responsiveGridItems(
                                        items = res.nearMatches,
                                        columns = columnCount,
                                        horizontalSpacing = 10.dp
                                    ) { m ->
                                        SealResultCard(
                                            seal = m.seal,
                                            isCompared = comparisonList.any { it.id == m.seal.id },
                                            matchInfo = m,
                                            onFavoriteToggle = { toggleFavorite(m.seal) },
                                            onCompareToggle = { toggleCompare(m.seal) },
                                            onOpenDetails = { detailSeal = m.seal }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SealCatalogTab.CODE, SealCatalogTab.BRAND_AND_TYPE -> {
                        item {
                            Text(
                                text = "Doğrulanmış Keçe Kayıtları (${codeAndBrandResults.size})",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (codeAndBrandResults.isEmpty()) {
                            item {
                                SealEmptyStateCard(
                                    title = "Kriterlere Uygun Keçe Bulunamadı",
                                    message = "Katalogda bulunmayan kod, ölçü veya teknik veri üretilmez. Filtreleri değiştirerek yeniden deneyiniz."
                                )
                            }
                        } else {
                            responsiveGridItems(
                                items = codeAndBrandResults,
                                columns = columnCount,
                                horizontalSpacing = 10.dp,
                                key = { it.id }
                            ) { s ->
                                SealResultCard(
                                    seal = s,
                                    isCompared = comparisonList.any { it.id == s.id },
                                    onFavoriteToggle = { toggleFavorite(s) },
                                    onCompareToggle = { toggleCompare(s) },
                                    onOpenDetails = { detailSeal = s }
                                )
                            }
                        }
                    }

                    SealCatalogTab.OPERATING_CONDITION -> {
                        val errMsg = opFilterValidationError
                        if (errMsg != null) {
                            item {
                                SealStatusBanner(
                                    text = errMsg,
                                    isWarning = true,
                                    modifier = Modifier.testTag("banner_seal_op_invalid_input")
                                )
                            }
                        }
                        item {
                            Text(
                                text = "Koşula Göre Değerlendirilen Keçeler (${operatingConditionResults.size})",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (operatingConditionResults.isEmpty()) {
                            item {
                                SealEmptyStateCard(
                                    title = "Uygun Keçe Kaydı Bulunamadı",
                                    message = errMsg ?: "Girilen sıcaklık, basınç, devir ve akışkan şartlarını karşılayan kayıt yok. Filtreyi gevşetip uyarıları inceleyebilirsiniz."
                                )
                            }
                        } else {
                            responsiveGridItems(
                                items = operatingConditionResults,
                                columns = columnCount,
                                horizontalSpacing = 10.dp,
                                key = { it.first.id }
                            ) { (seal, suit) ->
                                SealResultCard(
                                    seal = seal,
                                    isCompared = comparisonList.any { it.id == seal.id },
                                    operatingSuitabilityOverride = suit,
                                    onFavoriteToggle = { toggleFavorite(seal) },
                                    onCompareToggle = { toggleCompare(seal) },
                                    onOpenDetails = { detailSeal = seal }
                                )
                            }
                        }
                    }

                    SealCatalogTab.FAVORITES -> {
                        item {
                            Text(
                                text = "Favori Keçelerim (${favoriteSeals.size})",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (favoriteSeals.isEmpty()) {
                            item {
                                SealEmptyStateCard(
                                    title = "Henüz Favori Keçe Eklenmedi",
                                    message = "Katalog kartlarındaki yer imi simgesine dokunarak sık kullandığınız keçeleri çevrimdışı veritabanına kaydedebilirsiniz."
                                )
                            }
                        } else {
                            responsiveGridItems(
                                items = favoriteSeals,
                                columns = columnCount,
                                horizontalSpacing = 10.dp,
                                key = { it.id }
                            ) { s ->
                                SealResultCard(
                                    seal = s,
                                    isCompared = comparisonList.any { it.id == s.id },
                                    onFavoriteToggle = { toggleFavorite(s) },
                                    onCompareToggle = { toggleCompare(s) },
                                    onOpenDetails = { detailSeal = s }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom comparison tray
        if (comparisonList.isNotEmpty()) {
            Surface(
                color = Color(0xFF111317),
                shadowElevation = 8.dp,
                border = BorderStroke(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.7f))
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Compare, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${comparisonList.size}/4 Keçe Seçildi",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        Text(
                            text = comparisonList.joinToString(", ") { "${it.manufacturer} ${it.code}" },
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            maxLines = 3
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { comparisonList.clear() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Temizle", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                        }
                        Button(
                            onClick = { showComparisonModal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Karşılaştır", color = Color(0xFF060709), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        }
    }

    detailSeal?.let { seal ->
        SealDetailDialog(
            seal = seal,
            onToggleFavorite = { toggleFavorite(seal) },
            onAddToCompare = {
                toggleCompare(seal)
                detailSeal = null
            },
            onDismiss = { detailSeal = null }
        )
    }

    if (showComparisonModal) {
        SealComparisonDialog(
            seals = comparisonList,
            onDismiss = { showComparisonModal = false }
        )
    }
}

@Composable
private fun SealStatusBanner(
    text: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isWarning) Color(0xFF451A03).copy(alpha = 0.65f) else Color(0xFF064E3B).copy(alpha = 0.6f)
        ),
        border = BorderStroke(1.dp, if (isWarning) KaplanWarningAmber else KaplanSuccessGreen),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isWarning) Icons.Default.Warning else Icons.Default.Check,
                contentDescription = null,
                tint = if (isWarning) KaplanWarningAmber else KaplanSuccessGreen,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SealEmptyStateCard(title: String, message: String) {
    KaplanMetallicCard(
        cornerRadius = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF7D8594), modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = message, color = Color(0xFF9CA3AF), fontSize = 11.5.sp, textAlign = TextAlign.Center)
        }
    }
}
