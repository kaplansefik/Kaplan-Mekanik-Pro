package com.example.domain.docanalysis

import android.graphics.Bitmap
import com.example.data.db.BearingCatalogEntity
import com.example.data.db.SealCatalogEntity
import com.example.data.model.EngineeringMaterial
import com.example.domain.calculations.BearingDimensionMatchItem
import com.example.domain.calculations.SealDimensionMatchItem

enum class DocFileFormat(val label: String, val extension: String) {
    PDF("PDF Belgesi", "pdf"),
    PNG("PNG Görsel", "png"),
    JPG("JPG/JPEG Görsel", "jpg")
}

enum class TechDocType(val label: String) {
    TECHNICAL_DRAWING("Teknik Resim / İmalat Çizimi"),
    MANUFACTURER_CATALOG("Üretici Kataloğu / Datasheet"),
    ELECTRICAL_SCHEMATIC("Elektrik Şeması / Tek Hat"),
    HYDRAULIC_CIRCUIT("Hidrolik Devre Şeması"),
    PNEUMATIC_CIRCUIT("Pnömatik Devre Şeması"),
    PLC_WIRING_DIAGRAM("PLC Bağlantı ve I/O Şeması"),
    STRUCTURAL_STEEL_DRAWING("İnşaat / Çelik Konstrüksiyon Çizimi"),
    MIXED_ENGINEERING_DOC("Karma Mühendislik Belgesi")
}

enum class MaterialVerificationStatus(val label: String) {
    VERIFIED_IN_LIBRARY("Malzeme Kütüphanesinde Doğrulandı"),
    NOT_FOUND_IN_LIBRARY("Kütüphanede Birebir Eşleşme Yok (Tahmini Değer Üretilmedi)")
}

enum class DimensionKind(val label: String) {
    DIAMETER("Çap / Mil (Ø)"),
    BORE("Delik Çapı"),
    KEYWAY_SLOT("Kama / Kanal"),
    LENGTH("Uzunluk / Boy (L)"),
    WIDTH("Genişlik (b/B)"),
    THICKNESS("Kalınlık (t)"),
    THREAD("Diş / Vida"),
    RADIUS_CHAMFER("Radyüs / Pah"),
    OTHER("Genel Ölçü")
}

data class TechDocPageArtifact(
    val pageNumber: Int,
    val embeddedPdfText: String,
    val ocrRawText: String,
    val ocrEngineNote: String,
    val bitmap: Bitmap?,
    val imageWidthPx: Int,
    val imageHeightPx: Int,
    val isLowResolution: Boolean,
    val lowResolutionWarning: String? = null
) {
    fun combinedRawTextEvidence(): String = buildString {
        if (embeddedPdfText.isNotBlank()) {
            appendLine("[PDF Gömülü Metin - Sayfa $pageNumber]")
            appendLine(embeddedPdfText.trim())
        }
        if (ocrRawText.isNotBlank()) {
            appendLine("[OCR Ham Metin - Sayfa $pageNumber]")
            appendLine(ocrRawText.trim())
        }
    }.trim()
}

data class LoadedTechDocument(
    val fileName: String,
    val mimeType: String,
    val format: DocFileFormat,
    val fileSizeBytes: Long,
    val totalPageCount: Int,
    val analyzedStartPage: Int,
    val analyzedEndPage: Int,
    val isPageTruncated: Boolean,
    val pages: List<TechDocPageArtifact>,
    val cacheFilePath: String? = null
) {
    fun hasAnyReadableTextOrBitmap(): Boolean {
        return pages.any {
            it.embeddedPdfText.isNotBlank() || it.ocrRawText.isNotBlank() || it.bitmap != null
        }
    }

    fun hasLowResolutionPages(): Boolean = pages.any { it.isLowResolution }
}

data class DocExtractedDimension(
    val label: String,
    val rawValueText: String,
    val nominalMm: Double? = null,
    val toleranceText: String = "",
    val kind: DimensionKind = DimensionKind.OTHER,
    val pageNumber: Int = 1,
    val drawingZone: String = "Ana Görünüş"
)

