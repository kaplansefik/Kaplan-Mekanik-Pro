package com.example.domain.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.calculations.MechanicsCalculator.BendingDesignResult
import com.example.domain.calculations.MechanicsCalculator.BendingLoadType
import com.example.domain.calculations.MechanicsCalculator.BendingSupportType
import com.example.domain.pdf.PdfReportGenerator.BendingEngineeringPdfConfig
import com.example.domain.pdf.PdfReportGenerator.GeneratedEngineeringPdf
import com.example.domain.pdf.PdfReportGenerator.fmtPdfClean
import com.example.domain.pdf.PdfReportGenerator.fmtPdfGrouped
import com.example.domain.pdf.PdfReportGenerator.fmtPdfNum
import com.example.domain.pdf.PdfReportGenerator.loadFullLogoBitmap
import com.example.domain.pdf.PdfReportGenerator.toPdfAscii
import com.example.domain.pdf.PdfReportGenerator.wrapPdfText
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs

internal object BendingPdfReportBuilder {

    private sealed interface BendingPdfBlock {
        val estimatedHeight: Float
        val sectionTitle: String?

        data class SectionHeader(val title: String) : BendingPdfBlock {
            override val estimatedHeight: Float = 26f
            override val sectionTitle: String = title
        }

        data class CoverCard(
            val reportTitle: String,
            val reportNumber: String,
            val dateTimeText: String,
            val preparedBy: String,
            val projectCompany: String,
            val descriptionLines: List<String>,
            val isSuitable: Boolean,
            val suitabilityText: String,
            val shaftTypeLabel: String,
            val materialLabel: String
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = 138f + (descriptionLines.size.coerceAtLeast(1) * 13f)
            override val sectionTitle: String = "Kapak ve Rapor Künyesi"
        }

        data class KeyValueTable(
            val title: String?,
            val rows: List<Pair<String, String>>,
            val accentRgb: Triple<Int, Int, Int> = Triple(255, 138, 0),
            val highlightLastRow: Boolean = false,
            val lastRowOk: Boolean = true
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = (if (title != null) 22f else 6f) + (rows.size * 19f) + 12f
            override val sectionTitle: String? = title
        }

        data class TechnicalDrawingBlock(
            val result: BendingDesignResult
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = 276f
            override val sectionTitle: String = "Teknik Çizim, M(x) ve Sehim Eğrisi"
        }

        data class FormulaStepBox(
            val stepNumber: Int,
            val title: String,
            val formula: String,
            val substitutedLines: List<String>,
            val noteLines: List<String>
        ) : BendingPdfBlock {
            override val estimatedHeight: Float =
                46f + (substitutedLines.size * 13f) + (noteLines.size * 11.5f) + 12f
            override val sectionTitle: String = "5. FORMÜLLER VE HESAPLAMA ADIMLARI"
        }

        data class VerificationTableHeader(val title: String = "6. MÜHENDİSLİK DOĞRULAMA TABLOSU") : BendingPdfBlock {
            override val estimatedHeight: Float = 44f
            override val sectionTitle: String = "Mühendislik Doğrulama"
        }

        data class VerificationTableRow(
            val index: Int,
            val criterion: String,
            val computed: String,
            val limit: String,
            val passed: Boolean,
            val isFinalRow: Boolean
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = 22f
            override val sectionTitle: String? = null
        }

        data class AlertBanner(
            val isSuitable: Boolean,
            val title: String,
            val bodyLines: List<String>
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = 30f + (bodyLines.size * 13f) + 10f
            override val sectionTitle: String? = null
        }

        data class BulletParagraphCard(
            val title: String,
            val lines: List<String>,
            val accentRgb: Triple<Int, Int, Int> = Triple(2, 132, 199)
        ) : BendingPdfBlock {
            override val estimatedHeight: Float = 28f + (lines.size * 13f) + 12f
            override val sectionTitle: String = title
        }
    }

