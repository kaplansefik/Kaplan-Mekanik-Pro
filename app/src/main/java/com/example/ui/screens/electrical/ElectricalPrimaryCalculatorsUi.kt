package com.example.ui.screens.electrical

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
import com.example.domain.electrical.CableInstallationMethod
import com.example.domain.electrical.ConductorMaterial
import com.example.domain.electrical.ElectricalCalculatorsCore
import com.example.domain.electrical.ElectricalPhaseSystem
import com.example.domain.electrical.FundamentalsSolveMode
import com.example.domain.electrical.InsulationType
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanNumberField
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair

@Composable
fun ElecFundamentalsCalculatorContent(repository: CalculationRepository) {
    var mode by remember { mutableStateOf(FundamentalsSolveMode.GIVEN_V_AND_R) }
    var voltage by remember { mutableStateOf("230") }
    var current by remember { mutableStateOf("10") }
    var resistance by remember { mutableStateOf("23") }
    var powerW by remember { mutableStateOf("2300") }
    var hours by remember { mutableStateOf("4") }
    var cosPhi by remember { mutableStateOf("1.0") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(mode, voltage, current, resistance, powerW, hours, cosPhi) {
        ElectricalCalculatorsCore.calculateFundamentals(
            mode = mode,
            voltageVolts = voltage.replace(',', '.').toDoubleOrNull(),
            currentAmps = current.replace(',', '.').toDoubleOrNull(),
            resistanceOhms = resistance.replace(',', '.').toDoubleOrNull(),
            powerWatts = powerW.replace(',', '.').toDoubleOrNull(),
            durationHours = hours.replace(',', '.').toDoubleOrNull() ?: -1.0,
            powerFactorCosPhi = cosPhi.replace(',', '.').toDoubleOrNull() ?: -1.0
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Ohm Kanunu & Güç Parametreleri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        ElectricalOptionRow(
                            title = "Bilinen Büyüklükler",
                            options = FundamentalsSolveMode.entries.map { it.name to it.labelTr },
                            selectedKey = mode.name,
                            onSelect = { key -> mode = FundamentalsSolveMode.valueOf(key); isSaved = false },
                            testTagPrefix = "elec_fund_mode"
                        )
                        if (mode != FundamentalsSolveMode.GIVEN_I_AND_R) {
                            KaplanNumberField(voltage, { voltage = it; isSaved = false }, "Gerilim (V)", "V", "input_fund_voltage")
                        }
                        if (mode == FundamentalsSolveMode.GIVEN_V_AND_I || mode == FundamentalsSolveMode.GIVEN_I_AND_R) {
                            KaplanNumberField(current, { current = it; isSaved = false }, "Akım (I)", "A", "input_fund_current")
                        }
                        if (mode == FundamentalsSolveMode.GIVEN_V_AND_R || mode == FundamentalsSolveMode.GIVEN_I_AND_R) {
                            KaplanNumberField(resistance, { resistance = it; isSaved = false }, "Direnç (R)", "Ω", "input_fund_resistance")
                        }
                        if (mode == FundamentalsSolveMode.GIVEN_P_AND_V) {
                            KaplanNumberField(powerW, { powerW = it; isSaved = false }, "Güç (P)", "W", "input_fund_power")
                        }
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(hours, { hours = it; isSaved = false }, "Çalışma Süresi (t)", "saat", "input_fund_hours", modifier = mod) },
                            second = { mod -> KaplanNumberField(cosPhi, { cosPhi = it; isSaved = false }, "Güç Faktörü (cosφ)", "", "input_fund_cosphi", modifier = mod) }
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
fun ElecCableSizingCalculatorContent(repository: CalculationRepository) {
    var material by remember { mutableStateOf(ConductorMaterial.COPPER) }
    var phaseSystem by remember { mutableStateOf(ElectricalPhaseSystem.THREE_PHASE) }
    var insulation by remember { mutableStateOf(InsulationType.PVC_70) }
    var method by remember { mutableStateOf(CableInstallationMethod.C) }
    var currentStr by remember { mutableStateOf("45") }
    var voltageStr by remember { mutableStateOf("400") }
    var lengthStr by remember { mutableStateOf("50") }
    var maxDropStr by remember { mutableStateOf("3.0") }
    var cosPhiStr by remember { mutableStateOf("0.85") }
    var tempStr by remember { mutableStateOf("30") }
    var groupStr by remember { mutableStateOf("1") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(
        material, phaseSystem, insulation, method,
        currentStr, voltageStr, lengthStr, maxDropStr, cosPhiStr, tempStr, groupStr
    ) {
        ElectricalCalculatorsCore.calculateCableSizing(
            material = material,
            phaseSystem = phaseSystem,
            insulation = insulation,
            installationMethod = method,
            loadCurrentAmps = currentStr.replace(',', '.').toDoubleOrNull(),
            voltageVolts = voltageStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            lengthMeters = lengthStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            maxVoltageDropPercent = maxDropStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            ambientTempC = tempStr.replace(',', '.').toDoubleOrNull() ?: -999.0,
            groupedCircuitCount = groupStr.toIntOrNull() ?: 0
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Kablo ve Döşeme Parametreleri (IEC 60364-5-52)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        ElectricalOptionRow(
                            title = "İletken Malzemesi",
                            options = ConductorMaterial.entries.map { it.name to it.labelTr },
                            selectedKey = material.name,
                            onSelect = { material = ConductorMaterial.valueOf(it); isSaved = false },
                            testTagPrefix = "cable_mat"
                        )
                        ElectricalOptionRow(
                            title = "Faz Sistemi",
                            options = ElectricalPhaseSystem.entries.map { it.name to it.labelTr },
                            selectedKey = phaseSystem.name,
                            onSelect = {
                                phaseSystem = ElectricalPhaseSystem.valueOf(it)
                                voltageStr = phaseSystem.defaultVoltageV.toInt().toString()
                                isSaved = false
                            },
                            testTagPrefix = "cable_phase"
                        )
                        ElectricalOptionRow(
                            title = "Yalıtım Tipi",
                            options = InsulationType.entries.map { it.name to it.labelTr },
                            selectedKey = insulation.name,
                            onSelect = { insulation = InsulationType.valueOf(it); isSaved = false },
                            testTagPrefix = "cable_ins"
                        )
                        ElectricalOptionRow(
                            title = "Döşeme Şekli",
                            options = CableInstallationMethod.entries.map { it.name to it.code },
                            selectedKey = method.name,
                            onSelect = { method = CableInstallationMethod.valueOf(it); isSaved = false },
                            testTagPrefix = "cable_method"
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(currentStr, { currentStr = it; isSaved = false }, "Yük Akımı (Ib)", "A", "input_cable_current", modifier = mod) },
                            second = { mod -> KaplanNumberField(voltageStr, { voltageStr = it; isSaved = false }, "Gerilim (Un)", "V", "input_cable_voltage", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(lengthStr, { lengthStr = it; isSaved = false }, "Hat Uzunluğu (L)", "m", "input_cable_length", modifier = mod) },
                            second = { mod -> KaplanNumberField(maxDropStr, { maxDropStr = it; isSaved = false }, "Maks. ΔU", "%", "input_cable_maxdrop", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(tempStr, { tempStr = it; isSaved = false }, "Ortam Sıcaklığı", "°C", "input_cable_temp", modifier = mod) },
                            second = { mod -> KaplanNumberField(groupStr, { groupStr = it; isSaved = false }, "Gruplu Devre Sayısı", "adet", "input_cable_group", modifier = mod) }
                        )
                        KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "Güç Faktörü (cosφ)", "", "input_cable_cosphi")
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
fun ElecVoltageDropCalculatorContent(repository: CalculationRepository) {
    var material by remember { mutableStateOf(ConductorMaterial.COPPER) }
    var phaseSystem by remember { mutableStateOf(ElectricalPhaseSystem.THREE_PHASE) }
    var sectionStr by remember { mutableStateOf("10") }
    var lengthStr by remember { mutableStateOf("75") }
    var currentStr by remember { mutableStateOf("32") }
    var voltageStr by remember { mutableStateOf("400") }
    var cosPhiStr by remember { mutableStateOf("0.85") }
    var tempStr by remember { mutableStateOf("70") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(material, phaseSystem, sectionStr, lengthStr, currentStr, voltageStr, cosPhiStr, tempStr) {
        ElectricalCalculatorsCore.calculateVoltageDrop(
            material = material,
            phaseSystem = phaseSystem,
            crossSectionMm2 = sectionStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            lengthMeters = lengthStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            currentAmps = currentStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            voltageVolts = voltageStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            conductorTempC = tempStr.replace(',', '.').toDoubleOrNull() ?: 20.0
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Gerilim Düşümü Girdileri", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        ElectricalOptionRow("Faz Sistemi", ElectricalPhaseSystem.entries.map { it.name to it.labelTr }, phaseSystem.name, {
                            phaseSystem = ElectricalPhaseSystem.valueOf(it)
                            voltageStr = phaseSystem.defaultVoltageV.toInt().toString()
                            isSaved = false
                        }, "vdrop_phase")
                        ElectricalOptionRow("İletken", ConductorMaterial.entries.map { it.name to it.labelTr }, material.name, {
                            material = ConductorMaterial.valueOf(it); isSaved = false
                        }, "vdrop_mat")
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(sectionStr, { sectionStr = it; isSaved = false }, "Kablo Kesiti (S)", "mm²", "input_vdrop_section", modifier = mod) },
                            second = { mod -> KaplanNumberField(lengthStr, { lengthStr = it; isSaved = false }, "Uzunluk (L)", "m", "input_vdrop_length", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(currentStr, { currentStr = it; isSaved = false }, "Yük Akımı (I)", "A", "input_vdrop_current", modifier = mod) },
                            second = { mod -> KaplanNumberField(voltageStr, { voltageStr = it; isSaved = false }, "Anma Gerilimi (Un)", "V", "input_vdrop_voltage", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "cosφ", "", "input_vdrop_cosphi", modifier = mod) },
                            second = { mod -> KaplanNumberField(tempStr, { tempStr = it; isSaved = false }, "İletken Sıcaklığı", "°C", "input_vdrop_temp", modifier = mod) }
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
fun ElecMotorCalculatorContent(repository: CalculationRepository) {
    var phaseSystem by remember { mutableStateOf(ElectricalPhaseSystem.THREE_PHASE) }
    var powerStr by remember { mutableStateOf("7.5") }
    var voltageStr by remember { mutableStateOf("400") }
    var cosPhiStr by remember { mutableStateOf("0.86") }
    var effStr by remember { mutableStateOf("90.1") }
    var rpmStr by remember { mutableStateOf("1450") }
    var polesStr by remember { mutableStateOf("4") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(phaseSystem, powerStr, voltageStr, cosPhiStr, effStr, rpmStr, polesStr) {
        ElectricalCalculatorsCore.calculateElectricalMotor(
            mechanicalPowerKw = powerStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            voltageVolts = voltageStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            phaseSystem = phaseSystem,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            efficiencyPercent = effStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            ratedRpm = rpmStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            poleCount = polesStr.toIntOrNull() ?: 4
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Elektrik Motoru Parametreleri (IEC 60034-1)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        ElectricalOptionRow("Faz Sayısı", ElectricalPhaseSystem.entries.map { it.name to it.labelTr }, phaseSystem.name, {
                            phaseSystem = ElectricalPhaseSystem.valueOf(it)
                            voltageStr = phaseSystem.defaultVoltageV.toInt().toString()
                            isSaved = false
                        }, "emotor_phase")
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(powerStr, { powerStr = it; isSaved = false }, "Mil Gücü (P)", "kW", "input_emotor_power", modifier = mod) },
                            second = { mod -> KaplanNumberField(voltageStr, { voltageStr = it; isSaved = false }, "Gerilim (U)", "V", "input_emotor_voltage", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "Güç Faktörü (cosφ)", "", "input_emotor_cosphi", modifier = mod) },
                            second = { mod -> KaplanNumberField(effStr, { effStr = it; isSaved = false }, "Verim (η)", "%", "input_emotor_eff", modifier = mod) }
                        )
                        ResponsiveTwoColumnPair(
                            first = { mod -> KaplanNumberField(rpmStr, { rpmStr = it; isSaved = false }, "Anma Devri (n)", "rpm", "input_emotor_rpm", modifier = mod) },
                            second = { mod -> KaplanNumberField(polesStr, { polesStr = it; isSaved = false }, "Kutup Sayısı (2p)", "", "input_emotor_poles", modifier = mod) }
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
fun ElecThreePhaseCalculatorContent(repository: CalculationRepository) {
    var connKey by remember { mutableStateOf("STAR") }
    var ulStr by remember { mutableStateOf("400") }
    var ilStr by remember { mutableStateOf("25") }
    var cosPhiStr by remember { mutableStateOf("0.85") }
    var isSaved by remember { mutableStateOf(false) }

    val result = remember(connKey, ulStr, ilStr, cosPhiStr) {
        ElectricalCalculatorsCore.calculateThreePhaseSystem(
            lineVoltageVolts = ulStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            lineCurrentAmps = ilStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            cosPhi = cosPhiStr.replace(',', '.').toDoubleOrNull() ?: -1.0,
            isDeltaConnection = connKey == "DELTA"
        )
    }

    ResponsiveCalculatorLayout(
        leftContent = {
            item {
                KaplanMetallicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Üç Fazlı Sistem (Yıldız / Üçgen)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        ElectricalOptionRow("Bağlantı", listOf("STAR" to "Yıldız (Y)", "DELTA" to "Üçgen (Δ)"), connKey, { connKey = it; isSaved = false }, "three_conn")
                        KaplanNumberField(ulStr, { ulStr = it; isSaved = false }, "Hat Gerilimi (U_L)", "V", "input_three_ul")
                        KaplanNumberField(ilStr, { ilStr = it; isSaved = false }, "Hat Akımı (I_L)", "A", "input_three_il")
                        KaplanNumberField(cosPhiStr, { cosPhiStr = it; isSaved = false }, "Güç Faktörü (cosφ)", "", "input_three_cosphi")
                    }
                }
            }
        },
        rightContent = {
            item { ElectricalResultPane(result, repository, isSaved) { isSaved = it } }
        }
    )
}
