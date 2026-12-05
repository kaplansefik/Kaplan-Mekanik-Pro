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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.BearingCatalogEntity
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.BearingDimensionMatchItem
import com.example.domain.calculations.BearingDimensionMatcher
import com.example.domain.calculations.BearingDimensionSearchResult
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
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.example.ui.theme.KaplanWarningOrange
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

enum class CatalogSearchMode(val label: String) {
    DIMENSION("Ölçüden Bul"),
    CODE("Rulman Kodu"),
    BRAND_AND_TYPE("Marka & Tip")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BearingCatalogScreen(
    catalogRepository: BearingCatalogRepository,
    favoriteRepository: FavoriteRepository? = LocalFavoriteRepository.current,
    onNavigateBack: () -> Unit,
    onSelectForCalculation: ((BearingCatalogEntity) -> Unit)? = null,
    initialSearchMode: CatalogSearchMode = CatalogSearchMode.DIMENSION,
    initialSelectedBearingCode: String? = null,
    initialSelectedManufacturer: String? = null,
    initialDimD: Double? = null,
    initialDimOuterD: Double? = null,
    initialDimWidthB: Double? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Ensure offline Room catalog is populated/synced on screen open
    LaunchedEffect(Unit) {
        catalogRepository.syncVerifiedCatalog()
    }

    val favoriteKeys by remember(favoriteRepository) {
        favoriteRepository?.favoriteUniqueKeys ?: flowOf(emptySet())
    }.collectAsState(initial = emptySet())

    // 3 Search Modes
    var activeMode by remember(initialSearchMode) { mutableStateOf(initialSearchMode) }

    // Filters State
    var searchQuery by remember { mutableStateOf("") }
    var selectedManufacturer by remember { mutableStateOf("Tümü") }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var showOnlyFavorites by remember { mutableStateOf(false) }

    // Caliper Dimension Finder State
    fun formatDimPrefill(v: Double?): String = v?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    } ?: ""
    var inputD by remember(initialDimD) { mutableStateOf(formatDimPrefill(initialDimD)) }
    var inputOuterD by remember(initialDimOuterD) { mutableStateOf(formatDimPrefill(initialDimOuterD)) }
    var inputB by remember(initialDimWidthB) { mutableStateOf(formatDimPrefill(initialDimWidthB)) }
    var selectedToleranceMm by remember { mutableStateOf(0.5) }

    // Optional Operating Load/Speed Suitability Check inside Dimension Mode
    var checkOperatingConditions by remember { mutableStateOf(false) }
    var opFrKn by remember { mutableStateOf("4.5") }
    var opFaKn by remember { mutableStateOf("1.0") }
    var opRpm by remember { mutableStateOf("1500") }
    var opTargetHours by remember { mutableStateOf("20000") }

    val dVal = inputD.toDoubleOrNull()
    val outerDVal = inputOuterD.toDoubleOrNull()
    val bVal = inputB.toDoubleOrNull()

    val dbCategoryQuery = when (selectedCategory) {
        "Sabit bilyalı rulman" -> "Sabit"
        "Eğik bilyalı rulman" -> "Açısal"
        "Silindirik makaralı rulman" -> "Silindirik"
        "Konik makaralı rulman" -> "Konik"
        "Oynak makaralı rulman" -> "Oynak"
        "Eksenel rulman" -> "Eksenel"
        else -> null
    }

    // Reactive full snapshot count from Room DB for offline catalog badge
    val allCatalogBearings by catalogRepository.allBearings.collectAsState(initial = emptyList())

    // Mode 2 & 3: SQL-backed reactive query
    val sqlFilteredBearings by catalogRepository.filter(
        manufacturer = selectedManufacturer,
        category = dbCategoryQuery,
        query = if (activeMode == CatalogSearchMode.CODE) searchQuery else null
    ).collectAsState(initial = emptyList())

    // Mode 1: Real Room SQL candidate query + Smart Matcher scoring & tier separation
    var dbDimensionCandidates by remember { mutableStateOf<List<BearingCatalogEntity>>(emptyList()) }
    LaunchedEffect(dVal, outerDVal, bVal, selectedToleranceMm, selectedManufacturer, dbCategoryQuery, activeMode, allCatalogBearings.size) {
        if (activeMode == CatalogSearchMode.DIMENSION && (dVal != null || outerDVal != null || bVal != null)) {
            val wideWindow = maxOf(selectedToleranceMm, 12.0)
            dbDimensionCandidates = catalogRepository.queryDimensionCandidates(
                d = dVal,
                outerD = outerDVal,
                b = null, // keep width open in SQL stage so near-width suggestions work cleanly
                searchWindowMm = wideWindow,
                manufacturer = selectedManufacturer,
                category = dbCategoryQuery
            )
        } else {
            dbDimensionCandidates = emptyList()
        }
    }

