package com.example.ui.screens.civil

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

enum class CivilToolRoute(
    val key: String,
    val shortTitleTr: String,
    val fullTitleTr: String
) {
    STATICS("civil_beam_column_statics", "1. Statik & Mukavemet", "1. Statik ve Mukavemet (V, M, Sehim, I, W)"),
    CONCRETE("civil_concrete_rebar", "2. Betonarme", "2. Betonarme Kiriş / Kolon / Döşeme / Donatı"),
    STEEL("civil_steel_profile", "3. Çelik Konstrüksiyon", "3. Çelik Profiller & Bulon/Kaynak Bağlantıları"),
    FOUNDATION("civil_foundation_soil", "4. Temel ve Zemin", "4. Temel, Zemin Basıncı & Kazı/Dolgu"),
    MATERIALS_QUANTITY("civil_materials_quantity", "5. Metraj & Malzeme", "5. Yapı Malzemesi ve Metraj Hesaplama");

    companion object {
        fun fromKey(key: String): CivilToolRoute =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STATICS
    }
}

@Composable
fun CivilToolScreen(
    initialToolKey: String,
    repository: CalculationRepository,
    noteRepository: NoteRepository? = null,
    onOpenUnitConverter: () -> Unit = {},
    onAskKaplanAi: (String) -> Unit = {},
    onNavigateBack: () -> Unit
) {
    var selectedTool by remember(initialToolKey) {
        mutableStateOf(CivilToolRoute.fromKey(initialToolKey))
    }

    LaunchedEffect(initialToolKey) {
        selectedTool = CivilToolRoute.fromKey(initialToolKey)
    }

    BackHandler(onBack = onNavigateBack)

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("civil_tool_host_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = selectedTool.fullTitleTr,
            subtitle = "İnşaat ve Yapı Mühendisliği • TS 500 / TBDY 2018 / Eurocode",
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
            CivilToolRoute.entries.forEach { tool ->
                val isSelected = tool == selectedTool
                val tabShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(tabShape)
                        .background(if (isSelected) KaplanOrangePrimary else Color(0xFF17191F))
                        .border(
                            width = if (isSelected) 1.3.dp else 1.dp,
                            color = if (isSelected) KaplanOrangeGlow else KaplanSteelBorder,
                            shape = tabShape
                        )
                        .clickable { selectedTool = tool }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("civil_tab_${tool.key}"),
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
                CivilToolRoute.STATICS -> CivilStaticsContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                CivilToolRoute.CONCRETE -> CivilConcreteContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                CivilToolRoute.STEEL -> CivilSteelContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                CivilToolRoute.FOUNDATION -> CivilFoundationContent(
                    repository = repository,
                    noteRepository = noteRepository,
                    onOpenUnitConverter = onOpenUnitConverter,
                    onAskKaplanAi = onAskKaplanAi
                )
                CivilToolRoute.MATERIALS_QUANTITY -> CivilMaterialsQuantityContent(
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
