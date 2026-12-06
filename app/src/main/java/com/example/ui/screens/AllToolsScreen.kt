package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.data.db.FavoriteEntity
import com.example.data.membership.FreeAccessRegistry
import com.example.data.repository.FavoriteKeyBuilder
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.MechanicalToolPartThumbnail
import com.example.ui.components.disciplineArtworkRes
import com.example.ui.components.kaplanCenteredContent
import com.example.ui.components.kaplanMetallicBorderBrush
import com.example.ui.components.kaplanOrangeAccentBorderBrush
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.util.Locale

private enum class AllToolsCategory(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val iconTint: Color,
    val discipline: EngineeringDiscipline? = null
) {
    ALL("all", "Tümü", Icons.Default.Settings, Color(0xFFFFFFFF)),
    MECHANICAL("mechanical", "Makine", Icons.Default.Settings, Color(0xFFE2E8F0), EngineeringDiscipline.MECHANICAL),
    ELECTRICAL("electrical", "Elektrik", Icons.Default.Bolt, Color(0xFFFFCA28), EngineeringDiscipline.ELECTRICAL_ELECTRONICS),
    FLUID("fluid", "Akışkan", Icons.Default.WaterDrop, Color(0xFFD4D8DF), EngineeringDiscipline.HYDRAULIC_PNEUMATIC),
    AUTOMATION("automation", "Otomasyon", Icons.Default.Memory, Color(0xFFD4D8DF), EngineeringDiscipline.AUTOMATION_CONTROL),
    MANUFACTURING("manufacturing", "İmalat", Icons.Default.Build, Color(0xFFD4D8DF), EngineeringDiscipline.MANUFACTURING_PRODUCTION),
    MAINTENANCE("maintenance", "Bakım", Icons.Default.Engineering, Color(0xFFFFB300), EngineeringDiscipline.MAINTENANCE_RELIABILITY),
    CIVIL("civil", "İnşaat", Icons.Default.Architecture, Color(0xFFFFB300), EngineeringDiscipline.CIVIL_STRUCTURAL),
    SHARED("shared", "Ortak Araçlar", Icons.Default.Layers, Color(0xFFD4D8DF), EngineeringDiscipline.SHARED_ENGINEERING_TOOLS),
    FAVORITES("favorites", "Favoriler", Icons.Default.Star, Color(0xFFFFCA28))
}

private enum class AllToolsSortOption(
    val id: String,
    val label: String
) {
    MOST_USED("most_used", "En Çok Kullanılanlar"),
    ALPHA_ASC("alpha_asc", "A → Z"),
    ALPHA_DESC("alpha_desc", "Z → A"),
    BY_CATEGORY("by_category", "Kategoriye Göre")
}

private val POPULAR_TOOL_CARDS: List<ModuleItem> = listOf(
    ModuleItem(
        route = "gear",
        title = "Dişli Hesaplama",
        subtitle = "Düz, helisel, konik dişli\nTork, çap ve kuvvet hesabı",
        icon = Icons.Default.Settings,
        tag = "Dişli",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "reducer",
        title = "Redüktör Hesaplama",
        subtitle = "Çok kademeli redüktör\noran, tork ve güç akışı",
        icon = Icons.Default.Sync,
        tag = "Redüktör",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "bearing",
        title = "Rulman Hesaplama",
        subtitle = "L10/L10h ömür, dinamik\nyük ve seçim",
        icon = Icons.Default.RadioButtonChecked,
        tag = "Rulman",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "bearing_catalog",
        title = "Rulman Kataloğu",
        subtitle = "SKF, FAG, NSK, NTN,\nTIMKEN karşılaştırma",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        tag = "Katalog",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "seal_catalog",
        title = "Keçe Kataloğu",
        subtitle = "SKF, Simrit, NOK, Trelleborg,\nCorteco, Dichtomatik",
        icon = Icons.Default.RadioButtonChecked,
        tag = "Keçe",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "mechanics",
        title = "Mil ve Şaft Hesaplama",
        subtitle = "Gerilme, eğilme, burulma,\nkama ve mil bağlantıları",
        icon = Icons.Default.FitnessCenter,
        tag = "Mil & Şaft",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "keyway",
        title = "Kama Hesaplama",
        subtitle = "Kama ölçüleri, dayanım\nve uygunluk kontrolü",
        icon = Icons.Default.Build,
        tag = "Kama",
        accentColor = KaplanOrangePrimary
    ),
    ModuleItem(
        route = "gear_catalog",
        title = "Dişli Çark Kataloğu",
        subtitle = "Standart dişli ölçüleri\nmodül, diş sayısı, çaplar",
        icon = Icons.Default.Category,
        tag = "Katalog",
        accentColor = KaplanOrangePrimary
    )
)

