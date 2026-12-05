package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalculationEntity
import com.example.data.repository.BeltCatalogData
import com.example.data.repository.BeltCategory
import com.example.data.repository.CalculationRepository
import com.example.data.repository.DailyDutyHours
import com.example.data.repository.LoadShockLevel
import com.example.data.repository.LocalFavoriteRepository
import com.example.domain.calculations.BeltDriveLayout
import com.example.domain.calculations.PulleyBeltCalculator
import com.example.domain.drawing.PulleyBeltDrawingParams
import com.example.domain.history.HistoryPrefillBus
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.theme.KaplanDashboardAccentPrimary
import com.example.ui.theme.KaplanDashboardAccentSecondary
import com.example.ui.theme.KaplanDashboardCard
import com.example.ui.theme.KaplanDashboardCardBorder
import com.example.ui.theme.KaplanDashboardSubtitle
import com.example.ui.theme.KaplanOrangePrimary
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

enum class PulleyBeltTab(val index: Int, val title: String, val icon: ImageVector) {
    SPEED_DIAMETER(0, "1. Devir ve Çap", Icons.Default.Speed),
    BELT_LENGTH(1, "2. Kayış Uzunluğu", Icons.Default.Straighten),
    POWER_TORQUE(2, "3. Güç ve Tork", Icons.Default.Bolt),
    BELT_SELECTION(3, "4. Kayış Seçimi", Icons.Default.Tune),
    TENSION_FORCE(4, "5. Gerginlik ve Kuvvet", Icons.Default.LinearScale),
    TECHNICAL_DRAWING(5, "6. Teknik Çizim", Icons.Default.Build),
    HISTORY(6, "7. Geçmiş Hesaplamalar", Icons.Default.History)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PulleyBeltScreen(
    repository: CalculationRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favoriteRepository = LocalFavoriteRepository.current

    val historyPrefill = remember { HistoryPrefillBus.consumeForRoute("pulley_belt") }
    val pMap = historyPrefill?.params.orEmpty()

    var activeTab by remember { mutableStateOf(PulleyBeltTab.SPEED_DIAMETER) }

    // Unified engineering state (keeps Drawing, Forces, Length, Power, Speed synced!)
    var d1Str by remember { mutableStateOf(pMap["d1"] ?: pMap["d"] ?: "140") }
    var d2Str by remember { mutableStateOf(pMap["d2"] ?: pMap["D"] ?: "280") }
    var n1Str by remember { mutableStateOf(pMap["n1"] ?: "1450") }
    var slipStr by remember { mutableStateOf(pMap["kayma"] ?: "1.0") }
    var isSyncNoSlip by remember { mutableStateOf(false) }

    var centerDistStr by remember { mutableStateOf(pMap["c"] ?: "500") }
    var layoutMode by remember { mutableStateOf(BeltDriveLayout.OPEN) }
    var selectedProfile by remember {
        mutableStateOf(BeltCatalogData.getProfileByCode("SPA") ?: BeltCatalogData.profiles.first())
    }

    var motorPowerKwStr by remember { mutableStateOf(pMap["p"] ?: "11.0") }
    var dutyHours by remember { mutableStateOf(DailyDutyHours.MEDIUM_8_TO_16H) }
    var loadShock by remember { mutableStateOf(LoadShockLevel.MODERATE) }
    var manualKaStr by remember { mutableStateOf(pMap["ka"] ?: "1.25") }
    var efficiencyPercentStr by remember { mutableStateOf(pMap["η"] ?: "96.0") }

    // Selection Assistant target output RPM (tracks ratio cleanly)
    var targetN2Str by remember { mutableStateOf(pMap["n2"] ?: "725") }
    var activeBeltCountOrRibs by remember { mutableIntStateOf(2) }
    var activeBeltWidthMm by remember { mutableStateOf(25.0) }

    val historyList by repository.getByCategory("Kasnak & Kayış").collectAsState(initial = emptyList())

    // Live derived values for Drawing & Tension tabs
    val d1Val = (d1Str.toDoubleOrNull() ?: 140.0).coerceAtLeast(10.0)
    val d2Val = (d2Str.toDoubleOrNull() ?: 280.0).coerceAtLeast(10.0)
    val n1Val = (n1Str.toDoubleOrNull() ?: 1450.0).coerceAtLeast(1.0)
    val slipVal = if (isSyncNoSlip) 0.0 else (slipStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 20.0)
    val n2Computed = n1Val * (d1Val / d2Val) * (1.0 - slipVal / 100.0)
    val cVal = (centerDistStr.toDoubleOrNull() ?: 500.0).coerceAtLeast((d1Val + d2Val) / 2.0 + 10.0)

    val liveLengthCalc = remember(d1Val, d2Val, cVal, layoutMode, selectedProfile) {
        PulleyBeltCalculator.calculateBeltLength(
            largeDiameterMm = max(d1Val, d2Val),
            smallDiameterMm = min(d1Val, d2Val),
            centerDistanceMm = cVal,
            layout = layoutMode,
            profile = selectedProfile
        )
    }

    val liveSpeedMps = (PI * d1Val * n1Val) / 60_000.0
    val liveWrapDeg = if (liveLengthCalc.isValid) liveLengthCalc.smallPulleyWrapAngleDeg else 165.0
    val effectiveBeltWidthMm = when (selectedProfile.category) {
        BeltCategory.CLASSICAL_V, BeltCategory.NARROW_V ->
            selectedProfile.topWidthMm * activeBeltCountOrRibs.coerceAtLeast(1)
        BeltCategory.POLY_V ->
            (selectedProfile.groovePitchMm ?: 3.56) * activeBeltCountOrRibs.coerceAtLeast(4)
        BeltCategory.SYNCHRONOUS, BeltCategory.FLAT -> activeBeltWidthMm
    }

    val drawingParams = remember(
        d1Val, d2Val, cVal, liveLengthCalc, layoutMode, selectedProfile,
        activeBeltCountOrRibs, effectiveBeltWidthMm, n1Val, n2Computed, liveSpeedMps, liveWrapDeg
    ) {
        PulleyBeltDrawingParams(
            driverDiameterMm = d1Val,
            drivenDiameterMm = d2Val,
            centerDistanceMm = cVal,
            theoreticalLengthMm = if (liveLengthCalc.isValid) liveLengthCalc.exactGeometricLengthMm else 1660.0,
            standardLengthMm = liveLengthCalc.standardCommercialLengthMm,
            layout = layoutMode,
            profile = selectedProfile,
            beltCountOrRibs = activeBeltCountOrRibs,
            beltWidthMm = effectiveBeltWidthMm,
            inputRpm = n1Val,
            outputRpm = n2Computed,
            peripheralSpeedMps = liveSpeedMps,
            wrapAngleDeg = liveWrapDeg
        )
    }

    fun saveCalc(title: String, inputs: String, results: String, formula: String, steps: String) {
        scope.launch {
            repository.save(
                CalculationEntity(
                    title = title,
                    category = "Kasnak & Kayış",
                    inputSummary = inputs,
                    resultSummary = results,
                    formulaUsed = formula,
                    calculationSteps = steps
                )
            )
            Toast.makeText(context, "Hesaplama geçmişe kaydedildi", Toast.LENGTH_SHORT).show()
        }
    }

    KaplanCarbonBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Kasnak ve Kayış Hesaplama",
                subtitle = "V KAYIŞ • TRİGER • POLY-V • DÜZ KAYIŞ",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // Live Parameter Ribbon Strip
            Surface(
                color = Color(0xFF111317),
                border = BorderStroke(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Profil: ${selectedProfile.code} • D1=${d1Val.toInt()} / D2=${d2Val.toInt()} mm • C=${cVal.toInt()} mm",
                        color = KaplanOrangePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "v=${String.format("%.1f", liveSpeedMps)} m/s",
                        color = KaplanDashboardSubtitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 7-Tab Horizontal Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PulleyBeltTab.values().toList()) { tab ->
                    val isSelected = activeTab == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KaplanOrangePrimary,
                            selectedLabelColor = Color(0xFF060709),
                            selectedLeadingIconColor = Color(0xFF060709),
                            containerColor = Color(0xFF17191F),
                            labelColor = KaplanDashboardSubtitle,
                            iconColor = KaplanDashboardSubtitle
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = KaplanDashboardCardBorder,
                            selectedBorderColor = KaplanOrangePrimary
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tab_pulley_${tab.name.lowercase()}")
                    )
                }
            }

