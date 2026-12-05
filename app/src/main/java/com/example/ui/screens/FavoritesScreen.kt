package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.db.FavoriteEntity
import com.example.data.repository.FavoriteKeyBuilder
import com.example.data.repository.LocalFavoriteRepository
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =========================================================================
// DATA STRUCTURES: AVAILABLE TOOLS & PERSISTENCE
// =========================================================================

data class AvailableToolSpec(
    val moduleKey: String,
    val title: String,
    val category: String,
    val defaultFolder: String = "Mekanik Hesaplamalar"
)

val ALL_PLATFORM_TOOLS_CATALOGUE = listOf(
    // Mekanik
    AvailableToolSpec("bearing", "Rulman Hesabı", "Mekanik"),
    AvailableToolSpec("mechanics", "Mil ve Şaft Hesabı", "Mekanik"),
    AvailableToolSpec("gear", "Dişli Hesabı", "Mekanik"),
    AvailableToolSpec("keyway", "Kama Hesabı", "Mekanik"),
    AvailableToolSpec("seal_catalog", "Keçe Kataloğu", "Mekanik"),
    AvailableToolSpec("pulley_belt", "Kayış - Kasnak Hesabı", "Mekanik"),
    AvailableToolSpec("reducer", "Redüktör Seçimi", "Mekanik"),
    AvailableToolSpec("tolerance", "Tolerans Hesabı (ISO 286)", "Mekanik"),
    AvailableToolSpec("gdt", "GD&T Geometrik Boyutlandırma", "Mekanik"),

    // Hidrolik ve Pnömatik
    AvailableToolSpec("cylinder", "Hidrolik Hesapları", "Hidrolik"),
    AvailableToolSpec("hyd_valve_orifice_sizing", "Pnömatik Hesapları", "Hidrolik"),
    AvailableToolSpec("pump", "Hidrolik Pompa Hesabı", "Hidrolik"),
    AvailableToolSpec("accumulator", "Akümülatör Hesabı", "Hidrolik"),
    AvailableToolSpec("pipe", "Boru ve Akış Kaybı", "Hidrolik"),

    // Elektrik ve Elektronik
    AvailableToolSpec("motor", "Motor Seçimi", "Elektrik"),
    AvailableToolSpec("elec_cable_sizing", "Kablo Kesit Hesabı", "Elektrik"),
    AvailableToolSpec("elec_voltage_drop", "Gerilim Düşümü Hesabı", "Elektrik"),
    AvailableToolSpec("elec_fundamentals", "Elektriksel Temeller", "Elektrik"),
    AvailableToolSpec("elec_three_phase", "Üç Fazlı Güç Hesabı", "Elektrik"),
    AvailableToolSpec("elec_breaker_selection", "Sigorta ve Şalter Seçimi", "Elektrik"),

    // Otomasyon
    AvailableToolSpec("auto_plc_io", "PLC Giriş / Çıkış Hesabı", "Otomasyon"),
    AvailableToolSpec("auto_4_20_ma", "4-20 mA Sinyal Dönüştürücü", "Otomasyon"),
    AvailableToolSpec("auto_pid_control", "PID Kontrol Parametreleri", "Otomasyon"),
    AvailableToolSpec("auto_sensor_scaling", "Sensör Ölçekleme", "Otomasyon"),

    // İmalat ve Üretim
    AvailableToolSpec("mfg_machining_cutting", "CNC ve Talaşlı İmalat", "İmalat"),
    AvailableToolSpec("mfg_cutting_tools", "Kesici Takım Seçimi", "İmalat"),
    AvailableToolSpec("mfg_sheet_bending", "Sac Büküm & Açınım", "İmalat"),
    AvailableToolSpec("mfg_welding_strength", "Kaynak Dayanımı Hesabı", "İmalat"),

    // İnşaat
    AvailableToolSpec("civil_beam_column_statics", "Kiriş & Kolon Statik Hesabı", "İnşaat"),
    AvailableToolSpec("civil_concrete_rebar", "Betonarme Donatı Hesabı", "İnşaat"),
    AvailableToolSpec("civil_steel_profile", "Çelik Profil Kataloğu", "İnşaat"),

    // Diğer
    AvailableToolSpec("materials", "Malzeme Özellikleri", "Diğer"),
    AvailableToolSpec("unit_converter", "Birim Dönüştürücü", "Diğer"),
    AvailableToolSpec("heat", "Termodinamik & Isı Transferi", "Diğer"),
    AvailableToolSpec("shared_technical_calcs", "Ortak Teknik Hesaplamalar", "Diğer")
)

/**
 * 12 Reference mockup tools to seed initially if Room favorites table is empty
 */
val INITIAL_MOCKUP_FAVORITES = listOf(
    Triple("bearing", "Rulman Hesabı", "Mekanik"),
    Triple("mechanics", "Mil ve Şaft Hesabı", "Mekanik"),
    Triple("gear", "Dişli Hesabı", "Mekanik"),
    Triple("keyway", "Kama Hesabı", "Mekanik"),
    Triple("seal_catalog", "Keçe Kataloğu", "Mekanik"),
    Triple("pulley_belt", "Kayış - Kasnak Hesabı", "Mekanik"),
    Triple("reducer", "Redüktör Seçimi", "Mekanik"),
    Triple("cylinder", "Hidrolik Hesapları", "Hidrolik"),
    Triple("hyd_valve_orifice_sizing", "Pnömatik Hesapları", "Hidrolik"),
    Triple("motor", "Motor Seçimi", "Elektrik"),
    Triple("materials", "Malzeme Özellikleri", "Diğer"),
    Triple("unit_converter", "Birim Dönüştürücü", "Diğer")
)

