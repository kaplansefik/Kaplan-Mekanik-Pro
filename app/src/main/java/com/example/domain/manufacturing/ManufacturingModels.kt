package com.example.domain.manufacturing

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport
import java.util.Locale

enum class MachiningOperationMode(val labelTr: String) {
    TURNING("CNC Torna"),
    MILLING("CNC Freze")
}

enum class MachiningUnitSystem(
    val labelTr: String,
    val lengthUnit: String,
    val speedUnit: String,
    val feedPerRevUnit: String,
    val feedRateUnit: String,
    val mrrUnit: String
) {
    METRIC("Metrik (mm, m/dak)", "mm", "m/dak", "mm/dev", "mm/dak", "cm³/dak"),
    IMPERIAL("İnç / SFM (in, ft/dak)", "in", "ft/dak (SFM)", "in/dev", "in/dak (IPM)", "in³/dak")
}

enum class ToolSelectionSubMode(val labelTr: String) {
    DRILL_AND_MILL("Matkap & Freze Seçimi"),
    ISO_1832_INSERT("Torna Uç Geometrisi (ISO 1832)"),
    TOOL_MATERIAL_COATING("Malzeme, Kaplama & Öneri"),
    TAYLOR_TOOL_LIFE("Taylor Takım Ömrü")
}

enum class TaylorSolveMode(val labelTr: String) {
    LIFE_FROM_VC("Vc → Takım Ömrü (T)"),
    VC_FOR_TARGET_LIFE("Hedef Ömür (T) → Vc"),
    CALIBRATE_FROM_TWO_TESTS("2 Deney Noktasından C ve n Kalibrasyonu")
}

enum class MillingOperationKind(
    val labelTr: String,
    val recommendedAeOverDRangeTr: String,
    val fluteGuidanceTr: String
) {
    SLOTTING("Tam Kanal (Slot, ae = 1.0·D)", "ae/D = 1.00 (Tam kavrama)", "2–3 ağız (talaş tahliyesi öncelikli)"),
    SHOULDER_ROUGH("Kaba Kenar / Omuz Frezeleme", "ae/D = 0.25–0.50", "4–5 ağız karbür (rijit bağlama)"),
    HSM_TROCHOIDAL("Yüksek Hızlı / Trokoidal (HSM)", "ae/D = 0.05–0.15", "5–7 ağız yüksek helis (düşük radyal kuvvet)"),
    FACE_MILLING("Yüzey / Tarama Frezeleme", "ae/D = 0.60–0.80", "45° yaklaşma açılı çoklu uçlu tarama kafası"),
    FINISHING("İnce Finiş Frezeleme", "ae/D = 0.02–0.10", "5–6 ağız yüksek hassasiyetli finiş freze")
}

enum class IsoWorkpieceGroup(
    val code: String,
    val labelTr: String,
    val typicalCuttingSpeedCarbidePvdTr: String,
    val suggestedVcMinMMin: Double,
    val suggestedVcMaxMMin: Double,
    val typicalTaylorN: Double,
    val sampleKc11Mpa: Double
) {
    ISO_P(
        code = "P",
        labelTr = "ISO P – Karbon / Alaşımlı Çelik (S235, C45, 4140)",
        typicalCuttingSpeedCarbidePvdTr = "120–260 m/dak (kaplamalı karbür genel başlangıç)",
        suggestedVcMinMMin = 120.0,
        suggestedVcMaxMMin = 260.0,
        typicalTaylorN = 0.25,
        sampleKc11Mpa = 2100.0
    ),
    ISO_M(
        code = "M",
        labelTr = "ISO M – Paslanmaz Çelik (AISI 304, 316)",
        typicalCuttingSpeedCarbidePvdTr = "90–180 m/dak (PVD TiAlN karbür genel başlangıç)",
        suggestedVcMinMMin = 90.0,
        suggestedVcMaxMMin = 180.0,
        typicalTaylorN = 0.22,
        sampleKc11Mpa = 2400.0
    ),
    ISO_K(
        code = "K",
        labelTr = "ISO K – Dökme Demir (GG25, GGG50)",
        typicalCuttingSpeedCarbidePvdTr = "140–300 m/dak (CVD Al₂O₃/TiCN karbür başlangıç)",
        suggestedVcMinMMin = 140.0,
        suggestedVcMaxMMin = 300.0,
        typicalTaylorN = 0.25,
        sampleKc11Mpa = 1350.0
    ),
    ISO_N(
        code = "N",
        labelTr = "ISO N – Alüminyum / Bakır / Demir Dışı (6061, 7075)",
        typicalCuttingSpeedCarbidePvdTr = "250–700 m/dak (kaplamasız veya DLC parlak karbür)",
        suggestedVcMinMMin = 250.0,
        suggestedVcMaxMMin = 700.0,
        typicalTaylorN = 0.35,
        sampleKc11Mpa = 800.0
    ),
    ISO_S(
        code = "S",
        labelTr = "ISO S – Süper Alaşım & Titanyum (Ti-6Al-4V, Inconel)",
        typicalCuttingSpeedCarbidePvdTr = "35–80 m/dak (keskin PVD karbür, yoğun soğutma)",
        suggestedVcMinMMin = 35.0,
        suggestedVcMaxMMin = 80.0,
        typicalTaylorN = 0.18,
        sampleKc11Mpa = 2700.0
    ),
    ISO_H(
        code = "H",
        labelTr = "ISO H – Sertleştirilmiş Çelik (>45 HRC)",
        typicalCuttingSpeedCarbidePvdTr = "60–150 m/dak (AlTiN karbür / CBN finiş aralığı)",
        suggestedVcMinMMin = 60.0,
        suggestedVcMaxMMin = 150.0,
        typicalTaylorN = 0.15,
        sampleKc11Mpa = 3200.0
    )
}

