package com.example.domain.ai

import android.content.Context
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.TechnicalStandardsRegistry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class KaplanAiTechnicalReportPayload(
    val reportTitle: String,
    val discipline: EngineeringDiscipline,
    val projectTitle: String,
    val userQuestion: String,
    val aiEvaluationText: String,
    val engineBundle: VerifiedEngineCalculationBundle?,
    val attachedContextSummary: String? = null
)

object KaplanAiReportBuilder {

    fun buildNoteDraft(payload: KaplanAiTechnicalReportPayload): Pair<String, String> {
        val title = "[${payload.discipline.titleTr}] ${payload.reportTitle.take(60)}"
        val standardsText = buildStandardsList(payload.discipline, payload.engineBundle)
            .joinToString(", ")
        val content = buildString {
            appendLine("Proje: ${payload.projectTitle}")
            appendLine("Mühendislik Disiplini: ${payload.discipline.titleTr}")
            appendLine("Soru / Konu: ${payload.userQuestion}")
            if (!payload.attachedContextSummary.isNullOrBlank()) {
                appendLine("Ekli Görsel/Belge Bağlamı: ${payload.attachedContextSummary}")
            }
            appendLine()
            payload.engineBundle?.let { eng ->
                appendLine("=== DOĞRULANMIŞ HESAPLAMA MOTORU (${eng.moduleTitleTr}) ===")
                appendLine("Girdiler: ${eng.inputs.joinToString(" | ") { "${it.first}: ${it.second}" }}")
                appendLine("Formüller: ${eng.formulasUsed.joinToString("; ")}")
                appendLine("Sonuçlar:")
                eng.results.forEach { (k, v) -> appendLine(" • $k: $v") }
                if (eng.assumptions.isNotEmpty()) {
                    appendLine("Varsayımlar: ${eng.assumptions.joinToString("; ")}")
                }
                appendLine()
            }
            appendLine("=== KAPLAN AI TEKNİK DEĞERLENDİRME ===")
            appendLine(payload.aiEvaluationText.trim())
            appendLine()
            appendLine("Referans Standartlar: $standardsText")
        }.trim()
        return title to content
    }

    fun exportToPdfReport(
        context: Context,
        payload: KaplanAiTechnicalReportPayload,
        shareIntent: Boolean = true
    ): File? {
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        val eng = payload.engineBundle
        val standards = buildStandardsList(payload.discipline, eng)

        val inputs = buildList {
            add("Proje" to payload.projectTitle)
            add("Disiplin" to payload.discipline.titleTr)
            add("Rapor Tarihi" to dateStr)
            add("Mühendislik Sorusu" to payload.userQuestion.take(90))
            if (!payload.attachedContextSummary.isNullOrBlank()) {
                add("Ekli Bağlam" to payload.attachedContextSummary.take(80))
            }
            eng?.inputs?.forEach { add(it) }
        }

        val formulas = buildList {
            if (eng != null) {
                add("Hesaplama Yöntemi: Doğrulanmış Yerel Hesaplama Motoru (${eng.moduleTitleTr}) + KAPLAN AI Yorumu")
                addAll(eng.formulasUsed)
            } else {
                add("Hesaplama Yöntemi: Çok Disiplinli KAPLAN AI Teknik Analizi (Yapay Zekâ Değerlendirmesi)")
            }
            add("Referans Standartlar: ${standards.joinToString(", ")}")
        }

        val steps = buildList {
            if (eng != null) {
                addAll(eng.calculationSteps.take(8))
            } else {
                add("1. Disiplin Sınıflandırması: ${payload.discipline.titleTr}")
                add("2. Teknik Değerlendirme: Standart ve mühendislik kurallarına göre analiz edildi.")
            }
        }

        val results = buildList {
            if (eng != null) {
                add("Çıktı Kaynağı" to "Doğrulanmış Motor (${eng.origin.name}) + AI Açıklaması")
                addAll(eng.results.take(6))
            } else {
                add("Çıktı Kaynağı" to "KAPLAN AI Mühendislik Değerlendirmesi (AI_ESTIMATE)")
                add("Disiplin" to payload.discipline.titleTr)
            }
        }

        val warningsText = buildString {
            appendLine("TEKNİK DEĞERLENDİRME:")
            appendLine(payload.aiEvaluationText.trim().take(700))
            if (eng != null && eng.assumptions.isNotEmpty()) {
                appendLine()
                appendLine("VARSAYIMLAR VE UYARILAR: ${eng.assumptions.joinToString(" | ")}")
            }
        }

        return if (shareIntent) {
            PdfReportGenerator.generateAndShareReport(
                context = context,
                calculationTitle = payload.reportTitle,
                category = "KAPLAN AI • ${payload.discipline.titleTr}",
                inputs = inputs,
                formulas = formulas,
                steps = steps,
                results = results,
                technicalNotes = warningsText
            )
        } else {
            PdfReportGenerator.createPdfFile(
                context = context,
                calculationTitle = payload.reportTitle,
                category = "KAPLAN AI • ${payload.discipline.titleTr}",
                inputs = inputs,
                formulas = formulas,
                steps = steps,
                results = results,
                technicalNotes = warningsText
            )
        }
    }

    fun buildStandardsList(
        discipline: EngineeringDiscipline,
        engineBundle: VerifiedEngineCalculationBundle?
    ): List<String> {
        val registryStandards = TechnicalStandardsRegistry.findForDiscipline(discipline)
            .map { "${it.standardNumber} (${it.titleTr})" }
        val engineStandards = engineBundle?.standardsUsed.orEmpty()
        return (engineStandards + registryStandards).distinct().ifEmpty {
            listOf("ISO 80000 (Uluslararası SI Birim ve Büyüklük Sistemi)")
        }
    }
}