// =========================================================================
// P26 FAVORİLERİM MAIN COMPOSABLE
// =========================================================================

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteEntity>,
    onOpenFavorite: (FavoriteEntity) -> Unit,
    onRemoveFavorite: (FavoriteEntity) -> Unit,
    onNavigateBack: () -> Unit = {},
    onNavigateToRoute: ((String) -> Unit)? = null,
    embedInTab: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val favoriteRepo = LocalFavoriteRepository.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    val prefs = remember(context) { context.getSharedPreferences("kaplan_favorite_folders", Context.MODE_PRIVATE) }

    // Seed initial 12 mockup favorites if favorites table is completely empty on first launch
    LaunchedEffect(favorites.size, favoriteRepo) {
        if (favorites.isEmpty() && favoriteRepo != null) {
            withContext(Dispatchers.IO) {
                INITIAL_MOCKUP_FAVORITES.forEachIndexed { index, (mKey, title, cat) ->
                    val uniqueKey = "FAV_TOOL_${mKey.uppercase()}"
                    favoriteRepo.addFavoriteIfAbsent(
                        FavoriteEntity(
                            uniqueKey = uniqueKey,
                            itemType = cat,
                            moduleKey = mKey,
                            title = title,
                            subtitle = "$cat Mühendisliği Modülü",
                            createdAt = System.currentTimeMillis() - (12 - index) * 60000L
                        )
                    )
                }
            }
        }
    }

    // Folder state
    var customFolders by remember {
        val saved = prefs.getStringSet("folder_list", null)
        mutableStateOf(
            saved?.toList()?.sorted() ?: listOf(
                "Genel",
                "Günlük Kullanılanlar",
                "Mekanik Hesaplamalar",
                "Elektrik Hesaplamaları",
                "Bakım ve Servis",
                "Projelerim"
            )
        )
    }

    val itemFolderMap = remember {
        mutableStateMapOf<String, String>().apply {
            favorites.forEach { fav ->
                val f = prefs.getString("fav_folder_${fav.uniqueKey}", null)
                if (f != null) put(fav.uniqueKey, f)
            }
        }
    }

    fun setItemFolder(uniqueKey: String, folder: String) {
        itemFolderMap[uniqueKey] = folder
        prefs.edit().putString("fav_folder_$uniqueKey", folder).apply()
    }

    fun saveNewFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank() && trimmed !in customFolders) {
            val updated = customFolders + trimmed
            customFolders = updated
            prefs.edit().putStringSet("folder_list", updated.toSet()).apply()
            Toast.makeText(context, "\"$trimmed\" klasörü oluşturuldu", Toast.LENGTH_SHORT).show()
        }
    }

    // Search and View Controls
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(true) } // Default: Grid View as shown in reference image
    var selectedCategoryFilter by rememberSaveable { mutableStateOf("Tümü") }
    var sortMode by rememberSaveable { mutableStateOf("Tarih") } // "Tarih", "Ad", "Kategori"

    // Dialog States
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showSortAndManageDialog by remember { mutableStateOf(false) }
    var showClearAllConfirmDialog by remember { mutableStateOf(false) }
    var favoriteToRemove by remember { mutableStateOf<FavoriteEntity?>(null) }
    var favoriteToMoveFolder by remember { mutableStateOf<FavoriteEntity?>(null) }

    // Category Counts calculation (Rule: Filtrelerde gerçek sayılar gösterilsin)
    val categoryCounts = remember(favorites) {
        val counts = mutableMapOf<String, Int>()
        favorites.forEach { fav ->
            val cat = resolveToolCategory(fav.moduleKey, fav.itemType)
            counts[cat] = (counts[cat] ?: 0) + 1
        }
        counts
    }

    // Active Category Filter Options
    val availableCategoryFilters = remember(categoryCounts) {
        val order = listOf("Mekanik", "Elektrik", "Hidrolik", "Otomasyon", "İmalat", "İnşaat", "Diğer")
        val active = order.filter { (categoryCounts[it] ?: 0) > 0 }
        listOf("Tümü") + active
    }

    // Filtered & Sorted Favorites List
    val displayedFavorites = remember(favorites, searchQuery, selectedCategoryFilter, sortMode, itemFolderMap) {
        var list = favorites

        // Category filter
        if (selectedCategoryFilter != "Tümü") {
            list = list.filter { fav ->
                resolveToolCategory(fav.moduleKey, fav.itemType) == selectedCategoryFilter
            }
        }

        // Search query
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter { fav ->
                fav.title.lowercase().contains(q) ||
                fav.itemType.lowercase().contains(q) ||
                fav.moduleKey.lowercase().contains(q) ||
                resolveToolCategory(fav.moduleKey, fav.itemType).lowercase().contains(q)
            }
        }

        // Sorting
        when (sortMode) {
            "Ad" -> list.sortedBy { it.title.lowercase() }
            "Kategori" -> list.sortedBy { resolveToolCategory(it.moduleKey, it.itemType) }
            else -> list.sortedByDescending { it.createdAt }
        }
    }

    val latestFavoriteTitle = remember(favorites) {
        favorites.maxByOrNull { it.createdAt }?.title ?: "Rulman Hesabı"
    }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // =========================================================================
            // 1. TOP APP BAR & SUB-HEADER (Heart Icon, Title, Subtitle, Blueprint Gears)
            // =========================================================================
            KaplanTopAppBar(
                title = "Favorilerim",
                subtitle = "Sık kullandığınız araçlara hızlı erişim sağlayın",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // Scrollable Content Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // =========================================================================
                    // 2. METRICS STRIP CARD (Toplam Favori, Kategoriler, Son Eklenen, Senkr. Aktif)
                    // =========================================================================
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth().testTag("favorites_metrics_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Toplam Favori
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB300),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Column {
                                        Text("Toplam Favori", color = Color(0xFF9CA3AF), fontSize = 9.sp)
                                        Text(
                                            text = "${favorites.size} Araç",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                MetricDivider()

                                // 2. Kategoriler
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB300),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Column {
                                        Text("Kategoriler", color = Color(0xFF9CA3AF), fontSize = 9.sp)
                                        Text(
                                            text = "${categoryCounts.size.coerceAtLeast(1)} Grup",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                MetricDivider()

                                // 3. Son Eklenen
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB300),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Column {
                                        Text("Son Eklenen", color = Color(0xFF9CA3AF), fontSize = 9.sp)
                                        Text(
                                            text = latestFavoriteTitle,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                MetricDivider()

                                // 4. Senkr. Aktif
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(0.9f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(KaplanSuccessGreen.copy(alpha = 0.2f))
                                            .border(1.dp, KaplanSuccessGreen, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = KaplanSuccessGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Column {
                                        Text("Senkr.", color = Color(0xFF9CA3AF), fontSize = 9.sp)
                                        Text(
                                            text = "Aktif",
                                            color = KaplanSuccessGreen,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 3. SEARCH FIELD & GRID/LIST VIEW TOGGLE BAR
                    // =========================================================================
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Search Box
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF111317),
                                border = BorderStroke(1.dp, Color(0xFF2D3139)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Ara",
                                        tint = Color(0xFF9CA3AF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = {
                                            Text(
                                                "Favorilerimde ara...",
                                                color = Color(0xFF7D8594),
                                                fontSize = 12.sp
                                            )
                                        },
                                        singleLine = true,
                                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("input_search_favorites")
                                    )
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Temizle",
                                                tint = Color(0xFF9CA3AF),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // View Toggle Buttons (Grid vs List)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF111317),
                                border = BorderStroke(1.dp, Color(0xFF2D3139)),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Grid View Button
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .then(
                                                if (isGridView) {
                                                    Modifier.background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0xFFFF9800), Color(0xFFE65100))
                                                        )
                                                    )
                                                } else {
                                                    Modifier.background(Color.Transparent)
                                                }
                                            )
                                            .border(
                                                width = if (isGridView) 1.2.dp else 0.dp,
                                                color = if (isGridView) Color(0xFFFFD54F) else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { isGridView = true }
                                            .testTag("btn_toggle_grid_view"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = "Kart Görünümü",
                                            tint = if (isGridView) Color.White else Color(0xFF9CA3AF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // List View Button
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .then(
                                                if (!isGridView) {
                                                    Modifier.background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0xFFFF9800), Color(0xFFE65100))
                                                        )
                                                    )
                                                } else {
                                                    Modifier.background(Color.Transparent)
                                                }
                                            )
                                            .border(
                                                width = if (!isGridView) 1.2.dp else 0.dp,
                                                color = if (!isGridView) Color(0xFFFFD54F) else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { isGridView = false }
                                            .testTag("btn_toggle_list_view"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.List,
                                            contentDescription = "Liste Görünümü",
                                            tint = if (!isGridView) Color.White else Color(0xFF9CA3AF),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 4. CATEGORY FILTER PILLS (Horizontal Scrolling)
                    // =========================================================================
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availableCategoryFilters) { categoryName ->
                                val count = if (categoryName == "Tümü") favorites.size else (categoryCounts[categoryName] ?: 0)
                                val isSelected = selectedCategoryFilter == categoryName
                                val categoryIcon = getCategoryVectorIcon(categoryName)

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) Color(0xFFFF6D00) else Color(0xFF111317),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.3.dp else 1.dp,
                                        color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF2D3139)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { selectedCategoryFilter = categoryName }
                                        .testTag("filter_fav_$categoryName")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) Color(0xFF060709) else KaplanOrangePrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "$categoryName ($count)",
                                            color = if (isSelected) Color(0xFF060709) else Color(0xFFE5E7EB),
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 5. FAVORITE CARDS (Grid View vs List View)
                    // =========================================================================
                    if (displayedFavorites.isEmpty()) {
                        item {
                            KaplanMetallicCard(
                                accentColor = KaplanOrangePrimary,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = Color(0xFF7D8594),
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "Aramanıza uygun favori araç bulunamadı" else "Henüz bu kategoride favori araç yok",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Aşağıdaki \"+ Favori Ekle\" butonundan dilediğiniz hesaplama aracını ekleyebilirsiniz.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (isGridView) {
                        // 3-Column Grid Layout (matching reference mockup)
                        item {
                            val chunkedItems = displayedFavorites.chunked(3)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunkedItems.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { favItem ->
                                            FavoriteToolCardGrid(
                                                favorite = favItem,
                                                onOpen = { onOpenFavorite(favItem) },
                                                onRemove = { favoriteToRemove = favItem },
                                                onMoveFolder = { favoriteToMoveFolder = favItem },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        // Pad empty space in last row
                                        for (i in 0 until (3 - rowItems.size)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // List View
                        items(displayedFavorites, key = { it.id }) { favItem ->
                            FavoriteToolCardList(
                                favorite = favItem,
                                folderName = itemFolderMap[favItem.uniqueKey] ?: "Genel",
                                onOpen = { onOpenFavorite(favItem) },
                                onRemove = { favoriteToRemove = favItem },
                                onMoveFolder = { favoriteToMoveFolder = favItem }
                            )
                        }
                    }

                    // Spacer above action bar
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            // =========================================================================
            // 6. ACTION BAR (4 BUTTONS: + Favori Ekle, Klasör Oluştur, Düzenle, Tümünü Temizle)
            // =========================================================================
            Surface(
                color = Color(0xFF0A0B0E),
                border = BorderStroke(1.dp, Color(0xFF2D3139)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Favori Ekle
                    Surface(
                        color = Color(0xFF0F2617),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF22C55E)),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAddFavoriteDialog = true }
                            .testTag("btn_fav_add")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                tint = Color(0xFF22C55E),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Favori Ekle",
                                color = Color(0xFF86EFAC),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // 2. Klasör Oluştur
                    Surface(
                        color = Color(0xFF17191F),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, KaplanOrangePrimary),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCreateFolderDialog = true }
                            .testTag("btn_fav_create_folder")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreateNewFolder,
                                contentDescription = null,
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Klasör Oluştur",
                                color = Color(0xFFE5E7EB),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // 3. Düzenle
                    Surface(
                        color = Color(0xFF17191F),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF525866)),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSortAndManageDialog = true }
                            .testTag("btn_fav_manage")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFFD4D8DF),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Düzenle",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // 4. Tümünü Temizle
                    Surface(
                        color = Color(0xFF290E12),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFEF4444)),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showClearAllConfirmDialog = true }
                            .testTag("btn_fav_clear_all")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tümünü Temizle",
                                color = Color(0xFFFCA5A5),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // 7. 7-ITEM BOTTOM NAVIGATION BAR (Favoriler is Selected / Active)
            // =========================================================================
            if (!embedInTab) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = Color(0xFF0A0B0E),
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.2.dp, Color(0xFF3C414D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("favorites_bottom_nav_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF17191F),
                                        Color(0xFF0E1014),
                                        Color(0xFF060709)
                                    )
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bottomNavDestinations = listOf(
                            Triple("Ana Sayfa", Icons.Default.Home, "bottom_nav_home"),
                            Triple("Tüm Araçlar", Icons.Default.GridView, "bottom_nav_tools"),
                            Triple("Not Defterim", Icons.Default.EditNote, "bottom_nav_notes"),
                            Triple("KAPLAN AI", Icons.Default.Psychology, "bottom_nav_ai"),
                            Triple("Favoriler", Icons.Default.Favorite, "bottom_nav_favs"),
                            Triple("Raporlar", Icons.Default.PictureAsPdf, "bottom_nav_reports"),
                            Triple("Ayarlar", Icons.Default.Settings, "bottom_nav_settings")
                        )

                        bottomNavDestinations.forEach { (label, icon, testTag) ->
                            val isSelected = (label == "Favoriler") // Favoriler tab is active
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color(0xFFFF9800).copy(alpha = 0.54f),
                                                            Color(0xFFFF6D00).copy(alpha = 0.25f),
                                                            Color(0xFF1A130C)
                                                        )
                                                    )
                                                )
                                                .border(
                                                    width = 1.4.dp,
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(Color(0xFFFFB300), Color(0xFFE65100))
                                                    ),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        when (label) {
                                            "Ana Sayfa", "Tüm Araçlar" -> onNavigateBack()
                                            "Not Defterim" -> onNavigateToRoute?.invoke("notes") ?: Toast.makeText(context, "Not Defterim", Toast.LENGTH_SHORT).show()
                                            "KAPLAN AI" -> onNavigateToRoute?.invoke("assistant") ?: Toast.makeText(context, "KAPLAN AI", Toast.LENGTH_SHORT).show()
                                            "Favoriler" -> Toast.makeText(context, "Zaten Favorilerim ekranındasınız", Toast.LENGTH_SHORT).show()
                                            "Raporlar" -> onNavigateToRoute?.invoke("shared_formula_audit_pack") ?: Toast.makeText(context, "Raporlar", Toast.LENGTH_SHORT).show()
                                            "Ayarlar" -> onNavigateToRoute?.invoke("about") ?: Toast.makeText(context, "Ayarlar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .testTag(testTag)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.Center)
                                        .padding(horizontal = 1.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color(0xFFFFA500) else Color(0xFFD4D8DF),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color(0xFFFFC15E) else Color(0xFFD4D8DF),
                                        fontSize = 8.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // DIALOG 1: FAVORI EKLEME MODALI (Kapsamlı Araç Kataloğu)
    // =========================================================================
    if (showAddFavoriteDialog) {
        var addDialogSearch by remember { mutableStateOf("") }
        var addDialogCategory by remember { mutableStateOf("Tümü") }

        AlertDialog(
            onDismissRequest = { showAddFavoriteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp),
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Favorilere Hesaplama Aracı Ekle",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search in tool catalogue
                    OutlinedTextField(
                        value = addDialogSearch,
                        onValueChange = { addDialogSearch = it },
                        placeholder = { Text("Mühendislik aracı ara...", color = Color(0xFF9CA3AF), fontSize = 12.sp) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = Color(0xFF22C55E)),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category filter in dialog
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val cats = listOf("Tümü", "Mekanik", "Elektrik", "Hidrolik", "Otomasyon", "İmalat", "İnşaat", "Diğer")
                        items(cats) { c ->
                            val sel = addDialogCategory == c
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (sel) Color(0xFF22C55E) else Color(0xFF17191F),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { addDialogCategory = c }
                            ) {
                                Text(
                                    text = c,
                                    color = if (sel) Color(0xFF060709) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    val filteredCatalogue = ALL_PLATFORM_TOOLS_CATALOGUE.filter { item ->
                        val catMatch = addDialogCategory == "Tümü" || item.category == addDialogCategory
                        val searchMatch = addDialogSearch.isBlank() || item.title.lowercase().contains(addDialogSearch.lowercase())
                        catMatch && searchMatch
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCatalogue) { toolSpec ->
                            val isAlreadyFav = favorites.any { it.moduleKey == toolSpec.moduleKey }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF17191F))
                                    .border(1.dp, if (isAlreadyFav) Color(0xFF1E3A2B) else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = toolSpec.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = toolSpec.category,
                                        color = KaplanOrangePrimary,
                                        fontSize = 10.sp
                                    )
                                }

                                if (isAlreadyFav) {
                                    Surface(
                                        color = KaplanSuccessGreen.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(0.8.dp, KaplanSuccessGreen)
                                    ) {
                                        Text(
                                            "Favoride",
                                            color = KaplanSuccessGreen,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val uniqueKey = "FAV_TOOL_${toolSpec.moduleKey.uppercase()}"
                                                favoriteRepo?.addFavoriteIfAbsent(
                                                    FavoriteEntity(
                                                        uniqueKey = uniqueKey,
                                                        itemType = toolSpec.category,
                                                        moduleKey = toolSpec.moduleKey,
                                                        title = toolSpec.title,
                                                        subtitle = "${toolSpec.category} Mühendisliği Modülü",
                                                        createdAt = System.currentTimeMillis()
                                                    )
                                                )
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "${toolSpec.title} favorilere eklendi", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Ekle", color = Color(0xFF060709), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAddFavoriteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Tamam", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 2: KLASÖR OLUŞTURMA MODALI
    // =========================================================================
    if (showCreateFolderDialog) {
        var newFolderName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Yeni Favori Klasörü Oluştur", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Favori hesaplama araçlarınızı gruplamak için bir klasör adı girin:",
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text("Klasör Adı", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_new_folder_name")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            saveNewFolder(newFolderName)
                            showCreateFolderDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Oluştur", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 3: KLASÖRE TAŞIMA MODALI
    // =========================================================================
    if (favoriteToMoveFolder != null) {
        val targetFav = favoriteToMoveFolder!!
        val currentFolder = itemFolderMap[targetFav.uniqueKey] ?: "Genel"

        AlertDialog(
            onDismissRequest = { favoriteToMoveFolder = null },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Klasöre Taşı", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "\"${targetFav.title}\" aracını hangi klasöre taşımak istiyorsunuz?",
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp
                    )
                    LazyColumn(
                        modifier = Modifier
                            .heightIn(max = 240.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(customFolders) { fName ->
                            val isSel = fName == currentFolder
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) Color(0xFF1E3A2B) else Color(0xFF17191F))
                                    .border(1.dp, if (isSel) Color(0xFF22C55E) else Color(0xFF2D3139), RoundedCornerShape(6.dp))
                                    .clickable {
                                        setItemFolder(targetFav.uniqueKey, fName)
                                        Toast.makeText(context, "\"${targetFav.title}\" -> $fName klasörüne taşındı", Toast.LENGTH_SHORT).show()
                                        favoriteToMoveFolder = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isSel) Icons.Default.FolderOpen else Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = if (isSel) Color(0xFF22C55E) else Color(0xFFFFB300),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(fName, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                if (isSel) {
                                    Text("Aktif", color = Color(0xFF22C55E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { favoriteToMoveFolder = null }) {
                    Text("Kapat", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 4: DÜZENLE & SIRALAMA YÖNETİMİ MODALI
    // =========================================================================
    if (showSortAndManageDialog) {
        AlertDialog(
            onDismissRequest = { showSortAndManageDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sort, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Favorileri Sırala ve Düzenle", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sıralama Ölçütü:", color = Color(0xFFD4D8DF), fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    listOf(
                        Pair("Tarih", "Son Eklenene Göre (Yeni -> Eski)"),
                        Pair("Ad", "Ada Göre Sırala (A -> Z)"),
                        Pair("Kategori", "Mühendislik Kategorisine Göre")
                    ).forEach { (m, label) ->
                        val isSel = sortMode == m
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) KaplanOrangePrimary.copy(alpha = 0.2f) else Color(0xFF17191F))
                                .border(1.2.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                .clickable {
                                    sortMode = m
                                    showSortAndManageDialog = false
                                    Toast.makeText(context, "$label uygulandı", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = if (isSel) Color(0xFFFFB300) else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSortAndManageDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Tamam", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 5: FAVORİDEN ÇIKARMA ONAY MODALI (Rule: Onay al)
    // =========================================================================
    if (favoriteToRemove != null) {
        val fav = favoriteToRemove!!
        AlertDialog(
            onDismissRequest = { favoriteToRemove = null },
            containerColor = Color(0xFF171113),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Favorilerden Çıkar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            text = {
                Text(
                    text = "\"${fav.title}\" aracını favorilerinizden kaldırmak istediğinize emin misiniz?",
                    color = Color(0xFFD4D8DF),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        favoriteToRemove = null
                        onRemoveFavorite(fav)
                        Toast.makeText(context, "\"${fav.title}\" favorilerden çıkarıldı", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanErrorRed)
                ) {
                    Text("Çıkar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { favoriteToRemove = null }) {
                    Text("Vazgeç", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 6: TÜMÜNÜ TEMİZLE ONAY MODALI (Rule: Onay al)
    // =========================================================================
    if (showClearAllConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirmDialog = false },
            containerColor = Color(0xFF220C10),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tüm Favorileri Temizle", color = KaplanErrorRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Text(
                    text = "Tüm favori araç kayıtlarınız kaldırılacaktır. Bu işlem geri alınamaz. Devam etmek istiyor musunuz?",
                    color = Color(0xFFFECDD3),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirmDialog = false
                        coroutineScope.launch(Dispatchers.IO) {
                            favorites.forEach { favoriteRepo?.removeFavorite(it) }
                            prefs.edit().clear().apply()
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Tüm favoriler temizlendi", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanErrorRed)
                ) {
                    Text("Tümünü Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirmDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }
}

// =========================================================================
// HELPER COMPOSABLES: GRID & LIST CARDS, ILLUSTRATIONS & ICONS
// =========================================================================

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(Color(0xFF2D3139))
    )
}

/**
 * 3-Column Grid Card matching P26 Reference Mockup
 */
@Composable
private fun FavoriteToolCardGrid(
    favorite: FavoriteEntity,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    val categoryName = resolveToolCategory(favorite.moduleKey, favorite.itemType)
    val categoryIcon = getCategoryVectorIcon(categoryName)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111317),
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFFFF9800).copy(alpha = 0.9f),
                    Color(0xFFFF6D00).copy(alpha = 0.6f),
                    Color(0xFF2D3139)
                )
            )
        ),
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .testTag("card_favorite_${favorite.moduleKey}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top area: Star icon on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favori",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onRemove)
                    )
                }

                // Middle area: Realistic Mechanical Illustration
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .padding(bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FavoriteToolIllustration(moduleKey = favorite.moduleKey, modifier = Modifier.fillMaxSize())
                }

                // Title
                Text(
                    text = favorite.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Bottom row: Category icon + name and 3-dot menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = categoryName,
                            color = Color(0xFFD4D8DF),
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "İşlemler",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { showMenu = true }
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color(0xFF111317))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Aracı Aç", color = Color.White, fontSize = 12.sp) },
                                onClick = {
                                    showMenu = false
                                    onOpen()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Klasöre Taşı", color = KaplanOrangePrimary, fontSize = 12.sp) },
                                onClick = {
                                    showMenu = false
                                    onMoveFolder()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Favorilerden Çıkar", color = KaplanErrorRed, fontSize = 12.sp) },
                                onClick = {
                                    showMenu = false
                                    onRemove()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * List View Card for Favorite Tool
 */
@Composable
private fun FavoriteToolCardList(
    favorite: FavoriteEntity,
    folderName: String,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onMoveFolder: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val categoryName = resolveToolCategory(favorite.moduleKey, favorite.itemType)
    val categoryIcon = getCategoryVectorIcon(categoryName)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF111317),
        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFFF9800), Color(0xFF3C414D)))),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Illustration
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FavoriteToolIllustration(moduleKey = favorite.moduleKey, modifier = Modifier.fillMaxSize())
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = favorite.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = KaplanOrangePrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = categoryName,
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color(0xFF17191F),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.7.dp, KaplanOrangePrimary.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = folderName,
                                color = Color(0xFFD4D8DF),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Favori",
                    tint = Color(0xFFFFB300),
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onRemove)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "İşlemler",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { showMenu = true }
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color(0xFF111317))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Aracı Aç", color = Color.White, fontSize = 12.sp) },
                            onClick = {
                                showMenu = false
                                onOpen()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Klasöre Taşı", color = KaplanOrangePrimary, fontSize = 12.sp) },
                            onClick = {
                                showMenu = false
                                onMoveFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Favorilerden Çıkar", color = KaplanErrorRed, fontSize = 12.sp) },
                            onClick = {
                                showMenu = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * High-tech Canvas Mechanical Illustrations for each Tool (Pure Compose Canvas, zero bitmap dependencies)
 */
@Composable
fun FavoriteToolIllustration(moduleKey: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (moduleKey.lowercase()) {
            "bearing", "bearing_catalog" -> {
                // Ball Bearing: concentric rings & balls
                drawCircle(Color(0xFFE5E7EB), radius = w * 0.44f, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                drawCircle(Color(0xFF525866), radius = w * 0.32f, center = Offset(cx, cy), style = Stroke(width = 1.5f))
                drawCircle(Color(0xFF9CA3AF), radius = w * 0.20f, center = Offset(cx, cy), style = Stroke(width = 3f))
                val ballCount = 7
                val ballTrack = w * 0.26f
                for (i in 0 until ballCount) {
                    val angle = i * 2 * PI / ballCount
                    val bx = cx + cos(angle).toFloat() * ballTrack
                    val by = cy + sin(angle).toFloat() * ballTrack
                    drawCircle(Color(0xFFFFFFFF), radius = 3.5f, center = Offset(bx, by))
                    drawCircle(Color(0xFFFF8A00), radius = 3.5f, center = Offset(bx, by), style = Stroke(width = 1f))
                }
            }
            "mechanics" -> {
                // Stepped Shaft with chamfer
                val shaftBrush = Brush.verticalGradient(listOf(Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFF3C414D)))
                drawRoundRect(shaftBrush, topLeft = Offset(w * 0.15f, cy - h * 0.14f), size = Size(w * 0.28f, h * 0.28f), cornerRadius = CornerRadius(2f, 2f))
                drawRoundRect(shaftBrush, topLeft = Offset(w * 0.40f, cy - h * 0.22f), size = Size(w * 0.45f, h * 0.44f), cornerRadius = CornerRadius(2f, 2f))
                // Keyway notch on shaft
                drawRect(Color(0xFF08090C), topLeft = Offset(w * 0.52f, cy - h * 0.08f), size = Size(w * 0.22f, h * 0.16f))
            }
            "gear" -> {
                // Two meshing spur gears
                val gBrush = Brush.radialGradient(listOf(Color(0xFFE5E7EB), Color(0xFF7D8594)), center = Offset(cx - w * 0.15f, cy))
                drawCircle(gBrush, radius = w * 0.28f, center = Offset(cx - w * 0.15f, cy))
                drawCircle(Color(0xFF111317), radius = w * 0.09f, center = Offset(cx - w * 0.15f, cy))
                val g2Brush = Brush.radialGradient(listOf(Color(0xFF9CA3AF), Color(0xFF525866)), center = Offset(cx + w * 0.20f, cy - h * 0.12f))
                drawCircle(g2Brush, radius = w * 0.20f, center = Offset(cx + w * 0.20f, cy - h * 0.12f))
                drawCircle(Color(0xFF111317), radius = w * 0.07f, center = Offset(cx + w * 0.20f, cy - h * 0.12f))
            }
            "keyway" -> {
                // Parallel drive key (prism)
                val keyBrush = Brush.verticalGradient(listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF525866)))
                drawRoundRect(keyBrush, topLeft = Offset(w * 0.16f, cy - h * 0.18f), size = Size(w * 0.68f, h * 0.36f), cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFFD4D8DF), topLeft = Offset(w * 0.18f, cy - h * 0.15f), size = Size(w * 0.64f, h * 0.10f), cornerRadius = CornerRadius(3f, 3f))
            }
            "critical_speed" -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, cy)
                    lineTo(w * 0.25f, cy)
                    lineTo(w * 0.36f, h * 0.18f)
                    lineTo(w * 0.48f, h * 0.84f)
                    lineTo(w * 0.60f, h * 0.16f)
                    lineTo(w * 0.72f, h * 0.76f)
                    lineTo(w * 0.82f, cy)
                    lineTo(w * 0.92f, cy)
                }
                drawPath(p, color = Color(0xFFFF8A00), style = Stroke(width = 3.5f))
            }
            "torsion" -> {
                val shaftBrush = Brush.verticalGradient(listOf(Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFF3C414D)))
                drawRoundRect(shaftBrush, topLeft = Offset(w * 0.14f, cy - h * 0.16f), size = Size(w * 0.72f, h * 0.32f), cornerRadius = CornerRadius(4f, 4f))
                drawArc(
                    color = Color(0xFFFF8A00),
                    startAngle = 210f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.16f, cy - h * 0.30f),
                    size = Size(w * 0.32f, h * 0.60f),
                    style = Stroke(width = 3.5f)
                )
            }
            "bending" -> {
                val shaftBrush = Brush.verticalGradient(listOf(Color(0xFFD4D8DF), Color(0xFF7D8594), Color(0xFF3C414D)))
                drawRoundRect(shaftBrush, topLeft = Offset(w * 0.10f, cy - h * 0.08f), size = Size(w * 0.80f, h * 0.20f), cornerRadius = CornerRadius(3f, 3f))
                drawLine(Color(0xFFFF8A00), Offset(cx, h * 0.12f), Offset(cx, cy - h * 0.09f), strokeWidth = 3.5f)
                drawLine(Color(0xFFFF8A00), Offset(cx, cy - h * 0.09f), Offset(cx - w * 0.08f, cy - h * 0.22f), strokeWidth = 3f)
                drawLine(Color(0xFFFF8A00), Offset(cx, cy - h * 0.09f), Offset(cx + w * 0.08f, cy - h * 0.22f), strokeWidth = 3f)
                drawLine(Color(0xFFD4D8DF), Offset(w * 0.18f, cy + h * 0.14f), Offset(w * 0.18f, cy + h * 0.28f), strokeWidth = 3f)
                drawLine(Color(0xFFD4D8DF), Offset(w * 0.82f, cy + h * 0.14f), Offset(w * 0.82f, cy + h * 0.28f), strokeWidth = 3f)
            }
            "seal_catalog" -> {
                // Radial oil seal ring
                drawCircle(Color(0xFF78350F), radius = w * 0.42f, center = Offset(cx, cy), style = Stroke(width = 6f))
                drawCircle(Color(0xFF92400E), radius = w * 0.28f, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                drawCircle(Color(0xFFD97706), radius = w * 0.22f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
            }
            "pulley_belt" -> {
                // Belt & two pulleys
                drawCircle(Color(0xFF9CA3AF), radius = w * 0.22f, center = Offset(w * 0.30f, cy))
                drawCircle(Color(0xFF08090C), radius = w * 0.08f, center = Offset(w * 0.30f, cy))
                drawCircle(Color(0xFF9CA3AF), radius = w * 0.16f, center = Offset(w * 0.72f, cy))
                drawCircle(Color(0xFF08090C), radius = w * 0.06f, center = Offset(w * 0.72f, cy))
                // Belt loop
                drawLine(Color(0xFF08090C), Offset(w * 0.30f, cy - w * 0.22f), Offset(w * 0.72f, cy - w * 0.16f), strokeWidth = 3f)
                drawLine(Color(0xFF08090C), Offset(w * 0.30f, cy + w * 0.22f), Offset(w * 0.72f, cy + w * 0.16f), strokeWidth = 3f)
            }
            "reducer" -> {
                // Industrial gearbox
                val boxBrush = Brush.verticalGradient(listOf(Color(0xFF525866), Color(0xFF2D3139), Color(0xFF17191F)))
                drawRoundRect(boxBrush, topLeft = Offset(w * 0.22f, cy - h * 0.28f), size = Size(w * 0.56f, h * 0.56f), cornerRadius = CornerRadius(4f, 4f))
                // Shaft protruding
                drawRect(Color(0xFFE5E7EB), topLeft = Offset(w * 0.06f, cy - h * 0.08f), size = Size(w * 0.16f, h * 0.16f))
                drawCircle(Color(0xFFFF8A00), radius = w * 0.12f, center = Offset(w * 0.50f, cy), style = Stroke(width = 2f))
            }
            "cylinder" -> {
                // Yellow hydraulic cylinder
                val bodyBrush = Brush.verticalGradient(listOf(Color(0xFFFACC15), Color(0xFFEAB308), Color(0xFFCA8A04)))
                drawRoundRect(bodyBrush, topLeft = Offset(w * 0.22f, cy - h * 0.20f), size = Size(w * 0.54f, h * 0.40f), cornerRadius = CornerRadius(4f, 4f))
                // Chrome rod extending left
                drawRect(Color(0xFFE5E7EB), topLeft = Offset(w * 0.06f, cy - h * 0.10f), size = Size(w * 0.18f, h * 0.20f))
                drawCircle(Color(0xFF7D8594), radius = w * 0.08f, center = Offset(w * 0.08f, cy), style = Stroke(width = 2f))
            }
            "hyd_valve_orifice_sizing" -> {
                // Silver pneumatic cylinder
                val pneuBrush = Brush.verticalGradient(listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF525866)))
                drawRoundRect(pneuBrush, topLeft = Offset(w * 0.18f, cy - h * 0.18f), size = Size(w * 0.58f, h * 0.36f), cornerRadius = CornerRadius(3f, 3f))
                drawRect(Color(0xFFFF8A00), topLeft = Offset(w * 0.74f, cy - h * 0.08f), size = Size(w * 0.18f, h * 0.16f))
            }
            "motor" -> {
                // Industrial gunmetal electric motor with neon orange cooling fins
                val mBrush = Brush.verticalGradient(listOf(Color(0xFF3C414D), Color(0xFF23262E), Color(0xFF111317)))
                drawRoundRect(mBrush, topLeft = Offset(w * 0.22f, cy - h * 0.26f), size = Size(w * 0.56f, h * 0.52f), cornerRadius = CornerRadius(4f, 4f))
                // Cooling fins lines
                drawLine(Color(0xFFFF8A00), Offset(w * 0.32f, cy - h * 0.26f), Offset(w * 0.32f, cy + h * 0.26f), strokeWidth = 1.5f)
                drawLine(Color(0xFFFF8A00), Offset(w * 0.44f, cy - h * 0.26f), Offset(w * 0.44f, cy + h * 0.26f), strokeWidth = 1.5f)
                drawLine(Color(0xFFFF8A00), Offset(w * 0.56f, cy - h * 0.26f), Offset(w * 0.56f, cy + h * 0.26f), strokeWidth = 1.5f)
                // Drive shaft
                drawRect(Color(0xFFD4D8DF), topLeft = Offset(w * 0.06f, cy - h * 0.08f), size = Size(w * 0.16f, h * 0.16f))
            }
            "materials" -> {
                // Steel I-beam profile section
                val beamBrush = Brush.verticalGradient(listOf(Color(0xFF9CA3AF), Color(0xFF7D8594), Color(0xFF3C414D)))
                // Top flange
                drawRect(beamBrush, topLeft = Offset(w * 0.18f, cy - h * 0.28f), size = Size(w * 0.64f, h * 0.12f))
                // Web
                drawRect(beamBrush, topLeft = Offset(w * 0.44f, cy - h * 0.16f), size = Size(w * 0.12f, h * 0.32f))
                // Bottom flange
                drawRect(beamBrush, topLeft = Offset(w * 0.18f, cy + h * 0.16f), size = Size(w * 0.64f, h * 0.12f))
            }
            "unit_converter" -> {
                // Calculator keypad & screen
                val calcBrush = Brush.verticalGradient(listOf(Color(0xFF2D3139), Color(0xFF17191F)))
                drawRoundRect(calcBrush, topLeft = Offset(w * 0.22f, cy - h * 0.34f), size = Size(w * 0.56f, h * 0.68f), cornerRadius = CornerRadius(4f, 4f))
                // Green LCD screen
                drawRoundRect(Color(0xFF86EFAC), topLeft = Offset(w * 0.28f, cy - h * 0.26f), size = Size(w * 0.44f, h * 0.14f), cornerRadius = CornerRadius(2f, 2f))
                // Keypad grid
                val kw = w * 0.10f
                val kh = h * 0.08f
                for (row in 0..2) {
                    for (col in 0..2) {
                        drawRoundRect(
                            color = Color(0xFFE5E7EB),
                            topLeft = Offset(w * 0.28f + col * (kw + 3f), cy - h * 0.06f + row * (kh + 3f)),
                            size = Size(kw, kh),
                            cornerRadius = CornerRadius(1f, 1f)
                        )
                    }
                }
            }
            else -> {
                // Generic engineering tool gear
                drawCircle(Color(0xFFFF9800), radius = w * 0.35f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
                drawCircle(Color(0xFFD4D8DF), radius = w * 0.14f, center = Offset(cx, cy))
            }
        }
    }
}

/**
 * Resolves high-level category string for filtering
 */
fun resolveToolCategory(moduleKey: String, itemType: String): String {
    val key = moduleKey.lowercase()
    val type = itemType.lowercase()
    return when {
        key.startsWith("elec_") || key == "motor" || type.contains("elektrik") -> "Elektrik"
        key.startsWith("auto_") || type.contains("otomasyon") || type.contains("plc") -> "Otomasyon"
        key.startsWith("mfg_") || type.contains("imalat") || type.contains("talaşlı") -> "İmalat"
        key.startsWith("civil_") || type.contains("inşaat") || type.contains("statik") -> "İnşaat"
        key in listOf("cylinder", "hyd_valve_orifice_sizing", "pump", "accumulator", "pipe") || type.contains("hidrolik") || type.contains("pnömatik") -> "Hidrolik"
        key in listOf("bearing", "bearing_catalog", "mechanics", "critical_speed", "torsion", "bending", "gear", "keyway", "seal_catalog", "pulley_belt", "reducer", "tolerance", "gdt") || type.contains("mekanik") -> "Mekanik"
        else -> "Diğer"
    }
}

fun getCategoryVectorIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category) {
        "Mekanik" -> Icons.Default.Settings
        "Elektrik" -> Icons.Default.Bolt
        "Hidrolik" -> Icons.Default.WaterDrop
        "Otomasyon" -> Icons.Default.PrecisionManufacturing
        "İmalat" -> Icons.Default.Build
        "İnşaat" -> Icons.Default.Widgets
        "Diğer" -> Icons.Default.Layers
        else -> Icons.Default.GridView
    }
}
