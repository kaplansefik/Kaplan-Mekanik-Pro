package com.example.domain.maintenance

import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringFormulaInfo
import com.example.domain.platform.EngineeringInputModel
import com.example.domain.platform.EngineeringOutputModel
import com.example.domain.platform.EngineeringParameterValue
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.UnifiedEngineeringReport
import java.util.Locale
import kotlin.math.abs

enum class ReliabilityMode(val labelTr: String) {
    RELIABILITY_AND_WEIBULL("Arıza, MTBF/MTTR & Weibull"),
    OEE_PRODUCTION("OEE & Vardiya Performansı")
}

enum class WeibullParameterMode(val labelTr: String) {
    MANUAL_PARAMS("Manuel β & η Girişi"),
    FIT_FROM_FAILURE_TIMES("Arıza Sürelerinden β & η Analizi")
}

enum class PredictiveMode(val labelTr: String) {
    ISO_10816_VIBRATION("ISO 10816 Titreşim & Crest Factor"),
    BEARING_FAULT_FREQ("Rulman Arıza Frekansları (BPFO/BPFI/BSF/FTF)"),
    FFT_SPECTRUM("FFT Veri Değerlendirme"),
    TEMP_AND_OIL("Sıcaklık & Yağ Analizi")
}

enum class IsoMachineGroup(
    val labelTr: String,
    val rigidLimitsMmS: Triple<Double, Double, Double>,
    val flexibleLimitsMmS: Triple<Double, Double, Double>
) {
    GROUP_1_LARGE_OVER_300KW(
        labelTr = "Grup 1: Büyük Makineler (> 300 kW)",
        rigidLimitsMmS = Triple(2.3, 4.5, 7.1),
        flexibleLimitsMmS = Triple(3.5, 7.1, 11.0)
    ),
    GROUP_2_MEDIUM_15_300KW(
        labelTr = "Grup 2: Orta Güçte Makineler (15 – 300 kW)",
        rigidLimitsMmS = Triple(1.4, 2.8, 4.5),
        flexibleLimitsMmS = Triple(2.3, 4.5, 7.1)
    ),
    GROUP_3_PUMP_OVER_15KW(
        labelTr = "Grup 3: Santrifüj Pompalar (> 15 kW, Entegre Tahrik)",
        rigidLimitsMmS = Triple(2.3, 4.5, 7.1),
        flexibleLimitsMmS = Triple(3.5, 7.1, 11.0)
    ),
    GROUP_4_SMALL_UNDER_15KW(
        labelTr = "Grup 4: Küçük Elektrik Motorları (< 15 kW)",
        rigidLimitsMmS = Triple(0.71, 1.8, 4.5),
        flexibleLimitsMmS = Triple(1.1, 2.8, 4.5)
    )
}

enum class MachineSupportType(val labelTr: String) {
    RIGID("Rijit Temel / Şasi"),
    FLEXIBLE("Esnek / Yaylı Temel")
}

enum class LubricationBearingType(
    val labelTr: String,
    val typeFactorKb: Double
) {
    DEEP_GROOVE_BALL("Sabit Bilyalı Rulman", 1.0),
    CYLINDRICAL_ROLLER("Silindirik / İğneli Makaralı Rulman", 0.5),
    SPHERICAL_OR_TAPERED("Oynak / Konik Makaralı Rulman", 0.2)
}

enum class ContaminationCondition(
    val labelTr: String,
    val factorFc: Double
) {
    CLEAN("Temiz / Kapalı Ortam (fc = 1.0)", 1.0),
    MODERATE("Normal Atölye Ortamı (fc = 0.6)", 0.6),
    HEAVY_DUST_MOISTURE("Ağır Toz / Nemli Ortam (fc = 0.3)", 0.3)
}

enum class MaintenancePeriodType(
    val labelTr: String,
    val defaultDays: Int
) {
    DAILY("Günlük Bakım", 1),
    WEEKLY("Haftalık Bakım", 7),
    MONTHLY("Aylık Bakım", 30),
    ANNUAL("Yıllık Bakım", 365),
    HOURS_BASED("Çalışma Saati / Periyodik", 15)
}

enum class MaintenanceReportKind(val labelTr: String) {
    FAILURE_REPORT("Arıza Raporu"),
    PREVENTIVE_WORK_ORDER("Önleyici Bakım İş Emri"),
    PREDICTIVE_WORK_ORDER("Kestirimci Bakım İş Emri"),
    CHECKLIST_REPORT("Bakım Kontrol Listesi Raporu"),
    EQUIPMENT_HISTORY("Ekipman Bakım Geçmişi"),
    MTBF_MTTR_REPORT("MTBF & MTTR Güvenilirlik Raporu"),
    OEE_REPORT("OEE Üretim Performans Raporu")
}

