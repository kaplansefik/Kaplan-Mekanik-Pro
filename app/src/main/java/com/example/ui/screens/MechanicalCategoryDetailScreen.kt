package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringModuleDescriptor
import com.example.domain.platform.PlatformModuleRegistry
import com.example.ui.components.KaplanBrandWordmark
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.MechanicalToolPartThumbnail
import com.example.ui.components.kaplanBlueMetallicBorderBrush
import com.example.ui.components.kaplanCenteredContent
import com.example.ui.components.kaplanGlowingCategoryBorder
import com.example.ui.components.kaplanMetallicBorderBrush
import com.example.ui.components.kaplanOrangeAccentBorderBrush
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.Locale

private enum class MechanicalToolFilter {
    ALL,
    POPULAR,
    FAVORITES,
    RECENT
}

private val MECHANICAL_TOOL_ORDER = listOf(
    "mechanics",
    "gear",
    "reducer",
    "bearing",
    "bearing_catalog",
    "seal_catalog",
    "pulley_belt",
    "tolerance",
    "gdt"
)

private val MECHANICAL_POPULAR_PRIORITY = listOf(
    "gear",
    "bearing",
    "mechanics",
    "pulley_belt",
    "reducer",
    "tolerance"
)

private fun normalizeMechanicalModuleKey(rawKey: String): String = when (rawKey.lowercase()) {
    "keyway" -> "mechanics"
    else -> rawKey.lowercase()
}