    fun createBendingEngineeringPdf(
        context: Context,
        result: BendingDesignResult,
        config: BendingEngineeringPdfConfig = BendingEngineeringPdfConfig(),
        saveToPersistentFiles: Boolean = true
    ): GeneratedEngineeringPdf? {
        val baseDir = if (saveToPersistentFiles) context.filesDir else context.cacheDir
        val reportsDir = File(baseDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val safeNo = config.reportNumber.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(reportsDir, "Egilme_Rapor_${safeNo}_${System.currentTimeMillis()}.pdf")

        val pageWidth = 595
        val pageHeight = 842
        val marginLeft = 36f
        val marginRight = pageWidth - 36f
        val contentWidth = marginRight - marginLeft // 523 pt
        val footerTopY = 788f

        val paintMeasure = Paint().apply {
            textSize = 9.3f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val blocks = buildBendingPdfBlocks(result, config, paintMeasure, contentWidth - 28f)
        val pages = paginateBendingBlocks(
            blocks = blocks,
            firstPageStartY = 104f,
            nextPageStartY = 68f,
            maxContentBottomY = footerTopY - 10f
        )
        val totalPages = pages.size.coerceAtLeast(1)
        val pageSectionTitles = pages.map { pageBlocks ->
            pageBlocks.mapNotNull { it.sectionTitle }.distinct()
        }

        val pdfDoc = PdfDocument()
        try {
            val logoBitmap = loadFullLogoBitmap(context)
            try {
                pages.forEachIndexed { idx, pageBlocks ->
                    val pageNum = idx + 1
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas = page.canvas

                    var cursorY = drawBendingPageHeader(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        isFirstPage = pageNum == 1,
                        logoBitmap = logoBitmap,
                        config = config
                    )

                    pageBlocks.forEach { block ->
                        cursorY = drawBendingBlock(
                            canvas = canvas,
                            block = block,
                            startX = marginLeft,
                            endX = marginRight,
                            startY = cursorY
                        )
                    }

                    drawBendingPageFooter(
                        canvas = canvas,
                        pageWidth = pageWidth,
                        footerTopY = footerTopY,
                        pageNum = pageNum,
                        totalPages = totalPages,
                        reportNumber = config.reportNumber
                    )

                    pdfDoc.finishPage(page)
                }
            } finally {
                logoBitmap?.recycle()
            }

            FileOutputStream(file).use { fos ->
                pdfDoc.writeTo(fos)
            }
            return GeneratedEngineeringPdf(
                file = file,
                pageCount = totalPages,
                sizeBytes = file.length(),
                pageSectionTitles = pageSectionTitles
            )
        } catch (_: Throwable) {
            return createBendingFallbackPdfWithPdfBox(
                context = context,
                targetFile = file,
                pages = pages,
                pageSectionTitles = pageSectionTitles,
                config = config
            )
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    private fun buildBendingPdfBlocks(
        result: BendingDesignResult,
        config: BendingEngineeringPdfConfig,
        measurePaint: Paint,
        textMaxWidth: Float
    ): List<BendingPdfBlock> {
        val blocks = mutableListOf<BendingPdfBlock>()
        val inp = result.input
        val shaftStructureLabel = if (inp.isStepped) {
            "Kademeli Mil (${inp.sections.size} Kademe)"
        } else {
            "Sabit Çaplı Mil (Ø${fmtPdfClean(inp.uniformDiameterMm)} mm)"
        }

        // 1. KAPAK
        if (config.sections.includeCover) {
            val desc = config.description.ifBlank {
                "$shaftStructureLabel, L=${fmtPdfClean(result.totalLengthMm)} mm, ${inp.supportType.labelTr} ve ${inp.loadType.labelTr} altında ${result.materialName} malzemesi için eğilme momenti, normal gerilme, sehim ve emniyet doğrulama mühendislik raporu."
            }
            blocks += BendingPdfBlock.CoverCard(
                reportTitle = config.reportTitle.ifBlank { "Eğilme Hesaplama Mühendislik Raporu" },
                reportNumber = config.reportNumber,
                dateTimeText = config.dateTimeText,
                preparedBy = config.preparedBy.ifBlank { "Belirtilmedi" },
                projectCompany = config.projectCompany.ifBlank { "Kaplan Mekanik Mühendislik" },
                descriptionLines = wrapPdfText(desc, measurePaint, textMaxWidth),
                isSuitable = result.isSuitable,
                suitabilityText = result.suitabilityText,
                shaftTypeLabel = "$shaftStructureLabel • ${inp.supportType.shortLabelTr}",
                materialLabel = "${result.materialName} (${result.materialNorm})"
            )
        }

        // 2. GİRİŞ VERİLERİ
        if (config.sections.includeInputs) {
            blocks += BendingPdfBlock.SectionHeader("2. GİRİŞ VERİLERİ VE YÜKLEME KOŞULLARI")
            val diaSummary = if (inp.isStepped) {
                inp.sections.joinToString(" / ") { "Ø${fmtPdfClean(it.diameterMm)}×${fmtPdfClean(it.lengthMm)}" }
            } else {
                "Ø${fmtPdfClean(inp.uniformDiameterMm)} mm (Sabit Çap)"
            }
            val inputRows = buildList {
                add("Mil Yapısı ve Çap" to diaSummary)
                add("Mil Toplam Uzunluğu (L)" to "${fmtPdfClean(result.totalLengthMm)} mm (${fmtPdfNum(result.totalLengthMm / 1000.0, 3)} m)")
                add("Yatak / Mesnet Tipi" to inp.supportType.labelTr)
                add(
                    if (inp.supportType.requiresTwoBearings) {
                        "Mesnet Konumları / Açıklık" to "A=${fmtPdfClean(inp.bearingAPosMm)} mm, B=${fmtPdfClean(inp.bearingBPosMm)} mm (L_m=${fmtPdfClean(result.bearingSpanMm)} mm)"
                    } else {
                        "Ankastre Konum / Konsol Boyu" to "A=${fmtPdfClean(inp.bearingAPosMm)} mm (L_k=${fmtPdfClean(result.bearingSpanMm)} mm)"
                    }
                )
                add("Yükleme Tipi" to inp.loadType.labelTr)
                add(
                    if (inp.loadType == BendingLoadType.POINT) {
                        "Kuvvet (F) ve Konumu (x_F)" to "${fmtPdfNum(inp.forceN, 1)} N (${fmtPdfNum(inp.forceN / 1000.0, 3)} kN) @ x=${fmtPdfClean(inp.loadPositionMm)} mm"
                    } else {
                        "Toplam Yayılı Yük (F) / Şiddet (q)" to "${fmtPdfNum(inp.forceN, 1)} N (${fmtPdfNum(result.loadIntensityNPerMm, 3)} N/mm)"
                    }
                )
                add("Mil Malzemesi" to "${result.materialName} (${result.materialNorm})")
                add("Elastisite Modülü (E)" to "${fmtPdfNum(result.elasticModulusGpa, 1)} GPa (${fmtPdfGrouped(result.elasticModulusGpa * 1000.0)} MPa)")
                add("Hedef Emniyet Katsayısı (S)" to fmtPdfNum(result.targetSafetyFactor, 2))
                add("İzin Verilen Eğilme Gerilmesi (σ_em)" to "${fmtPdfNum(result.allowableBendingStressMpa, 2)} MPa")
            }
            blocks += BendingPdfBlock.KeyValueTable(
                title = null,
                rows = inputRows,
                accentRgb = Triple(255, 138, 0)
            )
        }

        // 3. TEKNİK ÇİZİM, M(x) VE δ(x) DİYAGRAMLARI
        if (config.sections.includeDrawing) {
            blocks += BendingPdfBlock.SectionHeader("3. TEKNİK ÇİZİM, M(x) VE SEHİM DİYAGRAMI")
            blocks += BendingPdfBlock.TechnicalDrawingBlock(result = result)
        }

        // 4. HESAPLAMA SONUÇLARI
        if (config.sections.includeResults) {
            blocks += BendingPdfBlock.SectionHeader("4. HESAPLAMA SONUÇLARI")
            val resultRows = listOf(
                "Maksimum Eğilme Momenti (M_max)" to "${fmtPdfGrouped(result.maxMomentNmm)} N·mm (${fmtPdfNum(result.maxMomentNm, 2)} N·m) @ x=${fmtPdfClean(result.maxMomentLocationMm)} mm",
                "Maksimum Eğilme Gerilmesi (σ_maks)" to "${fmtPdfNum(result.maxBendingStressMpa, 2)} MPa (Sınır ≤ ${fmtPdfNum(result.allowableBendingStressMpa, 2)} MPa)",
                "Maksimum Sehim (δ_maks)" to "${fmtPdfNum(result.maxDeflectionMm, 4)} mm (Sınır L/500 = ${fmtPdfNum(result.allowableDeflectionMm, 3)} mm)",
                "Eğilme Açısı (θ_maks)" to "${fmtPdfNum(result.maxSlopeDeg, 4)}° (${String.format(Locale.US, "%.5f", result.maxSlopeRad)} rad)",
                "Atalet Momenti (I) / Kesit Modülü (W)" to "${fmtPdfGrouped(result.momentOfInertiaMm4)} mm⁴ / ${fmtPdfGrouped(result.sectionModulusMm3)} mm³",
                "Gerekli Minimum Mil Çapı (d_min)" to "${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm (Std. Ø${fmtPdfClean(result.recommendedStandardDiameterMm)} mm)",
                "Hesaplanan Emniyet Katsayısı (S_hesap)" to "${fmtPdfNum(result.calculatedSafetyFactor, 2)} (Hedef ≥ ${fmtPdfNum(result.targetSafetyFactor, 2)})",
                "Uygunluk Durumu" to result.suitabilityText
            )
            blocks += BendingPdfBlock.KeyValueTable(
                title = null,
                rows = resultRows,
                accentRgb = Triple(2, 132, 199),
                highlightLastRow = true,
                lastRowOk = result.isSuitable
            )
        }

        // 5. FORMÜLLER VE HESAPLAMA ADIMLARI
        if (config.sections.includeFormulas) {
            blocks += BendingPdfBlock.SectionHeader("5. MÜHENDİSLİK FORMÜLLERİ VE HESAP ADIMLARI")

            blocks += BendingPdfBlock.FormulaStepBox(
                stepNumber = 1,
                title = "Dolu Dairesel Kesit Özellikleri (I ve W)",
                formula = "I = π · d⁴ / 64    |    W = π · d³ / 32",
                substitutedLines = wrapPdfText(
                    "Kritik Ø${fmtPdfClean(result.governingDiameterMm)} mm: I = π×${fmtPdfClean(result.governingDiameterMm)}⁴/64 = ${fmtPdfGrouped(result.momentOfInertiaMm4)} mm⁴ | W = π×${fmtPdfClean(result.governingDiameterMm)}³/32 = ${fmtPdfGrouped(result.sectionModulusMm3)} mm³",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText("Birimler: d [mm] → I [mm⁴], W [mm³].", measurePaint, textMaxWidth)
            )

            val momentEq = when {
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT && result.isMidspanSimplySupportedPointCase ->
                    "M_max = F · L / 4    |    R_A = R_B = F / 2"
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT ->
                    "M_max = F · a · b / L    |    R_B = F·a/L, R_A = F − R_B"
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.UNIFORM ->
                    "M_max = q · L² / 8 = F · L / 8"
                inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.POINT ->
                    "M_max = F · a    (Ankastre A mesnedinde)"
                inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.UNIFORM ->
                    "M_max = q · L² / 2 = F · L / 2"
                inp.supportType == BendingSupportType.FIXED_FIXED && inp.loadType == BendingLoadType.POINT ->
                    "M_A = F·a·b²/L², M_B = F·a²·b/L², M_F = 2·F·a²·b²/L³"
                else ->
                    "M_max = q · L² / 12 = F · L / 12"
            }

            blocks += BendingPdfBlock.FormulaStepBox(
                stepNumber = 2,
                title = "Maksimum Eğilme Momenti ve Gerilmesi (σ = M / W)",
                formula = "$momentEq    |    σ = M_max / W",
                substitutedLines = wrapPdfText(
                    "M_max = ${fmtPdfGrouped(result.maxMomentNmm)} N·mm (${fmtPdfNum(result.maxMomentNm, 2)} N·m) → σ_maks = ${fmtPdfGrouped(result.maxMomentNmm)} / ${fmtPdfGrouped(result.sectionModulusMm3)} = ${fmtPdfNum(result.maxBendingStressMpa, 2)} MPa",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    "Yükleme: ${inp.supportType.labelTr}, ${inp.loadType.labelTr}; R_A=${fmtPdfNum(result.reactionAN, 1)} N, R_B=${fmtPdfNum(result.reactionBN, 1)} N.",
                    measurePaint,
                    textMaxWidth
                )
            )

            val deflEq = when {
                inp.isStepped -> "d²y/dx² = -M(x) / (E · I(x))   [Euler-Bernoulli Sayısal İntegrasyon]"
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT && result.isMidspanSimplySupportedPointCase ->
                    "δ_max = F · L³ / (48 · E · I)    |    θ_max = F · L² / (16 · E · I)"
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.POINT ->
                    "δ_max = F·b·(L²−b²)³/² / (9√3·E·I·L)"
                inp.supportType == BendingSupportType.SIMPLY_SUPPORTED && inp.loadType == BendingLoadType.UNIFORM ->
                    "δ_max = 5 · q · L⁴ / (384 · E · I)    |    θ_max = q · L³ / (24 · E · I)"
                inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.POINT ->
                    "δ_max = F · a² · (3L − a) / (6 · E · I)    |    θ_max = F · a² / (2 · E · I)"
                inp.supportType == BendingSupportType.CANTILEVER && inp.loadType == BendingLoadType.UNIFORM ->
                    "δ_max = q · L⁴ / (8 · E · I)    |    θ_max = q · L³ / (6 · E · I)"
                inp.supportType == BendingSupportType.FIXED_FIXED && inp.loadType == BendingLoadType.POINT ->
                    "δ_max = 2 · F · a³ · b² / (3 · E · I · (3a + b)²)"
                else ->
                    "δ_max = q · L⁴ / (384 · E · I)"
            }

            blocks += BendingPdfBlock.FormulaStepBox(
                stepNumber = 3,
                title = "Maksimum Sehim (δ) ve Eğilme Açısı (θ)",
                formula = deflEq,
                substitutedLines = wrapPdfText(
                    "δ_maks = ${fmtPdfNum(result.maxDeflectionMm, 4)} mm @ x=${fmtPdfClean(result.maxDeflectionLocationMm)} mm (Sınır L/500 = ${fmtPdfNum(result.allowableDeflectionMm, 3)} mm) | θ_maks = ${fmtPdfNum(result.maxSlopeDeg, 4)}°",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    "Birim dönüşümü: E = ${fmtPdfNum(result.elasticModulusGpa, 1)} GPa = ${fmtPdfGrouped(result.elasticModulusGpa * 1000.0)} N/mm², θ(°) = θ(rad)×180/π.",
                    measurePaint,
                    textMaxWidth
                )
            )

            blocks += BendingPdfBlock.FormulaStepBox(
                stepNumber = 4,
                title = "Gerekli Minimum Çap ve Emniyet Kriteri",
                formula = "d_min = ∛(32 · M_max / (π · σ_em))    |    S_hesap = Re / σ_maks",
                substitutedLines = wrapPdfText(
                    "σ_em = ${fmtPdfNum(result.allowableBendingStressMpa, 2)} MPa → d_min = ${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm (Seçilen Ø${fmtPdfClean(result.governingDiameterMm)} mm) | S_hesap = ${fmtPdfNum(result.calculatedSafetyFactor, 2)} → ${result.suitabilityText}",
                    measurePaint,
                    textMaxWidth
                ),
                noteLines = wrapPdfText(
                    "İzin verilen eğilme gerilmesi σ_em emniyet katsayısını içerdiğinden d_min formülünde S iki kez uygulanmaz.",
                    measurePaint,
                    textMaxWidth
                )
            )
        }

        // 6. MÜHENDİSLİK DOĞRULAMA TABLOSU
        if (config.sections.includeVerification) {
            val verifRows = buildList {
                add(Triple("Eğilme Gerilmesi (σ_maks)", "${fmtPdfNum(result.maxBendingStressMpa, 2)} MPa", "≤ ${fmtPdfNum(result.allowableBendingStressMpa, 2)} MPa") to result.isStressSafe)
                add(Triple("Maksimum Sehim (δ_maks)", "${fmtPdfNum(result.maxDeflectionMm, 4)} mm", "≤ ${fmtPdfNum(result.allowableDeflectionMm, 3)} mm (L/500)") to result.isDeflectionSafe)
                add(Triple("Eğilme Açısı (θ_maks)", "${fmtPdfNum(result.maxSlopeDeg, 4)}°", "Bilgi / Rijitlik") to (result.maxSlopeDeg <= 0.5))
                add(Triple("Emniyet Katsayısı (S_hesap)", fmtPdfNum(result.calculatedSafetyFactor, 2), "≥ ${fmtPdfNum(result.targetSafetyFactor, 2)}") to result.isSafetyFactorSafe)
                add(Triple("Minimum Mil Çapı (d_min)", "${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm", "≤ Ø${fmtPdfClean(result.governingDiameterMm)} mm") to result.isDiameterSafe)
                if (inp.isStepped) {
                    result.steppedChecks.forEach { sc ->
                        add(
                            Triple(
                                "Kademe ${sc.index} (Ø${fmtPdfClean(sc.diameterMm)} mm)",
                                "σ=${fmtPdfNum(sc.bendingStressMpa, 2)} MPa",
                                "d≥${fmtPdfNum(sc.requiredMinDiameterMm, 1)} mm"
                            ) to sc.isSafe
                        )
                    }
                }
                add(Triple("Genel Uygunluk Durumu", result.suitabilityText, if (result.isSuitable) "Tüm Sınırlar Uygun" else "Sınır Dışı") to result.isSuitable)
            }
            blocks += BendingPdfBlock.VerificationTableHeader()
            verifRows.forEachIndexed { idx, (triple, passed) ->
                blocks += BendingPdfBlock.VerificationTableRow(
                    index = idx,
                    criterion = triple.first,
                    computed = triple.second,
                    limit = triple.third,
                    passed = passed,
                    isFinalRow = idx == verifRows.lastIndex
                )
            }
        }

        // 7. VARSAYIMLAR VE SONUÇ
        if (config.sections.includeAssumptions) {
            blocks += BendingPdfBlock.SectionHeader("7. HESAPLAMA VARSAYIMLARI VE SONUÇ")
            if (!result.isSuitable) {
                val warnText = "DİKKAT — YETERSİZ TASARIM: ${result.suitabilityReason} Önerilen minimum standart çap: Ø${fmtPdfClean(result.recommendedStandardDiameterMm)} mm (d_min = ${fmtPdfNum(result.requiredMinDiameterMm, 2)} mm)."
                blocks += BendingPdfBlock.AlertBanner(
                    isSuitable = false,
                    title = "UYGUNLUK UYARISI: YETERSİZ",
                    bodyLines = wrapPdfText(warnText, measurePaint, textMaxWidth)
                )
            } else {
                blocks += BendingPdfBlock.AlertBanner(
                    isSuitable = true,
                    title = "TASARIM ONAYI: UYGUN",
                    bodyLines = wrapPdfText(result.suitabilityReason, measurePaint, textMaxWidth)
                )
            }

            val wrappedAssumptionLines = result.assumptions.flatMap {
                wrapPdfText("• $it", measurePaint, textMaxWidth)
            }
            blocks += BendingPdfBlock.BulletParagraphCard(
                title = "Varsayımlar, Birim Zinciri ve Malzeme Kaynağı",
                lines = wrappedAssumptionLines,
                accentRgb = Triple(51, 65, 85)
            )
        }

        return blocks
    }

    private fun paginateBendingBlocks(
        blocks: List<BendingPdfBlock>,
        firstPageStartY: Float,
        nextPageStartY: Float,
        maxContentBottomY: Float
    ): List<List<BendingPdfBlock>> {
        if (blocks.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<MutableList<BendingPdfBlock>>()
        var currentPage = mutableListOf<BendingPdfBlock>()
        var y = firstPageStartY

        fun startNewPage() {
            pages += currentPage
            currentPage = mutableListOf()
            y = nextPageStartY
        }

        var i = 0
        while (i < blocks.size) {
            val block = blocks[i]
            val nextBlockHeight = if (block is BendingPdfBlock.SectionHeader && i + 1 < blocks.size) {
                block.estimatedHeight + blocks[i + 1].estimatedHeight.coerceAtMost(95f)
            } else {
                block.estimatedHeight
            }
            if (currentPage.isNotEmpty() && y + nextBlockHeight > maxContentBottomY) {
                startNewPage()
                if (block is BendingPdfBlock.VerificationTableRow) {
                    val repeatedHeader = BendingPdfBlock.VerificationTableHeader("6. MÜHENDİSLİK DOĞRULAMA TABLOSU (DEVAM)")
                    currentPage += repeatedHeader
                    y += repeatedHeader.estimatedHeight
                }
            }
            currentPage += block
            y += block.estimatedHeight
            i++
        }
        if (currentPage.isNotEmpty() || pages.isEmpty()) {
            pages += currentPage
        }
        return pages
    }

    private fun drawBendingPageHeader(
        canvas: android.graphics.Canvas,
        pageWidth: Int,
        isFirstPage: Boolean,
        logoBitmap: Bitmap?,
        config: BendingEngineeringPdfConfig
    ): Float {
        val paintHeaderBg = Paint().apply { color = Color.rgb(8, 11, 16) }
        val paintAccent = Paint().apply { color = Color.rgb(255, 138, 0) }
        val paintCyan = Paint().apply { color = Color.rgb(0, 191, 255) }
        val paintTitle = Paint().apply {
            color = Color.rgb(226, 232, 240)
            textSize = if (isFirstPage) 15.5f else 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintOrange = Paint().apply {
            color = Color.rgb(255, 138, 0)
            textSize = if (isFirstPage) 9.5f else 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintMeta = Paint().apply {
            color = Color.rgb(167, 181, 200)
            textSize = 8.5f
            isAntiAlias = true
        }
        val paintMetaRight = Paint(paintMeta).apply { textAlign = Paint.Align.RIGHT }

        if (isFirstPage) {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, paintHeaderBg)
            canvas.drawRect(0f, 84f, pageWidth.toFloat(), 87f, paintAccent)
            canvas.drawRect(0f, 87f, pageWidth.toFloat(), 88.5f, paintCyan)

            val textX = if (logoBitmap != null) {
                canvas.drawBitmap(logoBitmap, null, RectF(24f, 10f, 84f, 70f), null)
                94f
            } else {
                36f
            }
            canvas.drawText("KAPLAN MEKANİK PRO", textX, 32f, paintTitle)
            canvas.drawText("EĞİLME HESAPLAMA MÜHENDİSLİK RAPORU (P4.8)", textX, 47f, paintOrange)
            canvas.drawText("Hazırlayan: ${config.preparedBy.take(28)}", textX, 63f, paintMeta)

            canvas.drawText("Rapor No: ${config.reportNumber}", pageWidth - 28f, 32f, paintMetaRight)
            canvas.drawText("Tarih: ${config.dateTimeText}", pageWidth - 28f, 47f, paintMetaRight)
            canvas.drawText("Yöntem: Euler-Bernoulli", pageWidth - 28f, 63f, paintMetaRight)
            return 104f
        } else {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 48f, paintHeaderBg)
            canvas.drawRect(0f, 48f, pageWidth.toFloat(), 50.5f, paintAccent)

            val textX = if (logoBitmap != null) {
                canvas.drawBitmap(logoBitmap, null, RectF(24f, 7f, 58f, 41f), null)
                66f
            } else {
                36f
            }
            canvas.drawText("KAPLAN MEKANİK PRO — EĞİLME HESAPLAMA RAPORU (P4.8)", textX, 23f, paintTitle)
            canvas.drawText(config.reportTitle.take(48), textX, 37f, paintOrange)
            canvas.drawText("${config.reportNumber}  |  ${config.dateTimeText}", pageWidth - 28f, 29f, paintMetaRight)
            return 68f
        }
    }

    private fun drawBendingPageFooter(
        canvas: android.graphics.Canvas,
        pageWidth: Int,
        footerTopY: Float,
        pageNum: Int,
        totalPages: Int,
        reportNumber: String
    ) {
        val paintLine = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 0.9f
        }
        val paintFooter = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 7.6f
            isAntiAlias = true
        }
        val paintPageNo = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawLine(36f, footerTopY, (pageWidth - 36).toFloat(), footerTopY, paintLine)
        canvas.drawText(
            "KAPLAN MEKANİK PRO • $reportNumber • Eğilme mukavemeti ve sehim doğrulama raporu; imalatta yetkili mühendis onayı esastır.",
            36f,
            footerTopY + 14f,
            paintFooter
        )
        canvas.drawText(
            "Sayfa $pageNum / $totalPages",
            (pageWidth - 36).toFloat(),
            footerTopY + 26f,
            paintPageNo
        )
    }

    private fun drawBendingBlock(
        canvas: android.graphics.Canvas,
        block: BendingPdfBlock,
        startX: Float,
        endX: Float,
        startY: Float
    ): Float {
        val width = endX - startX
        val paintSectionBand = Paint().apply { color = Color.rgb(255, 138, 0) }
        val paintSectionText = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintCardFill = Paint().apply { color = Color.rgb(248, 250, 252) }
        val paintCardBorder = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val paintLabel = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.2f
            isAntiAlias = true
        }
        val paintValue = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val paintDivider = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.6f
        }

        return when (block) {
            is BendingPdfBlock.SectionHeader -> {
                canvas.drawRect(startX, startY + 2f, startX + 4f, startY + 16f, paintSectionBand)
                canvas.drawText(block.title, startX + 10f, startY + 13f, paintSectionText)
                canvas.drawLine(startX, startY + 19f, endX, startY + 19f, paintDivider)
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.CoverCard -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 8f, 8f, Paint().apply { color = Color.rgb(241, 245, 249) })
                canvas.drawRoundRect(rect, 8f, 8f, Paint().apply {
                    color = Color.rgb(255, 138, 0)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                })

                canvas.drawText("1. KAPAK VE RAPOR KİMLİĞİ", startX + 12f, startY + 18f, Paint().apply {
                    color = Color.rgb(217, 119, 6)
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                })
                canvas.drawText(block.reportTitle.take(54), startX + 12f, startY + 35f, Paint().apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 13.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                })

                val badgeColor = if (block.isSuitable) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                canvas.drawRoundRect(RectF(endX - 96f, startY + 12f, endX - 10f, startY + 32f), 5f, 5f, Paint().apply { color = badgeColor })
                canvas.drawText(block.suitabilityText, endX - 53f, startY + 25.5f, Paint().apply {
                    color = Color.WHITE
                    textSize = 9f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                })

                var cy = startY + 52f
                listOf(
                    "Rapor Numarası" to block.reportNumber,
                    "Tarih ve Saat" to block.dateTimeText,
                    "Hazırlayan" to block.preparedBy,
                    "Proje / Firma" to block.projectCompany,
                    "Mil & Mesnet" to "${block.shaftTypeLabel} • ${block.materialLabel.take(30)}"
                ).forEach { (k, v) ->
                    canvas.drawText("$k:", startX + 14f, cy, paintLabel)
                    canvas.drawText(v, startX + 138f, cy, paintValue)
                    cy += 15.5f
                }
                cy += 3f
                canvas.drawLine(startX + 12f, cy, endX - 12f, cy, paintDivider)
                cy += 13f
                block.descriptionLines.forEach { line ->
                    canvas.drawText(line, startX + 14f, cy, paintLabel)
                    cy += 13f
                }
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.KeyValueTable -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, paintCardFill)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(block.accentRgb.first, block.accentRgb.second, block.accentRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.0f
                })
                var cy = startY + 16f
                if (block.title != null) {
                    canvas.drawText(block.title, startX + 12f, cy, paintSectionText)
                    cy += 16f
                }
                block.rows.forEachIndexed { idx, (k, v) ->
                    val isLastHighlight = block.highlightLastRow && idx == block.rows.lastIndex
                    val valPaint = if (isLastHighlight) {
                        Paint(paintValue).apply {
                            color = if (block.lastRowOk) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                        }
                    } else {
                        paintValue
                    }
                    canvas.drawText(k.take(36), startX + 12f, cy, paintLabel)
                    canvas.drawText(v.take(46), startX + 215f, cy, valPaint)
                    if (idx < block.rows.lastIndex) {
                        canvas.drawLine(startX + 12f, cy + 5f, endX - 12f, cy + 5f, paintDivider)
                    }
                    cy += 19f
                }
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.TechnicalDrawingBlock -> {
                drawBendingPdfVectorDrawing(
                    canvas = canvas,
                    result = block.result,
                    startX = startX,
                    endX = endX,
                    startY = startY,
                    height = block.estimatedHeight - 8f
                )
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.FormulaStepBox -> {
                val h = block.estimatedHeight - 7f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 6f, 6f, paintCardFill)
                canvas.drawRoundRect(rect, 6f, 6f, paintCardBorder)

                canvas.drawRoundRect(
                    RectF(startX + 8f, startY + 8f, startX + 26f, startY + 24f),
                    4f,
                    4f,
                    Paint().apply { color = Color.rgb(255, 138, 0) }
                )
                canvas.drawText(block.stepNumber.toString(), startX + 17f, startY + 19.5f, Paint().apply {
                    color = Color.rgb(8, 11, 16)
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                })
                canvas.drawText(block.title, startX + 34f, startY + 19.5f, paintValue)

                canvas.drawRoundRect(
                    RectF(startX + 10f, startY + 28f, endX - 10f, startY + 46f),
                    4f,
                    4f,
                    Paint().apply { color = Color.rgb(15, 23, 42) }
                )
                canvas.drawText(block.formula.take(86), startX + 16f, startY + 40f, Paint().apply {
                    color = Color.rgb(56, 189, 248)
                    textSize = 8.9f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    isAntiAlias = true
                })

                var cy = startY + 59f
                block.substitutedLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintValue)
                    cy += 13f
                }
                block.noteLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintLabel)
                    cy += 11.5f
                }
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.VerificationTableHeader -> {
                canvas.drawRect(startX, startY + 2f, startX + 4f, startY + 15f, paintSectionBand)
                canvas.drawText(block.title, startX + 10f, startY + 12.5f, paintSectionText)

                val thTop = startY + 22f
                val thBot = startY + 42f
                canvas.drawRect(startX, thTop, endX, thBot, Paint().apply { color = Color.rgb(30, 41, 59) })
                val pTh = Paint().apply {
                    color = Color.WHITE
                    textSize = 8.6f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                canvas.drawText("Kontrol Kriteri", startX + 8f, thTop + 13.5f, pTh)
                canvas.drawText("Hesaplanan Değer", startX + width * 0.36f, thTop + 13.5f, pTh)
                canvas.drawText("Sınır / Kriter", startX + width * 0.68f, thTop + 13.5f, pTh)
                canvas.drawText("Durum", endX - 8f, thTop + 13.5f, Paint(pTh).apply { textAlign = Paint.Align.RIGHT })
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.VerificationTableRow -> {
                val rowBg = if (block.index % 2 == 0) Color.rgb(248, 250, 252) else Color.WHITE
                canvas.drawRect(startX, startY, endX, startY + 22f, Paint().apply { color = rowBg })
                canvas.drawLine(startX, startY + 22f, endX, startY + 22f, paintDivider)

                val pCell = Paint().apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 8.4f
                    typeface = Typeface.create(Typeface.DEFAULT, if (block.isFinalRow) Typeface.BOLD else Typeface.NORMAL)
                    isAntiAlias = true
                }
                val pVal = Paint().apply {
                    color = if (block.isFinalRow) {
                        if (block.passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                    } else {
                        Color.rgb(15, 23, 42)
                    }
                    textSize = 8.4f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                val pStatus = Paint().apply {
                    color = if (block.passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38)
                    textSize = 8.4f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                }
                canvas.drawText(block.criterion.take(30), startX + 8f, startY + 14.5f, pCell)
                canvas.drawText(block.computed.take(28), startX + width * 0.36f, startY + 14.5f, pVal)
                canvas.drawText(block.limit.take(24), startX + width * 0.68f, startY + 14.5f, paintLabel)
                canvas.drawText(if (block.passed) "UYGUN" else "YETERSİZ", endX - 8f, startY + 14.5f, pStatus)
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.AlertBanner -> {
                val h = block.estimatedHeight - 7f
                val bgRgb = if (block.isSuitable) Triple(240, 253, 244) else Triple(254, 242, 242)
                val borderRgb = if (block.isSuitable) Triple(22, 163, 74) else Triple(220, 38, 38)
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply { color = Color.rgb(bgRgb.first, bgRgb.second, bgRgb.third) })
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(borderRgb.first, borderRgb.second, borderRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f
                })
                canvas.drawText(block.title, startX + 12f, startY + 17f, Paint().apply {
                    color = Color.rgb(borderRgb.first, borderRgb.second, borderRgb.third)
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                })
                var cy = startY + 32f
                block.bodyLines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, Paint().apply {
                        color = Color.rgb(30, 41, 59)
                        textSize = 9.1f
                        isAntiAlias = true
                    })
                    cy += 13f
                }
                startY + block.estimatedHeight
            }

            is BendingPdfBlock.BulletParagraphCard -> {
                val h = block.estimatedHeight - 8f
                val rect = RectF(startX, startY, endX, startY + h)
                canvas.drawRoundRect(rect, 7f, 7f, paintCardFill)
                canvas.drawRoundRect(rect, 7f, 7f, Paint().apply {
                    color = Color.rgb(block.accentRgb.first, block.accentRgb.second, block.accentRgb.third)
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                })
                canvas.drawText(block.title, startX + 12f, startY + 16f, paintSectionText)
                var cy = startY + 32f
                block.lines.forEach { line ->
                    canvas.drawText(line, startX + 12f, cy, paintLabel)
                    cy += 13f
                }
                startY + block.estimatedHeight
            }
        }
    }

    private fun drawBendingPdfVectorDrawing(
        canvas: android.graphics.Canvas,
        result: BendingDesignResult,
        startX: Float,
        endX: Float,
        startY: Float,
        height: Float
    ) {
        val boxW = endX - startX
        val rect = RectF(startX, startY, endX, startY + height)
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply { color = Color.rgb(7, 12, 20) })
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply {
            color = Color.rgb(56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })

        // Grid lines
        val pGrid = Paint().apply { color = Color.rgb(22, 34, 52); strokeWidth = 0.6f }
        var gx = startX + 18f
        while (gx < endX - 10f) {
            canvas.drawLine(gx, startY + 6f, gx, startY + height - 6f, pGrid)
            gx += 26f
        }

        val inp = result.input
        val totalL = result.totalLengthMm.coerceAtLeast(1.0)
        val spanLeft = startX + 42f
        val spanRight = endX - 24f
        val spanW = (spanRight - spanLeft).coerceAtLeast(40f)
        fun xPos(mm: Double): Float = spanLeft + ((mm / totalL).toFloat().coerceIn(0f, 1f)) * spanW

        val shaftCy = startY + 62f
        val sections = inp.activeSections()
        val maxD = sections.maxOfOrNull { it.diameterMm }?.coerceAtLeast(1.0) ?: 50.0

        // Centerline
        canvas.drawLine(
            spanLeft - 14f,
            shaftCy,
            spanRight + 14f,
            shaftCy,
            Paint().apply {
                color = Color.rgb(255, 138, 0)
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(8f, 4f), 0f)
            }
        )

        // Draw constant or stepped shaft segments
        var curMm = 0.0
        val pOutline = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        val pLabelWhite = Paint().apply {
            color = Color.WHITE
            textSize = 8.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val pOrange = Paint().apply {
            color = Color.rgb(255, 167, 38)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val pCyan = Paint().apply {
            color = Color.rgb(56, 189, 248)
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        sections.forEach { sec ->
            val x0 = xPos(curMm)
            val x1 = xPos(curMm + sec.lengthMm)
            val halfH = ((sec.diameterMm / maxD).toFloat().coerceIn(0.4f, 1.0f)) * 16f
            val shader = LinearGradient(
                0f, shaftCy - halfH, 0f, shaftCy + halfH,
                intArrayOf(Color.rgb(51, 65, 85), Color.rgb(226, 232, 240), Color.rgb(100, 116, 139), Color.rgb(30, 41, 59)),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(x0, shaftCy - halfH, x1, shaftCy + halfH, Paint().apply { this.shader = shader })
            canvas.drawRect(x0, shaftCy - halfH, x1, shaftCy + halfH, pOutline)
            if (x1 - x0 > 32f) {
                canvas.drawText("Ø${fmtPdfClean(sec.diameterMm)}", (x0 + x1) * 0.5f, shaftCy + 3f, Paint(pLabelWhite).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 7.6f
                })
            }
            curMm += sec.lengthMm
        }

        // Bearing A & B
        fun drawSupport(x: Float, label: String, clamped: Boolean) {
            val topY = shaftCy + 17f
            if (clamped) {
                canvas.drawRect(x - 5f, shaftCy - 22f, x + 5f, shaftCy + 22f, Paint().apply { color = Color.rgb(2, 132, 199) })
            } else {
                val tri = Path().apply {
                    moveTo(x, topY)
                    lineTo(x - 8f, topY + 13f)
                    lineTo(x + 8f, topY + 13f)
                    close()
                }
                canvas.drawPath(tri, Paint().apply { color = Color.rgb(56, 189, 248) })
            }
            canvas.drawText(label, x, topY + 24f, Paint(pCyan).apply { textAlign = Paint.Align.CENTER })
        }

        val xA = xPos(inp.bearingAPosMm)
        drawSupport(xA, "A", inp.supportType != BendingSupportType.SIMPLY_SUPPORTED)
        if (inp.supportType.requiresTwoBearings) {
            val xB = xPos(inp.bearingBPosMm)
            drawSupport(xB, "B", inp.supportType == BendingSupportType.FIXED_FIXED)
        }

        // Force arrow(s)
        val pForce = Paint().apply {
            color = Color.rgb(255, 138, 0)
            strokeWidth = 1.9f
            isAntiAlias = true
        }
        if (inp.loadType == BendingLoadType.POINT) {
            val fx = xPos(inp.loadPositionMm)
            val tipY = shaftCy - 17f
            canvas.drawLine(fx, shaftCy - 42f, fx, tipY, pForce)
            canvas.drawLine(fx, tipY, fx - 4f, tipY - 6f, pForce)
            canvas.drawLine(fx, tipY, fx + 4f, tipY - 6f, pForce)
            canvas.drawText("F=${fmtPdfClean(inp.forceN)} N", fx, shaftCy - 45f, pOrange)
        } else {
            val u0 = xPos(inp.bearingAPosMm)
            val u1 = xPos(if (inp.supportType.requiresTwoBearings) inp.bearingBPosMm else totalL)
            canvas.drawLine(u0, shaftCy - 36f, u1, shaftCy - 36f, pForce)
            val nArrows = 7
            for (k in 0..nArrows) {
                val ax = u0 + (u1 - u0) * (k.toFloat() / nArrows)
                val tipY = shaftCy - 17f
                canvas.drawLine(ax, shaftCy - 36f, ax, tipY, pForce)
                canvas.drawLine(ax, tipY, ax - 3f, tipY - 5f, pForce)
                canvas.drawLine(ax, tipY, ax + 3f, tipY - 5f, pForce)
            }
            canvas.drawText("q=${fmtPdfNum(result.loadIntensityNPerMm, 2)} N/mm (F=${fmtPdfClean(inp.forceN)} N)", (u0 + u1) * 0.5f, shaftCy - 41f, pOrange)
        }

        // Total length dimension text
        canvas.drawText(
            "L = ${fmtPdfClean(totalL)} mm  |  L_mesnet = ${fmtPdfClean(result.bearingSpanMm)} mm",
            (spanLeft + spanRight) * 0.5f,
            shaftCy + 51f,
            pLabelWhite
        )

        // Sub-chart 1: Eğilme Momenti Diyagramı M(x)
        val samples = result.curveSamples
        val momentBaseY = startY + 158f
        val momentMaxAbs = samples.maxOfOrNull { abs(it.momentNmm) }?.coerceAtLeast(1.0) ?: 1.0
        canvas.drawText("Eğilme Momenti Diyagramı M(x)  |  M_max = ${fmtPdfGrouped(result.maxMomentNmm)} N·mm", startX + 12f, startY + 128f, pCyan)
        canvas.drawLine(spanLeft, momentBaseY, spanRight, momentBaseY, Paint().apply { color = Color.rgb(71, 85, 105); strokeWidth = 0.8f })
        if (samples.size >= 2) {
            val mPath = Path().apply {
                moveTo(spanLeft, momentBaseY)
                samples.forEach { s ->
                    val px = xPos(s.xMm)
                    val py = momentBaseY - ((s.momentNmm / momentMaxAbs).toFloat() * 24f)
                    lineTo(px, py)
                }
                lineTo(spanRight, momentBaseY)
                close()
            }
            canvas.drawPath(mPath, Paint().apply { color = Color.argb(60, 255, 138, 0) })
            val mLine = Path().apply {
                samples.forEachIndexed { idx, s ->
                    val px = xPos(s.xMm)
                    val py = momentBaseY - ((s.momentNmm / momentMaxAbs).toFloat() * 24f)
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            canvas.drawPath(mLine, Paint().apply {
                color = Color.rgb(255, 167, 38)
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                isAntiAlias = true
            })
        }

        // Sub-chart 2: Sehim Eğrisi δ(x)
        val deflBaseY = startY + 216f
        val deflMaxAbs = samples.maxOfOrNull { abs(it.deflectionMm) }?.coerceAtLeast(1e-6) ?: 1.0
        val deflColor = if (result.isDeflectionSafe) Color.rgb(34, 197, 94) else Color.rgb(239, 68, 68)
        canvas.drawText(
            "Sehim Eğrisi δ(x)  |  δ_maks = ${fmtPdfNum(result.maxDeflectionMm, 4)} mm (Sınır ${fmtPdfNum(result.allowableDeflectionMm, 3)} mm)",
            startX + 12f,
            startY + 202f,
            Paint(pCyan).apply { color = deflColor }
        )
        canvas.drawLine(
            spanLeft,
            deflBaseY,
            spanRight,
            deflBaseY,
            Paint().apply {
                color = Color.rgb(100, 116, 139)
                strokeWidth = 0.8f
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
            }
        )
        if (samples.size >= 2) {
            val dLine = Path().apply {
                samples.forEachIndexed { idx, s ->
                    val px = xPos(s.xMm)
                    val py = deflBaseY + ((s.deflectionMm / deflMaxAbs).toFloat() * 32f)
                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            canvas.drawPath(dLine, Paint().apply {
                color = deflColor
                style = Paint.Style.STROKE
                strokeWidth = 2.0f
                isAntiAlias = true
            })
        }
    }

    private fun createBendingFallbackPdfWithPdfBox(
        context: Context,
        targetFile: File,
        pages: List<List<BendingPdfBlock>>,
        pageSectionTitles: List<List<String>>,
        config: BendingEngineeringPdfConfig
    ): GeneratedEngineeringPdf? {
        return try {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
            val pageW = 595f
            val pageH = 842f
            val totalPages = pages.size.coerceAtLeast(1)
            PDDocument().use { doc ->
                pages.forEachIndexed { pageIdx, pageBlocks ->
                    val page = PDPage(PDRectangle.A4)
                    doc.addPage(page)
                    val pageNum = pageIdx + 1
                    val isFirst = pageNum == 1
                    val headerH = if (isFirst) 84f else 48f

                    PDPageContentStream(doc, page).use { cs ->
                        fun py(topY: Float): Float = pageH - topY

                        cs.setNonStrokingColor(8, 11, 16)
                        cs.addRect(0f, pageH - headerH, pageW, headerH)
                        cs.fill()
                        cs.setNonStrokingColor(255, 138, 0)
                        cs.addRect(0f, pageH - headerH - 3f, pageW, 3f)
                        cs.fill()

                        fun drawTxt(x: Float, topY: Float, size: Float, bold: Boolean, text: String, r: Int, g: Int, b: Int) {
                            cs.beginText()
                            cs.setFont(if (bold) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA, size)
                            cs.setNonStrokingColor(r, g, b)
                            cs.newLineAtOffset(x, py(topY))
                            cs.showText(toPdfAscii(text).take(102))
                            cs.endText()
                        }

                        if (isFirst) {
                            drawTxt(36f, 30f, 14f, true, "KAPLAN MEKANIK PRO", 226, 232, 240)
                            drawTxt(36f, 46f, 9.5f, true, "EGILME HESAPLAMA MUHENDISLIK RAPORU (P4.8)", 255, 138, 0)
                            drawTxt(36f, 62f, 8.5f, false, "Hazirlayan: ${config.preparedBy}", 167, 181, 200)
                            drawTxt(400f, 30f, 8.5f, false, "Rapor No: ${config.reportNumber}", 167, 181, 200)
                            drawTxt(400f, 46f, 8.5f, false, "Tarih: ${config.dateTimeText}", 167, 181, 200)
                        } else {
                            drawTxt(36f, 22f, 11f, true, "KAPLAN MEKANIK PRO - EGILME RAPORU (P4.8)", 226, 232, 240)
                            drawTxt(36f, 36f, 8.5f, true, config.reportTitle, 255, 138, 0)
                            drawTxt(400f, 28f, 8.5f, false, config.reportNumber, 167, 181, 200)
                        }

                        var cursorY = if (isFirst) 104f else 68f
                        val startX = 36f
                        val endX = pageW - 36f
                        val width = endX - startX

                        pageBlocks.forEach { block ->
                            when (block) {
                                is BendingPdfBlock.SectionHeader -> {
                                    cs.setNonStrokingColor(255, 138, 0)
                                    cs.addRect(startX, py(cursorY + 15f), 4f, 13f)
                                    cs.fill()
                                    drawTxt(startX + 10f, cursorY + 13f, 10.5f, true, block.title, 15, 23, 42)
                                }

                                is BendingPdfBlock.CoverCard -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(241, 245, 249)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 18f, 9f, true, "1. KAPAK VE RAPOR KIMLIGI", 217, 119, 6)
                                    drawTxt(startX + 12f, cursorY + 34f, 12.5f, true, block.reportTitle, 15, 23, 42)
                                    drawTxt(endX - 75f, cursorY + 24f, 9f, true, block.suitabilityText, if (block.isSuitable) 22 else 220, if (block.isSuitable) 163 else 38, if (block.isSuitable) 74 else 38)
                                    var cy = cursorY + 52f
                                    listOf(
                                        "Rapor No: ${block.reportNumber}",
                                        "Tarih / Saat: ${block.dateTimeText}",
                                        "Hazirlayan: ${block.preparedBy}",
                                        "Proje / Firma: ${block.projectCompany}",
                                        "Mil: ${block.shaftTypeLabel} | ${block.materialLabel}"
                                    ).forEach { line ->
                                        drawTxt(startX + 14f, cy, 9f, false, line, 15, 23, 42)
                                        cy += 15.5f
                                    }
                                    cy += 12f
                                    block.descriptionLines.forEach { line ->
                                        drawTxt(startX + 14f, cy, 8.8f, false, line, 71, 85, 105)
                                        cy += 13f
                                    }
                                }

                                is BendingPdfBlock.KeyValueTable -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    var cy = cursorY + 16f
                                    if (block.title != null) {
                                        drawTxt(startX + 12f, cy, 10f, true, block.title, 15, 23, 42)
                                        cy += 16f
                                    }
                                    block.rows.forEach { (k, v) ->
                                        drawTxt(startX + 12f, cy, 8.8f, false, k, 71, 85, 105)
                                        drawTxt(startX + 215f, cy, 8.8f, true, v, 15, 23, 42)
                                        cy += 19f
                                    }
                                }

                                is BendingPdfBlock.TechnicalDrawingBlock -> {
                                    val boxH = block.estimatedHeight - 8f
                                    val r = block.result
                                    val inp = r.input
                                    val totalL = r.totalLengthMm.coerceAtLeast(1.0)
                                    cs.setNonStrokingColor(7, 12, 20)
                                    cs.addRect(startX, py(cursorY + boxH), width, boxH)
                                    cs.fill()

                                    val sLeft = startX + 42f
                                    val sRight = endX - 24f
                                    val sW = (sRight - sLeft).coerceAtLeast(40f)
                                    fun px(mm: Double): Float = sLeft + ((mm / totalL).toFloat().coerceIn(0f, 1f)) * sW
                                    val shaftCy = cursorY + 62f

                                    // Shaft segments
                                    var cur = 0.0
                                    val maxD = inp.activeSections().maxOfOrNull { it.diameterMm }?.coerceAtLeast(1.0) ?: 50.0
                                    cs.setStrokingColor(226, 232, 240)
                                    cs.setLineWidth(1.1f)
                                    inp.activeSections().forEach { sec ->
                                        val x0 = px(cur)
                                        val x1 = px(cur + sec.lengthMm)
                                        val halfH = ((sec.diameterMm / maxD).toFloat().coerceIn(0.4f, 1.0f)) * 15f
                                        cs.addRect(x0, py(shaftCy + halfH), x1 - x0, halfH * 2f)
                                        cs.stroke()
                                        cur += sec.lengthMm
                                    }

                                    // Supports A & B
                                    val xA = px(inp.bearingAPosMm)
                                    cs.setStrokingColor(56, 189, 248)
                                    cs.moveTo(xA - 6f, py(shaftCy + 28f))
                                    cs.lineTo(xA, py(shaftCy + 16f))
                                    cs.lineTo(xA + 6f, py(shaftCy + 28f))
                                    cs.stroke()
                                    if (inp.supportType.requiresTwoBearings) {
                                        val xB = px(inp.bearingBPosMm)
                                        cs.moveTo(xB - 6f, py(shaftCy + 28f))
                                        cs.lineTo(xB, py(shaftCy + 16f))
                                        cs.lineTo(xB + 6f, py(shaftCy + 28f))
                                        cs.stroke()
                                    }

                                    // Load arrow(s)
                                    cs.setStrokingColor(255, 138, 0)
                                    if (inp.loadType == BendingLoadType.POINT) {
                                        val fx = px(inp.loadPositionMm)
                                        cs.moveTo(fx, py(shaftCy - 40f))
                                        cs.lineTo(fx, py(shaftCy - 17f))
                                        cs.stroke()
                                    } else {
                                        val u0 = px(inp.bearingAPosMm)
                                        val u1 = px(if (inp.supportType.requiresTwoBearings) inp.bearingBPosMm else totalL)
                                        cs.moveTo(u0, py(shaftCy - 34f))
                                        cs.lineTo(u1, py(shaftCy - 34f))
                                        cs.stroke()
                                    }

                                    // Moment M(x) curve
                                    val mBase = cursorY + 158f
                                    val mMax = r.curveSamples.maxOfOrNull { abs(it.momentNmm) }?.coerceAtLeast(1.0) ?: 1.0
                                    if (r.curveSamples.size >= 2) {
                                        cs.setStrokingColor(255, 167, 38)
                                        r.curveSamples.forEachIndexed { idx, s ->
                                            val cxp = px(s.xMm)
                                            val cyp = mBase - ((s.momentNmm / mMax).toFloat() * 24f)
                                            if (idx == 0) cs.moveTo(cxp, py(cyp)) else cs.lineTo(cxp, py(cyp))
                                        }
                                        cs.stroke()
                                    }

                                    // Deflection curve
                                    val dBase = cursorY + 216f
                                    val dMax = r.curveSamples.maxOfOrNull { abs(it.deflectionMm) }?.coerceAtLeast(1e-6) ?: 1.0
                                    if (r.curveSamples.size >= 2) {
                                        cs.setStrokingColor(if (r.isDeflectionSafe) 34 else 239, if (r.isDeflectionSafe) 197 else 68, if (r.isDeflectionSafe) 94 else 68)
                                        r.curveSamples.forEachIndexed { idx, s ->
                                            val cxp = px(s.xMm)
                                            val cyp = dBase + ((s.deflectionMm / dMax).toFloat() * 30f)
                                            if (idx == 0) cs.moveTo(cxp, py(cyp)) else cs.lineTo(cxp, py(cyp))
                                        }
                                        cs.stroke()
                                    }

                                    drawTxt(startX + 12f, cursorY + 18f, 8.6f, true, "F=${fmtPdfClean(inp.forceN)} N | ${inp.supportType.shortLabelTr} | ${inp.loadType.shortLabelTr}", 255, 167, 38)
                                    drawTxt(startX + 12f, cursorY + 106f, 8.4f, true, "L=${fmtPdfClean(totalL)} mm | L_m=${fmtPdfClean(r.bearingSpanMm)} mm | M_max=${fmtPdfGrouped(r.maxMomentNmm)} N.mm", 226, 232, 240)
                                    drawTxt(startX + 12f, cursorY + 196f, 8.4f, true, "Sehim Egrisi: d_maks=${fmtPdfNum(r.maxDeflectionMm, 4)} mm (Sinir L/500=${fmtPdfNum(r.allowableDeflectionMm, 3)} mm)", 56, 189, 248)
                                }

                                is BendingPdfBlock.FormulaStepBox -> {
                                    val h = block.estimatedHeight - 7f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 18f, 9.2f, true, "${block.stepNumber}. ${block.title}", 15, 23, 42)
                                    drawTxt(startX + 14f, cursorY + 38f, 8.8f, true, block.formula, 2, 132, 199)
                                    var cy = cursorY + 56f
                                    block.substitutedLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.6f, true, line, 15, 23, 42)
                                        cy += 13f
                                    }
                                    block.noteLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.2f, false, line, 71, 85, 105)
                                        cy += 11.5f
                                    }
                                }

                                is BendingPdfBlock.VerificationTableHeader -> {
                                    drawTxt(startX + 10f, cursorY + 12f, 10.5f, true, block.title, 15, 23, 42)
                                    cs.setNonStrokingColor(30, 41, 59)
                                    cs.addRect(startX, py(cursorY + 42f), width, 20f)
                                    cs.fill()
                                    drawTxt(startX + 8f, cursorY + 35f, 8.5f, true, "Kontrol Kriteri", 255, 255, 255)
                                    drawTxt(startX + width * 0.36f, cursorY + 35f, 8.5f, true, "Hesaplanan", 255, 255, 255)
                                    drawTxt(startX + width * 0.68f, cursorY + 35f, 8.5f, true, "Sinir / Kriter", 255, 255, 255)
                                    drawTxt(endX - 48f, cursorY + 35f, 8.5f, true, "Durum", 255, 255, 255)
                                }

                                is BendingPdfBlock.VerificationTableRow -> {
                                    drawTxt(startX + 8f, cursorY + 14f, 8.4f, block.isFinalRow, block.criterion, 30, 41, 59)
                                    drawTxt(startX + width * 0.36f, cursorY + 14f, 8.4f, true, block.computed, 15, 23, 42)
                                    drawTxt(startX + width * 0.68f, cursorY + 14f, 8.2f, false, block.limit, 71, 85, 105)
                                    drawTxt(endX - 48f, cursorY + 14f, 8.4f, true, if (block.passed) "UYGUN" else "YETERSIZ", if (block.passed) 22 else 220, if (block.passed) 163 else 38, if (block.passed) 74 else 38)
                                }

                                is BendingPdfBlock.AlertBanner -> {
                                    val h = block.estimatedHeight - 7f
                                    cs.setNonStrokingColor(if (block.isSuitable) 240 else 254, if (block.isSuitable) 253 else 242, if (block.isSuitable) 244 else 242)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 17f, 9.8f, true, block.title, if (block.isSuitable) 22 else 220, if (block.isSuitable) 163 else 38, if (block.isSuitable) 74 else 38)
                                    var cy = cursorY + 32f
                                    block.bodyLines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.8f, false, line, 30, 41, 59)
                                        cy += 13f
                                    }
                                }

                                is BendingPdfBlock.BulletParagraphCard -> {
                                    val h = block.estimatedHeight - 8f
                                    cs.setNonStrokingColor(248, 250, 252)
                                    cs.addRect(startX, py(cursorY + h), width, h)
                                    cs.fill()
                                    drawTxt(startX + 12f, cursorY + 16f, 9.8f, true, block.title, 15, 23, 42)
                                    var cy = cursorY + 32f
                                    block.lines.forEach { line ->
                                        drawTxt(startX + 12f, cy, 8.5f, false, line, 71, 85, 105)
                                        cy += 13f
                                    }
                                }
                            }
                            cursorY += block.estimatedHeight
                        }

                        drawTxt(startX, 804f, 7.6f, false, "KAPLAN MEKANIK PRO - ${config.reportNumber} - Egilme dogrulama raporu.", 100, 116, 139)
                        drawTxt(endX - 75f, 814f, 8.8f, true, "Sayfa $pageNum / $totalPages", 15, 23, 42)
                    }
                }
                doc.save(targetFile)
            }
            GeneratedEngineeringPdf(
                file = targetFile,
                pageCount = totalPages,
                sizeBytes = targetFile.length(),
                pageSectionTitles = pageSectionTitles
            )
        } catch (err: Throwable) {
            err.printStackTrace()
            null
        }
    }
}
