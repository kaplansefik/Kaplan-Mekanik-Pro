package com.example.ui.screens.electrical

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangeGlow
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSteelBorder

enum class ElectricalToolRoute(
    val key: String,
    val shortTitleTr: String,
    val fullTitleTr: String
) {
    FUNDAMENTALS("elec_fundamentals", "1. Temel / Ohm", "1. Elektriksel Temel Hesaplamalar"),
    CABLE_SIZING("elec_cable_sizing", "2. Kablo Kesiti", "2. Kablo Kesiti Hesaplama"),
    VOLTAGE_DROP("elec_voltage_drop", "3. Gerilim Düşümü", "3. Gerilim Düşümü Hesaplama"),
    MOTOR("elec_motor", "4. Elektrik Motoru", "4. Elektrik Motoru Hesaplama"),
    THREE_PHASE("elec_three_phase", "5. Üç Fazlı Sistem", "5. Üç Fazlı Sistem Hesaplama"),
    TRANSFORMER("elec_transformer", "6. Transformatör", "6. Transformatör Hesaplama"),
    BREAKER_SELECTION("elec_breaker_selection", "7. Sigorta & Şalter", "7. Sigorta ve Şalter Seçimi"),
    POWER_FACTOR("elec_power_factor", "8. Kompanzasyon", "8. Güç Faktörü ve Kompanzasyon"),
    POWER_ENERGY("elec_power_energy", "9. Güç & Enerji", "9. Elektriksel Güç ve Enerji"),
    RESISTOR_CIRCUIT("elec_resistor_circuit", "10. Direnç & Devre", "10. Direnç ve Devre Hesaplama");

    companion object {
        fun fromKey(key: String): ElectricalToolRoute =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FUNDAMENTALS
    }
}

@Composable
fun ElectricalToolScreen(
    initialToolKey: String,
    repository: CalculationRepository,
    onNavigateBack: () -> Unit
) {
    var selectedTool by remember(initialToolKey) {
        mutableStateOf(ElectricalToolRoute.fromKey(initialToolKey))
    }

    LaunchedEffect(initialToolKey) {
        selectedTool = ElectricalToolRoute.fromKey(initialToolKey)
    }

    BackHandler(onBack = onNavigateBack)

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("electrical_tool_host_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = selectedTool.fullTitleTr,
            subtitle = "Elektrik ve Elektronik Mühendisliği • IEC / TS",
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
            ElectricalToolRoute.entries.forEach { tool ->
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
                        .testTag("elec_tab_${tool.key}"),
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
                ElectricalToolRoute.FUNDAMENTALS -> ElecFundamentalsCalculatorContent(repository)
                ElectricalToolRoute.CABLE_SIZING -> ElecCableSizingCalculatorContent(repository)
                ElectricalToolRoute.VOLTAGE_DROP -> ElecVoltageDropCalculatorContent(repository)
                ElectricalToolRoute.MOTOR -> ElecMotorCalculatorContent(repository)
                ElectricalToolRoute.THREE_PHASE -> ElecThreePhaseCalculatorContent(repository)
                ElectricalToolRoute.TRANSFORMER -> ElecTransformerCalculatorContent(repository)
                ElectricalToolRoute.BREAKER_SELECTION -> ElecBreakerSelectionCalculatorContent(repository)
                ElectricalToolRoute.POWER_FACTOR -> ElecPowerFactorCalculatorContent(repository)
                ElectricalToolRoute.POWER_ENERGY -> ElecPowerEnergyCalculatorContent(repository)
                ElectricalToolRoute.RESISTOR_CIRCUIT -> ElecResistorCircuitCalculatorContent(repository)
            }
        }
        }
    }
}