data class DocGdtEntry(
    val characteristic: String,
    val symbol: String,
    val toleranceValueText: String,
    val datumReferences: String,
    val meaningExplanation: String,
    val standardReference: String,
    val isUncertainFromImage: Boolean = false,
    val pageNumber: Int = 1,
    val drawingZone: String = "Teknik Çizim Çerçevesi"
)

data class DocSurfaceRoughnessEntry(
    val symbolOrRa: String,
    val locationNote: String,
    val standardReference: String = "ISO 1302 / ISO 21920",
    val pageNumber: Int = 1,
    val drawingZone: String = "Yüzey İşareti"
)

data class DocWeldSymbolEntry(
    val weldType: String,
    val sizeOrLength: String,
    val standardReference: String = "ISO 2553 / EN 22553",
    val pageNumber: Int = 1,
    val drawingZone: String = "Kaynak Sembolü"
)

data class DocCatalogTableRow(
    val partCategory: String, // Rulman, Keçe, Dişli, Kasnak, Kayış, Mil/Kama
    val productCode: String,
    val manufacturer: String,
    val innerDiameterMm: Double? = null,
    val outerDiameterMm: Double? = null,
    val widthMm: Double? = null,
    val dimensionsSummary: String,
    val materialInfo: String,
    val loadCapacityOrRating: String,
    val speedLimit: String,
    val operatingTemp: String,
    val pressureLimit: String,
    val mountingNotes: String,
    val pageNumber: Int = 1,
    val drawingZone: String = "Katalog Tablosu"
)

data class DocMaterialIdentification(
    val detectedName: String,
    val heatTreatmentAndHardness: String,
    val pageNumber: Int,
    val drawingZone: String,
    val matchedLibraryMaterial: EngineeringMaterial?,
    val verificationStatus: MaterialVerificationStatus
)

data class DocModuleTransferProposal(
    val id: String,
    val targetRoute: String,
    val targetModuleName: String,
    val reason: String,
    val sourcePageNumber: Int,
    val drawingZone: String,
    val extractedParameters: List<Pair<String, String>>,
    val prefillBearingD: Double? = null,
    val prefillBearingOuterD: Double? = null,
    val prefillBearingWidth: Double? = null,
    val prefillBearingCode: String? = null,
    val prefillSealD: Double? = null,
    val prefillSealOuterD: Double? = null,
    val prefillSealWidth: Double? = null,
    val prefillSealCode: String? = null,
    val prefillShaftDiameterMm: Double? = null,
    val prefillKeywayLengthMm: Double? = null,
    val prefillGearOuterD: Double? = null,
    val prefillPulleyD: Double? = null
)

data class TechDocumentAnalysisResult(
    val partNameOrTitle: String,
    val drawingNumber: String,
    val docType: TechDocType,
    val detectedPartCategoryHint: String,
    val materialRawText: String,
    val heatTreatmentAndHardness: String,
    val threadSpecs: List<String>,
    val dimensions: List<DocExtractedDimension>,
    val gdtAndTolerances: List<DocGdtEntry>,
    val surfaceRoughness: List<DocSurfaceRoughnessEntry>,
    val weldSymbols: List<DocWeldSymbolEntry>,
    val catalogEntries: List<DocCatalogTableRow>,
    val uncertainOrUnreadableFields: List<String>,
    val aiTechnicalSummary: String,
    val materialVerification: DocMaterialIdentification?,
    val moduleProposals: List<DocModuleTransferProposal>,
    val disclaimerNote: String =
        "Belge analizi OCR + çok modlu yapay zekâ destekli ön incelemedir; tek başına doğrulanmış nihai mühendislik mukavemet hesabı yerine geçmez."
)

data class TechDocCatalogCrossMatch(
    val matchedBearingCodes: List<BearingCatalogEntity> = emptyList(),
    val matchedBearingDimensions: List<BearingDimensionMatchItem> = emptyList(),
    val matchedSealCodes: List<SealCatalogEntity> = emptyList(),
    val matchedSealDimensions: List<SealDimensionMatchItem> = emptyList()
) {
    fun hasAnyMatch(): Boolean {
        return matchedBearingCodes.isNotEmpty() ||
            matchedBearingDimensions.isNotEmpty() ||
            matchedSealCodes.isNotEmpty() ||
            matchedSealDimensions.isNotEmpty()
    }
}