enum class CuttingToolMaterialType(
    val labelTr: String,
    val speedMultiplierVsCarbide: Double,
    val maxTempNoteTr: String,
    val typicalTaylorNRangeTr: String,
    val bestForTr: String
) {
    HSS("HSS / HSS-Co (Yüksek Hız Çeliği)", 0.22, "~600 °C yumuşama sınırı", "n ≈ 0.10–0.15", "Düşük devir, darbeli/esnek tezgahlar, matkap-kılavuz"),
    CARBIDE("Sementit Karbür (WC-Co)", 1.00, "~900–1000 °C", "n ≈ 0.20–0.30", "CNC torna & freze genel amaçlı endüstriyel standart"),
    CERMET("Sermet (TiC / TiN Esaslı)", 1.25, "~1100 °C", "n ≈ 0.28–0.35", "Çelikte yüksek yüzey kalitesi finiş tornalama"),
    CERAMIC("Seramik (Al₂O₃ / Si₃N₄)", 2.20, "~1300+ °C", "n ≈ 0.40–0.55", "Dökme demir & süper alaşım kuru yüksek hızlı kaba/yarı finiş"),
    CBN("CBN (Kübik Bor Nitrür)", 1.40, "~1400 °C", "n ≈ 0.35–0.50", "45–65 HRC sertleştirilmiş çelik ve beyaz dökme demir"),
    PCD("PCD (Polikristalin Elmas)", 2.80, "~700 °C (çelikte kullanılmaz)", "n ≈ 0.45–0.65", "Yüksek silisyumlu alüminyum (Al-Si), bakır ve kompozitler")
}

enum class ToolCoatingType(
    val labelTr: String,
    val colorTr: String,
    val oxidationLimitC: Int,
    val hardnessHvApprox: String,
    val applicationNoteTr: String
) {
    UNCOATED("Kaplamasız (Parlak)", "Metalik gri", 700, "1500–1800 HV", "Alüminyum (yapışma önleme) ve keskin kenar finiş"),
    TIN("TiN (PVD)", "Altın sarısı", 600, "~2300 HV", "Genel amaçlı HSS matkap/freze, düşük sürtünme"),
    TICN("TiCN (PVD)", "Mavi-gri / menekşe", 400, "~3000 HV", "Yüksek aşınma direnci, paslanmaz ve kılavuz çekme"),
    TIALN("TiAlN / AlTiN (PVD)", "Mor-antrasit", 850, "~3200–3500 HV", "Çelik, paslanmaz & kuru/yarı kuru yüksek sıcaklık frezeleme"),
    CVD_AL2O3("CVD TiCN + Al₂O₃ + TiN", "Siyah / altın", 1050, "~2800 HV", "Sürekli torna kaba/yarı finiş çelik ve dökme demir"),
    DLC("DLC / Elmas Benzeri Karbon", "Koyu grafit", 350, "~4000+ HV", "Demir dışı (ISO N) alüminyumda talaş yapışmasını önler")
}

