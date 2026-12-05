package com.example.ui.screens.automation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.CalculationRepository
import com.example.domain.automation.AnalogDirection
import com.example.domain.automation.AutomationCalculatorsCore
import com.example.domain.automation.PlcAdcResolution
import com.example.domain.automation.SensorSignalKind
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanWarningAmber

@Composable
fun AutoPlcIoCalculatorContent(repository: CalculationRepository) {
    var diStr by remember { mutableStateOf("24") }
    var doStr by remember { mutableStateOf("16") }
    var aiStr by remember { mutableStateOf("6") }
    var aoStr by remember { mutableStateOf("2") }
    var spareStr by remember { mutableStateOf("20") }
    var diChStr by remember { mutableStateOf("16") }
    var doChStr by remember { mutableStateOf("16") }
    var aiChStr by remember { mutableStateOf("8") }
    var aoChStr by remember { mutableStateOf("4") }
    var vendorChoice by remember { mutableStateOf("SIEMENS") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun vendorLabel(key: String): String = when (key) {
        "SIEMENS" -> "Siemens (Katalog Doğrulamalı)"
        "SCHNEIDER" -> "Schneider (Katalog Doğrulamalı)"
        "OMRON" -> "Omron (Katalog Doğrulamalı)"
        "MITSUBISHI" -> "Mitsubishi (Katalog Doğrulamalı)"
        else -> "Genel IEC 61131-3 Planlama"
    }

    fun compute() = AutomationCalculatorsCore.calculatePlcIo(
        diCount = diStr.toIntOrNull() ?: -1,
        doCount = doStr.toIntOrNull() ?: -1,
        aiCount = aiStr.toIntOrNull() ?: -1,
        aoCount = aoStr.toIntOrNull() ?: -1,
        spareRatioPercent = spareStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        diModuleChannels = diChStr.toIntOrNull() ?: 0,
        doModuleChannels = doChStr.toIntOrNull() ?: 0,
        aiModuleChannels = aiChStr.toIntOrNull() ?: 0,
        aoModuleChannels = aoChStr.toIntOrNull() ?: 0,
        selectedVendorNote = vendorLabel(vendorChoice)
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("PLC I/O Kanal ve Modül Kapasitesi", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        AutomationHonestyBanner(
                            title = "Üretici Katalog Doğrulama Notu",
                            message = "Gerçek donanım siparişi için Siemens, Schneider, Omron veya Mitsubishi resmi kataloglarından arka panel besleme akımı ve modül uyumu doğrulanmalıdır.",
                            accentColor = KaplanWarningAmber,
                            testTag = "plc_vendor_notice_banner"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AutomationOptionRow(
                            title = "Hedef PLC Ekosistemi (Referans)",
                            options = listOf(
                                "SIEMENS" to "Siemens",
                                "SCHNEIDER" to "Schneider",
                                "OMRON" to "Omron",
                                "MITSUBISHI" to "Mitsubishi",
                                "GENERIC" to "Genel IEC"
                            ),
                            selectedKey = vendorChoice,
                            onSelect = { vendorChoice = it; isDirty = true; isSaved = false },
                            testTagPrefix = "plc_vendor"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(diStr, { diStr = it; isDirty = true; isSaved = false }, "Dijital Giriş (DI)", "nokta", "input_plc_di", modifier = mod) },
                            second = { mod -> KaplanNumberField(doStr, { doStr = it; isDirty = true; isSaved = false }, "Dijital Çıkış (DO)", "nokta", "input_plc_do", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(aiStr, { aiStr = it; isDirty = true; isSaved = false }, "Analog Giriş (AI)", "nokta", "input_plc_ai", modifier = mod) },
                            second = { mod -> KaplanNumberField(aoStr, { aoStr = it; isDirty = true; isSaved = false }, "Analog Çıkış (AO)", "nokta", "input_plc_ao", modifier = mod) }
                        )
                        KaplanNumberField(spareStr, { spareStr = it; isDirty = true; isSaved = false }, "Yedek Kanal Oranı", "%", "input_plc_spare")
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(diChStr, { diChStr = it; isDirty = true; isSaved = false }, "DI Modül Kanalı", "knl", "input_plc_dich", modifier = mod) },
                            second = { mod -> KaplanNumberField(doChStr, { doChStr = it; isDirty = true; isSaved = false }, "DO Modül Kanalı", "knl", "input_plc_doch", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(aiChStr, { aiChStr = it; isDirty = true; isSaved = false }, "AI Modül Kanalı", "knl", "input_plc_aich", modifier = mod) },
                            second = { mod -> KaplanNumberField(aoChStr, { aoChStr = it; isDirty = true; isSaved = false }, "AO Modül Kanalı", "knl", "input_plc_aoch", modifier = mod) }
                        )
                        AutomationCalculateButton(isDirty = isDirty, onClick = {
                            result = compute()
                            isDirty = false
                            isSaved = false
                        })
                    }
                }
            }
        },
        rightContent = {
            item { AutomationResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun Auto4To20MaCalculatorContent(repository: CalculationRepository) {
    var direction by remember { mutableStateOf(AnalogDirection.SIGNAL_TO_PHYSICAL) }
    var signalOrValStr by remember { mutableStateOf("12.0") }
    var minStr by remember { mutableStateOf("0") }
    var maxStr by remember { mutableStateOf("10") }
    var unitStr by remember { mutableStateOf("bar") }
    var loopResStr by remember { mutableStateOf("250") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsCore.calculate4To20Ma(
        direction = direction,
        inputSignalOrValue = signalOrValStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        rangeMin = minStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        rangeMax = maxStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        engineeringUnit = unitStr.ifBlank { "birim" },
        loopResistanceOhms = loopResStr.trim().takeIf { it.isNotEmpty() }?.let { it.replace(',', '.').toDoubleOrNull() ?: -1.0 }
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("4–20 mA Akım Döngüsü Ölçekleme (NAMUR NE 43)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AutomationOptionRow(
                            title = "Dönüşüm Yönü",
                            options = AnalogDirection.entries.map { it.name to it.labelTr },
                            selectedKey = direction.name,
                            onSelect = {
                                direction = AnalogDirection.valueOf(it)
                                signalOrValStr = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "12.0" else "5.0"
                                isDirty = true; isSaved = false
                            },
                            testTagPrefix = "ma_dir"
                        )
                        KaplanNumberField(
                            value = signalOrValStr,
                            onValueChange = { signalOrValStr = it; isDirty = true; isSaved = false },
                            label = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "Anlık Döngü Akımı (I)" else "Fiziksel Değer (Y)",
                            unitSuffix = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "mA" else unitStr,
                            testTag = "input_4_20_value"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(minStr, { minStr = it; isDirty = true; isSaved = false }, "Ölçüm Alt Sınırı (4 mA)", unitStr, "input_4_20_min", modifier = mod) },
                            second = { mod -> KaplanNumberField(maxStr, { maxStr = it; isDirty = true; isSaved = false }, "Ölçüm Üst Sınırı (20 mA)", unitStr, "input_4_20_max", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(loopResStr, { loopResStr = it; isDirty = true; isSaved = false }, "Toplam Döngü R (Opsiyonel)", "Ω", "input_4_20_res", modifier = mod) },
                            second = { mod ->
                                AutomationOptionRow(
                                    title = "Mühendislik Birimi",
                                    options = listOf("bar" to "bar", "°C" to "°C", "m³/h" to "m³/h", "mm" to "mm"),
                                    selectedKey = unitStr,
                                    onSelect = { unitStr = it; isDirty = true; isSaved = false },
                                    testTagPrefix = "ma_unit"
                                )
                            }
                        )
                        AutomationCalculateButton(isDirty = isDirty, onClick = {
                            result = compute()
                            isDirty = false
                            isSaved = false
                        })
                    }
                }
            }
        },
        rightContent = {
            item { AutomationResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun Auto0To10VCalculatorContent(repository: CalculationRepository) {
    var direction by remember { mutableStateOf(AnalogDirection.SIGNAL_TO_PHYSICAL) }
    var inputStr by remember { mutableStateOf("5.0") }
    var minStr by remember { mutableStateOf("0") }
    var maxStr by remember { mutableStateOf("1500") }
    var unitStr by remember { mutableStateOf("rpm") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsCore.calculate0To10V(
        direction = direction,
        inputVoltageOrValue = inputStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        rangeMin = minStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        rangeMax = maxStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        engineeringUnit = unitStr
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("0–10 V Gerilim Sinyali Ölçekleme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AutomationOptionRow(
                            title = "Dönüşüm Yönü",
                            options = AnalogDirection.entries.map { it.name to it.labelTr },
                            selectedKey = direction.name,
                            onSelect = {
                                direction = AnalogDirection.valueOf(it)
                                inputStr = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "5.0" else "750"
                                isDirty = true; isSaved = false
                            },
                            testTagPrefix = "v10_dir"
                        )
                        KaplanNumberField(
                            value = inputStr,
                            onValueChange = { inputStr = it; isDirty = true; isSaved = false },
                            label = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "Giriş Gerilimi (U)" else "Hedef Fiziksel Değer",
                            unitSuffix = if (direction == AnalogDirection.SIGNAL_TO_PHYSICAL) "V" else unitStr,
                            testTag = "input_0_10_value"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(minStr, { minStr = it; isDirty = true; isSaved = false }, "Ölçek Min (0 V)", unitStr, "input_0_10_min", modifier = mod) },
                            second = { mod -> KaplanNumberField(maxStr, { maxStr = it; isDirty = true; isSaved = false }, "Ölçek Max (10 V)", unitStr, "input_0_10_max", modifier = mod) }
                        )
                        AutomationOptionRow(
                            title = "Birim",
                            options = listOf("rpm" to "rpm", "Hz" to "Hz", "°C" to "°C", "%" to "%"),
                            selectedKey = unitStr,
                            onSelect = { unitStr = it; isDirty = true; isSaved = false },
                            testTagPrefix = "v10_unit"
                        )
                        AutomationCalculateButton(isDirty = isDirty, onClick = {
                            result = compute()
                            isDirty = false
                            isSaved = false
                        })
                    }
                }
            }
        },
        rightContent = {
            item { AutomationResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun AutoPidControlCalculatorContent(repository: CalculationRepository) {
    var spStr by remember { mutableStateOf("100.0") }
    var pvStr by remember { mutableStateOf("80.0") }
    var kpStr by remember { mutableStateOf("2.0") }
    var kiStr by remember { mutableStateOf("0.5") }
    var kdStr by remember { mutableStateOf("0.1") }
    var dtStr by remember { mutableStateOf("0.1") }
    var prevErrStr by remember { mutableStateOf("22.0") }
    var prevIntStr by remember { mutableStateOf("10.0") }
    var minOutStr by remember { mutableStateOf("0") }
    var maxOutStr by remember { mutableStateOf("100") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsCore.calculatePidControl(
        setpoint = spStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        measuredValue = pvStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        kp = kpStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        ki = kiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        kd = kdStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        timeStepSec = dtStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        previousError = prevErrStr.replace(',', '.').toDoubleOrNull() ?: 0.0,
        accumulatedIntegral = prevIntStr.replace(',', '.').toDoubleOrNull() ?: 0.0,
        minOutputPct = minOutStr.replace(',', '.').toDoubleOrNull() ?: 0.0,
        maxOutputPct = maxOutStr.replace(',', '.').toDoubleOrNull() ?: 100.0
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Ayrık PID Kontrol & Simülasyon", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        AutomationHonestyBanner(
                            title = "Gerçek Zamanlı Kontrol Cihazı Değildir",
                            message = "Bu modül gerçek zamanlı saha/PLC kontrolü YAPMAZ; yalnızca teorik PID denklemini hesaplar ve 5 adımlı matematiksel simülasyon gösterir.",
                            accentColor = KaplanWarningAmber,
                            testTag = "pid_simulation_disclaimer_banner"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(spStr, { spStr = it; isDirty = true; isSaved = false }, "Set Değeri (SP)", "", "input_pid_sp", modifier = mod) },
                            second = { mod -> KaplanNumberField(pvStr, { pvStr = it; isDirty = true; isSaved = false }, "Ölçülen Değer (PV)", "", "input_pid_pv", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(kpStr, { kpStr = it; isDirty = true; isSaved = false }, "Kp (Oransal)", "", "input_pid_kp", modifier = mod) },
                            second = { mod -> KaplanNumberField(kiStr, { kiStr = it; isDirty = true; isSaved = false }, "Ki (İntegral)", "1/s", "input_pid_ki", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(kdStr, { kdStr = it; isDirty = true; isSaved = false }, "Kd (Türev)", "s", "input_pid_kd", modifier = mod) },
                            second = { mod -> KaplanNumberField(dtStr, { dtStr = it; isDirty = true; isSaved = false }, "Zaman Adımı (Δt)", "s", "input_pid_dt", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(prevErrStr, { prevErrStr = it; isDirty = true; isSaved = false }, "Önceki Hata e(k-1)", "", "input_pid_preverr", modifier = mod) },
                            second = { mod -> KaplanNumberField(prevIntStr, { prevIntStr = it; isDirty = true; isSaved = false }, "Birikmiş İntegral", "", "input_pid_prevint", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(minOutStr, { minOutStr = it; isDirty = true; isSaved = false }, "Çıkış Alt Sınırı", "%", "input_pid_min", modifier = mod) },
                            second = { mod -> KaplanNumberField(maxOutStr, { maxOutStr = it; isDirty = true; isSaved = false }, "Çıkış Üst Sınırı", "%", "input_pid_max", modifier = mod) }
                        )
                        AutomationCalculateButton(isDirty = isDirty, onClick = {
                            result = compute()
                            isDirty = false
                            isSaved = false
                        })
                    }
                }
            }
        },
        rightContent = {
            item { AutomationResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun AutoSensorScalingCalculatorContent(repository: CalculationRepository) {
    var signalKind by remember { mutableStateOf(SensorSignalKind.ANALOG_4_20_MA) }
    var adcRes by remember { mutableStateOf(PlcAdcResolution.SIEMENS_27648) }
    var rawStr by remember { mutableStateOf("13824") }
    var physMinStr by remember { mutableStateOf("0") }
    var physMaxStr by remember { mutableStateOf("500") }
    var physUnit by remember { mutableStateOf("mm") }
    var swFreqStr by remember { mutableStateOf("100") }
    var scanMsStr by remember { mutableStateOf("4.0") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsCore.calculateSensorScaling(
        signalKind = signalKind,
        adcResolution = adcRes,
        rawOrSwitchInput = rawStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        physicalMin = physMinStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        physicalMax = physMaxStr.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        physicalUnit = physUnit,
        switchingFreqHz = swFreqStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        plcScanTimeMs = scanMsStr.replace(',', '.').toDoubleOrNull() ?: -1.0
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Sensör Ölçeklendirme & PNP/NPN Bağlantı", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AutomationOptionRow(
                            title = "Sensör Çıkış Türü",
                            options = SensorSignalKind.entries.map { it.name to it.labelTr },
                            selectedKey = signalKind.name,
                            onSelect = { signalKind = SensorSignalKind.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "sensor_kind"
                        )
                        if (signalKind == SensorSignalKind.ANALOG_4_20_MA || signalKind == SensorSignalKind.ANALOG_0_10_V) {
                            AutomationOptionRow(
                                title = "PLC ADC Çözünürlüğü",
                                options = PlcAdcResolution.entries.map { it.name to it.labelTr },
                                selectedKey = adcRes.name,
                                onSelect = { adcRes = PlcAdcResolution.valueOf(it); isDirty = true; isSaved = false },
                                testTagPrefix = "sensor_adc"
                            )
                            KaplanNumberField(rawStr, { rawStr = it; isDirty = true; isSaved = false }, "Ham ADC Sayısı (RAW)", "sayım", "input_sensor_raw")
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(physMinStr, { physMinStr = it; isDirty = true; isSaved = false }, "Fiziksel Min", physUnit, "input_sensor_pmin", modifier = mod) },
                                second = { mod -> KaplanNumberField(physMaxStr, { physMaxStr = it; isDirty = true; isSaved = false }, "Fiziksel Max", physUnit, "input_sensor_pmax", modifier = mod) }
                            )
                            AutomationOptionRow(
                                title = "Birim",
                                options = listOf("mm" to "mm", "bar" to "bar", "°C" to "°C", "kg" to "kg"),
                                selectedKey = physUnit,
                                onSelect = { physUnit = it; isDirty = true; isSaved = false },
                                testTagPrefix = "sensor_unit"
                            )
                        } else {
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(swFreqStr, { swFreqStr = it; isDirty = true; isSaved = false }, "Anahtarlama Frekansı", "Hz", "input_sensor_freq", modifier = mod) },
                                second = { mod -> KaplanNumberField(scanMsStr, { scanMsStr = it; isDirty = true; isSaved = false }, "PLC Tarama Süresi", "ms", "input_sensor_scan", modifier = mod) }
                            )
                        }
                        AutomationCalculateButton(isDirty = isDirty, onClick = {
                            result = compute()
                            isDirty = false
                            isSaved = false
                        })
                    }
                }
            }
        },
        rightContent = {
            item { AutomationResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}
