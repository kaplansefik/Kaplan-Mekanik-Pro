package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.membership.AiUsageLog
import com.example.data.membership.SystemErrorLog
import com.example.data.membership.UserProfile
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanCenteredContent
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminPanelScreen(
    isAuthorizedAdmin: Boolean,
    currentUid: String?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = "Yönetici Paneli",
            subtitle = "ÜYE YÖNETİMİ • AI LOGLARI • SİSTEM İZLEME",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        if (!isAuthorizedAdmin || currentUid.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                KaplanMetallicCard(
                    accentColor = KaplanErrorRed,
                    modifier = Modifier
                        .kaplanCenteredContent(layoutInfo.singleColumnMaxWidth)
                        .testTag("admin_unauthorized_card")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = KaplanErrorRed,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Yetkisiz Erişim",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Yönetici paneli yalnızca yetkili yönetici hesabına açıktır.",
                            color = KaplanDashboardSubtitle,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onNavigateBack,
                            colors = ButtonDefaults.buttonColors(containerColor = KaplanDashboardAccentPrimary)
                        ) {
                            Text("Geri Dön", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@KaplanCarbonBackdrop
        }

        val adminViewModel: AdminViewModel = viewModel(
            key = "admin_${currentUid}_$isAuthorizedAdmin",
            factory = AdminViewModel.Factory(context, isAuthorizedAdmin = true)
        )
        val state by adminViewModel.uiState.collectAsStateWithLifecycle()
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }

        val filteredUsers = remember(state.users, state.searchQuery, state.selectedFilter) {
            val base = when (state.selectedFilter) {
                AdminUserFilter.ALL -> state.users
                AdminUserFilter.NEWEST -> state.users.sortedByDescending { it.createdAt?.seconds ?: 0L }
                AdminUserFilter.ACTIVE -> state.users.filter { it.isActive }
                AdminUserFilter.SUSPENDED -> state.users.filter { it.isSuspended }
                AdminUserFilter.DELETION_REQUESTED -> state.users.filter { it.deletionRequested }
            }
            val q = state.searchQuery.trim()
            if (q.isEmpty()) base
            else base.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.email.contains(q, ignoreCase = true) ||
                    it.profession.contains(q, ignoreCase = true) ||
                    it.company.contains(q, ignoreCase = true)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xD90B0C0F),
                contentColor = KaplanOrangePrimary,
                edgePadding = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Üyeler (${state.users.size})", fontSize = 11.5.sp, maxLines = 2) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("AI Log (${state.aiLogs.size})", fontSize = 11.5.sp, maxLines = 2) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Hatalar (${state.errorLogs.size})", fontSize = 11.5.sp, maxLines = 2) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Kapasite", fontSize = 11.5.sp, maxLines = 2) }
                )
            }

            if (!state.statusMessage.isNullOrBlank() || !state.errorMessage.isNullOrBlank()) {
                val isErr = !state.errorMessage.isNullOrBlank()
                val msg = state.errorMessage ?: state.statusMessage.orEmpty()
                KaplanMetallicCard(
                    accentColor = if (isErr) KaplanErrorRed else KaplanSuccessGreen,
                    cornerRadius = 10.dp,
                    modifier = Modifier
                        .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isErr) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isErr) KaplanErrorRed else KaplanSuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    }
                }
            }

            when (selectedTab) {
                0 -> AdminUsersTab(
                    state = state,
                    filteredUsers = filteredUsers,
                    onSearchChange = adminViewModel::updateSearchQuery,
                    onFilterChange = adminViewModel::updateUserFilter,
                    onToggleStatus = adminViewModel::toggleUserStatus
                )
                1 -> AdminAiLogsTab(logs = state.aiLogs)
                2 -> AdminErrorLogsTab(errorLogs = state.errorLogs)
                3 -> AdminCapacityTab(
                    state = state,
                    onSave = adminViewModel::saveCapacityConfig
                )
            }
        }
    }
    }
}