    val dimensionMatchResult: BearingDimensionSearchResult? = remember(
        activeMode,
        dbDimensionCandidates,
        dVal,
        outerDVal,
        bVal,
        selectedToleranceMm,
        checkOperatingConditions,
        opFrKn,
        opFaKn,
        opRpm,
        opTargetHours
    ) {
        if (activeMode != CatalogSearchMode.DIMENSION) {
            null
        } else {
            BearingDimensionMatcher.matchBearings(
                catalog = dbDimensionCandidates,
                innerDiameterMm = dVal,
                outerDiameterMm = outerDVal,
                widthMm = bVal,
                toleranceMm = selectedToleranceMm,
                evaluateOperatingConditions = checkOperatingConditions,
                radialLoadFr_kN = opFrKn.toDoubleOrNull() ?: 4.5,
                axialLoadFa_kN = opFaKn.toDoubleOrNull() ?: 1.0,
                operatingRpm = opRpm.toDoubleOrNull() ?: 1500.0,
                targetHours = opTargetHours.toDoubleOrNull() ?: 20000.0
            )
        }
    }

    // Comparison Selection Tray State (up to 4 bearings)
    val selectedComparisonList = remember { mutableStateListOf<BearingCatalogEntity>() }
    var showComparisonModal by remember { mutableStateOf(false) }
    var selectedBearingForDetail by remember { mutableStateOf<BearingCatalogEntity?>(null) }

    LaunchedEffect(initialSelectedBearingCode, initialSelectedManufacturer) {
        if (!initialSelectedBearingCode.isNullOrBlank()) {
            catalogRepository.syncVerifiedCatalog()
            selectedBearingForDetail = catalogRepository.getByManufacturerAndCode(
                manufacturer = initialSelectedManufacturer,
                code = initialSelectedBearingCode
            )
        }
    }

    fun isBearingFavorited(bearing: BearingCatalogEntity): Boolean {
        return FavoriteKeyBuilder.forBearing(bearing.manufacturer, bearing.code) in favoriteKeys
    }

