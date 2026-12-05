package com.example.ui.screens.maintenance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.data.repository.MaintenanceRepository
import com.example.data.repository.NoteRepository
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder

enum class MaintenanceToolRoute(
    val key: String,
    val shortTitleTr: String,
    val fullTitleTr: String
) {
    RELIABILITY_OEE("maint_oee_mtbf", "1. Güvenilirlik & OEE", "1. MTBF / MTTR / Weibull & OEE"),
    PREDICTIVE("maint_vibration_iso10816", "2. Kestirimci Bakım", "2. Kestirimci Bakım (Titreşim, FFT, Yağ)"),
    LUBRICATION_EQUIP("maint_lubrication_equipment", "3. Yağlama & Ekipman", "3. Yağlama ve Ekipman Kimlik Takibi"),
    PLANNING_CALENDAR("maint_planning_calendar", "4. Bakım Planlama", "4. Bakım Planlama ve Kontrol Listeleri"),
    REPORTS_WORK_ORDERS("maint_reports_workorders", "5. Rapor & İş Emri", "5. Bakım Raporları ve İş Emirleri");

    companion object {
        fun fromKey(key: String): MaintenanceToolRoute =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: RELIABILITY_OEE
    }
}

@Composable
fun MaintenanceToolScreen(
    initialToolKey: String,
    repository: CalculationRepository,
    maintenanceRepository: MaintenanceRepository? = null,
    ownerUid: String? = null,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    var selectedTool by remember(initialToolKey) {
        mutableStateOf(MaintenanceToolRoute.fromKey(initialToolKey))
    }

    LaunchedEffect(initialToolKey) {
        selectedTool = MaintenanceToolRoute.fromKey(initialToolKey)
    }

    BackHandler(onBack = onNavigateBack)

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("maintenance_tool_host_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = selectedTool.fullTitleTr,
            subtitle = "Bakım ve Güvenilirlik • ISO 14224 / ISO 10816 / ISO 22400-2",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B0D11))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaintenanceToolRoute.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                val tabShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(tabShape)
                        .background(
                            if (isSelected) KaplanOrangePrimary else Color(0xFF17191F)
                        )
                        .border(
                            width = if (isSelected) 1.3.dp else 1.dp,
                            color = if (isSelected) KaplanOrangeGlow else KaplanSteelBorder,
                            shape = tabShape
                        )
                        .clickable { selectedTool = tool }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("maint_tab_${tool.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tool.shortTitleTr,
                        color = if (isSelected) Color(0xFF060709) else KaplanMetallicSilver,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 2
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(KaplanOrangePrimary.copy(alpha = 0.45f))
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTool) {
                MaintenanceToolRoute.RELIABILITY_OEE -> MaintReliabilityOeeContent(
                    repository = repository,
                    maintenanceRepository = maintenanceRepository,
                    ownerUid = ownerUid,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                MaintenanceToolRoute.PREDICTIVE -> MaintPredictiveContent(
                    repository = repository,
                    maintenanceRepository = maintenanceRepository,
                    ownerUid = ownerUid,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                MaintenanceToolRoute.LUBRICATION_EQUIP -> MaintLubricationEquipmentContent(
                    repository = repository,
                    maintenanceRepository = maintenanceRepository,
                    ownerUid = ownerUid,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                MaintenanceToolRoute.PLANNING_CALENDAR -> MaintPlanningCalendarContent(
                    maintenanceRepository = maintenanceRepository,
                    ownerUid = ownerUid,
                    noteRepository = noteRepository,
                    onAskKaplanAi = onAskKaplanAi
                )
                MaintenanceToolRoute.REPORTS_WORK_ORDERS -> MaintReportsWorkOrdersContent(
                    maintenanceRepository = maintenanceRepository,
                    ownerUid = ownerUid,
                    noteRepository = noteRepository,
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
        }
    }
}
