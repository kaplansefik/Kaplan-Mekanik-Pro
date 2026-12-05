package com.example.ui.screens.automation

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

enum class AutomationToolRoute(
    val key: String,
    val shortTitleTr: String,
    val fullTitleTr: String
) {
    PLC_IO("auto_plc_io", "1. PLC I/O", "1. PLC Giriş / Çıkış Hesaplama"),
    SIGNAL_4_20_MA("auto_4_20_ma", "2. 4-20 mA", "2. 4-20 mA Sinyal Hesaplama"),
    SIGNAL_0_10_V("auto_0_10_v", "3. 0-10 V", "3. 0-10 V Sinyal Hesaplama"),
    PID_CONTROL("auto_pid_control", "4. PID Kontrol", "4. PID Kontrol Hesaplama"),
    SENSOR_SCALING("auto_sensor_scaling", "5. Sensör", "5. Sensör Ölçeklendirme"),
    MOTOR_DRIVE("auto_motor_drive", "6. Motor Sürücü", "6. Motor Sürücü (VFD) Hesaplama"),
    ENCODER_RPM("auto_encoder_rpm", "7. Encoder & Devir", "7. Encoder ve Devir Hesaplama"),
    RELAY_CONTACTOR("auto_relay_contactor", "8. Röle & Kontaktör", "8. Röle ve Kontaktör Seçim Yardımcısı"),
    INDUSTRIAL_COMM("auto_industrial_comm", "9. Haberleşme", "9. Endüstriyel Haberleşme Araçları"),
    AUTOMATION_TIMING("auto_timing", "10. Zamanlama", "10. Otomasyon Zamanlama Hesaplama");

    companion object {
        fun fromKey(key: String): AutomationToolRoute =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PLC_IO
    }
}

@Composable
fun AutomationToolScreen(
    initialToolKey: String,
    repository: CalculationRepository,
    onNavigateBack: () -> Unit
) {
    var selectedTool by remember(initialToolKey) {
        mutableStateOf(AutomationToolRoute.fromKey(initialToolKey))
    }

    LaunchedEffect(initialToolKey) {
        selectedTool = AutomationToolRoute.fromKey(initialToolKey)
    }

    BackHandler(onBack = onNavigateBack)

    KaplanCarbonBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("automation_tool_host_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        KaplanTopAppBar(
            title = selectedTool.fullTitleTr,
            subtitle = "Otomasyon ve Kontrol Mühendisliği • IEC / NAMUR",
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
            AutomationToolRoute.entries.forEach { tool ->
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
                        .testTag("auto_tab_${tool.key}"),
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
                AutomationToolRoute.PLC_IO -> AutoPlcIoCalculatorContent(repository)
                AutomationToolRoute.SIGNAL_4_20_MA -> Auto4To20MaCalculatorContent(repository)
                AutomationToolRoute.SIGNAL_0_10_V -> Auto0To10VCalculatorContent(repository)
                AutomationToolRoute.PID_CONTROL -> AutoPidControlCalculatorContent(repository)
                AutomationToolRoute.SENSOR_SCALING -> AutoSensorScalingCalculatorContent(repository)
                AutomationToolRoute.MOTOR_DRIVE -> AutoMotorDriveCalculatorContent(repository)
                AutomationToolRoute.ENCODER_RPM -> AutoEncoderRpmCalculatorContent(repository)
                AutomationToolRoute.RELAY_CONTACTOR -> AutoRelayContactorCalculatorContent(repository)
                AutomationToolRoute.INDUSTRIAL_COMM -> AutoIndustrialCommCalculatorContent(repository)
                AutomationToolRoute.AUTOMATION_TIMING -> AutoTimingCalculatorContent(repository)
            }
        }
        }
    }
}