    fun toggleBearingFavorite(bearing: BearingCatalogEntity) {
        val repo = favoriteRepository
        if (repo == null) {
            Toast.makeText(context, "Favori servisi kullanılamıyor.", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            repo.toggleBearingFavorite(bearing)
                .onSuccess { nowFav ->
                    Toast.makeText(
                        context,
                        if (nowFav) "${bearing.code} favorilere eklendi" else "${bearing.code} favorilerden çıkarıldı",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .onFailure { err ->
                    Toast.makeText(
                        context,
                        "Favori güncellenemedi: ${err.localizedMessage ?: "Veritabanı hatası"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }
    }

    val displayedSqlBearings = remember(sqlFilteredBearings, showOnlyFavorites, favoriteKeys) {
        if (showOnlyFavorites) {
            sqlFilteredBearings.filter { isBearingFavorited(it) }
        } else {
            sqlFilteredBearings
        }
    }

    var compFr by remember { mutableStateOf("5.0") }
    var compFa by remember { mutableStateOf("1.5") }
    var compRpm by remember { mutableStateOf("1500") }

    val manufacturers = listOf(
        "Tümü",
        "SKF",
        "FAG",
        "NSK",
        "NTN",
        "TIMKEN",
        "JTEKT KOYO"
    )
    val categoryOptions = listOf(
        "Tümü",
        "Sabit bilyalı rulman",
        "Eğik bilyalı rulman",
        "Silindirik makaralı rulman",
        "Konik makaralı rulman",
        "Oynak makaralı rulman",
        "Eksenel rulman"
    )
    val toleranceOptions = listOf(0.0, 0.5, 1.0, 2.0, 5.0)

    fun toggleCompare(bearing: BearingCatalogEntity) {
        val isCompared = selectedComparisonList.any { it.id == bearing.id }
        if (isCompared) {
            selectedComparisonList.removeAll { it.id == bearing.id }
        } else if (selectedComparisonList.size >= 4) {
            Toast.makeText(context, "En fazla 4 rulman karşılaştırılabilir.", Toast.LENGTH_SHORT).show()
        } else {
            selectedComparisonList.add(bearing)
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "KAPLAN MEKANİK PRO",
                subtitle = "PROFESYONEL RULMAN KATALOĞU & AKILLI TANIMA",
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
                    // Hero Banner Matching Screen 2
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF17191F), Color(0xFF0A0B0E))
                                    )
                                )
                                .border(
                                    BorderStroke(
                                        1.5.dp,
                                        Brush.linearGradient(
                                            listOf(KaplanOrangePrimary, Color(0xFFFF8C00), KaplanOrangePrimary)
                                        )
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BearingProductVisual(
                                    isRoller = false,
                                    brandColor = KaplanOrangePrimary,
                                    modifier = Modifier.size(64.dp)
                                )

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rulman Kataloğu",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Ölçülere, seriye ve markaya göre rulman arayın, karşılaştırın ve teknik detaylarını inceleyin.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    // Offline Local Catalog Status & Last Updated Header
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Verified, contentDescription = "Çevrimdışı Doğrulanmış Katalog", tint = KaplanSuccessGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Çevrimdışı Yerel Veritabanı • ${allCatalogBearings.size} Doğrulanmış Rulman",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Güncelleme: ${BearingCatalogRepository.CATALOG_LAST_UPDATED}",
                                    color = KaplanOrangePrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Veri Kaynağı: ${BearingCatalogRepository.CATALOG_SOURCES_SUMMARY}",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // 3 Search Mode Selector Tabs
                    item {
                        if (layoutInfo.isLargeFont || layoutInfo.isNarrowPhone) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CatalogSearchMode.values().forEach { mode ->
                                    val selected = activeMode == mode
                                    val icon = when (mode) {
                                        CatalogSearchMode.DIMENSION -> Icons.Default.Straighten
                                        CatalogSearchMode.CODE -> Icons.Default.Search
                                        CatalogSearchMode.BRAND_AND_TYPE -> Icons.Default.Category
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) KaplanOrangePrimary else Color.Transparent)
                                            .clickable { activeMode = mode }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("tab_catalog_mode_${mode.name}"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (selected) Color(0xFF060709) else KaplanOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = mode.label,
                                            color = if (selected) Color(0xFF060709) else Color(0xFFD4D8DF),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0B0C0F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CatalogSearchMode.values().forEach { mode ->
                                    val selected = activeMode == mode
                                    val icon = when (mode) {
                                        CatalogSearchMode.DIMENSION -> Icons.Default.Straighten
                                        CatalogSearchMode.CODE -> Icons.Default.Search
                                        CatalogSearchMode.BRAND_AND_TYPE -> Icons.Default.Category
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) KaplanOrangePrimary else Color.Transparent)
                                            .clickable { activeMode = mode }
                                            .padding(horizontal = 6.dp, vertical = 8.dp)
                                            .testTag("tab_catalog_mode_${mode.name}"),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (selected) Color(0xFF060709) else KaplanOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = mode.label,
                                            color = if (selected) Color(0xFF060709) else Color(0xFFD4D8DF),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // MODE 1: ÖLÇÜDEN RULMAN BULMA (KUMPAS / AKILLI TANIMA)
                    // =========================================================================
                    if (activeMode == CatalogSearchMode.DIMENSION) {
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
                                            text = "Ölçüden Rulman Bulma (Kumpas Modu)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "İç çap (d), dış çap (D) ve isteğe bağlı genişlik (B) giriniz",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (inputD.isNotBlank() || inputOuterD.isNotBlank() || inputB.isNotBlank()) {
                                        TextButton(
                                            onClick = { inputD = ""; inputOuterD = ""; inputB = "" },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("Temizle", color = KaplanWarningOrange, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
                                                unitSuffix = "mm",
                                                testTag = "catalog_input_d",
                                                modifier = mod
                                            )
                                        },
                                        second = { mod ->
                                            KaplanNumberField(
                                                value = inputOuterD,
                                                onValueChange = { inputOuterD = it },
                                                label = "Dış Çap (D)",
                                                unitSuffix = "mm",
                                                testTag = "catalog_input_outer_d",
                                                modifier = mod
                                            )
                                        }
                                    )
                                    KaplanNumberField(
                                        value = inputB,
                                        onValueChange = { inputB = it },
                                        label = "Genişlik (B) *",
                                        unitSuffix = "mm",
                                        testTag = "catalog_input_b",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KaplanNumberField(
                                            value = inputD,
                                            onValueChange = { inputD = it },
                                            label = "İç Çap (d)",
                                            unitSuffix = "mm",
                                            testTag = "catalog_input_d",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KaplanNumberField(
                                            value = inputOuterD,
                                            onValueChange = { inputOuterD = it },
                                            label = "Dış Çap (D)",
                                            unitSuffix = "mm",
                                            testTag = "catalog_input_outer_d",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KaplanNumberField(
                                            value = inputB,
                                            onValueChange = { inputB = it },
                                            label = "Genişlik (B) *",
                                            unitSuffix = "mm",
                                            testTag = "catalog_input_b",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text(
                                    text = "* Genişlik (B) bilinmiyorsa boş bırakabilirsiniz; iç & dış çapa uyan tüm rulmanlar listelenir.",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 10.5.sp
                                )

                                // Quick Caliper Sample Measurements
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val presets = listOf(
                                        Triple("25", "52", "15") to "25×52×15",
                                        Triple("25", "52", "") to "25×52 (B boş)",
                                        Triple("20", "47", "14") to "20×47×14",
                                        Triple("40", "80", "18") to "40×80×18",
                                        Triple("50", "90", "23") to "50×90×23"
                                    )
                                    items(presets) { (dims, label) ->
                                        val active = inputD == dims.first && inputOuterD == dims.second && inputB == dims.third
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) KaplanOrangePrimary else Color(0xFF17191F))
                                                .border(1.dp, if (active) KaplanOrangePrimary else Color(0xFF3C414D), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    inputD = dims.first
                                                    inputOuterD = dims.second
                                                    inputB = dims.third
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (active) Color(0xFF060709) else Color(0xFFE5E7EB),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Adjustable Tolerance Chips
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Ölçüm Toleransı (± mm):",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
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
                                                ),
                                                modifier = Modifier.testTag("chip_tolerance_$tol")
                                            )
                                        }
                                    }
                                }

                                // Optional Decoupled Load & Operating Condition Check
                                HorizontalDivider(color = KaplanBorderGray)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Yük & Devir Uygunluğunu Birlikte Değerlendir",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Ölçü eşleşmesini çalışma şartlarından ayrı kontrol eder",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.sp
                                        )
                                    }
                                    Switch(
                                        checked = checkOperatingConditions,
                                        onCheckedChange = { checkOperatingConditions = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF060709),
                                            checkedTrackColor = KaplanOrangePrimary,
                                            uncheckedThumbColor = Color(0xFFD4D8DF),
                                            uncheckedTrackColor = Color(0xFF23262E)
                                        ),
                                        modifier = Modifier.testTag("switch_dimension_op_check")
                                    )
                                }

                                AnimatedVisibility(visible = checkOperatingConditions) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(value = opFrKn, onValueChange = { opFrKn = it }, label = "Fr", unitSuffix = "kN", testTag = "dim_op_fr", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(value = opFaKn, onValueChange = { opFaKn = it }, label = "Fa", unitSuffix = "kN", testTag = "dim_op_fa", modifier = mod)
                                            }
                                        )
                                        ResponsiveTwoColumnPair(
                                            first = { mod ->
                                                KaplanNumberField(value = opRpm, onValueChange = { opRpm = it }, label = "Devir", unitSuffix = "RPM", testTag = "dim_op_rpm", modifier = mod)
                                            },
                                            second = { mod ->
                                                KaplanNumberField(value = opTargetHours, onValueChange = { opTargetHours = it }, label = "Hedef", unitSuffix = "sa", testTag = "dim_op_hours", modifier = mod)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // MODE 2: RULMAN KODUNA GÖRE ARA
                // =========================================================================
                if (activeMode == CatalogSearchMode.CODE) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Rulman kodu, seri veya marka ara (Örn: 6204, 6305, 30205, KOYO, SKF 6205)...",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 12.5.sp
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary, modifier = Modifier.size(22.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_bearing_catalog")
                        )
                    }
                }

                // =========================================================================
                // BRAND & TYPE FILTER CHIPS (Always shown in BRAND_AND_TYPE, compact in others)
                // =========================================================================
                item {
                    KaplanMetallicCard(
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Marka Filtresi (6 Üretici):",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (favoriteRepository != null && activeMode != CatalogSearchMode.DIMENSION) {
                                        val favBearingCount = favoriteKeys.count { it.startsWith("BEARING|") }
                                        FilterChip(
                                            selected = showOnlyFavorites,
                                            onClick = { showOnlyFavorites = !showOnlyFavorites },
                                            label = {
                                                Text(
                                                    text = "Favoriler ($favBearingCount)",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = KaplanWarningAmber,
                                                selectedLabelColor = Color(0xFF060709),
                                                containerColor = Color(0xFF17191F),
                                                labelColor = KaplanWarningAmber
                                            ),
                                            modifier = Modifier.testTag("chip_bearing_favorites_only")
                                        )
                                    }
                                    Text(
                                        text = if (selectedManufacturer == "Tümü" || selectedManufacturer == "Tüm Üreticiler") "Tüm Markalar" else selectedManufacturer,
                                        color = KaplanOrangePrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(manufacturers) { man ->
                                    val mappedMan = when (man) {
                                        "Tüm Üreticiler" -> "Tümü"
                                        "FAG / Schaeffler" -> "FAG"
                                        "KOYO / JTEKT", "JTEKT KOYO" -> "KOYO / JTEKT"
                                        else -> man
                                    }
                                    val isSel = selectedManufacturer == mappedMan || (man == "Tüm Üreticiler" && selectedManufacturer == "Tümü")
                                    val badgeColor = bearingBrandColor(mappedMan)
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSel) KaplanOrangePrimary else Color(0xFF17191F)
                                        ),
                                        border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) Color(0xFFFFD54F) else Color(0xFF3C414D)),
                                        modifier = Modifier
                                            .clickable { selectedManufacturer = mappedMan }
                                            .testTag("manufacturer_chip_$man")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSel) Color(0xFF060709) else badgeColor)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = man,
                                                color = if (isSel) Color(0xFF060709) else Color(0xFFD4D8DF),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            )
                                            if (isSel) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF060709), modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeMode == CatalogSearchMode.BRAND_AND_TYPE || selectedCategory != "Tümü") {
                                Text(
                                    text = "Rulman Tipi:",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(categoryOptions) { catOption ->
                                        val isSelected = selectedCategory == catOption
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedCategory = catOption },
                                            label = {
                                                Text(
                                                    text = catOption,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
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
                        }
                    }
                }

                // =========================================================================
                // RESULTS SECTION
                // =========================================================================
                if (activeMode == CatalogSearchMode.DIMENSION && dimensionMatchResult != null) {
                    if (!dimensionMatchResult.hasDimensionInputs) {
                        item {
                            KaplanMetallicCard(
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Straighten, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(32.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Kumpas Ölçülerini Giriniz (d, D ve isteğe bağlı B)",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Ölçü girildiğinde yerel katalog veritabanı sorgulanarak tam eşleşmeler öncelikli, yakın ölçüler ayrı bölümde listelenir.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        // Status summary banner
                        item {
                            val exactEmpty = dimensionMatchResult.exactMatches.isEmpty()
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (exactEmpty) Color(0xFF451A03).copy(alpha = 0.65f) else Color(0xFF064E3B).copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, if (exactEmpty) KaplanWarningAmber else KaplanSuccessGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("banner_dimension_match_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (exactEmpty) Icons.Default.Warning else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (exactEmpty) KaplanWarningAmber else KaplanSuccessGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = dimensionMatchResult.statusMessage,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // A. EXACT MATCHES SECTION
                        if (dimensionMatchResult.exactMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (dimensionMatchResult.widthProvided) {
                                        "Tam Ölçü Eşleşmeleri (${dimensionMatchResult.exactMatches.size})"
                                    } else {
                                        "Girilen Çaplara Uyan Rulmanlar (${dimensionMatchResult.exactMatches.size})"
                                    },
                                    color = KaplanSuccessGreen,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("header_exact_matches")
                                )
                            }

                            responsiveGridItems(
                                items = dimensionMatchResult.exactMatches,
                                columns = columnCount,
                                horizontalSpacing = 10.dp
                            ) { match ->
                                BearingResultCard(
                                    bearing = match.bearing,
                                    isCompared = selectedComparisonList.any { it.id == match.bearing.id },
                                    isFavorite = isBearingFavorited(match.bearing),
                                    matchInfo = match,
                                    onFavoriteToggle = { toggleBearingFavorite(match.bearing) },
                                    onCompareToggle = { toggleCompare(match.bearing) },
                                    onOpenDetails = { selectedBearingForDetail = match.bearing },
                                    onSelectForCalculation = { onSelectForCalculation?.invoke(match.bearing) }
                                )
                            }
                        }

                        // B. NEAR / TOLERANCE MATCHES SECTION (Strictly separated!)
                        if (dimensionMatchResult.nearMatches.isNotEmpty()) {
                            item {
                                Column(modifier = Modifier.padding(top = 6.dp)) {
                                    Text(
                                        text = "Yakın Ölçü Eşleşmeleri — Tam Eşleşme Değildir (${dimensionMatchResult.nearMatches.size})",
                                        color = KaplanWarningAmber,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.testTag("header_near_matches")
                                    )
                                    Text(
                                        text = "Aşağıdaki rulmanlar tolerans içi veya yakın ölçülüdür; montaj öncesi Δd / ΔD / ΔB farklarını kontrol ediniz.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            responsiveGridItems(
                                items = dimensionMatchResult.nearMatches,
                                columns = columnCount,
                                horizontalSpacing = 10.dp
                            ) { match ->
                                BearingResultCard(
                                    bearing = match.bearing,
                                    isCompared = selectedComparisonList.any { it.id == match.bearing.id },
                                    isFavorite = isBearingFavorited(match.bearing),
                                    matchInfo = match,
                                    onFavoriteToggle = { toggleBearingFavorite(match.bearing) },
                                    onCompareToggle = { toggleCompare(match.bearing) },
                                    onOpenDetails = { selectedBearingForDetail = match.bearing },
                                    onSelectForCalculation = { onSelectForCalculation?.invoke(match.bearing) }
                                )
                            }
                        }
                    }
                } else {
                    // CODE SEARCH OR BRAND & TYPE MODE RESULTS
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Doğrulanmış Rulmanlar (${displayedSqlBearings.size})",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ISO 15 / ISO 76 / ISO 281",
                                color = Color(0xFF7D8594),
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    if (displayedSqlBearings.isEmpty()) {
                        item {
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
                                    Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF7D8594), modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (showOnlyFavorites) "Henüz favori rulman eklenmedi." else "Kriterlere uygun rulman bulunamadı.",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (showOnlyFavorites) "Rulman kartlarındaki kalp simgesine dokunarak favorilere ekleyebilirsiniz." else "Katalogda bulunmayan rulman kodu veya teknik değer üretilmez. Filtreleri değiştirerek tekrar arayabilirsiniz.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        responsiveGridItems(
                            items = displayedSqlBearings,
                            columns = columnCount,
                            horizontalSpacing = 10.dp,
                            key = { it.id }
                        ) { bearing ->
                            BearingResultCard(
                                bearing = bearing,
                                isCompared = selectedComparisonList.any { it.id == bearing.id },
                                isFavorite = isBearingFavorited(bearing),
                                matchInfo = null,
                                onFavoriteToggle = { toggleBearingFavorite(bearing) },
                                onCompareToggle = { toggleCompare(bearing) },
                                onOpenDetails = { selectedBearingForDetail = bearing },
                                onSelectForCalculation = { onSelectForCalculation?.invoke(bearing) }
                            )
                        }
                    }
                }
            }
        }

        // Comparison Selection Tray
        if (selectedComparisonList.isNotEmpty()) {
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
                    Column(modifier = Modifier.widthIn(min = 160.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Compare, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${selectedComparisonList.size}/4 Rulman Seçildi",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        Text(
                            text = selectedComparisonList.joinToString(", ") { "${it.manufacturer} ${it.code}" },
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.5.sp,
                            maxLines = 2
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { selectedComparisonList.clear() },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Temizle", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                        }

                        Button(
                            onClick = { showComparisonModal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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

    selectedBearingForDetail?.let { bearing ->
        BearingDetailDialog(
            bearing = bearing,
            isFavorite = isBearingFavorited(bearing),
            onToggleFavorite = { toggleBearingFavorite(bearing) },
            onDismiss = { selectedBearingForDetail = null },
            onUseInCalculation = {
                selectedBearingForDetail = null
                onSelectForCalculation?.invoke(bearing)
            }
        )
    }

    if (showComparisonModal) {
        BearingComparisonDialog(
            bearings = selectedComparisonList,
            frInput = compFr,
            faInput = compFa,
            rpmInput = compRpm,
            onFrChange = { compFr = it },
            onFaChange = { compFa = it },
            onRpmChange = { compRpm = it },
            onDismiss = { showComparisonModal = false },
            onSelectForCalculation = { bearing ->
                showComparisonModal = false
                onSelectForCalculation?.invoke(bearing)
            }
        )
    }
}
