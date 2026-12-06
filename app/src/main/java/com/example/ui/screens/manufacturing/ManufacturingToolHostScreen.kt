package com.example.ui.screens.manufacturing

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
import com.example.data.repository.NoteRepository
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder

enum class ManufacturingToolRoute(
    val key: String,
    val shortTitleTr: String,
    val fullTitleTr: String
) {
    CNC_MACHINING("mfg_machining_cutting", "1. CNC & Talaşlı", "1. CNC ve Talaşlı İmalat"),
    CUTTING_TOOLS("mfg_cutting_tools", "2. Kesici Takım", "2. Kesici Takım ve Takım Seçimi"),
    SHEET_BENDING("mfg_sheet_bending", "3. Sac & Büküm", "3. Sac İşleme ve Büküm"),
    WELDING_ENGINEERING("mfg_welding_strength", "4. Kaynak", "4. Kaynak Mühendisliği"),
    PRODUCTION_COST("mfg_production_cost", "5. Üretim & Maliyet", "5. Üretim ve Maliyet Hesaplama");

    companion object {
        fun fromKey(key: String): ManufacturingToolRoute =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CNC_MACHINING
    }
}

@Composable
fun ManufacturingToolScreen(
    initialToolKey: String,
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    var selectedTool by remember(initialToolKey) {
        mutableStateOf(ManufacturingToolRoute.fromKey(initialToolKey))
    }

    LaunchedEffect(initialToolKey) {
        selectedTool = ManufacturingToolRoute.fromKey(initialToolKey)
    }

    BackHandler(onBack = onNavigateBack)

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("manufacturing_tool_host_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = selectedTool.fullTitleTr,
            subtitle = "İmalat ve Üretim Mühendisliği • DIN / ISO / EN",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B0C0F))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ManufacturingToolRoute.entries.forEach { tool ->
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
                        .testTag("mfg_tab_${tool.key}"),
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
                ManufacturingToolRoute.CNC_MACHINING -> MfgCncMachiningContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                ManufacturingToolRoute.CUTTING_TOOLS -> MfgCuttingToolsContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                ManufacturingToolRoute.SHEET_BENDING -> MfgSheetBendingContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                ManufacturingToolRoute.WELDING_ENGINEERING -> MfgWeldingEngineeringContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                ManufacturingToolRoute.PRODUCTION_COST -> MfgProductionCostContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
            }
        }
        }
    }
}