@Composable
private fun AdminUsersTab(
    state: AdminPanelUiState,
    filteredUsers: List<UserProfile>,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AdminUserFilter) -> Unit,
    onToggleStatus: (UserProfile) -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val activeCount = remember(state.users) { state.users.count { it.isActive } }
    val suspendedCount = remember(state.users) { state.users.count { it.isSuspended } }
    val delCount = remember(state.users) { state.users.count { it.deletionRequested } }

    LazyColumn(
        modifier = Modifier
            .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatChip("Toplam", state.users.size.toString(), KaplanDashboardAccentPrimary, Modifier.weight(1f))
                AdminStatChip("Aktif", activeCount.toString(), KaplanSuccessGreen, Modifier.weight(1f))
                AdminStatChip("Askıda", suspendedCount.toString(), KaplanErrorRed, Modifier.weight(1f))
                AdminStatChip("Silme", delCount.toString(), KaplanWarningAmber, Modifier.weight(1f))
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("İsim, e-posta, meslek veya firma ara...", color = KaplanDashboardSubtitle, fontSize = 12.5.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = KaplanDashboardSubtitle)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminUserFilter.entries.forEach { filter ->
                    val selected = state.selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label, fontSize = 11.5.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            containerColor = KaplanDashboardCard,
                            labelColor = KaplanDashboardSubtitle
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = KaplanDashboardCardBorder,
                            selectedBorderColor = KaplanOrangePrimary
                        )
                    )
                }
            }
        }

        if (state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = KaplanDashboardAccentPrimary)
                }
            }
        } else if (filteredUsers.isEmpty()) {
            item {
                KaplanMetallicCard(
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, tint = KaplanDashboardSubtitle, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Eşleşen üye kaydı bulunamadı.", color = KaplanDashboardSubtitle, fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(filteredUsers, key = { it.userId }) { user ->
                AdminUserCard(
                    user = user,
                    isBusy = state.isSavingAction,
                    onToggleStatus = { onToggleStatus(user) }
                )
            }
        }
    }
}