sealed interface TechDocumentUiState {
    data object Idle : TechDocumentUiState
    data class PreparingDocument(val fileName: String) : TechDocumentUiState
    data class Analyzing(val fileName: String, val pageCount: Int) : TechDocumentUiState
    data class Success(
        val document: LoadedTechDocument,
        val analysis: TechDocumentAnalysisResult,
        val catalogMatches: TechDocCatalogCrossMatch
    ) : TechDocumentUiState
    data class Error(
        val message: String,
        val isNetworkError: Boolean = false,
        val isUnsupportedFormat: Boolean = false,
        val canRetry: Boolean = true
    ) : TechDocumentUiState
}

object TechDocumentLimits {
    const val MAX_FILE_SIZE_BYTES = 20L * 1024L * 1024L // 20 MB güvenlik ve bellek sınırı
    const val MAX_ANALYZED_PDF_PAGES = 8               // Çok sayfalı PDF güvenli sayfa penceresi
    const val MIN_CLEAR_IMAGE_SIDE_PX = 420            // Düşük çözünürlük eşiği

    private val unsupportedCadExtensions = setOf(
        "dwg", "dxf", "step", "stp", "iges", "igs",
        "sldprt", "sldasm", "slddrw", "ipt", "iam", "idw",
        "catpart", "catproduct", "jt", "3dm", "stl", "obj"
    )

    private val supportedExtensions = setOf("pdf", "png", "jpg", "jpeg")

    sealed interface ValidationOutcome {
        data class Supported(val format: DocFileFormat) : ValidationOutcome
        data class UnsupportedCad(val extension: String, val message: String) : ValidationOutcome
        data class InvalidFile(val message: String) : ValidationOutcome
    }

    fun validateFileMeta(
        fileName: String,
        mimeType: String?,
        sizeBytes: Long
    ): ValidationOutcome {
        if (sizeBytes > MAX_FILE_SIZE_BYTES) {
            val sizeMb = String.format("%.1f", sizeBytes / (1024.0 * 1024.0))
            return ValidationOutcome.InvalidFile(
                "Dosya boyutu ($sizeMb MB) güvenlik sınırını (20 MB) aşıyor. Lütfen daha küçük veya sıkıştırılmış bir PDF/görsel seçin."
            )
        }
        val ext = fileName.substringAfterLast('.', "").trim().lowercase()
        val mimeLower = mimeType?.trim()?.lowercase().orEmpty()

        if (ext in unsupportedCadExtensions || mimeLower.contains("dwg") || mimeLower.contains("dxf") || mimeLower.contains("acad")) {
            val extLabel = ext.uppercase().ifBlank { "CAD" }
            return ValidationOutcome.UnsupportedCad(
                extension = extLabel,
                message = "$extLabel formatı doğrudan analiz edilemez. Doğrudan CAD çekirdeği bulunmadığından lütfen teknik çiziminizi CAD programınızdan PDF veya yüksek çözünürlüklü PNG/JPG olarak dışa aktarıp yükleyin."
            )
        }

        return when {
            ext == "pdf" || mimeLower == "application/pdf" -> ValidationOutcome.Supported(DocFileFormat.PDF)
            ext == "png" || mimeLower == "image/png" -> ValidationOutcome.Supported(DocFileFormat.PNG)
            ext == "jpg" || ext == "jpeg" || mimeLower == "image/jpeg" || mimeLower == "image/jpg" ->
                ValidationOutcome.Supported(DocFileFormat.JPG)
            ext !in supportedExtensions -> ValidationOutcome.InvalidFile(
                "Desteklenmeyen dosya türü${if (ext.isNotBlank()) " (.$ext)" else ""}. Yalnızca PDF, PNG, JPG ve JPEG dosyaları desteklenir."
            )
            else -> ValidationOutcome.InvalidFile("Dosya biçimi doğrulanamadı.")
        }
    }
}
