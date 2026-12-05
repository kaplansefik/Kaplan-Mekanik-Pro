package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.docanalysis.DocModuleTransferProposal
import com.example.domain.docanalysis.DocumentLoadOutcome
import com.example.domain.docanalysis.DocumentOcrService
import com.example.domain.docanalysis.FirebaseTechDocumentVisionGateway
import com.example.domain.docanalysis.LoadedTechDocument
import com.example.domain.docanalysis.MaterialVerificationStatus
import com.example.domain.docanalysis.MlKitDocumentOcrService
import com.example.domain.docanalysis.TechDocException
import com.example.domain.docanalysis.TechDocumentProcessor
import com.example.domain.docanalysis.TechDocumentUiState
import com.example.domain.docanalysis.TechDocumentVisionGateway
import com.example.domain.docanalysis.TechMaterialAndToleranceVerifier
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.recognition.AndroidNetworkConnectivityChecker
import com.example.domain.recognition.NetworkConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TechDocumentScreenState(
    val loadedDocument: LoadedTechDocument? = null,
    val startPageInput: String = "1",
    val isPreparingDocument: Boolean = false,
    val uiState: TechDocumentUiState = TechDocumentUiState.Idle,
    val pendingApprovalProposal: DocModuleTransferProposal? = null,
    val approvedTransfersLog: List<String> = emptyList()
)

