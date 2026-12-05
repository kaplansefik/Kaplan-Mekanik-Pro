package com.example.domain.civil

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport
import java.util.Locale
import kotlin.math.abs

const val CIVIL_SOIL_STUDY_REQUIRED_NOTICE =
    "Zemin etüdü parametreleri (q_em, zemin sınıfı, yatak katsayısı, yeraltı suyu vb.) saha raporuyla doğrulanmadan taşıma gücü veya temel güvenliği hakkında kesin onay verilemez."

const val CIVIL_CODE_VERIFICATION_NOTICE =
    "Sonuçlar ön boyutlandırma ve mühendislik kontrolü içindir. TS 500 (2000) ve yürürlükteki TBDY 2018 (Resmî Gazete 18.03.2018/30364 — güncel resmi değişiklikler kontrol edilmelidir) ile Eurocode (TS EN 1990–1997) hükümlerine göre tam yapısal analiz yapılmalıdır."

enum class CivilBeamSupportType(val labelTr: String) {
    SIMPLY_SUPPORTED("Basit Mesnetli Kiriş"),
    CANTILEVER("Ankastre Konsol Kiriş"),
    FIXED_FIXED("İki Ucu Ankastre Kiriş")
}

enum class CivilLoadType(val labelTr: String) {
    UNIFORM_UDL("Yayılı Yük (q)"),
    POINT_LOAD("Tekil Yük (P)"),
    COMBINED("Yayılı + Tekil Yük (q + P)")
}

enum class CivilSectionShape(val labelTr: String) {
    RECTANGULAR("Dikdörtgen (b × h)"),
    CIRCULAR("Dairesel (D)"),
    HOLLOW_BOX("Kutu Profil (B × H × t)"),
    T_SECTION("T-Kesit (bf × tf + bw × h)")
}

enum class CivilRcSubMode(val labelTr: String) {
    BEAM("Kiriş Ön Boyut & Donatı"),
    COLUMN("Kolon Kesit & Eksenel Yük"),
    SLAB("Döşeme Kalınlığı & Donatı"),
    REBAR_METRAJ("Donatı Çap/Adet & Hacim")
}

enum class CivilConcreteClass(
    val code: String,
    val fckMpa: Double,
    val fctkMpa: Double,
    val ecmGpa: Double
) {
    C20("C20/25", 20.0, 1.50, 28.0),
    C25("C25/30", 25.0, 1.75, 30.0),
    C30("C30/37", 30.0, 1.90, 32.0),
    C35("C35/45", 35.0, 2.05, 33.0),
    C40("C40/50", 40.0, 2.15, 34.0);

    val fcdMpa: Double get() = fckMpa / 1.5
    val fctdMpa: Double get() = fctkMpa / 1.5
}

enum class CivilRebarGrade(
    val code: String,
    val fykMpa: Double
) {
    B420C("B420C (S420)", 420.0),
    B500C("B500C (S500)", 500.0);

    val fydMpa: Double get() = fykMpa / 1.15
}

enum class CivilSlabContinuity(
    val labelTr: String,
    val ts500Divisor: Double
) {
    SIMPLE_ONE_WAY("Tek Açıklıklı Basit Mesnetli (L/25)", 25.0),
    ONE_END_CONTINUOUS("Tek Taraftan Sürekli (L/30)", 30.0),
    BOTH_ENDS_CONTINUOUS("İki Taraftan Sürekli (L/35)", 35.0),
    CANTILEVER("Konsol Döşeme (L/12)", 12.0),
    TWO_WAY_SLAB("İki Doğrultuda Çalışan Kirişli (L_kısa/30..35)", 32.0)
}

enum class CivilSteelFamily(val labelTr: String) {
    IPE("IPE Profili"),
    HEA("HEA Profili"),
    HEB("HEB Profili"),
    UPN("UPN Profili")
}

enum class CivilSteelGrade(
    val code: String,
    val fyMpa: Double,
    val fuMpa: Double
) {
    S235("S235JR", 235.0, 360.0),
    S275("S275JR", 275.0, 430.0),
    S355("S355JR", 355.0, 490.0);

    val fydMpa: Double get() = fyMpa / 1.0 // EN 1993-1-1 gamma_M0 = 1.0
}

enum class CivilBoltGrade(
    val code: String,
    val fubMpa: Double,
    val fybMpa: Double
) {
    B4_6("4.6", 400.0, 240.0),
    B5_6("5.6", 500.0, 300.0),
    B8_8("8.8", 800.0, 640.0),
    B10_9("10.9", 1000.0, 900.0)
}

enum class CivilBoltDiameter(
    val label: String,
    val nominalMm: Double,
    val tensileStressAreaMm2: Double,
    val holeMm: Double
) {
    M12("M12", 12.0, 84.3, 13.0),
    M16("M16", 16.0, 157.0, 18.0),
    M20("M20", 20.0, 245.0, 22.0),
    M24("M24", 24.0, 353.0, 26.0),
    M27("M27", 27.0, 459.0, 30.0),
    M30("M30", 30.0, 561.0, 33.0)
}

enum class CivilFoundationType(val labelTr: String) {
    ISOLATED_PAD("Tekil (Münferit) Temel"),
    STRIP_FOOTING("Sürekli (Şerit) Temel")
}