enum class SheetMetalMaterialPreset(
    val labelTr: String,
    val defaultTensileMpa: Double,
    val typicalKFactorAirBend: Double,
    val densityGcm3: Double
) {
    S235_LOW_CARBON("Yapı Çeliği S235JR / DKP (DC01)", 380.0, 0.38, 7.85),
    S355_HIGH_STRENGTH("Yüksek Mukavemet Çelik S355MC", 510.0, 0.40, 7.85),
    STAINLESS_304("Paslanmaz Çelik AISI 304", 620.0, 0.42, 7.93),
    ALUMINUM_5052_5754("Alüminyum 5052 / 5754 (Yumuşak-Orta)", 220.0, 0.35, 2.68),
    ALUMINUM_6061_T6("Alüminyum 6061-T6 (Dikkat: Büyük r_i)", 310.0, 0.42, 2.70),
    CUSTOM("Özel Malzeme (Kullanıcı Girdisi)", 400.0, 0.40, 7.85)
}

enum class BendingMode(val labelTr: String) {
    AIR_BENDING("Hava Bükümü (Air Bending)"),
    BOTTOMING("Alt Kalıp Oturtma (Bottoming)"),
    COINING("Darbe / Baskı Bükümü (Coining – Çok Yüksek Tonaj)")
}

enum class WeldingProcessType(
    val code: String,
    val labelTr: String,
    val typicalDepositionEfficiency: Double,
    val defaultShieldingGasLMin: Double,
    val requiresShieldingGas: Boolean,
    val typicalArcOnDutyRatio: Double
) {
    GMAW_MIG_MAG("GMAW", "MIG / MAG (Gazaltı Masif Tel)", 0.94, 15.0, true, 0.45),
    FCAW("FCAW", "Özlü Tel (Gazlı / Gazsız)", 0.85, 16.0, true, 0.48),
    SMAW("SMAW", "Örtülü Elektrot (MMA)", 0.62, 0.0, false, 0.30),
    GTAW_TIG("GTAW", "TIG / Argon Kaynağı", 0.97, 11.0, true, 0.28),
    SAW("SAW", "Tozaltı Otomatik Kaynak", 0.99, 0.0, false, 0.70)
}

enum class WeldMaterialPreset(
    val labelTr: String,
    val densityGcm3: Double,
    val standardNoteTr: String
) {
    CARBON_STEEL("Karbon / Yapı Çeliği (ER70S-6 / E7018)", 7.85, "EN ISO 14341-A / 7.85 g/cm³"),
    STAINLESS_308_316("Paslanmaz Çelik (308L / 316L)", 7.93, "EN ISO 14343-A / 7.93 g/cm³"),
    ALUMINUM_4043_5356("Alüminyum Alaşımı (ER4043 / ER5356)", 2.68, "EN ISO 18273 / 2.68 g/cm³"),
    CUSTOM("Özel Dolgu / Malzeme Yoğunluğu", 7.85, "Kullanıcı tanımlı g/cm³")
}

enum class WeldJointType(val labelTr: String) {
    FILLET("Köşe Kaynak (Fillet Weld)"),
    BUTT_SINGLE_V("Tek V Alın Kaynağı (Single-V Butt)"),
    BUTT_DOUBLE_V("Çift V / X Alın Kaynağı")
}

enum class WeldSteelPreset(
    val labelTr: String,
    val fuMpa: Double,
    val betaW: Double
) {
    S235("S235 (EN 10025-2: fu = 360 MPa, βw = 0.80)", 360.0, 0.80),
    S275("S275 (EN 10025-2: fu = 430 MPa, βw = 0.85)", 430.0, 0.85),
    S355("S355 (EN 10025-2: fu = 510 MPa, βw = 0.90)", 510.0, 0.90),
    S460("S460 (EN 10025-3/4: fu = 540 MPa, βw = 1.00)", 540.0, 1.00),
    NONE_OMITTED("Yapısal Çelik Sınıfı Girilmedi (Sadece Tüketim/Metraj)", 0.0, 0.0)
}

/**
 * P5 İmalat ve Üretim Mühendisliği ortak doğrulama / sonuç modeli.
 */