data class MaintenanceCalculationResult(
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
    val zoneStatusLabelTr: String? = null
) {
    fun toUnifiedReport(userNotes: String = ""): UnifiedEngineeringReport {
        val output = EngineeringOutputModel(
            moduleKey = moduleKey,
            titleTr = titleTr,
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            primaryLabel = primaryLabel,
            primaryValue = primaryValue,
            primaryUnit = primaryUnit,
            items = results,
            formulasUsed = formulas,
            standardReferenceIds = standardReferences,
            technicalNotes = buildString {
                if (technicalExplanationTr.isNotBlank()) appendLine(technicalExplanationTr)
                safetyOrHonestyNoticeTr?.let { appendLine("MÜHENDİSLİK ŞEFFAFLIK NOTU: $it") }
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
            discipline = EngineeringDiscipline.MAINTENANCE_RELIABILITY,
            parameters = inputs,
            userNotes = userNotes
        )
        return UnifiedEngineeringReport.fromCalculationOutput(inputModel, output)
    }

    fun toNoteTitle(): String = "$titleTr — $primaryValue $primaryUnit".trim()

    fun toNoteBody(): String = buildString {
        appendLine("Modül: $titleTr ($moduleKey)")
        appendLine("Ana Sonuç: $primaryLabel = $primaryValue $primaryUnit")
        zoneStatusLabelTr?.let { appendLine("Durum / Bölge: $it") }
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
        safetyOrHonestyNoticeTr?.let {
            appendLine()
            appendLine("Şeffaflık Notu: $it")
        }
        if (assumptionsAndWarnings.isNotEmpty()) {
            appendLine()
            appendLine("Varsayımlar ve Uyarılar:")
            assumptionsAndWarnings.forEach { appendLine("- $it") }
        }
    }.trim()

    fun toKaplanAiPrompt(): String = buildString {
        append("KAPLAN MEKANİK PRO — Bakım ve Güvenilirlik ($titleTr) analizimi teknik olarak değerlendirir misin? ")
        append("Ana sonuç: $primaryLabel = $primaryValue $primaryUnit. ")
        zoneStatusLabelTr?.let { append("Durum: $it. ") }
        if (inputs.isNotEmpty()) {
            append("Girdiler: ${inputs.joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" }}. ")
        }
        if (results.isNotEmpty()) {
            append("Çıktılar: ${results.take(8).joinToString(", ") { "${it.labelTr}: ${it.formattedWithUnit()}" }}. ")
        }
        append("Olası kök nedenleri, bakım aksiyonlarını ve standart uyumunu yorumla.")
    }
}

internal fun fmtMaint(value: Double, decimals: Int = 2): String {
    if (!value.isFinite()) return "—"
    val safe = if (abs(value) < 1e-12) 0.0 else value
    return String.format(Locale.US, "%.${decimals}f", safe)
}

internal fun maintParam(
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
    displayValue = textOverride ?: fmtMaint(value, decimals),
    unitSymbol = unit
)

