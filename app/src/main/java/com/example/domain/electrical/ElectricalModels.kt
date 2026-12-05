package com.example.domain.electrical

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport
import kotlin.math.abs

enum class ConductorMaterial(
    val labelTr: String,
    val conductivity20: Double, // γ20 [m / (Ω·mm²)]
    val resistivity20: Double,  // ρ20 [Ω·mm² / m]
    val tempCoeffAlpha: Double  // α [1/°C]
) {
    COPPER(
        labelTr = "Bakır (Cu)",
        conductivity20 = 56.0,
        resistivity20 = 0.01786,
        tempCoeffAlpha = 0.00393
    ),
    ALUMINUM(
        labelTr = "Alüminyum (Al)",
        conductivity20 = 35.0,
        resistivity20 = 0.02857,
        tempCoeffAlpha = 0.00403
    )
}

enum class ElectricalPhaseSystem(
    val labelTr: String,
    val phaseFactor: Double,
    val defaultVoltageV: Double
) {
    SINGLE_PHASE("Tek Faz (1~ AC)", 2.0, 230.0),
    THREE_PHASE("Üç Faz (3~ AC)", kotlin.math.sqrt(3.0), 400.0)
}

enum class InsulationType(
    val labelTr: String,
    val maxConductorTempC: Double
) {
    PVC_70("PVC (70 °C)", 70.0),
    XLPE_90("XLPE / EPR (90 °C)", 90.0)
}

enum class CableInstallationMethod(
    val code: String,
    val labelTr: String
) {
    A1("A1", "A1 – Isı yalıtımlı duvarda boru içi"),
    B1("B1", "B1 – Duvar üstü/kanal içi tek damar veya çok damar"),
    C("C", "C – Doğrudan duvar/yüzey üstü montaj"),
    E("E", "E – Açıkta / delikli kablo tavasında")
}

enum class ProtectionDeviceType(
    val labelTr: String
) {
    MCB_B("Otomatik Sigorta (MCB Tip B)"),
    MCB_C("Otomatik Sigorta (MCB Tip C)"),
    MCB_D("Otomatik Sigorta (MCB Tip D)"),
    MCCB("Kompakt Şalter (MCCB)"),
    NH_GG("Bıçaklı Sigorta (NH gG)")
}

enum class FundamentalsSolveMode(val labelTr: String) {
    GIVEN_V_AND_R("V ve R Biliniyor → I, P, E"),
    GIVEN_V_AND_I("V ve I Biliniyor → R, P, E"),
    GIVEN_I_AND_R("I ve R Biliniyor → V, P, E"),
    GIVEN_P_AND_V("P (W) ve V Biliniyor → I, R, E")
}

/**
 * IEC 60364-5-52 / TS HD 60364-5-52 Kablo Akım Taşıma ve Düzeltme Katsayıları (30 °C Ortam, Bakır & Alüminyum Referans Tablosu).
 */
object Iec60364ReferenceTables {

    val standardSectionsMm2: List<Double> = listOf(
        1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0,
        50.0, 70.0, 95.0, 120.0, 150.0, 185.0, 240.0
    )

    // PVC 70 °C, 3 yüklü damar (3~), 30 °C referans akım taşıma kapasitesi Iz (A) – Bakır (Cu)
    private val cuPvc3Loaded = mapOf(
        CableInstallationMethod.A1 to mapOf(
            1.5 to 13.5, 2.5 to 18.0, 4.0 to 24.0, 6.0 to 31.0, 10.0 to 42.0,
            16.0 to 56.0, 25.0 to 73.0, 35.0 to 89.0, 50.0 to 108.0, 70.0 to 136.0,
            95.0 to 164.0, 120.0 to 188.0, 150.0 to 216.0, 185.0 to 245.0, 240.0 to 286.0
        ),
        CableInstallationMethod.B1 to mapOf(
            1.5 to 15.5, 2.5 to 21.0, 4.0 to 28.0, 6.0 to 36.0, 10.0 to 50.0,
            16.0 to 68.0, 25.0 to 89.0, 35.0 to 110.0, 50.0 to 134.0, 70.0 to 171.0,
            95.0 to 207.0, 120.0 to 239.0, 150.0 to 272.0, 185.0 to 310.0, 240.0 to 364.0
        ),
        CableInstallationMethod.C to mapOf(
            1.5 to 17.5, 2.5 to 24.0, 4.0 to 32.0, 6.0 to 41.0, 10.0 to 57.0,
            16.0 to 76.0, 25.0 to 96.0, 35.0 to 119.0, 50.0 to 144.0, 70.0 to 184.0,
            95.0 to 223.0, 120.0 to 259.0, 150.0 to 299.0, 185.0 to 341.0, 240.0 to 403.0
        ),
        CableInstallationMethod.E to mapOf(
            1.5 to 18.5, 2.5 to 25.0, 4.0 to 34.0, 6.0 to 43.0, 10.0 to 60.0,
            16.0 to 80.0, 25.0 to 101.0, 35.0 to 126.0, 50.0 to 153.0, 70.0 to 196.0,
            95.0 to 238.0, 120.0 to 276.0, 150.0 to 319.0, 185.0 to 364.0, 240.0 to 430.0
        )
    )

