package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.CalculationEntity
import com.example.data.repository.CalculationRepository
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.history.BackupFileInfo
import com.example.domain.history.HistoryBackupManager
import com.example.domain.history.HistoryDatePreset
import com.example.domain.history.HistoryFilterEngine
import com.example.domain.history.HistoryParameterExtractor
import com.example.domain.history.HistoryPrefillBus
import com.example.domain.history.HistoryResultType
import com.example.domain.history.HistorySortOption
import com.example.domain.history.VerifiedBackupData
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.components.responsiveGridItems
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {},
    onPreviewPdf: ((CalculationEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val coroutineScope = rememberCoroutineScope()
    val favoriteRepo = LocalFavoriteRepository.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var isGridView by remember { mutableStateOf(false) } // Default list view matching reference
    var sortOption by remember { mutableStateOf(HistorySortOption.DATE_DESC) }
    var selectedResultType by remember { mutableStateOf(HistoryResultType.ALL) }
    var datePreset by remember { mutableStateOf(HistoryDatePreset.ALL) }
    var startDateMillis by remember { mutableStateOf<Long?>(null) }
    var endDateMillis by remember { mutableStateOf<Long?>(null) }

    var showSortMenu by remember { mutableStateOf(false) }
    var showResultTypeMenu by remember { mutableStateOf(false) }
    var showDateFilterDialog by remember { mutableStateOf(false) }

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteSelectedConfirm by remember { mutableStateOf(false) }

    val allCalculations by repository.allCalculations.collectAsState(initial = emptyList())

    LaunchedEffect(allCalculations) {
        val validIds = allCalculations.map { it.id }.toSet()
        val pruned = selectedIds.intersect(validIds)
        if (pruned != selectedIds) selectedIds = pruned
        if (allCalculations.isEmpty()) isSelectionMode = false
    }

    var selectedItemForDetail by remember { mutableStateOf<CalculationEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<CalculationEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    // Backup & Restore state
    var localBackupFiles by remember { mutableStateOf<List<BackupFileInfo>>(emptyList()) }
    var backupRefreshTrigger by remember { mutableIntStateOf(0) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupStatusError by remember { mutableStateOf<String?>(null) }
    var pendingRestoreData by remember { mutableStateOf<VerifiedBackupData?>(null) }
    var pendingRestoreSourceName by remember { mutableStateOf("") }

    LaunchedEffect(showBackupDialog, backupRefreshTrigger) {
        if (showBackupDialog) {
            localBackupFiles = HistoryBackupManager.listLocalBackupFiles(context)
        }
    }

    val exportBackupSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            HistoryBackupManager.writeBackupToUri(context, uri, allCalculations)
                .onSuccess { shaShort ->
                    backupStatusError = null
                    backupStatusMessage = "Yedek dosyası dışa aktarıldı (${allCalculations.size} kayıt, SHA-256: $shaShort)"
                    Toast.makeText(context, "Yedek dosyası kaydedildi", Toast.LENGTH_SHORT).show()
                }
                .onFailure { err ->
                    backupStatusError = err.message ?: "Yedek dosyası kaydedilemedi."
                }
        }
    }

    val restoreBackupSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            HistoryBackupManager.readAndVerifyBackupFromUri(context, uri)
                .onSuccess { verified ->
                    backupStatusError = null
                    pendingRestoreSourceName = "Seçilen Yedek Dosyası"
                    pendingRestoreData = verified
                }
                .onFailure { err ->
                    backupStatusMessage = null
                    backupStatusError = err.message ?: "Yedek dosyası doğrulanamadı."
                }
        }
    }

    // Metrics calculations
    val totalCount = allCalculations.size
    val currentMonthFormat = SimpleDateFormat("MM.yyyy", Locale.getDefault())
    val currentMonthStr = currentMonthFormat.format(Date())
    val thisMonthCount = allCalculations.count { currentMonthFormat.format(Date(it.timestamp)) == currentMonthStr }
    val favoriteCount = allCalculations.count { it.isFavorite }
    val storageSizeLabel = remember(allCalculations.size, backupRefreshTrigger) {
        HistoryBackupManager.calculateActualStorageLabel(context)
    }

    val categories = listOf("Tümü", "Mekanik", "Elektrik", "Hidrolik", "Otomasyon", "İmalat", "İnşaat", "Diğer")

    val filteredList = remember(
        allCalculations,
        searchQuery,
        selectedCategory,
        selectedResultType,
        startDateMillis,
        endDateMillis,
        sortOption
    ) {
        HistoryFilterEngine.filterAndSort(
            records = allCalculations,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            resultType = selectedResultType,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            sortOption = sortOption
        )
    }

    val openWithPrefill: (CalculationEntity) -> Unit = { item ->
        val payload = HistoryParameterExtractor.extractPayload(item)
        if (payload.route == "history") {
            Toast.makeText(context, "Bu kayıt için doğrudan hesaplama aracı eşleşmedi.", Toast.LENGTH_SHORT).show()
        } else {
            HistoryPrefillBus.setPending(payload)
            Toast.makeText(context, "Parametreler araca aktarıldı", Toast.LENGTH_SHORT).show()
            onNavigateToRoute(payload.route)
        }
    }

    val toggleSelection: (Long) -> Unit = { id ->
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Hesaplama Geçmişi",
                subtitle = "Yaptığınız tüm hesaplamalara buradan ulaşabilirsiniz.",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // Metrics Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF17191F), Color(0xFF0D0F13))
                            )
                        )
                        .border(1.2.dp, Color(0xFF2D3139), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricItem(icon = Icons.Default.History, title = "Toplam", value = "$totalCount", color = KaplanOrangePrimary)
                    MetricDivider()
                    MetricItem(icon = Icons.Default.Refresh, title = "Bu Ay", value = "$thisMonthCount", color = KaplanMetallicSilver)
                    MetricDivider()
                    MetricItem(icon = Icons.Default.Star, title = "Favori", value = "$favoriteCount", color = Color(0xFFFFD700))
                    MetricDivider()
                    MetricItem(icon = Icons.Default.CloudUpload, title = "Depolama", value = storageSizeLabel, color = KaplanSuccessGreen)
                }
            }

            // Search & View Toggle Bar
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Hesaplama adı, kategori veya not ara...", color = Color(0xFF7D8594), fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color.White)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("search_bar_history")
                        )

                        // Grid / List Toggle
                        Row(
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF17191F))
                                .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(10.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (isGridView) Modifier.background(Brush.verticalGradient(listOf(KaplanOrangePrimary, Color(0xFFE07000))))
                                        else Modifier.background(Color.Transparent)
                                    )
                                    .clickable { isGridView = true }
                                    .testTag("btn_toggle_grid"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.GridView, contentDescription = "Kart", tint = if (isGridView) Color(0xFF060709) else KaplanMetallicGray, modifier = Modifier.size(18.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (!isGridView) Modifier.background(Brush.verticalGradient(listOf(KaplanOrangePrimary, Color(0xFFE07000))))
                                        else Modifier.background(Color.Transparent)
                                    )
                                    .clickable { isGridView = false }
                                    .testTag("btn_toggle_list"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Liste", tint = if (!isGridView) Color(0xFF060709) else KaplanMetallicGray, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Category Filter Pills
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val count = if (cat == "Tümü") allCalculations.size else allCalculations.count { HistoryFilterEngine.matchesCategory(it, cat) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (isSelected) Modifier.background(Brush.verticalGradient(listOf(KaplanOrangePrimary, Color(0xFFE07000))))
                                        else Modifier.background(Color(0xFF17191F))
                                    )
                                    .border(1.dp, if (isSelected) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("filter_cat_$cat"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$cat ($count)",
                                    color = if (isSelected) Color(0xFF060709) else KaplanMetallicSilver,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Date Range, Result Type, Sort & Multi-Select Controls
                    val dateShortFmt = remember { SimpleDateFormat("dd.MM.yy", Locale("tr", "TR")) }
                    val isDateActive = startDateMillis != null || endDateMillis != null
                    val dateChipLabel = when {
                        datePreset != HistoryDatePreset.ALL && datePreset != HistoryDatePreset.CUSTOM -> datePreset.label
                        startDateMillis != null && endDateMillis != null -> "${dateShortFmt.format(Date(startDateMillis!!))} - ${dateShortFmt.format(Date(endDateMillis!!))}"
                        startDateMillis != null -> "${dateShortFmt.format(Date(startDateMillis!!))} sonrası"
                        endDateMillis != null -> "${dateShortFmt.format(Date(endDateMillis!!))} öncesi"
                        else -> "Tarih Aralığı"
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Date Filter Pill
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDateActive) Color(0xFF26180A) else Color(0xFF17191F))
                                .border(1.dp, if (isDateActive) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                .clickable { showDateFilterDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("btn_date_filter"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.DateRange, contentDescription = "Tarih Aralığı", tint = if (isDateActive) KaplanOrangePrimary else KaplanMetallicGray, modifier = Modifier.size(14.dp))
                                Text(dateChipLabel, color = if (isDateActive) Color.White else KaplanMetallicSilver, fontSize = 11.sp, fontWeight = if (isDateActive) FontWeight.Bold else FontWeight.Normal)
                            }
                        }

                        // Result Type Filter Dropdown
                        Box {
                            val isResultActive = selectedResultType != HistoryResultType.ALL
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isResultActive) Color(0xFF26180A) else Color(0xFF17191F))
                                    .border(1.dp, if (isResultActive) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { showResultTypeMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("btn_result_type_filter"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.FilterList, contentDescription = "Sonuç Türü", tint = if (isResultActive) KaplanOrangePrimary else KaplanMetallicGray, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (isResultActive) selectedResultType.label else "Sonuç Türü",
                                        color = if (isResultActive) Color.White else KaplanMetallicSilver,
                                        fontSize = 11.sp,
                                        fontWeight = if (isResultActive) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showResultTypeMenu,
                                onDismissRequest = { showResultTypeMenu = false },
                                modifier = Modifier.background(Color(0xFF17191F))
                            ) {
                                HistoryResultType.entries.forEach { type ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = type.label,
                                                color = if (selectedResultType == type) KaplanOrangePrimary else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = if (selectedResultType == type) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        modifier = Modifier.testTag("result_type_${type.name}"),
                                        onClick = {
                                            selectedResultType = type
                                            showResultTypeMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Sort Dropdown
                        Box {
                            val isCustomSort = sortOption != HistorySortOption.DATE_DESC
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCustomSort) Color(0xFF26180A) else Color(0xFF17191F))
                                    .border(1.dp, if (isCustomSort) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable { showSortMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("btn_sort_history"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sırala", tint = if (isCustomSort) KaplanOrangePrimary else KaplanMetallicGray, modifier = Modifier.size(14.dp))
                                    Text(sortOption.label, color = if (isCustomSort) Color.White else KaplanMetallicSilver, fontSize = 11.sp, fontWeight = if (isCustomSort) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.background(Color(0xFF17191F))
                            ) {
                                HistorySortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                color = if (sortOption == option) KaplanOrangePrimary else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        modifier = Modifier.testTag("sort_option_${option.name}"),
                                        onClick = {
                                            sortOption = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Multi-Select Toggle Pill
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelectionMode || selectedIds.isNotEmpty()) Color(0xFF2A180B) else Color(0xFF17191F))
                                .border(1.dp, if (isSelectionMode || selectedIds.isNotEmpty()) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                .clickable {
                                    if (isSelectionMode && selectedIds.isEmpty()) {
                                        isSelectionMode = false
                                    } else if (isSelectionMode) {
                                        selectedIds = emptySet()
                                        isSelectionMode = false
                                    } else {
                                        isSelectionMode = true
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("btn_multi_select_mode"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.CheckBox, contentDescription = "Çoklu Seçim", tint = if (isSelectionMode || selectedIds.isNotEmpty()) KaplanOrangePrimary else KaplanMetallicGray, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (selectedIds.isNotEmpty()) "Seçim (${selectedIds.size})" else "Çoklu Seç",
                                    color = if (isSelectionMode || selectedIds.isNotEmpty()) Color.White else KaplanMetallicSilver,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelectionMode || selectedIds.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Active Selection Contextual Bar
                    if (isSelectionMode || selectedIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF17191F))
                                .border(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedIds.size} kayıt seçildi",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Tümünü Seç",
                                    color = KaplanOrangePrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable {
                                            selectedIds = filteredList.map { it.id }.toSet()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("btn_select_all")
                                )
                                Text(
                                    text = "Seçimi Temizle",
                                    color = KaplanMetallicGray,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable {
                                            selectedIds = emptySet()
                                            isSelectionMode = false
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("btn_clear_selection")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // History List / Grid
            if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF7D8594), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Kayıt bulunamadı",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Arama kriterlerinize uygun hesaplama geçmişi bulunmuyor.",
                            color = KaplanMetallicGray,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isGridView) {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = layoutInfo.wideContentMaxWidth)
                                .fillMaxSize()
                                .padding(horizontal = layoutInfo.horizontalPadding)
                                .testTag("history_lazy_list"),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            responsiveGridItems(
                                items = filteredList,
                                columns = layoutInfo.cardGridColumns,
                                key = { it.id }
                            ) { item ->
                                HistoryCardItem(
                                    item = item,
                                    selectionMode = isSelectionMode || selectedIds.isNotEmpty(),
                                    isSelected = item.id in selectedIds,
                                    onToggleSelect = {
                                        isSelectionMode = true
                                        toggleSelection(item.id)
                                    },
                                    onOpen = { openWithPrefill(item) },
                                    onToggleFavorite = {
                                        coroutineScope.launch {
                                            if (favoriteRepo != null) {
                                                favoriteRepo.toggleCalculationFavorite(item)
                                            } else {
                                                repository.setFavorite(item.id, !item.isFavorite)
                                            }
                                        }
                                    },
                                    onDelete = { itemToDelete = item },
                                    onExportPdf = {
                                        if (onPreviewPdf != null) {
                                            onPreviewPdf(item)
                                        } else {
                                            PdfReportGenerator.generateAndShareReport(
                                                context = context,
                                                calculationTitle = item.title,
                                                category = item.category,
                                                inputs = listOf(Pair("Giriş Parametreleri", item.inputSummary)),
                                                formulas = listOf(item.formulaUsed),
                                                steps = item.calculationSteps.lines(),
                                                results = listOf(Pair("Sonuç Özeti", item.resultSummary)),
                                                technicalNotes = "Geçmişten yeniden oluşturuldu."
                                            )
                                        }
                                    },
                                    onDetails = { selectedItemForDetail = item }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = layoutInfo.wideContentMaxWidth)
                                .fillMaxSize()
                                .padding(horizontal = layoutInfo.horizontalPadding)
                                .testTag("history_lazy_list"),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredList.size, key = { filteredList[it].id }) { index ->
                                val item = filteredList[index]
                                HistoryRowItem(
                                    item = item,
                                    selectionMode = isSelectionMode || selectedIds.isNotEmpty(),
                                    isSelected = item.id in selectedIds,
                                    onToggleSelect = {
                                        isSelectionMode = true
                                        toggleSelection(item.id)
                                    },
                                    onOpen = { openWithPrefill(item) },
                                    onToggleFavorite = {
                                        coroutineScope.launch {
                                            if (favoriteRepo != null) {
                                                favoriteRepo.toggleCalculationFavorite(item)
                                            } else {
                                                repository.setFavorite(item.id, !item.isFavorite)
                                            }
                                        }
                                    },
                                    onDelete = { itemToDelete = item },
                                    onExportPdf = {
                                        if (onPreviewPdf != null) {
                                            onPreviewPdf(item)
                                        } else {
                                            PdfReportGenerator.generateAndShareReport(
                                                context = context,
                                                calculationTitle = item.title,
                                                category = item.category,
                                                inputs = listOf(Pair("Giriş Parametreleri", item.inputSummary)),
                                                formulas = listOf(item.formulaUsed),
                                                steps = item.calculationSteps.lines(),
                                                results = listOf(Pair("Sonuç Özeti", item.resultSummary)),
                                                technicalNotes = "Geçmişten yeniden oluşturuldu."
                                            )
                                        }
                                    },
                                    onDetails = { selectedItemForDetail = item }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar (4 Buttons matching P27 reference)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF060709),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Dışa Aktar (Green)
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF166534)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("btn_export_history")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dışa Aktar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    // 2. Geçmişi Yedekle (Metallic Steel)
                    Button(
                        onClick = { showBackupDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D3139)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("btn_backup_history")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yedekle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    // 3. Seçili Sil (Orange/Red)
                    Button(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                showDeleteSelectedConfirm = true
                            } else {
                                isSelectionMode = true
                                Toast.makeText(context, "Silmek istediğiniz kayıtları seçin", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("btn_delete_selected")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (selectedIds.isNotEmpty()) "Seçili Sil (${selectedIds.size})" else "Seçili Sil",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // 4. Tümünü Temizle (Red)
                    Button(
                        onClick = { showClearAllConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("btn_clear_all_history")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Temizle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    // Detail / Inspect Dialog
    selectedItemForDetail?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItemForDetail = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp),
            title = {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Kategori: ${item.category}", color = KaplanOrangePrimary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Giriş Parametreleri:", color = KaplanMetallicGray, fontSize = 11.5.sp)
                    Text(item.inputSummary, color = Color.White, fontSize = 12.5.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Hesaplama Sonucu:", color = KaplanMetallicGray, fontSize = 11.5.sp)
                    Text(item.resultSummary, color = KaplanSuccessGreen, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)

                    if (item.formulaUsed.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Kullanılan Formül:", color = KaplanMetallicGray, fontSize = 11.5.sp)
                        Text(item.formulaUsed, color = Color(0xFFFFD54F), fontSize = 12.sp)
                    }

                    if (item.calculationSteps.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("İşlem Detayları ve Adımlar:", color = KaplanMetallicGray, fontSize = 11.5.sp)
                        Text(item.calculationSteps, color = KaplanMetallicSilver, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedItemForDetail = null
                            openWithPrefill(item)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("btn_detail_recalculate")
                    ) {
                        Text("Yeniden Hesapla", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (onPreviewPdf != null) {
                                selectedItemForDetail = null
                                onPreviewPdf(item)
                            } else {
                                PdfReportGenerator.generateAndShareReport(
                                    context = context,
                                    calculationTitle = item.title,
                                    category = item.category,
                                    inputs = listOf(Pair("Girişler", item.inputSummary)),
                                    formulas = listOf(item.formulaUsed),
                                    steps = item.calculationSteps.lines(),
                                    results = listOf(Pair("Sonuçlar", item.resultSummary)),
                                    technicalNotes = "Kaplan Mekanik Pro Raporu"
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D3139)),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) {
                        Text(if (onPreviewPdf != null) "PDF Önizle" else "PDF Rapor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedItemForDetail = null },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Kapat", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Date Range Filter Dialog
    if (showDateFilterDialog) {
        val dateDisplayFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")) }
        AlertDialog(
            onDismissRequest = { showDateFilterDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .testTag("dialog_date_filter"),
            title = { Text("Tarih Aralığına Göre Filtrele", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hızlı Seçim:", color = KaplanMetallicGray, fontSize = 12.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            HistoryDatePreset.ALL,
                            HistoryDatePreset.TODAY,
                            HistoryDatePreset.LAST_7_DAYS,
                            HistoryDatePreset.THIS_MONTH
                        ).forEach { preset ->
                            val isSel = datePreset == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) KaplanOrangePrimary else Color(0xFF17191F))
                                    .border(1.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable {
                                        datePreset = preset
                                        val (s, e) = HistoryFilterEngine.resolveDatePresetRange(preset)
                                        startDateMillis = s
                                        endDateMillis = e
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("date_preset_${preset.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (isSel) Color(0xFF060709) else Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Özel Başlangıç / Bitiş Tarihi:", color = KaplanMetallicGray, fontSize = 12.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = startDateMillis ?: System.currentTimeMillis()
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply {
                                            set(y, m, d, 0, 0, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        datePreset = HistoryDatePreset.CUSTOM
                                        startDateMillis = HistoryFilterEngine.normalizeStartOfDay(picked.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("btn_start_date_picker")
                        ) {
                            Text(
                                text = startDateMillis?.let { "Başlangıç:\n${dateDisplayFmt.format(Date(it))}" } ?: "Başlangıç Tarihi Seç",
                                color = Color.White,
                                fontSize = 11.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = endDateMillis ?: System.currentTimeMillis()
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply {
                                            set(y, m, d, 23, 59, 59)
                                            set(Calendar.MILLISECOND, 999)
                                        }
                                        datePreset = HistoryDatePreset.CUSTOM
                                        endDateMillis = HistoryFilterEngine.normalizeEndOfDay(picked.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("btn_end_date_picker")
                        ) {
                            Text(
                                text = endDateMillis?.let { "Bitiş:\n${dateDisplayFmt.format(Date(it))}" } ?: "Bitiş Tarihi Seç",
                                color = Color.White,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showDateFilterDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Uygula", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        datePreset = HistoryDatePreset.ALL
                        startDateMillis = null
                        endDateMillis = null
                        showDateFilterDialog = false
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("btn_clear_date_filter")
                ) {
                    Text("Temizle", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Batch Delete Selected Confirmation Dialog
    if (showDeleteSelectedConfirm) {
        val countToDelete = selectedIds.size
        AlertDialog(
            onDismissRequest = { showDeleteSelectedConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .testTag("dialog_delete_selected_confirm"),
            title = { Text("Seçili Kayıtları Sil", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Seçilen $countToDelete adet hesaplama kaydını kalıcı olarak silmek istediğinize emin misiniz? Bu işlem geri alınamaz.",
                    color = KaplanMetallicSilver
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsSnapshot = selectedIds.toList()
                        coroutineScope.launch {
                            val deletedCount = repository.deleteByIds(idsSnapshot)
                            selectedIds = emptySet()
                            isSelectionMode = false
                            showDeleteSelectedConfirm = false
                            showMainToast(context, "$deletedCount kayıt silindi")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("btn_confirm_delete_selected")
                ) {
                    Text("Seçilenleri Sil ($countToDelete)", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteSelectedConfirm = false },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("İptal", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Delete Confirmation Dialog
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            title = { Text("Hesaplamayı Sil", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("\"${item.title}\" kaydını geçmişten silmek istediğinize emin misiniz? Bu işlem geri alınamaz.", color = KaplanMetallicSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.delete(item.id)
                            selectedIds = selectedIds - item.id
                            itemToDelete = null
                            showMainToast(context, "Kayıt silindi")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemToDelete = null },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("İptal", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Clear All Confirmation Dialog
    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            title = { Text("Tüm Geçmişi Temizle", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Tüm hesaplama geçmişini kalıcı olarak silmek istediğinize emin misiniz? Bu işlem geri alınamaz.", color = KaplanMetallicSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            repository.clearAll()
                            showClearAllConfirm = false
                            showMainToast(context, "Tüm geçmiş temizlendi")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Tümünü Temizle", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllConfirm = false },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("İptal", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Export Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            title = { Text("Geçmişi Dışa Aktar", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("${filteredList.size} adet hesaplama kaydı CSV/PDF formatında cihazınıza dışa aktarılmaya hazırdır.", color = KaplanMetallicSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        showExportDialog = false
                        val exportText = filteredList.joinToString("\n\n") { "Araç: ${it.title} | Tarih: ${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(it.timestamp))} | Girdi: ${it.inputSummary} | Sonuç: ${it.resultSummary}" }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_SUBJECT, "Kaplan Mekanik Pro - Hesaplama Geçmişi")
                            putExtra(Intent.EXTRA_TEXT, exportText)
                            type = "text/plain"
                        }
                        try {
                            context.startActivity(Intent.createChooser(sendIntent, "Geçmişi Paylaş"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "Dışa aktarıldı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Dışa Aktar ve Paylaş", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExportDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Kapat", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Real Backup & Restore Dialog (SHA-256 Verified JSON)
    if (showBackupDialog) {
        val backupDateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")) }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .testTag("dialog_backup_restore"),
            title = { Text("Gerçek Yedekleme ve Geri Yükleme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Mevcut ${allCalculations.size} hesaplama kaydı SHA-256 bütünlük doğrulamasıyla JSON yedek dosyası olarak kaydedilir. Geri yüklemede mevcut veriler korunur ve yinelenen kayıt eklenmez.",
                        color = KaplanMetallicSilver,
                        fontSize = 11.5.sp
                    )

                    backupStatusMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0F2D1E))
                                .border(1.dp, KaplanSuccessGreen, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(msg, color = KaplanSuccessGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    backupStatusError?.let { err ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2D1215))
                                .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(err, color = Color(0xFFFCA5A5), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Create Local Backup File
                    Button(
                        onClick = {
                            HistoryBackupManager.writeBackupToAppStorage(context, allCalculations)
                                .onSuccess { info ->
                                    backupStatusError = null
                                    backupStatusMessage = "${info.fileName} oluşturuldu (${info.recordCount} kayıt, SHA-256: ${info.checksumShort})"
                                    backupRefreshTrigger++
                                    Toast.makeText(context, "Yerel yedek dosyası oluşturuldu", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure { err ->
                                    backupStatusMessage = null
                                    backupStatusError = err.message ?: "Yedek dosyası oluşturulamadı."
                                }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D3139)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("btn_create_local_backup")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cihaz İçi Yedek Dosyası Oluştur (.json)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Export to User Folder via SAF
                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                            exportBackupSafLauncher.launch("kaplan_gecmis_yedek_$stamp.json")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("btn_export_backup_saf")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = KaplanMetallicSilver, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Farklı Konuma Kaydet (.json)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Restore from SAF Picker
                    OutlinedButton(
                        onClick = {
                            restoreBackupSafLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("btn_restore_backup_saf")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dosya Seçerek Geri Yükle (.json)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Local Backups List
                    Text(
                        "Doğrulanmış Yerel Yedekler (${localBackupFiles.size}):",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (localBackupFiles.isEmpty()) {
                        Text(
                            "Henüz oluşturulmuş yerel yedek dosyası yok.",
                            color = KaplanMetallicGray,
                            fontSize = 11.sp
                        )
                    } else {
                        localBackupFiles.forEachIndexed { idx, info ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF17191F))
                                    .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(info.fileName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${backupDateFmt.format(Date(info.createdAtMillis))} • ${info.recordCount} kayıt • SHA: ${info.checksumShort}",
                                        color = KaplanMetallicGray,
                                        fontSize = 10.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                HistoryBackupManager.readAndVerifyBackupFromFile(info.file)
                                                    .onSuccess { verified ->
                                                        backupStatusError = null
                                                        pendingRestoreSourceName = info.fileName
                                                        pendingRestoreData = verified
                                                    }
                                                    .onFailure { err ->
                                                        backupStatusMessage = null
                                                        backupStatusError = err.message ?: "Yedek doğrulanamadı."
                                                    }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 36.dp)
                                                .testTag("btn_restore_local_$idx")
                                        ) {
                                            Text("Geri Yükle", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                HistoryBackupManager.shareBackupFile(context, info.file)
                                                    .onFailure {
                                                        Toast.makeText(context, "Paylaşım uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
                                                    }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 36.dp)
                                                .testTag("btn_share_local_$idx")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Paylaş", tint = KaplanMetallicSilver, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Paylaş", color = Color.White, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showBackupDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("Kapat", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }

    // Restore Integrity Confirmation Dialog
    pendingRestoreData?.let { verified ->
        AlertDialog(
            onDismissRequest = { pendingRestoreData = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .testTag("dialog_restore_confirm"),
            title = { Text("Geri Yüklemeyi Onayla", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"$pendingRestoreSourceName\" dosyası SHA-256 ile doğrulandı.\n" +
                        "Kayıt sayısı: ${verified.records.size}\n" +
                        "Doğrulama kodu: ${verified.checksumSha256.take(16)}...\n\n" +
                        "Mevcut geçmiş kayıtlarınız korunacak ve yalnızca eksik kayıtlar geri yüklenecektir. Devam edilsin mi?",
                    color = KaplanMetallicSilver,
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val summary = repository.restoreBackupRecords(verified.records)
                            pendingRestoreData = null
                            backupStatusError = null
                            backupStatusMessage = "${summary.insertedCount} yeni kayıt geri yüklendi (${summary.skippedDuplicatesCount} mevcut kayıt korundu)."
                            backupRefreshTrigger++
                            showMainToast(
                                context,
                                "${summary.insertedCount} kayıt geri yüklendi"
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanSuccessGreen),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("btn_confirm_restore")
                ) {
                    Text("Geri Yükle", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRestoreData = null },
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                ) {
                    Text("İptal", color = KaplanMetallicGray)
                }
            },
            containerColor = KaplanDarkSurface
        )
    }
}

@Composable
private fun MetricItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
            Text(text = title, color = KaplanMetallicGray, fontSize = 10.5.sp)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
    }
}

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(Color(0xFF2D3139))
    )
}

@Composable
private fun HistoryCardItem(
    item: CalculationEntity,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit,
    onDetails: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    var showMenu by remember { mutableStateOf(false) }

    KaplanMetallicCard(
        accentColor = when {
            isSelected -> KaplanOrangePrimary
            item.isFavorite -> Color(0xFFFFD700)
            else -> null
        },
        cornerRadius = 12.dp,
        onClick = { if (selectionMode) onToggleSelect() else onDetails() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggleSelect() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = KaplanOrangePrimary,
                                uncheckedColor = KaplanMetallicGray,
                                checkmarkColor = Color(0xFF060709)
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("checkbox_history_${item.id}")
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF17191F))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            drawCircle(color = KaplanOrangePrimary, radius = size.minDimension / 3, style = Stroke(width = 2.dp.toPx()))
                        }
                    }
                    Column {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = item.category, color = KaplanMetallicSilver, fontSize = 10.sp)
                            Text(text = "•", color = Color(0xFF7D8594), fontSize = 10.sp)
                            Text(text = dateStr, color = KaplanMetallicGray, fontSize = 10.sp)
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                ) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Favori",
                        tint = if (item.isFavorite) KaplanOrangePrimary else Color(0xFF7D8594),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Parameters and Result Summary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B0D11))
                    .padding(8.dp)
            ) {
                Column {
                    Text(
                        text = item.inputSummary,
                        color = KaplanMetallicSilver,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.resultSummary,
                        color = KaplanSuccessGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons (Yeniden Hesapla & PDF Rapor)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D2028)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yeniden Hesapla", color = Color.White, fontSize = 11.sp)
                    }

                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D2028)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = KaplanMetallicSilver, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF Rapor", color = Color.White, fontSize = 11.sp)
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menü", tint = KaplanMetallicGray, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(Color(0xFF17191F))
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isSelected) "Seçimi Kaldır" else "Çoklu Seçime Ekle", color = Color.White, fontSize = 12.sp) },
                            onClick = { showMenu = false; onToggleSelect() }
                        )
                        DropdownMenuItem(
                            text = { Text("Ayrıntıları Görüntüle", color = Color.White, fontSize = 12.sp) },
                            onClick = { showMenu = false; onDetails() }
                        )
                        DropdownMenuItem(
                            text = { Text("Yeniden Hesapla", color = KaplanOrangePrimary, fontSize = 12.sp) },
                            onClick = { showMenu = false; onOpen() }
                        )
                        DropdownMenuItem(
                            text = { Text("PDF Rapor Aç", color = KaplanMetallicSilver, fontSize = 12.sp) },
                            onClick = { showMenu = false; onExportPdf() }
                        )
                        DropdownMenuItem(
                            text = { Text("Favorilere Ekle / Çıkar", color = Color(0xFFFFD700), fontSize = 12.sp) },
                            onClick = { showMenu = false; onToggleFavorite() }
                        )
                        DropdownMenuItem(
                            text = { Text("Kayıdı Sil", color = Color(0xFFEF4444), fontSize = 12.sp) },
                            onClick = { showMenu = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRowItem(
    item: CalculationEntity,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit,
    onDetails: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    var showMenu by remember { mutableStateOf(false) }

    KaplanMetallicCard(
        accentColor = when {
            isSelected -> KaplanOrangePrimary
            item.isFavorite -> Color(0xFFFFD700)
            else -> null
        },
        cornerRadius = 10.dp,
        onClick = { if (selectionMode) onToggleSelect() else onDetails() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_row_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = KaplanOrangePrimary,
                            uncheckedColor = KaplanMetallicGray,
                            checkmarkColor = Color(0xFF060709)
                        ),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("checkbox_history_${item.id}")
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF17191F))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawCircle(color = KaplanOrangePrimary, radius = size.minDimension / 3, style = Stroke(width = 2.dp.toPx()))
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1D2028))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(text = item.category, color = KaplanMetallicSilver, fontSize = 9.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.inputSummary} | ${item.resultSummary}",
                        color = KaplanMetallicGray,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = dateStr, color = Color(0xFF7D8594), fontSize = 9.5.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpen,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Yeniden Hesapla", tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onExportPdf,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = KaplanMetallicSilver, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Menü", tint = KaplanMetallicGray, modifier = Modifier.size(16.dp))
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(Color(0xFF17191F))
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isSelected) "Seçimi Kaldır" else "Çoklu Seçime Ekle", color = Color.White, fontSize = 12.sp) },
                        onClick = { showMenu = false; onToggleSelect() }
                    )
                    DropdownMenuItem(
                        text = { Text("Ayrıntıları Görüntüle", color = Color.White, fontSize = 12.sp) },
                        onClick = { showMenu = false; onDetails() }
                    )
                    DropdownMenuItem(
                        text = { Text("Yeniden Hesapla", color = KaplanOrangePrimary, fontSize = 12.sp) },
                        onClick = { showMenu = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("PDF Rapor Aç", color = KaplanMetallicSilver, fontSize = 12.sp) },
                        onClick = { showMenu = false; onExportPdf() }
                    )
                    DropdownMenuItem(
                        text = { Text("Favorilere Ekle / Çıkar", color = Color(0xFFFFD700), fontSize = 12.sp) },
                        onClick = { showMenu = false; onToggleFavorite() }
                    )
                    DropdownMenuItem(
                        text = { Text("Kayıdı Sil", color = Color(0xFFEF4444), fontSize = 12.sp) },
                        onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

private fun showMainToast(context: Context, message: String) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    } else {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