class TechDocumentViewModel(
    private val gateway: TechDocumentVisionGateway,
    private val connectivityChecker: NetworkConnectivityChecker,
    private val ocrService: DocumentOcrService = MlKitDocumentOcrService(),
    private val bearingRepository: BearingCatalogRepository? = null,
    private val sealRepository: SealCatalogRepository? = null
) : ViewModel() {

    var canUseCloudAi: (() -> String?)? = null
    var onAiTelemetryEvent: ((feature: String, status: String, latencyMs: Long, summary: String, errorMessage: String?) -> Unit)? = null

    private val _uiState = MutableStateFlow(TechDocumentScreenState())
    val uiState: StateFlow<TechDocumentScreenState> = _uiState.asStateFlow()

    fun updateStartPageInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(startPageInput = digitsOnly) }
    }

    fun loadDocumentFromUri(context: Context, uri: Uri) {
        val requestedStart = _uiState.value.startPageInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val previousDoc = _uiState.value.loadedDocument

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPreparingDocument = true,
                    uiState = TechDocumentUiState.PreparingDocument("Belge okunuyor...")
                )
            }

            when (val outcome = TechDocumentProcessor.loadDocumentFromUri(context, uri, requestedStart, ocrService)) {
                is DocumentLoadOutcome.Success -> {
                    if (previousDoc != null && previousDoc.cacheFilePath != outcome.document.cacheFilePath) {
                        TechDocumentProcessor.deleteDocumentCache(previousDoc)
                    }
                    _uiState.update {
                        it.copy(
                            loadedDocument = outcome.document,
                            isPreparingDocument = false,
                            uiState = TechDocumentUiState.Idle,
                            pendingApprovalProposal = null
                        )
                    }
                }
                is DocumentLoadOutcome.Rejected -> {
                    _uiState.update {
                        it.copy(
                            isPreparingDocument = false,
                            uiState = TechDocumentUiState.Error(
                                message = outcome.message,
                                isNetworkError = false,
                                isUnsupportedFormat = outcome.isUnsupportedFormat,
                                canRetry = false
                            )
                        )
                    }
                }
            }
        }
    }

    fun setLoadedDocument(document: LoadedTechDocument) {
        val oldDoc = _uiState.value.loadedDocument
        if (oldDoc != null && oldDoc.cacheFilePath != document.cacheFilePath) {
            TechDocumentProcessor.deleteDocumentCache(oldDoc)
        }
        _uiState.update {
            it.copy(
                loadedDocument = document,
                isPreparingDocument = false,
                uiState = TechDocumentUiState.Idle,
                pendingApprovalProposal = null
            )
        }
    }

    fun loadPdfFileDirectly(
        context: Context,
        file: File,
        fileName: String = file.name,
        startPage: Int = 1
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isPreparingDocument = true,
                    uiState = TechDocumentUiState.PreparingDocument(fileName)
                )
            }
            when (val outcome = TechDocumentProcessor.loadPdfFile(context, file, fileName, startPage = startPage, ocrService = ocrService)) {
                is DocumentLoadOutcome.Success -> setLoadedDocument(outcome.document)
                is DocumentLoadOutcome.Rejected -> _uiState.update {
                    it.copy(
                        isPreparingDocument = false,
                        uiState = TechDocumentUiState.Error(
                            message = outcome.message,
                            isNetworkError = false,
                            isUnsupportedFormat = outcome.isUnsupportedFormat,
                            canRetry = false
                        )
                    )
                }
            }
        }
    }

    fun analyzeCurrentDocument() {
        val doc = _uiState.value.loadedDocument ?: run {
            _uiState.update {
                it.copy(
                    uiState = TechDocumentUiState.Error(
                        message = "Analiz için önce PDF veya teknik çizim görseli (PNG/JPG/JPEG) yükleyin.",
                        canRetry = false
                    )
                )
            }
            return
        }

        if (!connectivityChecker.isConnected()) {
            _uiState.update {
                it.copy(
                    uiState = TechDocumentUiState.Error(
                        message = "İnternet bağlantısı bulunamadı. Belge ve GD&T analizi için ağ bağlantınızı kontrol edip Tekrar Dene butonuna basın.",
                        isNetworkError = true,
                        canRetry = true
                    )
                )
            }
            return
        }

        val blockReason = canUseCloudAi?.invoke()
        if (!blockReason.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    uiState = TechDocumentUiState.Error(
                        message = blockReason,
                        isNetworkError = false,
                        canRetry = false
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    uiState = TechDocumentUiState.Analyzing(
                        fileName = doc.fileName,
                        pageCount = doc.pages.size
                    )
                )
            }

            val featureKey = if (doc.format.name.contains("PDF", ignoreCase = true)) {
                "pdf_analysis"
            } else {
                "drawing_analysis"
            }
            val startMs = System.currentTimeMillis()
            val aiResult = gateway.analyzeDocument(doc)
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)

            aiResult.onSuccess { analysis ->
                onAiTelemetryEvent?.invoke(
                    featureKey,
                    "success",
                    latencyMs,
                    "Belge analizi: ${doc.fileName} (${doc.pages.size} sayfa)",
                    null
                )
                val catalogMatches = TechMaterialAndToleranceVerifier.crossMatchCatalogs(
                    analysis = analysis,
                    bearingRepository = bearingRepository,
                    sealRepository = sealRepository
                )
                _uiState.update {
                    it.copy(
                        uiState = TechDocumentUiState.Success(
                            document = doc,
                            analysis = analysis,
                            catalogMatches = catalogMatches
                        )
                    )
                }
            }.onFailure { err ->
                val isNet = (err as? TechDocException)?.isNetworkError == true
                val errMsg = err.localizedMessage ?: "Belge analizi sırasında API hatası oluştu."
                onAiTelemetryEvent?.invoke(
                    featureKey,
                    "error",
                    latencyMs,
                    "Belge analizi hatası: ${doc.fileName}",
                    errMsg
                )
                _uiState.update {
                    it.copy(
                        uiState = TechDocumentUiState.Error(
                            message = errMsg,
                            isNetworkError = isNet,
                            canRetry = true
                        )
                    )
                }
            }
        }
    }

    /**
     * Never silently transfers document parameters to engineering modules.
     * Always stores pendingApprovalProposal so the UI shows explicit confirmation dialog first.
     */
    fun requestModuleTransfer(proposal: DocModuleTransferProposal) {
        _uiState.update { it.copy(pendingApprovalProposal = proposal) }
    }

    fun dismissModuleTransfer() {
        _uiState.update { it.copy(pendingApprovalProposal = null) }
    }

    fun confirmModuleTransfer(onApproved: (DocModuleTransferProposal) -> Unit) {
        val proposal = _uiState.value.pendingApprovalProposal ?: return
        _uiState.update {
            it.copy(
                pendingApprovalProposal = null,
                approvedTransfersLog = it.approvedTransfersLog + "${proposal.targetModuleName} (${proposal.sourcePageNumber}. sayfa)"
            )
        }
        onApproved(proposal)
    }

    fun exportAnalysisToPdf(context: Context): File? {
        val success = _uiState.value.uiState as? TechDocumentUiState.Success ?: return null
        val doc = success.document
        val analysis = success.analysis
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date())

        val inputsList = buildList {
            add("Kaynak Dosya Adı" to doc.fileName)
            add("Belge Formatı" to doc.format.label)
            add("Analiz Tarihi" to dateStr)
            add("Sayfa Referansları" to "Sayfa ${doc.analyzedStartPage}–${doc.analyzedEndPage} / Toplam ${doc.totalPageCount}")
            add("Resim / Doküman No" to analysis.drawingNumber)
        }

        val formulasList = listOf(
            "KAPLAN AI Teknik Analiz Altyapısı (PDF Metin + ML Kit OCR + Multimodal Çizim İncelemesi)",
            "Referans Standartlar: ISO 286-1/2 (Geçmeler), ISO 1101:2017 (GD&T), ISO 1302 (Yüzey)"
        )

        val stepsList = buildList {
            add("Teknik Özet: ${analysis.aiTechnicalSummary}")
            if (analysis.dimensions.isNotEmpty()) {
                analysis.dimensions.take(10).forEach { dim ->
                    val tolPart = if (dim.toleranceText.isNotBlank()) " [${dim.toleranceText}]" else ""
                    add("Ölçü (S.${dim.pageNumber}, ${dim.drawingZone}): ${dim.label} = ${dim.rawValueText}$tolPart")
                }
            }
            if (analysis.gdtAndTolerances.isNotEmpty()) {
                analysis.gdtAndTolerances.take(8).forEach { g ->
                    val warn = if (g.isUncertainFromImage) " [BELİRSİZ]" else ""
                    add("Tolerans/GD&T (S.${g.pageNumber}): ${g.symbol} ${g.characteristic} ${g.toleranceValueText} (${g.standardReference})$warn")
                }
            }
            if (analysis.catalogEntries.isNotEmpty()) {
                analysis.catalogEntries.take(6).forEach { c ->
                    add("Katalog Satırı (S.${c.pageNumber}): ${c.manufacturer} ${c.productCode} (${c.dimensionsSummary})")
                }
            }
            if (analysis.uncertainOrUnreadableFields.isNotEmpty()) {
                add("Belirsizlikler ve Uyarılar: ${analysis.uncertainOrUnreadableFields.joinToString("; ")}")
            }
        }

        val resultsList = buildList {
            add("Parça / Başlık" to analysis.partNameOrTitle)
            add("Belge Tipi" to analysis.docType.label)
            add("Malzeme" to analysis.materialRawText)
            analysis.materialVerification?.let { matVer ->
                if (matVer.verificationStatus == MaterialVerificationStatus.VERIFIED_IN_LIBRARY && matVer.matchedLibraryMaterial != null) {
                    val m = matVer.matchedLibraryMaterial
                    add(
                        "Doğrulanmış Malzeme Özellikleri" to
                            "${m.name} | Akma: ${m.yieldStrength} MPa, Çekme: ${m.tensileStrength} MPa, Sertlik: ${m.hardness} (${m.standardSource})"
                    )
                } else {
                    add("Malzeme Doğrulama" to matVer.verificationStatus.label)
                }
            }
            add("Isıl İşlem / Sertlik" to analysis.heatTreatmentAndHardness)
            if (analysis.threadSpecs.isNotEmpty()) {
                add("Diş Bilgileri" to analysis.threadSpecs.joinToString(", "))
            }
            add("Çıkarılan Ölçü Sayısı" to "${analysis.dimensions.size} adet")
            add("Tolerans / GD&T Sayısı" to "${analysis.gdtAndTolerances.size} adet")
        }

        val pdfFile = PdfReportGenerator.generateAndShareReport(
            context = context,
            calculationTitle = "KAPLAN AI Teknik Analiz - ${analysis.partNameOrTitle}",
            category = "P5 TEKNİK BELGE VE ÇİZİM ANALİZİ",
            inputs = inputsList,
            formulas = formulasList,
            steps = stepsList,
            results = resultsList,
            technicalNotes = "${analysis.disclaimerNote}\nBelirsizlikler: ${analysis.uncertainOrUnreadableFields.joinToString("; ").ifBlank { "Yok" }}"
        )

        if (pdfFile != null) {
            Toast.makeText(context, "Teknik belge analiz PDF raporu oluşturuldu", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "PDF raporu oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
        return pdfFile
    }

    fun clearDocument(context: Context? = null) {
        TechDocumentProcessor.deleteDocumentCache(_uiState.value.loadedDocument)
        if (context != null) {
            TechDocumentProcessor.clearAllTempDocFiles(context)
        }
        _uiState.update {
            TechDocumentScreenState(
                loadedDocument = null,
                startPageInput = "1",
                isPreparingDocument = false,
                uiState = TechDocumentUiState.Idle,
                pendingApprovalProposal = null
            )
        }
    }

    override fun onCleared() {
        TechDocumentProcessor.deleteDocumentCache(_uiState.value.loadedDocument)
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val bearingRepository: BearingCatalogRepository?,
        private val sealRepository: SealCatalogRepository?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val connectivity = AndroidNetworkConnectivityChecker(context.applicationContext)
            val gateway = FirebaseTechDocumentVisionGateway(connectivityChecker = connectivity)
            return TechDocumentViewModel(
                gateway = gateway,
                connectivityChecker = connectivity,
                ocrService = MlKitDocumentOcrService(),
                bearingRepository = bearingRepository,
                sealRepository = sealRepository
            ) as T
        }
    }
}