@Composable
private fun AdminStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    KaplanMetallicCard(
        accentColor = color,
        cornerRadius = 10.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text(label, color = KaplanDashboardSubtitle, fontSize = 10.5.sp, maxLines = 2)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: UserProfile,
    isBusy: Boolean,
    onToggleStatus: () -> Unit
) {
    val statusColor = if (user.isSuspended) KaplanErrorRed else KaplanSuccessGreen
    val statusLabel = if (user.isSuspended) "Askıda" else "Aktif"

    KaplanMetallicCard(
        cornerRadius = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName.ifBlank { "İsimsiz Üye" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2
                    )
                    Text(
                        text = user.email,
                        color = KaplanDashboardSubtitle,
                        fontSize = 11.5.sp,
                        maxLines = 2
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SettingsInfoRow("Kayıt Tarihi", formatAdminDate(user.createdAt))
            SettingsInfoRow("Son Giriş", formatAdminDate(user.lastLoginAt))
            SettingsInfoRow("Kullanım", "${user.calculationCount} Hesap • ${user.aiUsageCount} AI")
            if (user.profession.isNotBlank() || user.company.isNotBlank()) {
                SettingsInfoRow("Meslek / Firma", listOf(user.profession, user.company).filter { it.isNotBlank() }.joinToString(" • "))
            }
            if (user.deletionRequested) {
                Text(
                    text = "Silme Talebi: ${user.deletionReason.ifBlank { "Neden belirtilmedi" }}",
                    color = KaplanWarningAmber,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onToggleStatus,
                enabled = !isBusy,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (user.isSuspended) KaplanSuccessGreen else KaplanErrorRed),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (user.isSuspended) KaplanSuccessGreen else KaplanErrorRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = if (user.isSuspended) "Hesabı Aktifleştir" else "Hesabı Askıya Al",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun AdminAiLogsTab(logs: List<AiUsageLog>) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val totalCount = logs.size
    val successCount = logs.count { it.status == AiUsageLog.STATUS_SUCCESS }
    val errorCount = totalCount - successCount
    val avgLatencyMs = if (totalCount == 0) 0L else logs.sumOf { it.latencyMs } / totalCount
    val chatCount = logs.count { it.feature == AiUsageLog.FEATURE_CHAT }
    val visionCount = logs.count { it.feature == AiUsageLog.FEATURE_PART_RECOGNITION }
    val docCount = logs.count {
        it.feature == AiUsageLog.FEATURE_PDF_ANALYSIS || it.feature == AiUsageLog.FEATURE_DRAWING_ANALYSIS
    }
    LazyColumn(
        modifier = Modifier
            .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (totalCount > 0) {
            item(key = "ai_telemetry_summary") {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "KAPLAN AI Kullanım, Hata ve Maliyet Özeti",
                            color = KaplanDashboardAccentPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminStatChip("Toplam Çağrı", "$totalCount", KaplanDashboardAccentPrimary, Modifier.weight(1f))
                            AdminStatChip("Başarılı", "$successCount", KaplanSuccessGreen, Modifier.weight(1f))
                            AdminStatChip("Hatalı", "$errorCount", KaplanErrorRed, Modifier.weight(1f))
                        }
                        SettingsInfoRow("Ortalama Gecikme", "$avgLatencyMs ms")
                        SettingsInfoRow("Modül Dağılımı", "Sohbet: $chatCount • Görsel: $visionCount • Belge: $docCount")
                        SettingsInfoRow(
                            "Tahmini Kota Yükü",
                            "Sohbet: ~$chatCount istek • Çoklu Görsel/PDF: ~${visionCount + docCount} istek (Firebase AI Logic)"
                        )
                    }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                EmptyAdminStateCard(icon = Icons.Default.Psychology, message = "Henüz KAPLAN AI kullanım logu yok.")
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val badgeColor = if (log.status == AiUsageLog.STATUS_SUCCESS) KaplanSuccessGreen else KaplanErrorRed
                KaplanMetallicCard(
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.feature} • ${log.latencyMs} ms",
                                color = KaplanDashboardAccentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = log.status.uppercase(),
                                color = badgeColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                        Text(text = log.userEmail, color = Color.White, fontSize = 12.sp)
                        Text(text = log.summary, color = KaplanDashboardSubtitle, fontSize = 11.5.sp)
                        if (log.errorMessage.isNotBlank()) {
                            Text(text = log.errorMessage, color = KaplanErrorRed, fontSize = 11.sp)
                        }
                        Text(text = formatAdminDate(log.createdAt), color = KaplanDashboardSubtitle, fontSize = 10.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminErrorLogsTab(errorLogs: List<SystemErrorLog>) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    LazyColumn(
        modifier = Modifier
            .kaplanCenteredContent(layoutInfo.wideContentMaxWidth)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (errorLogs.isEmpty()) {
            item {
                EmptyAdminStateCard(icon = Icons.Default.ErrorOutline, message = "Kayıtlı sistem hata logu bulunmuyor.")
            }
        } else {
            items(errorLogs, key = { it.id }) { err ->
                KaplanMetallicCard(
                    accentColor = KaplanErrorRed,
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(err.module, color = KaplanErrorRed, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(err.errorCode, color = KaplanWarningAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Text(err.message, color = Color.White, fontSize = 12.sp)
                        Text("UID: ${err.userId} • ${formatAdminDate(err.createdAt)}", color = KaplanDashboardSubtitle, fontSize = 10.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCapacityTab(
    state: AdminPanelUiState,
    onSave: (String, Boolean, String, String, String) -> Unit
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    var providerName by remember { mutableStateOf(state.capacityConfig.providerName) }
    var aiEnabled by remember { mutableStateOf(state.capacityConfig.aiServiceEnabled) }
    var dailyInfo by remember { mutableStateOf(state.capacityConfig.dailySoftLimitInfo) }
    var monthlyNote by remember { mutableStateOf(state.capacityConfig.monthlyCapacityNote) }
    var statusNote by remember { mutableStateOf(state.capacityConfig.providerStatusNote) }

    LaunchedEffect(state.capacityConfig) {
        providerName = state.capacityConfig.providerName
        aiEnabled = state.capacityConfig.aiServiceEnabled
        dailyInfo = state.capacityConfig.dailySoftLimitInfo
        monthlyNote = state.capacityConfig.monthlyCapacityNote
        statusNote = state.capacityConfig.providerStatusNote
    }

    LazyColumn(
        modifier = Modifier
            .kaplanCenteredContent(layoutInfo.singleColumnMaxWidth)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = layoutInfo.horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = KaplanDashboardAccentPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Sağlayıcı & Kapasite Kontrolü", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("KAPLAN AI Servisi Açık", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Kapatılırsa yeni AI istekleri geçici durdurulur.", color = KaplanDashboardSubtitle, fontSize = 11.sp)
                        }
                        Switch(
                            checked = aiEnabled,
                            onCheckedChange = { aiEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = KaplanSuccessGreen)
                        )
                    }

                    OutlinedTextField(
                        value = providerName,
                        onValueChange = { providerName = it },
                        label = { Text("Sağlayıcı Adı", color = KaplanDashboardSubtitle) },
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = dailyInfo,
                        onValueChange = { dailyInfo = it },
                        label = { Text("Günlük Kota / Hız Sınırı Notu", color = KaplanDashboardSubtitle) },
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = monthlyNote,
                        onValueChange = { monthlyNote = it },
                        label = { Text("Aylık Kapasite Açıklaması", color = KaplanDashboardSubtitle) },
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = statusNote,
                        onValueChange = { statusNote = it },
                        label = { Text("Sağlayıcı Durum Notu", color = KaplanDashboardSubtitle) },
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    KaplanOrangeActionButton(
                        text = "Kapasite Ayarını Kaydet",
                        onClick = { onSave(providerName, aiEnabled, dailyInfo, monthlyNote, statusNote) },
                        enabled = !state.isSavingAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_save_ai_capacity")
                    )
                }
            }
        }

        item {
            val report = com.example.domain.ai.provider.AiSecretsConfig.getSecurityAuditReport()
            KaplanMetallicCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = KaplanDashboardAccentPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ortam Değişkenleri & AI Güvenlik Raporu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF13151B),
                        border = BorderStroke(0.8.dp, KaplanDashboardCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "• Öncelikli Sağlayıcı: ${report.activeProviderLabel}",
                                color = KaplanSuccessGreen,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "• Google Gemini API Key: ${report.maskedGeminiKey}",
                                color = if (report.isGeminiKeyConfigured) Color.White else KaplanDashboardSubtitle,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "• Groq Cloud API Key: ${report.maskedGroqKey}",
                                color = if (report.isGroqKeyConfigured) Color.White else KaplanDashboardSubtitle,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "• Kod İçi Güvenlik: ${if (report.sourceCodeHardcodedKeysRiskFree) "Korumalı (Kodda sabit anahtar yok, BuildConfig kullanılıyor)" else "Riskli"}",
                                color = KaplanSuccessGreen,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "• Mimari Notu: ${report.securityNotice}",
                                color = Color(0xFFD4D8DF),
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = "• Öneri: ${report.recommendation}",
                                color = KaplanOrangePrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAdminStateCard(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    KaplanMetallicCard(
        cornerRadius = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = KaplanDashboardSubtitle, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, color = KaplanDashboardSubtitle, fontSize = 13.sp)
        }
    }
}

private fun formatAdminDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "—"
    return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(timestamp.toDate())
}