internal fun maintTextParam(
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

data class MaintenanceSparePartItem(
    val code: String = "",
    val name: String,
    val stockQuantity: Int = 1,
    val minStockThreshold: Int = 1,
    val unit: String = "adet"
) {
    val isLowStock: Boolean
        get() = stockQuantity <= minStockThreshold

    fun displaySummary(): String = buildString {
        if (code.isNotBlank()) append("[$code] ")
        append(name)
        append(" ($stockQuantity/$minStockThreshold $unit)")
    }
}

object MaintenanceSparePartsCodec {
    private const val STRUCTURED_PREFIX = "SPV1:"

    /**
     * Mevcut virgül ayrılmış eski yedek parça kayıtlarını bozmadan geriye dönük uyumlu okur,
     * yeni eklenen stoklu kayıtları ise miktar/emniyet stoku ile birlikte ayrıştırır.
     */
    fun parse(raw: String): List<MaintenanceSparePartItem> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (!trimmed.startsWith(STRUCTURED_PREFIX)) {
            return trimmed.split(",", ";", "\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { token -> parseSingleToken(token) }
        }
        return trimmed.removePrefix(STRUCTURED_PREFIX)
            .split("\n", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { parseSingleToken(it) }
    }

    private fun parseSingleToken(token: String): MaintenanceSparePartItem {
        val parts = token.split("|").map { it.trim() }
        if (parts.size >= 4) {
            return MaintenanceSparePartItem(
                code = parts[0],
                name = parts[1].ifBlank { parts[0] },
                stockQuantity = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                minStockThreshold = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 1,
                unit = parts.getOrNull(4)?.ifBlank { "adet" } ?: "adet"
            )
        }
        return MaintenanceSparePartItem(
            code = "",
            name = token,
            stockQuantity = 1,
            minStockThreshold = 1,
            unit = "adet"
        )
    }

    fun serialize(items: List<MaintenanceSparePartItem>): String {
        if (items.isEmpty()) return ""
        return STRUCTURED_PREFIX + items.joinToString("\n") { item ->
            val safeCode = item.code.replace("|", "/").replace("\n", " ").trim()
            val safeName = item.name.replace("|", "/").replace("\n", " ").trim()
            val safeUnit = item.unit.replace("|", "/").replace("\n", " ").trim().ifBlank { "adet" }
            "$safeCode|$safeName|${item.stockQuantity.coerceAtLeast(0)}|${item.minStockThreshold.coerceAtLeast(0)}|$safeUnit"
        }
    }
}

data class MaintenanceScheduleEval(
    val isValid: Boolean,
    val nextDueTimestamp: Long = 0L,
    val remainingDays: Long = 0L,
    val isOverdue: Boolean = false,
    val statusLabelTr: String = "",
    val errorMessageTr: String? = null
)

object MaintenanceScheduleCalculator {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun validateIntervalDays(raw: String): Int? {
        val parsed = raw.trim().toIntOrNull() ?: return null
        return parsed.takeIf { it > 0 && it <= 3650 }
    }

    fun computeNextDueTimestamp(
        baseMillis: Long,
        periodType: MaintenancePeriodType,
        customIntervalDays: Int
    ): MaintenanceScheduleEval {
        if (baseMillis < 0L) {
            return MaintenanceScheduleEval(
                isValid = false,
                errorMessageTr = "Referans tarih geçersiz (negatif zaman damgası)."
            )
        }
        if (customIntervalDays <= 0 || customIntervalDays > 3650) {
            return MaintenanceScheduleEval(
                isValid = false,
                errorMessageTr = "Tekrar periyodu 1 ile 3650 gün arasında olmalıdır."
            )
        }
        val cal = java.util.Calendar.getInstance(java.util.Locale.US).apply {
            timeInMillis = baseMillis
        }
        when {
            periodType == MaintenancePeriodType.MONTHLY && customIntervalDays == MaintenancePeriodType.MONTHLY.defaultDays -> {
                cal.add(java.util.Calendar.MONTH, 1)
            }
            periodType == MaintenancePeriodType.ANNUAL && customIntervalDays == MaintenancePeriodType.ANNUAL.defaultDays -> {
                cal.add(java.util.Calendar.YEAR, 1)
            }
            else -> {
                cal.add(java.util.Calendar.DAY_OF_YEAR, customIntervalDays)
            }
        }
        val due = cal.timeInMillis
        val remDays = computeRemainingDays(due, baseMillis)
        return MaintenanceScheduleEval(
            isValid = true,
            nextDueTimestamp = due,
            remainingDays = remDays,
            isOverdue = due <= baseMillis,
            statusLabelTr = "$remDays gün kaldı"
        )
    }

    fun computeRemainingDays(dueTimestamp: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = dueTimestamp - nowMillis
        return if (diff >= 0L) {
            (diff + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY
        } else {
            -(((-diff) + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY)
        }
    }

    fun evaluateDueStatus(
        dueTimestamp: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): MaintenanceScheduleEval {
        val remDays = computeRemainingDays(dueTimestamp, nowMillis)
        val overdue = dueTimestamp <= nowMillis
        val label = when {
            overdue && remDays < 0L -> "GECİKTİ (${-remDays} gün gecikme)"
            overdue -> "BUGÜN / SÜRESİ DOLDU"
            remDays <= 2L -> "YAKLAŞIYOR ($remDays gün kaldı)"
            else -> "PLANLI ($remDays gün kaldı)"
        }
        return MaintenanceScheduleEval(
            isValid = true,
            nextDueTimestamp = dueTimestamp,
            remainingDays = remDays,
            isOverdue = overdue,
            statusLabelTr = label
        )
    }
}