    // Tek faz (2 yüklü damar) PVC 30 °C için tipik oranlama / XLPE ve Alüminyum katsayıları (IEC 60364-5-52)
    fun baseAmpacity30C(
        sectionMm2: Double,
        material: ConductorMaterial,
        phaseSystem: ElectricalPhaseSystem,
        insulation: InsulationType,
        method: CableInstallationMethod
    ): Double? {
        val baseCu3Pvc = cuPvc3Loaded[method]?.get(sectionMm2) ?: return null
        val phaseMult = if (phaseSystem == ElectricalPhaseSystem.SINGLE_PHASE) 1.12 else 1.0
        val insMult = if (insulation == InsulationType.XLPE_90) 1.21 else 1.0
        val matMult = if (material == ConductorMaterial.ALUMINUM) 0.78 else 1.0
        // Alüminyum iletkenlerde pratik IEC sınırı 16 mm² ve üzeri olsa da matematiksel tablo uyarısı ayrı verilir
        return baseCu3Pvc * phaseMult * insMult * matMult
    }

    /**
     * IEC 60364-5-52 Tablo B.52.14 Ortam Sıcaklığı Düzeltme Katsayısı (k_T), 30 °C referanslı.
     */
    fun ambientTempCorrectionKt(ambientTempC: Double, insulation: InsulationType): Double? {
        val table = when (insulation) {
            InsulationType.PVC_70 -> listOf(
                10.0 to 1.22, 15.0 to 1.17, 20.0 to 1.12, 25.0 to 1.06,
                30.0 to 1.00, 35.0 to 0.94, 40.0 to 0.87, 45.0 to 0.79,
                50.0 to 0.71, 55.0 to 0.61, 60.0 to 0.50
            )
            InsulationType.XLPE_90 -> listOf(
                10.0 to 1.15, 15.0 to 1.12, 20.0 to 1.08, 25.0 to 1.04,
                30.0 to 1.00, 35.0 to 0.96, 40.0 to 0.91, 45.0 to 0.87,
                50.0 to 0.82, 55.0 to 0.76, 60.0 to 0.71, 65.0 to 0.65,
                70.0 to 0.58, 75.0 to 0.50, 80.0 to 0.41
            )
        }
        if (ambientTempC < 10.0 || ambientTempC >= insulation.maxConductorTempC) return null
        if (ambientTempC > table.last().first) return null
        val exact = table.firstOrNull { abs(it.first - ambientTempC) < 1e-6 }
        if (exact != null) return exact.second

        for (i in 0 until table.lastIndex) {
            val (t1, k1) = table[i]
            val (t2, k2) = table[i + 1]
            if (ambientTempC in t1..t2) {
                val ratio = (ambientTempC - t1) / (t2 - t1)
                return k1 + ratio * (k2 - k1)
            }
        }
        return null
    }

    /**
     * IEC 60364-5-52 Tablo B.52.17 Yan Yana Kablo Gruplama Düzeltme Katsayısı (k_G).
     */
    fun groupingCorrectionKg(circuitCount: Int): Double? {
        if (circuitCount < 1) return null
        return when (circuitCount) {
            1 -> 1.00
            2 -> 0.80
            3 -> 0.70
            4 -> 0.65
            5 -> 0.60
            6 -> 0.57
            7 -> 0.54
            8 -> 0.52
            else -> 0.50 // 9+ devre için güvenli sınır değeri
        }
    }

    val standardBreakerRatingsA: List<Double> = listOf(
        6.0, 10.0, 13.0, 16.0, 20.0, 25.0, 32.0, 40.0,
        50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0, 250.0,
        315.0, 400.0, 500.0, 630.0
    )
}

/**
 * Tüm P2 elektrik hesaplayıcıları için ortak doğrulama/sonuç zarfı.
 * Hesap sonucu UI, Geçmiş, Favoriler ve PDF Raporu için tek doğrusal veri yapısı üretir.
 */
data class ElectricalCalculationResult(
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
    val calculationCategoryTr: String = "Elektrik ve Elektronik"
) {
    fun toUnifiedReport(userNotes: String = ""): UnifiedEngineeringReport {
        val output = EngineeringOutputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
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
            discipline = EngineeringDiscipline.ELECTRICAL_ELECTRONICS,
            parameters = inputs,
            userNotes = userNotes
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, output)
    }
}
