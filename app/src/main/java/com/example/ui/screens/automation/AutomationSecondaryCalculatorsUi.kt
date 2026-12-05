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
import com.example.domain.automation.AutomationCalculatorsMotionComm
import com.example.domain.automation.ContactorUtilizationCategory
import com.example.domain.automation.IndustrialProtocolType
import com.example.domain.automation.ModbusFunctionOption
import com.example.domain.automation.VfdLoadProfile
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanWarningAmber

@Composable
fun AutoMotorDriveCalculatorContent(repository: CalculationRepository) {
    var kwStr by remember { mutableStateOf("7.5") }
    var voltStr by remember { mutableStateOf("400") }
    var ampStr by remember { mutableStateOf("15.2") }
    var ratedFStr by remember { mutableStateOf("50") }
    var targetFStr by remember { mutableStateOf("50") }
    var poleStr by remember { mutableStateOf("4") }
    var tempStr by remember { mutableStateOf("40") }
    var altStr by remember { mutableStateOf("500") }
    var profile by remember { mutableStateOf(VfdLoadProfile.CONSTANT_TORQUE) }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsMotionComm.calculateMotorDrive(
        motorPowerKw = kwStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        motorVoltageVolts = voltStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        motorCurrentAmps = ampStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        ratedFreqHz = ratedFStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        targetFreqHz = targetFStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        poleCount = poleStr.toIntOrNull() ?: 0,
        loadProfile = profile,
        ambientTempC = tempStr.replace(',', '.').toDoubleOrNull() ?: -99.0,
        altitudeMeters = altStr.replace(',', '.').toDoubleOrNull() ?: -1.0
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Motor Sürücü (VFD / İnvertör) Boyutlandırma", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AutomationOptionRow(
                            title = "Uygulama Yük Profili (IEC 61800)",
                            options = VfdLoadProfile.entries.map { it.name to it.labelTr },
                            selectedKey = profile.name,
                            onSelect = { profile = VfdLoadProfile.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "vfd_profile"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(kwStr, { kwStr = it; isDirty = true; isSaved = false }, "Motor Gücü (Pn)", "kW", "input_vfd_kw", modifier = mod) },
                            second = { mod -> KaplanNumberField(voltStr, { voltStr = it; isDirty = true; isSaved = false }, "Motor Gerilimi (Un)", "V", "input_vfd_volt", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(ampStr, { ampStr = it; isDirty = true; isSaved = false }, "Nominal Akım (In)", "A", "input_vfd_amp", modifier = mod) },
                            second = { mod -> KaplanNumberField(poleStr, { poleStr = it; isDirty = true; isSaved = false }, "Kutup Sayısı (2p)", "", "input_vfd_pole", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(ratedFStr, { ratedFStr = it; isDirty = true; isSaved = false }, "Anma Frekansı", "Hz", "input_vfd_rfreq", modifier = mod) },
                            second = { mod -> KaplanNumberField(targetFStr, { targetFStr = it; isDirty = true; isSaved = false }, "Hedef Frekans", "Hz", "input_vfd_tfreq", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(tempStr, { tempStr = it; isDirty = true; isSaved = false }, "Pano Sıcaklığı", "°C", "input_vfd_temp", modifier = mod) },
                            second = { mod -> KaplanNumberField(altStr, { altStr = it; isDirty = true; isSaved = false }, "Kurulum Rakımı", "m", "input_vfd_alt", modifier = mod) }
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
fun AutoEncoderRpmCalculatorContent(repository: CalculationRepository) {
    var pprStr by remember { mutableStateOf("1024") }
    var directionKey by remember { mutableStateOf("RPM_TO_HZ") }
    var valStr by remember { mutableStateOf("1500") }
    var quadKey by remember { mutableStateOf("4") }
    var mechType by remember { mutableStateOf("NONE") }
    var mechDimStr by remember { mutableStateOf("100") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsMotionComm.calculateEncoderRpm(
        ppr = pprStr.toIntOrNull() ?: 0,
        rpmOrFrequencyInput = valStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        isInputFrequencyHz = directionKey == "HZ_TO_RPM",
        quadratureMultiplier = quadKey.toIntOrNull() ?: 4,
        wheelDiameterOrLeadMm = if (mechType == "NONE") null else mechDimStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        isLeadScrewNotWheel = mechType == "SCREW"
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Artımsal Encoder & Kuadratür Frekans Hesabı", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        AutomationOptionRow(
                            title = "Hesaplama Yönü",
                            options = listOf("RPM_TO_HZ" to "Devir (rpm) → Frekans (Hz)", "HZ_TO_RPM" to "Frekans (Hz) → Devir (rpm)"),
                            selectedKey = directionKey,
                            onSelect = {
                                directionKey = it
                                valStr = if (it == "RPM_TO_HZ") "1500" else "25600"
                                isDirty = true; isSaved = false
                            },
                            testTagPrefix = "enc_dir"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(pprStr, { pprStr = it; isDirty = true; isSaved = false }, "Encoder PPR", "darbe/dev", "input_enc_ppr", modifier = mod) },
                            second = { mod ->
                                KaplanNumberField(
                                    value = valStr,
                                    onValueChange = { valStr = it; isDirty = true; isSaved = false },
                                    label = if (directionKey == "RPM_TO_HZ") "Mil Devri (n)" else "Kanal Frekansı (f_A)",
                                    unitSuffix = if (directionKey == "RPM_TO_HZ") "rpm" else "Hz",
                                    testTag = "input_enc_val",
                                    modifier = mod
                                )
                            }
                        )
                        AutomationOptionRow(
                            title = "PLC Sayıcı Çözme Modu",
                            options = listOf("1" to "1× (Tek Kenar)", "2" to "2×", "4" to "4× Kuadratür (A+B)"),
                            selectedKey = quadKey,
                            onSelect = { quadKey = it; isDirty = true; isSaved = false },
                            testTagPrefix = "enc_quad"
                        )
                        AutomationOptionRow(
                            title = "Lineer Aktarma (Opsiyonel)",
                            options = listOf("NONE" to "Sadece Döner", "WHEEL" to "Ölçüm Tekeri Çapı", "SCREW" to "Vidalı Mil Hatvesi"),
                            selectedKey = mechType,
                            onSelect = { mechType = it; isDirty = true; isSaved = false },
                            testTagPrefix = "enc_mech"
                        )
                        if (mechType != "NONE") {
                            KaplanNumberField(
                                value = mechDimStr,
                                onValueChange = { mechDimStr = it; isDirty = true; isSaved = false },
                                label = if (mechType == "WHEEL") "Teker Çapı (D)" else "Vidalı Mil Hatvesi (p)",
                                unitSuffix = "mm",
                                testTag = "input_enc_mechdim"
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

@Composable
fun AutoRelayContactorCalculatorContent(repository: CalculationRepository) {
    var category by remember { mutableStateOf(ContactorUtilizationCategory.AC3) }
    var currentStr by remember { mutableStateOf("18.5") }
    var voltStr by remember { mutableStateOf("400") }
    var coilVolt by remember { mutableStateOf("24V DC") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsMotionComm.calculateRelayContactor(
        category = category,
        loadCurrentAmps = currentStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        loadVoltageVolts = voltStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        coilVoltageText = coilVolt
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Röle ve Kontaktör Ön Seçim Yardımcısı (IEC 60947-4-1)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        AutomationHonestyBanner(
                            title = "Üretici Katalog Doğrulama Gereklidir",
                            message = "Hesaplanan kademe IEC 60947-4-1 kullanım kategorisine göre ön seçimdir; kısa devre koordinasyonu ve ömür eğrisi üretici kataloğundan kontrol edilmelidir.",
                            accentColor = KaplanWarningAmber,
                            testTag = "contactor_catalog_notice_banner"
                        )
                        AutomationOptionRow(
                            title = "IEC Kullanım Kategorisi",
                            options = ContactorUtilizationCategory.entries.map { it.name to it.labelTr },
                            selectedKey = category.name,
                            onSelect = { category = ContactorUtilizationCategory.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "contactor_cat"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(currentStr, { currentStr = it; isDirty = true; isSaved = false }, "Yük Akımı (Ie)", "A", "input_contactor_ie", modifier = mod) },
                            second = { mod -> KaplanNumberField(voltStr, { voltStr = it; isDirty = true; isSaved = false }, "Yük Gerilimi (Ue)", "V", "input_contactor_ue", modifier = mod) }
                        )
                        AutomationOptionRow(
                            title = "Bobin Besleme Gerilimi",
                            options = listOf("24V DC" to "24V DC", "230V AC" to "230V AC", "110V AC" to "110V AC", "24V AC" to "24V AC"),
                            selectedKey = coilVolt,
                            onSelect = { coilVolt = it; isDirty = true; isSaved = false },
                            testTagPrefix = "contactor_coil"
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
fun AutoIndustrialCommCalculatorContent(repository: CalculationRepository) {
    var protocol by remember { mutableStateOf(IndustrialProtocolType.MODBUS_RTU) }
    var slaveStr by remember { mutableStateOf("1") }
    var modbusFc by remember { mutableStateOf(ModbusFunctionOption.READ_HOLDING) }
    var addrStr by remember { mutableStateOf("100") }
    var qtyStr by remember { mutableStateOf("2") }
    var baudStr by remember { mutableStateOf("9600") }
    var cycleStr by remember { mutableStateOf("4.0") }
    var wdStr by remember { mutableStateOf("3") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsMotionComm.calculateIndustrialComm(
        protocol = protocol,
        slaveOrUnitId = slaveStr.toIntOrNull() ?: -1,
        modbusFunction = modbusFc,
        zeroBasedAddress = addrStr.toIntOrNull() ?: -1,
        quantityOrValue = qtyStr.toIntOrNull() ?: -1,
        baudRateBps = baudStr.toIntOrNull() ?: -1,
        updateCycleMs = cycleStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        watchdogMultiplier = wdStr.toIntOrNull() ?: 0
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Endüstriyel Haberleşme & Paket Araçları", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        AutomationHonestyBanner(
                            title = "Çevrimdışı Protokol & Paket Yardım Aracı",
                            message = "Gerçek PLC veya saha cihazıyla canlı bağlantı KURULMAMIŞTIR. Yalnızca adres eşleme, gerçek CRC-16 çerçevesi ve zamanlama hesabı üretir.",
                            accentColor = KaplanMetallicSilver,
                            testTag = "comm_offline_disclaimer_banner"
                        )
                        AutomationOptionRow(
                            title = "Protokol Seçimi",
                            options = IndustrialProtocolType.entries.map { it.name to it.labelTr },
                            selectedKey = protocol.name,
                            onSelect = { protocol = IndustrialProtocolType.valueOf(it); isDirty = true; isSaved = false },
                            testTagPrefix = "comm_proto"
                        )
                        if (protocol == IndustrialProtocolType.MODBUS_RTU || protocol == IndustrialProtocolType.MODBUS_TCP) {
                            AutomationOptionRow(
                                title = "Modbus Fonksiyon Kodu",
                                options = ModbusFunctionOption.entries.map { it.name to it.labelTr },
                                selectedKey = modbusFc.name,
                                onSelect = { modbusFc = ModbusFunctionOption.valueOf(it); isDirty = true; isSaved = false },
                                testTagPrefix = "comm_fc"
                            )
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(slaveStr, { slaveStr = it; isDirty = true; isSaved = false }, "Slave / Unit ID", "1..247", "input_comm_slave", modifier = mod) },
                                second = { mod -> KaplanNumberField(addrStr, { addrStr = it; isDirty = true; isSaved = false }, "0-Tabanlı Adres", "dec", "input_comm_addr", modifier = mod) }
                            )
                            KaplanNumberField(qtyStr, { qtyStr = it; isDirty = true; isSaved = false }, "Okuma Adedi / Yazılacak Değer", "", "input_comm_qty")
                        }
                        if (protocol == IndustrialProtocolType.MODBUS_RTU || protocol == IndustrialProtocolType.RS485) {
                            AutomationOptionRow(
                                title = "Seri Baud Hızı (bps)",
                                options = listOf("9600" to "9600", "19200" to "19200", "38400" to "38400", "115200" to "115200"),
                                selectedKey = baudStr,
                                onSelect = { baudStr = it; isDirty = true; isSaved = false },
                                testTagPrefix = "comm_baud"
                            )
                        }
                        if (protocol == IndustrialProtocolType.PROFINET || protocol == IndustrialProtocolType.ETHERNET_IP) {
                            ResponsiveTwoColumnPair(
                                first = { mod -> KaplanNumberField(cycleStr, { cycleStr = it; isDirty = true; isSaved = false }, if (protocol == IndustrialProtocolType.PROFINET) "Update Cycle" else "RPI Süresi", "ms", "input_comm_cycle", modifier = mod) },
                                second = { mod -> KaplanNumberField(wdStr, { wdStr = it; isDirty = true; isSaved = false }, "Watchdog Çarpanı", "×", "input_comm_wd", modifier = mod) }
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

@Composable
fun AutoTimingCalculatorContent(repository: CalculationRepository) {
    var scanStr by remember { mutableStateOf("10.0") }
    var filterStr by remember { mutableStateOf("3.0") }
    var outDelayStr by remember { mutableStateOf("5.0") }
    var speedStr by remember { mutableStateOf("30.0") }
    var partLenStr by remember { mutableStateOf("100.0") }
    var pitchStr by remember { mutableStateOf("250.0") }
    var timerStr by remember { mutableStateOf("2.5") }
    var isDirty by remember { mutableStateOf(false) }
    var isSaved by remember { mutableStateOf(false) }

    fun compute() = AutomationCalculatorsMotionComm.calculateAutomationTiming(
        plcScanTimeMs = scanStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        inputFilterMs = filterStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        outputSwitchMs = outDelayStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        conveyorSpeedMPerMin = speedStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        partLengthMm = partLenStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        partPitchMm = pitchStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
        timerSetpointSec = timerStr.replace(',', '.').toDoubleOrNull() ?: -1.0
    )

    var result by remember { mutableStateOf(compute()) }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("PLC Tarama, Hat Zamanlaması & TON/TOF", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(scanStr, { scanStr = it; isDirty = true; isSaved = false }, "PLC Tarama (T_scan)", "ms", "input_time_scan", modifier = mod) },
                            second = { mod -> KaplanNumberField(filterStr, { filterStr = it; isDirty = true; isSaved = false }, "DI Filtre Gecikmesi", "ms", "input_time_filter", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(outDelayStr, { outDelayStr = it; isDirty = true; isSaved = false }, "DO Çıkış Gecikmesi", "ms", "input_time_out", modifier = mod) },
                            second = { mod -> KaplanNumberField(speedStr, { speedStr = it; isDirty = true; isSaved = false }, "Konveyör Hızı", "m/dk", "input_time_speed", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(partLenStr, { partLenStr = it; isDirty = true; isSaved = false }, "Parça Boyu (L)", "mm", "input_time_len", modifier = mod) },
                            second = { mod -> KaplanNumberField(pitchStr, { pitchStr = it; isDirty = true; isSaved = false }, "Parça Hatvesi", "mm", "input_time_pitch", modifier = mod) }
                        )
                        KaplanNumberField(timerStr, { timerStr = it; isDirty = true; isSaved = false }, "IEC TON/TOF Zamanlayıcı Ayarı", "s", "input_time_timer")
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
