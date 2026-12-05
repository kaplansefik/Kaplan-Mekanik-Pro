package com.example.ui.screens.electrical

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.domain.electrical.ConductorMaterial
import com.example.domain.electrical.ElectricalCalculatorsPowerProtection
import com.example.domain.electrical.ElectricalPhaseSystem
import com.example.domain.electrical.ProtectionDeviceType
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanWarningAmber

@Composable
fun ElecTransformerCalculatorContent(repository: CalculationRepository) {
    var phaseSystem by remember { mutableStateOf(ElectricalPhaseSystem.THREE_PHASE) }
    var u1Str by remember { mutableStateOf("10000") }
    var u2Str by remember { mutableStateOf("400") }
    var snKvaStr by remember { mutableStateOf("400") }
    var betaStr by remember { mutableStateOf("0.80") }
    var cosPhiStr by remember { mutableStateOf("0.85") }
    var p0Str by remember { mutableStateOf("650") }
    var pcuStr by remember { mutableStateOf("4200") }
    var ukStr by remember { mutableStateOf("4.5") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(phaseSystem, u1Str, u2Str, snKvaStr, betaStr, cosPhiStr, p0Str, pcuStr, ukStr) {
        val ukParsed = ukStr.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            raw.replace(',', '.').toDoubleOrNull() ?: -1.0
        }
        ElectricalCalculatorsPowerProtection.calculateTransformer(
            primaryVoltageVolts = u1Str.replace(',', '.').toDoubleOrNull() ?: -1.0,
            secondaryVoltageVolts = u2Str.replace(',', '.').toDoubleOrNull() ?: -1.0,
            ratedPowerKva = snKvaStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            phaseSystem = phaseSystem,
            loadFactorBeta = betaStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            noLoadLossP0Watts = p0Str.trim().takeIf { it.isNotEmpty() }?.replace(',', '.')?.toDoubleOrNull() ?: 0.0,
            loadLossPcuWatts = pcuStr.trim().takeIf { it.isNotEmpty() }?.replace(',', '.')?.toDoubleOrNull() ?: 0.0,
            impedanceUkPercent = ukParsed
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Transformatör Parametreleri (IEC 60076-1)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        ElectricalOptionRow(
                            title = "Faz Yapısı",
                            options = ElectricalPhaseSystem.entries.map { it.name to it.labelTr },
                            selectedKey = phaseSystem.name,
                            onSelect = { phaseSystem = ElectricalPhaseSystem.valueOf(it); isSaved = false },
                            testTagPrefix = "trafo_phase"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(u1Str, { u1Str = it; isSaved = false }, "Primer Gerilim (U1)", "V", "input_trafo_u1", modifier = mod) },
                            second = { mod -> KaplanNumberField(u2Str, { u2Str = it; isSaved = false }, "Sekonder Gerilim (U2)", "V", "input_trafo_u2", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(snKvaStr, { snKvaStr = it; isSaved = false }, "Anma Gücü (Sn)", "kVA", "input_trafo_sn", modifier = mod) },
                            second = { mod -> KaplanNumberField(betaStr, { betaStr = it; isSaved = false }, "Yük Oranı (β)", "", "input_trafo_beta", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "Yük cosφ", "", "input_trafo_cosphi", modifier = mod) },
                            second = { mod -> KaplanNumberField(ukStr, { ukStr = it; isSaved = false }, "uk% (Opsiyonel)", "%", "input_trafo_uk", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(p0Str, { p0Str = it; isSaved = false }, "Boşta Kayıp (P0)", "W", "input_trafo_p0", modifier = mod) },
                            second = { mod -> KaplanNumberField(pcuStr, { pcuStr = it; isSaved = false }, "Yük Kaybı (Pcu)", "W", "input_trafo_pcu", modifier = mod) }
                        )
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun ElecBreakerSelectionCalculatorContent(repository: CalculationRepository) {
    var deviceType by remember { mutableStateOf(ProtectionDeviceType.MCB_C) }
    var ibStr by remember { mutableStateOf("36") }
    var explicitInStr by remember { mutableStateOf("") }
    var izStr by remember { mutableStateOf("") }
    var ikStr by remember { mutableStateOf("") }
    var icuStr by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(deviceType, ibStr, explicitInStr, izStr, ikStr, icuStr) {
        fun parseOpt(raw: String): Double? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return trimmed.replace(',', '.').toDoubleOrNull() ?: -1.0
        }
        ElectricalCalculatorsPowerProtection.calculateBreakerSelection(
            loadCurrentIbAmps = ibStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            deviceType = deviceType,
            cableAmpacityIzAmps = parseOpt(izStr),
            prospectiveShortCircuitKa = parseOpt(ikStr),
            breakerBreakingCapacityIcuKa = parseOpt(icuStr),
            explicitNominalRatingInAmps = parseOpt(explicitInStr)
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Sigorta / Şalter ve Koruma Koordinasyonu",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanWarningAmber.copy(alpha = 0.14f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Koruma Uyarısı",
                                tint = KaplanWarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Kesin doğrulama için Kablo Kapasitesi (Iz), Nokta Kısa Devre Akımı (Ik) ve Şalter Kesme Kapasitesi (Icu) mutlaka girilmelidir.",
                                color = Color(0xFFFDE68A),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        ElectricalOptionRow(
                            title = "Koruma Cihazı Tipi",
                            options = ProtectionDeviceType.entries.map { it.name to it.labelTr },
                            selectedKey = deviceType.name,
                            onSelect = { deviceType = ProtectionDeviceType.valueOf(it); isSaved = false },
                            testTagPrefix = "breaker_type"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(ibStr, { ibStr = it; isSaved = false }, "Yük Akımı (Ib)", "A", "input_breaker_ib", modifier = mod) },
                            second = { mod -> KaplanNumberField(explicitInStr, { explicitInStr = it; isSaved = false }, "Anma Akımı In (Oto=Boş)", "A", "input_breaker_in", modifier = mod) }
                        )
                        KaplanNumberField(izStr, { izStr = it; isSaved = false }, "Kablo Taşıma Kapasitesi (Iz) – Doğrulama İçin", "A", "input_breaker_iz")
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(ikStr, { ikStr = it; isSaved = false }, "Nokta Kısa Devre (Ik)", "kA", "input_breaker_ik", modifier = mod) },
                            second = { mod -> KaplanNumberField(icuStr, { icuStr = it; isSaved = false }, "Kesme Kapasitesi (Icu)", "kA", "input_breaker_icu", modifier = mod) }
                        )
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun ElecPowerFactorCalculatorContent(repository: CalculationRepository) {
    var phaseSystem by remember { mutableStateOf(ElectricalPhaseSystem.THREE_PHASE) }
    var pKwStr by remember { mutableStateOf("100") }
    var pf1Str by remember { mutableStateOf("0.72") }
    var pf2Str by remember { mutableStateOf("0.95") }
    var voltageStr by remember { mutableStateOf("400") }
    var freqStr by remember { mutableStateOf("50") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(phaseSystem, pKwStr, pf1Str, pf2Str, voltageStr, freqStr) {
        ElectricalCalculatorsPowerProtection.calculatePowerFactorCompensation(
            activePowerKw = pKwStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            currentCosPhi = pf1Str.replace(',', '.').toDoubleOrNull() ?: -1.0,
            targetCosPhi = pf2Str.replace(',', '.').toDoubleOrNull() ?: -1.0,
            voltageVolts = voltageStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            frequencyHz = freqStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            isThreePhase = phaseSystem == ElectricalPhaseSystem.THREE_PHASE
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Güç Faktörü & Kompanzasyon (IEC 61921)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        ElectricalOptionRow(
                            title = "Sistem",
                            options = ElectricalPhaseSystem.entries.map { it.name to it.labelTr },
                            selectedKey = phaseSystem.name,
                            onSelect = {
                                phaseSystem = ElectricalPhaseSystem.valueOf(it)
                                voltageStr = phaseSystem.defaultVoltageV.toInt().toString()
                                isSaved = false
                            },
                            testTagPrefix = "pf_phase"
                        )
                        KaplanNumberField(pKwStr, { pKwStr = it; isSaved = false }, "Aktif Yük Gücü (P)", "kW", "input_pf_power")
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(pf1Str, { pf1Str = it; isSaved = false }, "Mevcut cosφ1", "", "input_pf_cos1", modifier = mod) },
                            second = { mod -> KaplanNumberField(pf2Str, { pf2Str = it; isSaved = false }, "Hedef cosφ2", "", "input_pf_cos2", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(voltageStr, { voltageStr = it; isSaved = false }, "Gerilim (U)", "V", "input_pf_voltage", modifier = mod) },
                            second = { mod -> KaplanNumberField(freqStr, { freqStr = it; isSaved = false }, "Frekans (f)", "Hz", "input_pf_freq", modifier = mod) }
                        )
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun ElecPowerEnergyCalculatorContent(repository: CalculationRepository) {
    var supplyMode by remember { mutableStateOf("3_PHASE") }
    var voltageStr by remember { mutableStateOf("400") }
    var currentStr by remember { mutableStateOf("25") }
    var cosPhiStr by remember { mutableStateOf("0.85") }
    var hoursPerDayStr by remember { mutableStateOf("8") }
    var daysStr by remember { mutableStateOf("30") }
    var tariffStr by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(supplyMode, voltageStr, currentStr, cosPhiStr, hoursPerDayStr, daysStr, tariffStr) {
        val tariffParsed = tariffStr.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            raw.replace(',', '.').toDoubleOrNull() ?: -1.0
        }
        ElectricalCalculatorsPowerProtection.calculatePowerAndEnergy(
            voltageVolts = voltageStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            currentAmps = currentStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            mode = supplyMode,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            hoursPerDay = hoursPerDayStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            daysCount = daysStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            tariffPerKwh = tariffParsed
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Elektriksel Güç & Enerji Tüketimi",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        ElectricalOptionRow(
                            title = "Besleme Tipi",
                            options = listOf(
                                "3_PHASE" to "Üç Faz (3~)",
                                "1_PHASE" to "Tek Faz (1~)",
                                "DC" to "Doğru Akım (DC)"
                            ),
                            selectedKey = supplyMode,
                            onSelect = {
                                supplyMode = it
                                voltageStr = when (it) {
                                    "3_PHASE" -> "400"
                                    "1_PHASE" -> "230"
                                    else -> "24"
                                }
                                isSaved = false
                            },
                            testTagPrefix = "energy_mode"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(voltageStr, { voltageStr = it; isSaved = false }, "Gerilim (U)", "V", "input_energy_voltage", modifier = mod) },
                            second = { mod -> KaplanNumberField(currentStr, { currentStr = it; isSaved = false }, "Akım (I)", "A", "input_energy_current", modifier = mod) }
                        )
                        if (supplyMode != "DC") {
                            KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "Güç Faktörü (cosφ)", "", "input_energy_cosphi")
                        }
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(hoursPerDayStr, { hoursPerDayStr = it; isSaved = false }, "Günlük Çalışma", "saat/gün", "input_energy_hours", modifier = mod) },
                            second = { mod -> KaplanNumberField(daysStr, { daysStr = it; isSaved = false }, "Dönem Süresi", "gün", "input_energy_days", modifier = mod) }
                        )
                        KaplanNumberField(tariffStr, { tariffStr = it; isSaved = false }, "Birim Enerji Fiyatı (Opsiyonel)", "TL/kWh", "input_energy_tariff")
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}

@Composable
fun ElecResistorCircuitCalculatorContent(repository: CalculationRepository) {
    var resistorListStr by remember { mutableStateOf("100, 220, 330") }
    var supplyVStr by remember { mutableStateOf("24") }
    var wireLenStr by remember { mutableStateOf("") }
    var wireSecStr by remember { mutableStateOf("") }
    var wireMat by remember { mutableStateOf(ConductorMaterial.COPPER) }
    var wireTempStr by remember { mutableStateOf("20") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(resistorListStr, supplyVStr, wireLenStr, wireSecStr, wireMat, wireTempStr) {
        val tokens = resistorListStr
            .split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val parsedResistors = tokens.map { it.toDoubleOrNull() ?: -1.0 }
        val lenOpt = wireLenStr.trim().takeIf { it.isNotEmpty() }?.let { it.replace(',', '.').toDoubleOrNull() ?: -1.0 }
        val secOpt = wireSecStr.trim().takeIf { it.isNotEmpty() }?.let { it.replace(',', '.').toDoubleOrNull() ?: -1.0 }

        ElectricalCalculatorsPowerProtection.calculateCircuitResistance(
            resistorValuesOhm = parsedResistors,
            supplyVoltageVolts = supplyVStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            wireLengthMeters = lenOpt,
            wireSectionMm2 = secOpt,
            wireMaterial = wireMat,
            wireTempC = wireTempStr.replace(',', '.').toDoubleOrNull() ?: 20.0
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Direnç Ağları, Gerilim Bölücü & İletken R",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Direnç Değerleri (Ω – virgül veya noktalı virgül ile ayırın)",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = resistorListStr,
                            onValueChange = { resistorListStr = it; isSaved = false },
                            placeholder = { Text("Örn: 100, 220, 330 veya 4.7; 10", color = Color(0xFF7D8594), fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = kaplanOutlinedFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_res_list")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KaplanNumberField(supplyVStr, { supplyVStr = it; isSaved = false }, "Kaynak Gerilimi (V_in)", "V", "input_res_voltage")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "İletken DC Direnci (Opsiyonel: R = ρ(T)·L/A)",
                            color = KaplanMetallicSilver,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        ElectricalOptionRow(
                            title = "İletken Malzemesi",
                            options = ConductorMaterial.entries.map { it.name to it.labelTr },
                            selectedKey = wireMat.name,
                            onSelect = { wireMat = ConductorMaterial.valueOf(it); isSaved = false },
                            testTagPrefix = "res_wire_mat"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(wireLenStr, { wireLenStr = it; isSaved = false }, "İletken Boyu (L)", "m", "input_res_wire_len", modifier = mod) },
                            second = { mod -> KaplanNumberField(wireSecStr, { wireSecStr = it; isSaved = false }, "Kesit (A)", "mm²", "input_res_wire_sec", modifier = mod) }
                        )
                        KaplanNumberField(wireTempStr, { wireTempStr = it; isSaved = false }, "İletken Sıcaklığı (T)", "°C", "input_res_wire_temp")
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}
