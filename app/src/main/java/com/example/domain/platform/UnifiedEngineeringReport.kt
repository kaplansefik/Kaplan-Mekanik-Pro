package com.example.domain.platform

import android.content.Context
import com.example.domain.pdf.PdfReportGenerator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Birleşik Çok Disiplinli Mühendislik Raporlama Şeması.
 * Her modül bu tek standart veri yapısıyla çalışır ve mevcut PdfReportGenerator'ı
 * bozmadan A4 PDF çıktısı üretebilir.
 */
data class UnifiedEngineeringReport(
    val reportId: String = UUID.randomUUID().toString(),
    val title: String,
    val discipline: EngineeringDiscipline,
    val moduleKey: String,
    val inputs: List<EngineeringParameterValue>,
    val formulas: List<EngineeringFormulaInfo>,
    val steps: List<String> = emptyList(),
    val resultsWithUnits: List<EngineeringParameterValue>,
    val standardReferences: List<TechnicalStandardReference> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val userNotes: String = "",
    val origin: EngineeringResultOrigin = EngineeringResultOrigin.ENGINE_VERIFIED
) {
    fun formattedTimestamp(): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestampMillis))
    }

    fun toPdfCategoryLabel(): String =
        "${discipline.orderNumber}. ${discipline.shortTitleTr}"

    fun toPdfInputPairs(): List<Pair<String, String>> =
        inputs.map { it.labelTr to it.formattedWithUnit() }

    fun toPdfFormulaStrings(): List<String> {
        val formulaLines = formulas.map { f ->
            val std = f.standardReferenceId?.let { " [$it]" } ?: ""
            "${f.nameTr}: ${f.equation}$std"
        }
        val stdLines = standardReferences.map { ref ->
            "Referans ${ref.standardNumber} (${ref.versionOrRevision}, ${ref.dataDate}) – ${ref.verificationStatus.labelTr}"
        }
        return formulaLines + stdLines
    }

    fun toPdfResultPairs(): List<Pair<String, String>> =
        resultsWithUnits.map { it.labelTr to it.formattedWithUnit() }

    fun buildCombinedTechnicalNotes(): String = buildString {
        appendLine("Kaynak Türü: ${origin.labelTr}")
        appendLine("Disiplin: ${discipline.titleTr} | Modül: $moduleKey | Tarih: ${formattedTimestamp()}")
        if (userNotes.isNotBlank()) {
            appendLine("Kullanıcı Notu: ${userNotes.trim()}")
        }
    }.trim()

    fun exportPdf(context: Context, share: Boolean = true): File? {
        return if (share) {
            PdfReportGenerator.generateAndShareReport(
                context = context,
                calculationTitle = title,
                category = toPdfCategoryLabel(),
                inputs = toPdfInputPairs(),
                formulas = toPdfFormulaStrings(),
                steps = steps,
                results = toPdfResultPairs(),
                technicalNotes = buildCombinedTechnicalNotes()
            )
        } else {
            PdfReportGenerator.createPdfFile(
                context = context,
                calculationTitle = title,
                category = toPdfCategoryLabel(),
                inputs = toPdfInputPairs(),
                formulas = toPdfFormulaStrings(),
                steps = steps,
                results = toPdfResultPairs(),
                technicalNotes = buildCombinedTechnicalNotes()
            )
        }
    }

    companion object {
        fun fromCalculationOutput(
            input: EngineeringInputModel,
            output: EngineeringOutputModel
        ): UnifiedEngineeringReport {
            val resolvedStandards = output.standardReferenceIds.mapNotNull {
                TechnicalStandardsRegistry.findById(it)
            }
            return UnifiedEngineeringReport(
                title = output.titleTr,
                discipline = output.discipline,
                moduleKey = output.moduleKey,
                inputs = input.parameters,
                formulas = output.formulasUsed,
                steps = output.steps,
                resultsWithUnits = listOf(
                    EngineeringParameterValue(
                        key = "primary_result",
                        labelTr = output.primaryLabel,
                        displayValue = output.primaryValue,
                        unitSymbol = output.primaryUnit
                    )
                ) + output.items,
                standardReferences = resolvedStandards,
                userNotes = buildString {
                    if (output.technicalNotes.isNotBlank()) appendLine(output.technicalNotes)
                    if (input.userNotes.isNotBlank()) append(input.userNotes)
                }.trim(),
                origin = output.origin
            )
        }
    }
}