enum class CivilSoilClass(val code: String, val labelTr: String) {
    UNSPECIFIED("Belirtilmedi", "Belirtilmedi (Etüt Bekleniyor)"),
    ZA("ZA", "ZA (Sağlam, sert kaya)"),
    ZB("ZB", "ZB (Az ayrışmış, orta sağlam kaya)"),
    ZC("ZC", "ZC (Çok sıkı kum/çakıl veya sert kil)"),
    ZD("ZD", "ZD (Orta sıkı–sıkı kum/çakıl veya katı kil)"),
    ZE("ZE", "ZE (Gevşek kum/çakıl veya yumuşak kil)"),
    ZF("ZF", "ZF (Sıvılaşma/özel etüt gerektiren zemin)")
}

data class CivilSteelComparisonMetric(
    val labelTr: String,
    val valueAText: String,
    val valueBText: String,
    val deltaText: String,
    val unit: String = ""
)

data class CivilDiagramPoint(
    val xMeters: Double,
    val shearKn: Double,
    val momentKnM: Double
)

data class CivilCalculationResult(
    val moduleKey: String,
    val titleTr: String,
    val calculationCategoryTr: String,
    val isValid: Boolean,
    val primaryLabel: String,
    val primaryValue: String,
    val primaryUnit: String,
    val inputs: List<EngineeringParameterValue> = emptyList(),
    val results: List<EngineeringParameterValue> = emptyList(),
    val formulas: List<EngineeringFormulaInfo> = emptyList(),
    val steps: List<String> = emptyList(),
    val technicalExplanationTr: String = "",
    val assumptionsAndWarnings: List<String> = emptyList(),
    val standardReferences: List<String> = emptyList(),
    val validationErrors: List<String> = emptyList(),
    val safetyOrHonestyNoticeTr: String? = null,
    val statusBadgeTr: String? = null,
    val diagramPoints: List<CivilDiagramPoint> = emptyList(),
    val spanMeters: Double = 0.0,
    val comparisonMetrics: List<CivilSteelComparisonMetric> = emptyList()
) {
    fun toUnifiedReport(userNotes: String = ""): UnifiedEngineeringReport {
        val output = EngineeringOutputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = primaryUnit,
            items = results,
            formulasUsed = formulas,
            steps = steps,
            standardReferenceIds = standardReferences,
            technicalNotes = buildString {
                if (technicalExplanationTr.isNotBlank()) appendLine(technicalExplanationTr)
                safetyOrHonestyNoticeTr?.let { appendLine("MÜHENDİSLİK ŞEFFAFLIK & GÜVENLİK NOTU: $it") }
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
            discipline = EngineeringDiscipline.CIVIL_STRUCTURAL,
            parameters = inputs,
            userNotes = userNotes
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, output)
    }

    fun toNoteTitle(): String = "$titleTr — $primaryValue $primaryUnit".trim()

    fun toNoteBody(): String = buildString {
        appendLine("Modül: $titleTr ($moduleKey)")
        appendLine("Ana Sonuç: $primaryLabel = $primaryValue $primaryUnit")
        statusBadgeTr?.let { appendLine("Durum: $it") }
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
            formulas.forEach { f ->
                val desc = if (f.descriptionTr.isNotBlank()) " [${f.descriptionTr}]" else ""
                appendLine("• ${f.nameTr}$desc: ${f.equation}")
            }
        }
        if (standardReferences.isNotEmpty()) {
            appendLine()
            appendLine("Standart Referansları: ${standardReferences.joinToString(", ")}")
        }
        safetyOrHonestyNoticeTr?.let {
            appendLine()
            appendLine("Güvenlik / Şeffaflık Notu: $it")
        }
        if (assumptionsAndWarnings.isNotEmpty()) {
            appendLine()
            appendLine("Varsayımlar ve Uyarılar:")
            assumptionsAndWarnings.forEach { appendLine("- $it") }
        }
    }.trim()

    fun toKaplanAiPrompt(): String = buildString {
        append("KAPLAN MEKANİK PRO — İnşaat ve Yapı Mühendisliği ($titleTr) analizimi değerlendirir misin? ")
        append("Ana sonuç: $primaryLabel = $primaryValue $primaryUnit. ")
        statusBadgeTr?.let { append("Durum: $it. ") }
        if (inputs.isNotEmpty()) {
            append("Girdiler: ${inputs.joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" }}. ")
        }
        if (results.isNotEmpty()) {
            append("Çıktılar: ${results.take(8).joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" }}. ")
        }
        append("TS 500, TBDY 2018 ve Eurocode çerçevesinde mühendislik değerlendirmesi ve dikkat edilmesi gereken riskleri özetle.")
    }
}

internal fun fmtCivil(value: Double, decimals: Int = 2): String {
    if (!value.isFinite()) return "—"
    val safe = if (abs(value) < 1e-12) 0.0 else value
    return String.format(Locale.US, "%.${decimals}f", safe)
}

internal fun civilParam(
    key: String,
    labelTr: String,
    value: Double,
    decimals: Int = 2,
    unit: String = "",
    textOverride: String? = null
): EngineeringParameterValue = EngineeringParameterValue(
    key = key,
    labelTr = labelTr,
    numericValue = value.takeIf { it.isFinite() },
    displayValue = textOverride ?: fmtCivil(value, decimals),
    unitSymbol = unit
)

internal fun civilTextParam(
    key: String,
    labelTr: String,
    displayValue: String,
    unit: String = ""
): EngineeringParameterValue = EngineeringParameterValue(
    key = key,
    labelTr = labelTr,
    numericValue = null,
    displayValue = displayValue,
    unitSymbol = unit
)