private val MECHANICAL_THUMBNAIL_ROUTES = setOf(
    "gear",
    "gear_catalog",
    "reducer",
    "bearing",
    "bearing_catalog",
    "seal_catalog",
    "mechanics",
    "keyway",
    "pulley_belt",
    "tolerance",
    "gdt"
)

private fun resolveDisciplineForRoute(route: String): EngineeringDiscipline? {
    return when (route.lowercase()) {
        "keyway", "gear_catalog", "bending", "torsion", "critical_speed" -> EngineeringDiscipline.MECHANICAL
        else -> PlatformModuleRegistry.findModule(route)?.discipline
    }
}

private fun normalizeToolMatchKey(rawKey: String): String {
    return when (rawKey.lowercase()) {
        "bending", "torsion", "critical_speed" -> "mechanics"
        else -> rawKey.lowercase()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllToolsContent(
    allTools: List<ModuleItem>,
    favorites: List<FavoriteEntity> = emptyList(),
    recentCalculations: List<CalculationEntity> = emptyList(),
    membershipState: MembershipUiState = MembershipUiState(),
    onNavigate: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val trLocale = remember { Locale.forLanguageTag("tr") }

    var selectedCategory by rememberSaveable { mutableStateOf(AllToolsCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortOption by rememberSaveable { mutableStateOf(AllToolsSortOption.MOST_USED) }
    var aiOnlyFilter by rememberSaveable { mutableStateOf(false) }
    var showSortDropdown by remember { mutableStateOf(false) }
    var showAdvancedFilterDialog by remember { mutableStateOf(false) }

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

    val favoritedKeys = remember(favorites) {
        buildSet {
            favorites.forEach { fav ->
                if (fav.uniqueKey.startsWith("TOOL|")) {
                    add(normalizeToolMatchKey(fav.uniqueKey.removePrefix("TOOL|")))
                }
                if (fav.moduleKey.isNotBlank()) {
                    val mk = fav.moduleKey.lowercase()
                    add(mk)
                    add(normalizeToolMatchKey(mk))
                }
                val inferred = FavoriteKeyBuilder.inferModuleKey(fav.title, fav.itemType).lowercase()
                add(inferred)
                add(normalizeToolMatchKey(inferred))
            }
        }
    }

    val usageCountsByRoute = remember(recentCalculations) {
        val counts = mutableMapOf<String, Int>()
        recentCalculations.forEach { calc ->
            val inferred = FavoriteKeyBuilder.inferModuleKey(calc.title, calc.category).lowercase()
            counts[inferred] = (counts[inferred] ?: 0) + 1
            val normalized = normalizeToolMatchKey(inferred)
            if (normalized != inferred) {
                counts[normalized] = (counts[normalized] ?: 0) + 1
            }
        }
        counts
    }

    val categoryCounts = remember(allTools, favoritedKeys) {
        val disciplineMap = allTools.groupBy { resolveDisciplineForRoute(it.route) }
        val favCount = allTools.count { tool ->
            tool.route.lowercase() in favoritedKeys ||
                (tool.route == "mechanics" && "keyway" in favoritedKeys)
        }
        AllToolsCategory.entries.associateWith { cat ->
            when (cat) {
                AllToolsCategory.ALL -> allTools.size
                AllToolsCategory.FAVORITES -> favCount
                else -> disciplineMap[cat.discipline]?.size ?: 0
            }
        }
    }

    val popularPriorityRoutes = remember {
        POPULAR_TOOL_CARDS.mapIndexed { idx, item -> item.route to idx }.toMap()
    }

    val searchablePool = remember(allTools) {
        val baseRoutes = allTools.map { it.route }.toSet()
        allTools + POPULAR_TOOL_CARDS.filter { it.route !in baseRoutes }
    }

    val isDefaultPopularView = selectedCategory == AllToolsCategory.ALL &&
        !aiOnlyFilter &&
        searchQuery.isBlank() &&
        sortOption == AllToolsSortOption.MOST_USED

    val filteredTools = remember(
        allTools,
        searchablePool,
        selectedCategory,
        searchQuery,
        sortOption,
        aiOnlyFilter,
        favoritedKeys,
        usageCountsByRoute,
        popularPriorityRoutes
    ) {
        val sourceList = if (searchQuery.isNotBlank() && selectedCategory == AllToolsCategory.ALL && !aiOnlyFilter) {
            searchablePool
        } else {
            allTools
        }

        val queryLower = searchQuery.trim().lowercase(trLocale)
        val filtered = sourceList.filter { tool ->
            val discipline = resolveDisciplineForRoute(tool.route)
            val matchesAi = !aiOnlyFilter || discipline == EngineeringDiscipline.KAPLAN_AI
            val matchesCat = when (selectedCategory) {
                AllToolsCategory.ALL -> true
                AllToolsCategory.FAVORITES -> {
                    tool.route.lowercase() in favoritedKeys ||
                        (tool.route == "mechanics" && "keyway" in favoritedKeys)
                }
                else -> discipline == selectedCategory.discipline
            }
            val matchesQuery = queryLower.isEmpty() ||
                tool.title.lowercase(trLocale).contains(queryLower) ||
                tool.subtitle.lowercase(trLocale).contains(queryLower) ||
                tool.tag.lowercase(trLocale).contains(queryLower)
            matchesAi && matchesCat && matchesQuery
        }

        when (sortOption) {
            AllToolsSortOption.MOST_USED -> filtered.sortedWith(
                compareByDescending<ModuleItem> { usageCountsByRoute[it.route.lowercase()] ?: 0 }
                    .thenBy { popularPriorityRoutes[it.route] ?: Int.MAX_VALUE }
            )
            AllToolsSortOption.ALPHA_ASC -> filtered.sortedBy { it.title.lowercase(trLocale) }
            AllToolsSortOption.ALPHA_DESC -> filtered.sortedByDescending { it.title.lowercase(trLocale) }
            AllToolsSortOption.BY_CATEGORY -> filtered.sortedWith(
                compareBy<ModuleItem> { resolveDisciplineForRoute(it.route)?.orderNumber ?: 99 }
                    .thenBy { it.title.lowercase(trLocale) }
            )
        }
    }

    val popularCardsResolved = remember(usageCountsByRoute) {
        POPULAR_TOOL_CARDS.sortedWith(
            compareByDescending<ModuleItem> { usageCountsByRoute[it.route.lowercase()] ?: 0 }
                .thenBy { POPULAR_TOOL_CARDS.indexOf(it) }
        )
    }

    val remainingAllTools = remember(allTools, popularCardsResolved) {
        val popularRoutes = popularCardsResolved.map { it.route }.toSet()
        allTools.filter { it.route !in popularRoutes }
    }

    val categoryColumns = when {
        layoutInfo.isUltraNarrowPhone || layoutInfo.isLargeFont -> 2
        else -> 5
    }
    val categoryRows = remember(categoryColumns) {
        AllToolsCategory.entries.chunked(categoryColumns)
    }
    val toolGridColumns = when {
        layoutInfo.isUltraNarrowPhone || layoutInfo.isLargeFont -> 1
        layoutInfo.availableWidth >= 960.dp -> 3
        else -> 2
    }

    val activeSectionTitle = when {
        searchQuery.isNotBlank() -> "Arama Sonuçları (${filteredTools.size})"
        aiOnlyFilter -> "KAPLAN AI Araçları (${filteredTools.size})"
        selectedCategory != AllToolsCategory.ALL -> "${selectedCategory.label} (${filteredTools.size})"
        sortOption != AllToolsSortOption.MOST_USED -> "Tüm Araçlar (${filteredTools.size})"
        else -> "Popüler Araçlar"
    }

    val hPad = layoutInfo.horizontalPadding

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("all_tools_screen_root")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                    .fillMaxHeight()
                    .testTag("all_tools_lazy_column"),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. TOP METALLIC BRAND HEADER WITH BACK + NOTIFICATION + ORANGE FLARE
                item(key = "all_tools_header") {
                    AllToolsTopHeader(
                        onBackClick = onBackClick,
                        onNotificationClick = onNotificationClick
                    )
                }

                // 2. TITLE + SUBTITLE + SEARCH BAR + ADVANCED FILTER
                item(key = "all_tools_title_and_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                KaplanOrangePrimary.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tüm Araçlar",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    lineHeight = 23.sp,
                                    modifier = Modifier.testTag("all_tools_page_title")
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.Start,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Mühendislik Araçları",
                                        color = Color(0xFFB8C0CC),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = " Kütüphanesi ",
                                        color = Color(0xFFB8C0CC),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "(${allTools.size} Araç)",
                                        color = KaplanOrangePrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Wide Search Bar + Advanced Filter Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AllToolsSearchBar(
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                onVoiceClick = {
                                    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                        putExtra(
                                            RecognizerIntent.EXTRA_PROMPT,
                                            "Aramak istediğiniz aracı söyleyin"
                                        )
                                    }
                                    try {
                                        voiceSearchLauncher.launch(speechIntent)
                                    } catch (_: ActivityNotFoundException) {
                                        Toast.makeText(
                                            context,
                                            "Bu cihazda sesli arama servisi bulunamadı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            val hasActiveExtraFilter = aiOnlyFilter ||
                                sortOption != AllToolsSortOption.MOST_USED ||
                                selectedCategory != AllToolsCategory.ALL
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = 1.2.dp,
                                    brush = if (hasActiveExtraFilter) {
                                        kaplanOrangeAccentBorderBrush(0.95f)
                                    } else {
                                        kaplanMetallicBorderBrush(0.85f)
                                    }
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showAdvancedFilterDialog = true }
                                    .testTag("btn_all_tools_advanced_filter")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF20242C),
                                                    Color(0xFF0E1014)
                                                )
                                            )
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Gelişmiş Filtreleme",
                                        tint = if (hasActiveExtraFilter) KaplanOrangePrimary else Color(0xFFE5E7EB),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. DOWNWARD OPENING CATEGORY DROPDOWN MENU (Açılır Menü)
                item(key = "all_tools_category_grid") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .testTag("all_tools_category_grid")
                    ) {
                        AllToolsCategoryDropdownSelector(
                            selectedCategory = selectedCategory,
                            categoryCounts = categoryCounts,
                            onSelectCategory = { category ->
                                aiOnlyFilter = false
                                selectedCategory = category
                            }
                        )
                    }
                }

                // 4. SECTION HEADER BAR ("Popüler Araçlar" + Sort Dropdown Pill)
                item(key = "all_tools_section_bar") {
                    Box(modifier = Modifier.padding(horizontal = hPad)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        KaplanOrangePrimary.copy(alpha = 0.72f),
                                        Color(0xFF3E4451),
                                        KaplanOrangePrimary.copy(alpha = 0.45f)
                                    )
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF28190A).copy(alpha = 0.72f),
                                                Color(0xFF13151B),
                                                Color(0xFF0D0F14)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                        contentDescription = null,
                                        tint = KaplanOrangePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = activeSectionTitle,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = Color(0xFF14171E),
                                        border = BorderStroke(1.dp, Color(0xFF474E5E)),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 36.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable { showSortDropdown = true }
                                            .testTag("btn_all_tools_sort")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = sortOption.label,
                                                color = Color(0xFFF3F4F6),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                imageVector = Icons.Default.ExpandMore,
                                                contentDescription = "Sıralama Seç",
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showSortDropdown,
                                        onDismissRequest = { showSortDropdown = false },
                                        containerColor = Color(0xFF15181F)
                                    ) {
                                        AllToolsSortOption.entries.forEach { option ->
                                            val selected = option == sortOption
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = option.label,
                                                            color = if (selected) KaplanOrangePrimary else Color.White,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            fontSize = 12.5.sp,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (selected) {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = KaplanOrangePrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    sortOption = option
                                                    showSortDropdown = false
                                                },
                                                modifier = Modifier.testTag("sort_option_${option.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. TOOLS 2-COLUMN GRID (or Empty State)
                if (isDefaultPopularView) {
                    val popularRows = popularCardsResolved.chunked(toolGridColumns)
                    items(
                        count = popularRows.size,
                        key = { idx -> "pop_row_${popularRows[idx].joinToString("_") { it.route }}" }
                    ) { rowIdx ->
                        val rowTools = popularRows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTools.forEach { tool ->
                                Box(modifier = Modifier.weight(1f)) {
                                    AllToolsGridCard(
                                        tool = tool,
                                        accessBadge = FreeAccessRegistry.resolveAccessBadge(
                                            moduleKey = tool.route,
                                            isSuspended = membershipState.isSuspended,
                                            aiServiceEnabled = membershipState.aiCapacityConfig.aiServiceEnabled
                                        ),
                                        onClick = { onNavigate(tool.route) }
                                    )
                                }
                            }
                            repeat(toolGridColumns - rowTools.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Remaining tools from the 61-tool library right below Popular Tools
                    if (remainingAllTools.isNotEmpty()) {
                        item(key = "all_tools_remaining_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Diğer Mühendislik Araçları (${remainingAllTools.size})",
                                    color = Color(0xFFD4D8DF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Toplam ${allTools.size} Araç",
                                    color = KaplanOrangePrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        val remainingRows = remainingAllTools.chunked(toolGridColumns)
                        items(
                            count = remainingRows.size,
                            key = { idx -> "rem_row_${remainingRows[idx].joinToString("_") { it.route }}" }
                        ) { rowIdx ->
                            val rowTools = remainingRows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = hPad),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTools.forEach { tool ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        AllToolsGridCard(
                                            tool = tool,
                                            accessBadge = FreeAccessRegistry.resolveAccessBadge(
                                                moduleKey = tool.route,
                                                isSuspended = membershipState.isSuspended,
                                                aiServiceEnabled = membershipState.aiCapacityConfig.aiServiceEnabled
                                            ),
                                            onClick = { onNavigate(tool.route) }
                                        )
                                    }
                                }
                                repeat(toolGridColumns - rowTools.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else if (filteredTools.isEmpty()) {
                    item(key = "all_tools_empty_state") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF12141A),
                            border = BorderStroke(1.dp, KaplanSteelBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad)
                                .testTag("all_tools_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedCategory == AllToolsCategory.FAVORITES) Icons.Default.Star else Icons.Default.Search,
                                    contentDescription = null,
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (selectedCategory == AllToolsCategory.FAVORITES && favorites.isEmpty()) {
                                        "Henüz favori araç eklenmemiş"
                                    } else {
                                        "Eşleşen mühendislik aracı bulunamadı"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (selectedCategory == AllToolsCategory.FAVORITES) {
                                        "Hesaplama ve katalog ekranlarından yıldız ikonuyla favori ekleyebilirsiniz."
                                    } else {
                                        "Arama metnini veya seçili kategori filtresini değiştirerek tekrar deneyin."
                                    },
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    val rows = filteredTools.chunked(toolGridColumns)
                    items(
                        count = rows.size,
                        key = { idx -> "flt_row_${rows[idx].joinToString("_") { it.route }}" }
                    ) { rowIdx ->
                        val rowTools = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTools.forEach { tool ->
                                Box(modifier = Modifier.weight(1f)) {
                                    AllToolsGridCard(
                                        tool = tool,
                                        accessBadge = FreeAccessRegistry.resolveAccessBadge(
                                            moduleKey = tool.route,
                                            isSuspended = membershipState.isSuspended,
                                            aiServiceEnabled = membershipState.aiCapacityConfig.aiServiceEnabled
                                        ),
                                        onClick = { onNavigate(tool.route) }
                                    )
                                }
                            }
                            repeat(toolGridColumns - rowTools.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdvancedFilterDialog) {
        AllToolsAdvancedFilterDialog(
            selectedCategory = selectedCategory,
            aiOnlyFilter = aiOnlyFilter,
            sortOption = sortOption,
            aiCount = allTools.count { resolveDisciplineForRoute(it.route) == EngineeringDiscipline.KAPLAN_AI },
            categoryCounts = categoryCounts,
            onSelectCategory = { cat ->
                aiOnlyFilter = false
                selectedCategory = cat
            },
            onSelectAiOnly = {
                aiOnlyFilter = true
                selectedCategory = AllToolsCategory.ALL
            },
            onSelectSort = { sortOption = it },
            onReset = {
                selectedCategory = AllToolsCategory.ALL
                aiOnlyFilter = false
                sortOption = AllToolsSortOption.MOST_USED
                searchQuery = ""
            },
            onDismiss = { showAdvancedFilterDialog = false }
        )
    }
}

@Composable
private fun AllToolsTopHeader(
    onBackClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("all_tools_top_header")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_header_metallic_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF040506).copy(alpha = 0.22f),
                        0.60f to Color(0xFF060709).copy(alpha = 0.45f),
                        1.0f to Color(0xFF07080A).copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("btn_all_tools_back")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B0C0F).copy(alpha = 0.92f))
                            .border(1.1.dp, KaplanMetallicSilver.copy(alpha = 0.38f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // Centered Tiger + Gear Emblem + KAPLAN MEKANİK PRO Brand Lockup
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                        contentDescription = "KAPLAN MEKANİK PRO",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(46.dp)
                            .testTag("all_tools_brand_emblem")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "KAPLAN",
                            style = TextStyle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFE5E7EB),
                                        Color(0xFF9CA3AF)
                                    )
                                ),
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontSize = 20.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 1.6.sp,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.9f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 6f
                                )
                            )
                        )
                        Text(
                            text = "— MEKANİK PRO —",
                            style = TextStyle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFDC7A),
                                        KaplanOrangePrimary,
                                        Color(0xFFE65C00)
                                    )
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.9.sp
                            ),
                            modifier = Modifier.offset(y = (-1).dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onNotificationClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_all_tools_notifications")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0B0C0F).copy(alpha = 0.92f))
                                .border(1.1.dp, KaplanMetallicSilver.copy(alpha = 0.38f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Bildirimler",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(KaplanOrangePrimary)
                            .border(1.2.dp, Color(0xFF0B0C0F), CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Horizontal orange neon light flare beneath header emblem
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFF8C00).copy(alpha = 0.8f),
                                Color(0xFFFFD56B),
                                Color(0xFFFF8C00).copy(alpha = 0.8f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun AllToolsSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF171A21),
                        Color(0xFF0A0B0E)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF525866),
                        Color(0xFFD4D8DF),
                        KaplanOrangePrimary.copy(alpha = 0.85f),
                        Color(0xFFD4D8DF),
                        Color(0xFF525866)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Ara",
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Araç, hesaplama veya konu ara...",
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(KaplanOrangePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_tools_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("btn_clear_all_tools_search")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Aramayı Temizle",
                        tint = KaplanMetallicSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("btn_voice_all_tools_search")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Sesli Arama",
                    tint = Color(0xFFD4D8DF),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun AllToolsCategoryDropdownSelector(
    selectedCategory: AllToolsCategory,
    categoryCounts: Map<AllToolsCategory, Int>,
    onSelectCategory: (AllToolsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val count = categoryCounts[selectedCategory] ?: 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF241407),
                        Color(0xFF14171E),
                        Color(0xFF0D0F14)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.4.dp,
                    brush = kaplanOrangeAccentBorderBrush(0.88f)
                ),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("all_tools_category_dropdown_selector"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = KaplanOrangePrimary.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp)
                        )
                ) {
                    Icon(
                        imageVector = selectedCategory.icon,
                        contentDescription = null,
                        tint = KaplanOrangePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Kategori Filtresi",
                        color = Color(0xFF9CA3AF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${selectedCategory.label} ($count Araç)",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = "Açılır Menü",
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D0F14))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HorizontalDivider(color = Color(0xFF262C38), thickness = 1.dp)
                AllToolsCategory.entries.forEach { category ->
                    val isSelected = category == selectedCategory
                    val catCount = categoryCounts[category] ?: 0
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) Color(0xFF2D1606) else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectCategory(category)
                                expanded = false
                            }
                            .testTag("dropdown_cat_${category.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = if (isSelected) KaplanOrangePrimary else Color(0xFF9CA3AF),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${category.label} ($catCount Araç)",
                                color = if (isSelected) KaplanOrangePrimary else Color.White,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllToolsGridCard(
    tool: ModuleItem,
    accessBadge: String,
    onClick: () -> Unit
) {
    val discipline = remember(tool.route) { resolveDisciplineForRoute(tool.route) }
    val cardAccent = KaplanOrangePrimary
    val badgeColor = when (accessBadge) {
        "ASKIDA" -> KaplanErrorRed
        "BAKIMDA" -> KaplanWarningAmber
        else -> KaplanSuccessGreen
    }
    val badgeBg = when (accessBadge) {
        "ASKIDA" -> Color(0xFF450A0A)
        "BAKIMDA" -> Color(0xFF422006)
        else -> Color(0xFF14532D)
    }

    val shape = RoundedCornerShape(12.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1015)),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFB74D),
                    KaplanOrangePrimary.copy(alpha = 0.82f),
                    Color(0xFF4B5563).copy(alpha = 0.65f)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("all_tools_card_${tool.route}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1B1E25),
                            Color(0xFF111318),
                            Color(0xFF0B0C10)
                        )
                    )
                )
        ) {
            // Top orange-gold rim specular highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.6.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFFC15E).copy(alpha = 0.85f),
                                KaplanOrangePrimary,
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tool.route in MECHANICAL_THUMBNAIL_ROUTES) {
                        MechanicalToolPartThumbnail(
                            moduleKey = tool.route,
                            highlighted = true,
                            modifier = Modifier.size(width = 56.dp, height = 46.dp)
                        )
                    } else {
                        AllToolsDisciplineArtworkThumbnail(
                            tool = tool,
                            discipline = discipline,
                            modifier = Modifier.size(width = 56.dp, height = 46.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.title,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            lineHeight = 14.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tool.subtitle.replace("\n", " "),
                            color = Color(0xFFB4BCC8),
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = cardAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Bottom Metadata Row: Tag Pill + Green ÜCRETSİZ Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF14161B),
                        border = BorderStroke(0.8.dp, KaplanMetallicSilver.copy(alpha = 0.48f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = tool.tag,
                            color = KaplanMetallicSilver,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                        border = BorderStroke(0.9.dp, badgeColor.copy(alpha = 0.9f))
                    ) {
                        Text(
                            text = accessBadge,
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllToolsDisciplineArtworkThumbnail(
    tool: ModuleItem,
    discipline: EngineeringDiscipline?,
    modifier: Modifier = Modifier
) {
    val accent = KaplanOrangePrimary
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A0B0E))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.85f),
                        Color(0xFF343842),
                        KaplanMetallicSilver.copy(alpha = 0.5f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (discipline != null) {
            Image(
                painter = painterResource(id = disciplineArtworkRes(discipline)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = remember(discipline) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.25f) })
                },
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF07090D).copy(alpha = 0.48f))
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xFF0B0D12).copy(alpha = 0.82f))
                .border(1.dp, accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllToolsAdvancedFilterDialog(
    selectedCategory: AllToolsCategory,
    aiOnlyFilter: Boolean,
    sortOption: AllToolsSortOption,
    aiCount: Int,
    categoryCounts: Map<AllToolsCategory, Int>,
    onSelectCategory: (AllToolsCategory) -> Unit,
    onSelectAiOnly: () -> Unit,
    onSelectSort: (AllToolsSortOption) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF12151C),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD4D8DF),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Gelişmiş Filtreleme",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Kategori / Disiplin",
                    color = KaplanDashboardAccentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AllToolsCategory.entries.forEach { cat ->
                        val active = !aiOnlyFilter && selectedCategory == cat
                        val cnt = categoryCounts[cat] ?: 0
                        FilterChip(
                            selected = active,
                            onClick = { onSelectCategory(cat) },
                            label = {
                                Text(
                                    text = "${cat.label} ($cnt)",
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KaplanOrangePrimary,
                                selectedLabelColor = Color(0xFF060709),
                                containerColor = Color(0xFF1A1E26),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = KaplanSteelBorder,
                                selectedBorderColor = KaplanOrangePrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = aiOnlyFilter,
                        onClick = onSelectAiOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = if (aiOnlyFilter) Color(0xFF060709) else KaplanOrangePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "KAPLAN AI ($aiCount)",
                                fontSize = 11.sp,
                                fontWeight = if (aiOnlyFilter) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = Color(0xFF1A1E26),
                            labelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = aiOnlyFilter,
                            borderColor = KaplanSteelBorder,
                            selectedBorderColor = KaplanOrangePrimary
                        ),
                        modifier = Modifier.testTag("filter_dialog_kaplan_ai")
                    )
                }

                Text(
                    text = "Sıralama Düzeni",
                    color = KaplanDashboardAccentPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AllToolsSortOption.entries.forEach { option ->
                        val selected = option == sortOption
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSort(option) },
                            label = {
                                Text(
                                    text = option.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KaplanOrangePrimary,
                                selectedLabelColor = Color(0xFF060709),
                                containerColor = Color(0xFF1A1E26),
                                labelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = KaplanSteelBorder,
                                selectedBorderColor = KaplanOrangePrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_filter_dialog_apply")
            ) {
                Text("Uygula", color = KaplanOrangePrimary, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onReset()
                    onDismiss()
                },
                modifier = Modifier.testTag("btn_filter_dialog_reset")
            ) {
                Text("Sıfırla", color = KaplanMetallicSilver)
            }
        }
    )
}