@Composable
fun MechanicalCategoryDetailScreen(
    favoriteRepository: FavoriteRepository? = LocalFavoriteRepository.current,
    calculationRepository: CalculationRepository? = null,
    onNavigateBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    val allMechanicalTools = remember {
        val raw = PlatformModuleRegistry.activeModulesForDiscipline(EngineeringDiscipline.MECHANICAL)
        raw.sortedBy { mod ->
            val idx = MECHANICAL_TOOL_ORDER.indexOf(mod.moduleKey)
            if (idx >= 0) idx else Int.MAX_VALUE
        }
    }

    val favoritesList by remember(favoriteRepository) {
        favoriteRepository?.allFavorites ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList<FavoriteEntity>())

    val calculationHistory by remember(calculationRepository) {
        calculationRepository?.allCalculations ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList<CalculationEntity>())

    var localFavoriteKeys by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(MechanicalToolFilter.ALL) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var showFilterChips by rememberSaveable { mutableStateOf(true) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                searchQuery = spoken
            }
        }
    }

    val categoryBookmarkKey = "DISCIPLINE|${EngineeringDiscipline.MECHANICAL.id.uppercase()}"
    val isCategoryFavorited = remember(favoritesList, localFavoriteKeys, favoriteRepository) {
        if (favoriteRepository != null) {
            favoritesList.any { it.uniqueKey == categoryBookmarkKey }
        } else {
            categoryBookmarkKey in localFavoriteKeys
        }
    }

    val favoritedModuleKeys = remember(favoritesList, localFavoriteKeys, favoriteRepository) {
        if (favoriteRepository != null) {
            favoritesList.mapNotNull { fav ->
                when {
                    fav.uniqueKey.startsWith("TOOL|") -> fav.uniqueKey.removePrefix("TOOL|").lowercase()
                    else -> normalizeMechanicalModuleKey(fav.moduleKey)
                }
            }.toSet()
        } else {
            localFavoriteKeys.map { it.removePrefix("TOOL|").lowercase() }.toSet()
        }
    }

    val calculationStatsByModule = remember(calculationHistory) {
        val counts = mutableMapOf<String, Int>()
        val latestTimestamp = mutableMapOf<String, Long>()
        calculationHistory.forEach { calc ->
            val inferred = normalizeMechanicalModuleKey(
                FavoriteKeyBuilder.inferModuleKey(calc.title, calc.category)
            )
            if (inferred in MECHANICAL_TOOL_ORDER) {
                counts[inferred] = (counts[inferred] ?: 0) + 1
                val prev = latestTimestamp[inferred] ?: 0L
                if (calc.timestamp > prev) {
                    latestTimestamp[inferred] = calc.timestamp
                }
            }
        }
        counts to latestTimestamp
    }
    val usageCounts = calculationStatsByModule.first
    val latestTimestamps = calculationStatsByModule.second

    val filteredTools = remember(
        allMechanicalTools,
        selectedFilter,
        searchQuery,
        favoritedModuleKeys,
        usageCounts,
        latestTimestamps
    ) {
        val baseList = when (selectedFilter) {
            MechanicalToolFilter.ALL -> allMechanicalTools
            MechanicalToolFilter.POPULAR -> {
                allMechanicalTools
                    .sortedWith(
                        compareByDescending<EngineeringModuleDescriptor> { usageCounts[it.moduleKey] ?: 0 }
                            .thenBy { mod ->
                                val idx = MECHANICAL_POPULAR_PRIORITY.indexOf(mod.moduleKey)
                                if (idx >= 0) idx else Int.MAX_VALUE
                            }
                    )
            }
            MechanicalToolFilter.FAVORITES -> {
                allMechanicalTools.filter { it.moduleKey in favoritedModuleKeys }
            }
            MechanicalToolFilter.RECENT -> {
                allMechanicalTools
                    .filter { (latestTimestamps[it.moduleKey] ?: 0L) > 0L }
                    .sortedByDescending { latestTimestamps[it.moduleKey] ?: 0L }
            }
        }

        val q = searchQuery.trim().lowercase(Locale.forLanguageTag("tr"))
        if (q.isEmpty()) {
            baseList
        } else {
            baseList.filter { mod ->
                mod.titleTr.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    mod.subtitleTr.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    mod.standardIds.any { it.lowercase().contains(q) }
            }
        }
    }

    KaplanCarbonBackdrop(modifier = modifier.testTag("discipline_hub_screen_${EngineeringDiscipline.MECHANICAL.id}")) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. ÜST BAŞLIK (Geri Butonu + Kaplan Mekanik Pro Logosu + Favori Yıldız + Diğer)
            MechanicalCategoryTopHeader(
                isCategoryFavorited = isCategoryFavorited,
                overflowMenuExpanded = overflowMenuExpanded,
                onDismissOverflow = { overflowMenuExpanded = false },
                onNavigateBack = onNavigateBack,
                onToggleCategoryFavorite = {
                    if (favoriteRepository != null) {
                        coroutineScope.launch {
                            val result = favoriteRepository.toggleBookmark(
                                uniqueKey = categoryBookmarkKey,
                                itemType = "Mühendislik Kategorisi",
                                moduleKey = EngineeringDiscipline.MECHANICAL.id,
                                title = "1. ${EngineeringDiscipline.MECHANICAL.titleTr}",
                                subtitle = "${allMechanicalTools.size} Mekanik Mühendislik Aracı"
                            )
                            val added = result.getOrNull() ?: return@launch
                            Toast.makeText(
                                context,
                                if (added) "Kategori favorilere eklendi" else "Kategori favorilerden çıkarıldı",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        localFavoriteKeys = if (categoryBookmarkKey in localFavoriteKeys) {
                            localFavoriteKeys - categoryBookmarkKey
                        } else {
                            localFavoriteKeys + categoryBookmarkKey
                        }
                    }
                },
                onToggleOverflow = { overflowMenuExpanded = !overflowMenuExpanded },
                onMenuRoute = { route ->
                    overflowMenuExpanded = false
                    onOpenRoute(route)
                }
            )

            // ANA KAYDIRILABİLİR İÇERİK LİSTESİ
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("mechanical_tools_lazy_column"),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2. KATEGORİ TANITIM KARTI (Hero Banner: "1. Makine ve Mekanik Sistemler")
                item {
                    MechanicalHeroBanner(
                        toolCount = allMechanicalTools.size
                    )
                }

                // 3. HIZLI ERİŞİM KARTLARI (4 Kart: Araçlar, Kataloglar, Standartlar, PDF Rapor)
                item {
                    MechanicalQuickAccessCardsRow(
                        toolCount = allMechanicalTools.size,
                        onOpenTools = { onOpenRoute("mechanics") },
                        onOpenCatalogs = { onOpenRoute("materials") },
                        onOpenStandards = { onOpenRoute("standards") },
                        onOpenPdfReport = { onOpenRoute("diagrams") }
                    )
                }

                // 4. ARAMA ALANI (Arama Çubuğu + Filtreleme Simgesi)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MechanicalToolSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onToggleFilters = { showFilterChips = !showFilterChips },
                            onVoiceClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Makine aracı ara...")
                                }
                                try {
                                    voiceSearchLauncher.launch(intent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "Sesli arama bu cihazda kullanılamıyor.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )

                        // Filtre Chipleri
                        MechanicalFilterChipsRow(
                            totalCount = allMechanicalTools.size,
                            selectedFilter = selectedFilter,
                            onSelectFilter = { selectedFilter = it }
                        )
                    }
                }

                // 5. MEVCUT ARAÇLAR LİSTESİ (Referans görseldeki 9 araç)
                if (filteredTools.isEmpty()) {
                    item {
                        MechanicalEmptyFilterCard(
                            filter = selectedFilter,
                            hasSearch = searchQuery.isNotBlank(),
                            onResetFilters = {
                                searchQuery = ""
                                selectedFilter = MechanicalToolFilter.ALL
                            }
                        )
                    }
                } else {
                    items(filteredTools, key = { it.moduleKey }) { module ->
                        val isToolFavorited = module.moduleKey in favoritedModuleKeys
                        val toolBookmarkKey = "TOOL|${module.moduleKey.uppercase()}"
                        val usageCount = usageCounts[module.moduleKey] ?: 0

                        MechanicalToolCard(
                            descriptor = module,
                            isFavorited = isToolFavorited,
                            usageCount = usageCount,
                            onToggleFavorite = {
                                if (favoriteRepository != null) {
                                    coroutineScope.launch {
                                        val result = favoriteRepository.toggleBookmark(
                                            uniqueKey = toolBookmarkKey,
                                            itemType = FavoriteKeyBuilder.itemTypeForModuleKey(module.moduleKey),
                                            moduleKey = module.moduleKey,
                                            title = module.titleTr,
                                            subtitle = module.subtitleTr
                                        )
                                        val added = result.getOrNull() ?: return@launch
                                        Toast.makeText(
                                            context,
                                            if (added) "${module.titleTr} favorilere eklendi" else "${module.titleTr} favorilerden çıkarıldı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    localFavoriteKeys = if (toolBookmarkKey in localFavoriteKeys) {
                                        localFavoriteKeys - toolBookmarkKey
                                    } else {
                                        localFavoriteKeys + toolBookmarkKey
                                    }
                                }
                            },
                            onOpenTool = { module.route?.let(onOpenRoute) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MechanicalCategoryTopHeader(
    isCategoryFavorited: Boolean,
    overflowMenuExpanded: Boolean,
    onDismissOverflow: () -> Unit,
    onNavigateBack: () -> Unit,
    onToggleCategoryFavorite: () -> Unit,
    onToggleOverflow: () -> Unit,
    onMenuRoute: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mech_cat_top_header")
    ) {
        Surface(
            color = Color(0xFF07080B),
            border = BorderStroke(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("btn_category_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                        contentDescription = "KAPLAN MEKANİK PRO",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("mech_header_logo")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    KaplanBrandWordmark(
                        primaryFontSize = 17.sp,
                        secondaryFontSize = 9.5.sp,
                        stacked = true
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleCategoryFavorite,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("btn_category_favorite")
                    ) {
                        Icon(
                            imageVector = if (isCategoryFavorited) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Kategoriyi Favorilere Ekle",
                            tint = if (isCategoryFavorited) Color(0xFFFFC107) else Color(0xFFFFB300),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = onToggleOverflow,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_category_more")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Diğer İşlemler",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = overflowMenuExpanded,
                            onDismissRequest = onDismissOverflow,
                            containerColor = Color(0xFF121418)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Hesaplama Geçmişi", color = Color.White, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, tint = KaplanOrangePrimary) },
                                onClick = { onMenuRoute("history") }
                            )
                            DropdownMenuItem(
                                text = { Text("Standartlar (ISO/DIN/TS)", color = Color.White, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = KaplanMetallicSilver) },
                                onClick = { onMenuRoute("standards") }
                            )
                            DropdownMenuItem(
                                text = { Text("Malzeme Kütüphanesi", color = Color.White, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null, tint = KaplanOrangePrimary) },
                                onClick = { onMenuRoute("materials") }
                            )
                            DropdownMenuItem(
                                text = { Text("Birim Dönüştürücü", color = Color.White, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, tint = KaplanMetallicSilver) },
                                onClick = { onMenuRoute("unit_converter") }
                            )
                        }
                    }
                }
            }
        }

        // Turuncu neon çizgi
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            KaplanOrangePrimary,
                            KaplanOrangeGlow,
                            KaplanOrangePrimary,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun MechanicalHeroBanner(toolCount: Int) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color(0xFF0C0D10),
        border = BorderStroke(1.3.dp, kaplanGlowingCategoryBorder(KaplanOrangePrimary)),
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clip(shape)
            .testTag("mech_cat_hero_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sol taraf: 3D Dişli Grubu İllüstrasyonu
                Box(
                    modifier = Modifier
                        .size(80.dp, 80.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.40f
                        val cy = size.height * 0.55f
                        // Büyük dişli
                        drawCircle(
                            brush = Brush.linearGradient(listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF373B42))),
                            radius = size.minDimension * 0.38f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(color = Color(0xFF0A0B0E), radius = size.minDimension * 0.16f, center = Offset(cx, cy))

                        // Küçük meshing dişli
                        val cx2 = size.width * 0.76f
                        val cy2 = size.height * 0.32f
                        drawCircle(
                            brush = Brush.linearGradient(listOf(Color(0xFFE5E7EB), Color(0xFF6B7280), Color(0xFF22252C))),
                            radius = size.minDimension * 0.26f,
                            center = Offset(cx2, cy2)
                        )
                        drawCircle(color = Color(0xFF0A0B0E), radius = size.minDimension * 0.10f, center = Offset(cx2, cy2))
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Sağ taraf: Kategori Başlığı ve Açıklaması
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "1. Makine ve Mekanik Sistemler",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Dişli, redüktör, rulman, mil, şaft, kama, keçe ve mekanik tasarım hesaplamaları",
                        color = Color(0xFFD1D5DB),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$toolCount Mühendislik Aracı",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MechanicalQuickAccessCardsRow(
    toolCount: Int,
    onOpenTools: () -> Unit,
    onOpenCatalogs: () -> Unit,
    onOpenStandards: () -> Unit,
    onOpenPdfReport: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0B0C0F).copy(alpha = 0.96f),
        border = BorderStroke(1.dp, kaplanMetallicBorderBrush(0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mech_bottom_quick_access")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MechanicalQuickAccessCardItem(
                label = "${toolCount} Araç",
                icon = Icons.Default.Calculate,
                testTag = "mech_quick_calc",
                onClick = onOpenTools,
                modifier = Modifier.weight(1f)
            )

            MechanicalQuickAccessCardItem(
                label = "Kataloglar",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                testTag = "mech_quick_tables",
                onClick = onOpenCatalogs,
                modifier = Modifier.weight(1f)
            )

            MechanicalQuickAccessCardItem(
                label = "Standartlar",
                icon = Icons.Default.Layers,
                testTag = "mech_quick_standards",
                onClick = onOpenStandards,
                modifier = Modifier.weight(1f)
            )

            MechanicalQuickAccessCardItem(
                label = "PDF Rapor",
                icon = Icons.Default.PictureAsPdf,
                testTag = "mech_quick_design_guide",
                onClick = onOpenPdfReport,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MechanicalQuickAccessCardItem(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF14161B),
        border = BorderStroke(1.dp, Color(0xFF2D3139)),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MechanicalToolSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onToggleFilters: () -> Unit,
    onVoiceClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFF0E1014),
        border = BorderStroke(1.2.dp, kaplanOrangeAccentBorderBrush(0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Ara",
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Bu kategoride ara...",
                        color = Color(0xFF9CA3AF),
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(KaplanOrangePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_tool_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("btn_clear_category_search")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Temizle",
                        tint = Color(0xFFD4D8DF),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("btn_voice_category_search")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Sesli Arama",
                    tint = Color(0xFFD4D8DF),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onToggleFilters,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Filtreler",
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MechanicalFilterChipsRow(
    totalCount: Int,
    selectedFilter: MechanicalToolFilter,
    onSelectFilter: (MechanicalToolFilter) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MechanicalFilterChip(
            label = "Tümü ($totalCount)",
            icon = Icons.Default.Layers,
            selected = selectedFilter == MechanicalToolFilter.ALL,
            testTag = "mech_filter_all",
            onClick = { onSelectFilter(MechanicalToolFilter.ALL) }
        )
        MechanicalFilterChip(
            label = "Popüler",
            icon = Icons.Default.LocalFireDepartment,
            selected = selectedFilter == MechanicalToolFilter.POPULAR,
            testTag = "mech_filter_popular",
            onClick = { onSelectFilter(MechanicalToolFilter.POPULAR) }
        )
        MechanicalFilterChip(
            label = "Favoriler",
            icon = Icons.Default.FavoriteBorder,
            selected = selectedFilter == MechanicalToolFilter.FAVORITES,
            testTag = "mech_filter_favorites",
            onClick = { onSelectFilter(MechanicalToolFilter.FAVORITES) }
        )
        MechanicalFilterChip(
            label = "Son Eklenen",
            icon = Icons.Default.History,
            selected = selectedFilter == MechanicalToolFilter.RECENT,
            testTag = "mech_filter_recent",
            onClick = { onSelectFilter(MechanicalToolFilter.RECENT) }
        )
    }
}

@Composable
private fun MechanicalFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) KaplanOrangePrimary else Color(0xFF14161B),
        border = BorderStroke(
            1.dp,
            if (selected) KaplanOrangeGlow else Color(0xFF2D3139)
        ),
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF060709) else Color(0xFF9CA3AF),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                color = if (selected) Color(0xFF060709) else Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun MechanicalToolCard(
    descriptor: EngineeringModuleDescriptor,
    isFavorited: Boolean,
    usageCount: Int,
    onToggleFavorite: () -> Unit,
    onOpenTool: () -> Unit
) {
    // Referans görseldeki kart tasarımı: sol tarafta görsel, ortada başlık ve açıklama, sağda turuncu ok
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF111317),
        border = BorderStroke(
            1.dp,
            if (isFavorited) kaplanGlowingCategoryBorder(KaplanOrangePrimary) else SolidColor(Color(0xFF2D3139))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenTool)
            .testTag("platform_active_module_${descriptor.moduleKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sol taraf: Parçanın teknik görseli
            MechanicalToolPartThumbnail(
                moduleKey = descriptor.moduleKey,
                highlighted = isFavorited
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Orta: Başlık ve Kısa Açıklama
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = descriptor.titleTr,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = descriptor.subtitleTr,
                    color = Color(0xFF9CA3AF),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Favori Yıldızı
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("tool_fav_${descriptor.moduleKey}")
            ) {
                Icon(
                    imageVector = if (isFavorited) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorited) Color(0xFFFFC107) else Color(0xFF6B7280),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Sağ taraf: Turuncu Yönlendirme Oku (Chevron Right)
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Aç",
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MechanicalEmptyFilterCard(
    filter: MechanicalToolFilter,
    hasSearch: Boolean,
    onResetFilters: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF111317),
        border = BorderStroke(1.dp, kaplanMetallicBorderBrush(0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mech_empty_filter_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (hasSearch) "Arama kriterinize uygun mekanik araç bulunamadı." else "Gösterilecek araç bulunamadı.",
                color = Color(0xFFD1D5DB),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = KaplanOrangePrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onResetFilters)
                    .testTag("btn_reset_mech_filters")
            ) {
                Text(
                    text = "Tüm Araçları Göster",
                    color = Color(0xFF060709),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
