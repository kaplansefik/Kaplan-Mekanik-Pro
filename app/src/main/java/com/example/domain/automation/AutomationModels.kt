package com.example.domain.automation

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport

enum class AnalogDirection(val labelTr: String) {
    SIGNAL_TO_PHYSICAL("Sinyal → Fiziksel Değer"),
    PHYSICAL_TO_SIGNAL("Fiziksel Değer → Sinyal")
}

enum class PlcAdcResolution(
    val labelTr: String,
    val minRaw: Int,
    val maxRaw: Int,
    val bitResolution: Int
) {
    SIEMENS_27648("Siemens S7 (0..27648)", 0, 27648, 15),
    TWELVE_BIT_4095("12-Bit Standart (0..4095)", 0, 4095, 12),
    SIGNED_15BIT_32767("15-Bit / Modicon (0..32767)", 0, 32767, 15),
    FOURTEEN_BIT_16383("14-Bit (0..16383)", 0, 16383, 14)
}

enum class SensorSignalKind(val labelTr: String) {
    DIGITAL_PNP("Dijital PNP (Kaynak / +24V Aktif)"),
    DIGITAL_NPN("Dijital NPN (Çekici / 0V Aktif)"),
    ANALOG_4_20_MA("Analog 4–20 mA Akım Döngüsü"),
    ANALOG_0_10_V("Analog 0–10 V Gerilim")
}

enum class VfdLoadProfile(
    val labelTr: String,
    val currentMarginFactor: Double,
    val overloadNoteTr: String
) {
    VARIABLE_TORQUE("Değişken Tork (Pompa / Fan)", 1.05, "%110–120 (60 s) hafif yük rejimi"),
    CONSTANT_TORQUE("Sabit Tork (Konveyör / Mikser)", 1.15, "%150 (60 s) normal endüstriyel rejim"),
    HEAVY_DUTY("Ağır Hizmet (Vinç / Kırıcı / Pres)", 1.35, "%150–200 yüksek kalkış torku rejimi")
}

enum class ContactorUtilizationCategory(
    val code: String,
    val labelTr: String,
    val safetyMultiplier: Double,
    val isInductive: Boolean
) {
    AC1("AC-1", "AC-1 – Omik / Isıtıcı Yük (cosφ ≥ 0.95)", 1.10, false),
    AC3("AC-3", "AC-3 – Sincap Kafesli Asenkron Motor", 1.25, true),
    AC15("AC-15", "AC-15 – AC Bobin / Elektromanyetik Kontrol", 1.35, true),
    DC1("DC-1", "DC-1 – Doğru Akım Omik Yük", 1.15, false),
    DC13("DC-13", "DC-13 – DC Selenoid / Valf / Bobin", 1.50, true)
}

enum class IndustrialProtocolType(
    val labelTr: String,
    val defaultPortOrPhysical: String
) {
    MODBUS_RTU("Modbus RTU", "RS-485 Seri (2-Telli Diferansiyel)"),
    MODBUS_TCP("Modbus TCP", "Ethernet TCP Port 502"),
    RS485("RS-485 Fiziksel Katman", "EIA/TIA-485 (120 Ω Sonlandırma)"),
    PROFINET("PROFINET IO (RT/IRT)", "Ethernet UDP/Layer-2 (Port 34962-34964)"),
    ETHERNET_IP("EtherNet/IP (CIP)", "TCP 44818 (Explicit) / UDP 2222 (I/O)")
}

enum class ModbusFunctionOption(
    val codeHex: String,
    val codeInt: Int,
    val labelTr: String,
    val modiconPrefix: Int
) {
    READ_COILS("01", 1, "FC 01 – Bobin Okuma (Coils 0xxxx)", 1),
    READ_HOLDING("03", 3, "FC 03 – Tutma Yazmacı Okuma (4xxxx)", 40001),
    WRITE_SINGLE("06", 6, "FC 06 – Tek Yazmaç Yazma (4xxxx)", 40001),
    WRITE_MULTIPLE("10", 16, "FC 16 – Çoklu Yazmaç Yazma (4xxxx)", 40001)
}

object AutomationReferenceTables {
    val standardContactorFramesA: List<Double> = listOf(
        9.0, 12.0, 18.0, 25.0, 32.0, 40.0, 50.0, 65.0, 80.0, 95.0, 115.0, 150.0, 185.0, 225.0, 300.0, 400.0
    )

    val standardVfdRatingsKw: List<Double> = listOf(
        0.37, 0.55, 0.75, 1.1, 1.5, 2.2, 3.0, 4.0, 5.5, 7.5,
        11.0, 15.0, 18.5, 22.0, 30.0, 37.0, 45.0, 55.0, 75.0, 90.0, 110.0, 132.0, 160.0
    )

    fun modbusCrc16(bytes: ByteArray): Int {
        var crc = 0xFFFF
        for (b in bytes) {
            crc = crc xor (b.toInt() and 0xFF)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x0001) != 0) {
                    (crc ushr 1) xor 0xA001
                } else {
                    crc ushr 1
                }
            }
        }
        return crc and 0xFFFF
    }
}

/**
 * P3 Otomasyon ve Kontrol Mühendisliği ortak doğrulama / sonuç veri yapısı.
 */
data class AutomationCalculationResult(
    val moduleKey: String,
    val titleTr: String,
    val isValid: Boolean,
    val validationErrors: List<String> = emptyList(),
    val primaryLabel: String = "",
    val primaryValue: String = "",
    val primaryUnit: String = "",
    val inputs: List<EngineeringParameterValue> = emptyList(),
    val results: List<EngineeringParameterValue> = emptyList(),
    val formulas: List<EngineeringFormulaInfo> = emptyList(),
    val steps: List<String> = emptyList(),
    val standardReferences: List<String> = emptyList(),
    val assumptionsAndWarnings: List<String> = emptyList(),
    val technicalExplanationTr: String = "",
    val calculationCategoryTr: String = "Otomasyon ve Kontrol"
) {
    fun toUnifiedReport(userNotes: String = ""): UnifiedEngineeringReport {
        val output = EngineeringOutputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = primaryUnit,
            items = results,
            formulasUsed = formulas,
            steps = steps,
            standardReferenceIds = standardReferences,
            technicalNotes = buildString {
                if (technicalExplanationTr.isNotBlank()) appendLine(technicalExplanationTr)
                assumptionsAndWarnings.forEach { appendLine("• $it") }
            }.trim(),
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )
        val inputModel = EngineeringInputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.AUTOMATION_CONTROL,
            parameters = inputs,
            userNotes = userNotes
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, output)
    }
}