data class ManufacturingCalculationResult(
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
    val hasCatalogDataGapNotice: Boolean = false,
    val safetyGateBlockedNoticeTr: String? = null,
    val calculationCategoryTr: String = "İmalat ve Üretim"
) {
    fun toUnifiedReport(userNotes: String = ""): UnifiedEngineeringReport {
        val output = EngineeringOutputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = primaryUnit,
            items = results,
            formulasUsed = formulas,
            steps = steps,
            standardReferenceIds = standardReferences,
            technicalNotes = buildString {
                if (technicalExplanationTr.isNotBlank()) appendLine(technicalExplanationTr)
                safetyGateBlockedNoticeTr?.let { appendLine("GÜVENLİK UYARISI: $it") }
                if (assumptionsAndWarnings.isNotEmpty()) {
                    appendLine("Varsayımlar ve Uyarılar:")
                    assumptionsAndWarnings.forEach { appendLine("• $it") }
                }
            }.trim(),
            origin = EngineeringResultOrigin.ENGINE_VERIFIED
        )
        val inputModel = EngineeringInputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.MANUFACTURING_PRODUCTION,
            parameters = inputs,
            userNotes = userNotes
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, output)
    }

    fun toNoteTitle(): String = "$titleTr — $primaryValue $primaryUnit".trim()

    fun toNoteBody(): String = buildString {
        appendLine("Modül: $titleTr ($moduleKey)")
        appendLine("Ana Sonuç: $primaryLabel = $primaryValue $primaryUnit")
        if (inputs.isNotEmpty()) {
            appendLine()
            appendLine("Girdiler:")
            inputs.forEach { appendLine("• ${it.labelTr}: ${it.formattedWithUnit()}") }
        }
        if (results.isNotEmpty()) {
            appendLine()
            appendLine("Hesaplanan Sonuçlar:")
            results.forEach { appendLine("• ${it.labelTr}: ${it.formattedWithUnit()}") }
        }
        if (formulas.isNotEmpty()) {
            appendLine()
            appendLine("Formüller:")
            formulas.forEach {
                val descSuffix = if (it.descriptionTr.isNotBlank()) " [${it.descriptionTr}]" else ""
                appendLine("• ${it.nameTr}$descSuffix: ${it.equation}")
            }
        }
        if (standardReferences.isNotEmpty()) {
            appendLine()
            appendLine("Standart Referansları: ${standardReferences.joinToString(", ")}")
        }
        safetyGateBlockedNoticeTr?.let {
            appendLine()
            appendLine("Güvenlik Notu: $it")
        }
        if (assumptionsAndWarnings.isNotEmpty()) {
            appendLine()
            appendLine("Varsayımlar ve Uyarılar:")
            assumptionsAndWarnings.forEach { appendLine("- $it") }
        }
    }.trim()

    fun toKaplanAiPrompt(): String = buildString {
        append("KAPLAN MEKANİK PRO — İmalat ve Üretim ($titleTr) hesaplamamı teknik olarak değerlendirir misin? ")
        append("Ana sonuç: $primaryLabel = $primaryValue $primaryUnit. ")
        if (inputs.isNotEmpty()) {
            append("Girdiler: ${inputs.joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" }}. ")
        }
        if (safetyGateBlockedNoticeTr != null) {
            append("Uyarı: $safetyGateBlockedNoticeTr")
        } else {
            append("Takım ömrü, yüzey kalitesi, proses stabilitesi ve iyileştirme önerileri nelerdir?")
        }
    }
}

internal fun mfgParam(
    key: String,
    labelTr: String,
    displayValue: String,
    unitSymbol: String = "",
    numericValue: Double? = null
): EngineeringParameterValue = EngineeringParameterValue(
    key = key,
    labelTr = labelTr,
    numericValue = numericValue,
    displayValue = displayValue,
    unitSymbol = unitSymbol
)

internal fun fmtMfg(v: Double, decimals: Int = 2): String {
    if (!v.isFinite()) return "—"
    return String.format(Locale.US, "%.${decimals}f", v)
}

internal fun mfgErrorResult(
    moduleKey: String,
    titleTr: String,
    errors: List<String>,
    standardIds: List<String>,
    warnings: List<String> = emptyList()
): ManufacturingCalculationResult = ManufacturingCalculationResult(
    moduleKey = moduleKey,
    titleTr = titleTr,
    isValid = false,
    validationErrors = errors,
    standardReferences = standardIds,
    assumptionsAndWarnings = warnings
)