        // Responsive Tablet/Phone Body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = layoutInfo.horizontalPadding, vertical = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = layoutInfo.wideContentMaxWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    PulleyBeltTab.SPEED_DIAMETER -> PulleySpeedDiameterTab(
                        d1Str = d1Str,
                        onD1Change = { d1Str = it },
                        d2Str = d2Str,
                        onD2Change = { d2Str = it },
                        n1Str = n1Str,
                        onN1Change = { n1Str = it },
                        slipStr = slipStr,
                        onSlipChange = { slipStr = it },
                        isSynchronous = isSyncNoSlip,
                        onSyncToggle = { isSyncNoSlip = it },
                        onSaveHistory = ::saveCalc
                    )

                    PulleyBeltTab.BELT_LENGTH -> PulleyBeltLengthTab(
                        d1Str = d1Str,
                        d2Str = d2Str,
                        cStr = centerDistStr,
                        onCStrChange = { centerDistStr = it },
                        layout = layoutMode,
                        onLayoutChange = { layoutMode = it },
                        selectedProfile = selectedProfile,
                        onProfileChange = { prof ->
                            selectedProfile = prof
                            isSyncNoSlip = prof.category == BeltCategory.SYNCHRONOUS
                            efficiencyPercentStr = String.format(Locale.US, "%.1f", prof.nominalEfficiency * 100.0)
                        },
                        onSaveHistory = ::saveCalc
                    )

                    PulleyBeltTab.POWER_TORQUE -> PulleyPowerTorqueTab(
                        powerKwStr = motorPowerKwStr,
                        onPowerChange = { motorPowerKwStr = it },
                        n1Str = n1Str,
                        n2Double = n2Computed,
                        dutyHours = dutyHours,
                        onDutyHoursChange = { dutyHours = it },
                        shockLevel = loadShock,
                        onShockChange = { loadShock = it },
                        manualKaStr = manualKaStr,
                        onManualKaChange = { manualKaStr = it },
                        efficiencyPercentStr = efficiencyPercentStr,
                        onEfficiencyChange = { efficiencyPercentStr = it },
                        onSaveHistory = ::saveCalc
                    )

                    PulleyBeltTab.BELT_SELECTION -> PulleyBeltSelectionTab(
                        powerKwStr = motorPowerKwStr,
                        onPowerChange = { motorPowerKwStr = it },
                        n1Str = n1Str,
                        onN1Change = { n1Str = it },
                        targetN2Str = targetN2Str,
                        onTargetN2Change = { targetN2Str = it },
                        d1Str = d1Str,
                        onD1Change = { d1Str = it },
                        cStr = centerDistStr,
                        onCStrChange = { centerDistStr = it },
                        dutyHours = dutyHours,
                        loadShock = loadShock,
                        onApplySelectedCandidate = { cand, solvedD2 ->
                            selectedProfile = cand.profile
                            isSyncNoSlip = cand.profile.category == BeltCategory.SYNCHRONOUS
                            efficiencyPercentStr = String.format(Locale.US, "%.1f", cand.profile.nominalEfficiency * 100.0)
                            d2Str = String.format(Locale.US, "%.1f", solvedD2)
                            cand.adjustedCenterDistanceMm?.let {
                                centerDistStr = String.format(Locale.US, "%.1f", it)
                            }
                            activeBeltCountOrRibs = cand.numericCountOrRibs ?: 1
                            cand.recommendedWidthMm?.let { activeBeltWidthMm = it }
                        },
                        onSaveHistory = ::saveCalc
                    )

                    PulleyBeltTab.TENSION_FORCE -> PulleyTensionForceTab(
                        powerKwStr = motorPowerKwStr,
                        calculatedBeltSpeedMps = liveSpeedMps,
                        wrapAngleDeg = liveWrapDeg,
                        selectedProfile = selectedProfile,
                        beltCountOrRibs = activeBeltCountOrRibs,
                        onBeltCountChange = { activeBeltCountOrRibs = it },
                        onSaveHistory = ::saveCalc
                    )

                    PulleyBeltTab.TECHNICAL_DRAWING -> PulleyBeltDrawingTab(
                        params = drawingParams
                    )

                    PulleyBeltTab.HISTORY -> PulleyBeltHistoryTab(
                        historyList = historyList,
                        onToggleFavorite = { id, fav ->
                            scope.launch {
                                val targetCalc = historyList.firstOrNull { it.id == id }
                                if (favoriteRepository != null && targetCalc != null) {
                                    favoriteRepository.toggleCalculationFavorite(
                                        calculation = targetCalc,
                                        explicitModuleKey = "pulley_belt",
                                        explicitItemType = "Kasnak ve Kayış Hesaplama"
                                    ).onSuccess { nowFav ->
                                        Toast.makeText(
                                            context,
                                            if (nowFav) "Favorilere eklendi" else "Favorilerden çıkarıldı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            "Favori güncellenemedi: ${err.localizedMessage ?: "Veritabanı hatası"}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    repository.setFavorite(id, fav)
                                }
                            }
                        },
                        onDelete = { id ->
                            scope.launch { repository.delete(id) }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        }
    }
}
