package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AiConversationEntity
import com.example.data.repository.AiConversationRepository
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.ai.KaplanAiCalculationBridge
import com.example.domain.ai.KaplanAiDisciplineDetector
import com.example.domain.ai.KaplanAiReportBuilder
import com.example.domain.ai.KaplanAiTechnicalReportPayload
import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.pdf.PdfReportGenerator
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.EngineeringResultOrigin
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.recognition.AiChatTurn
import com.example.domain.recognition.AndroidNetworkConnectivityChecker
import com.example.domain.recognition.FirebasePartVisionGateway
import com.example.domain.recognition.MechanicalVisionGateway
import com.example.domain.recognition.NetworkConnectivityChecker
import com.example.domain.recognition.PartAnalysisUiState
import com.example.domain.recognition.PartCatalogIntegrationResult
import com.example.domain.recognition.PartCatalogMatcher
import com.example.domain.recognition.PartDimensionsInput
import com.example.domain.recognition.PartImageProcessor
import com.example.domain.recognition.PartVisionException
import com.example.domain.recognition.PartVisualAnalysisResult
import com.example.domain.recognition.PhotoSourceType
import com.example.domain.recognition.SelectedPartPhoto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private fun defaultWelcomeChatMessages(): List<ChatMessage> = listOf(
    ChatMessage(
        id = "kaplan_welcome_banner",
        isUser = false,
        text = "Merhaba! Ben KAPLAN AI Çok Disiplinli Mühendislik Asistanı.\n\nMakine, Elektrik, İnşaat, Otomasyon, Hidrolik/Pnömatik, İmalat, Bakım ve Ortak Mühendislik sorularını yanıtlayabilir; sayısal problemleri doğrudan uygulamanın doğrulanmış hesaplama motorlarıyla çözebilirim. Ayrıca fotoğraf ve teknik PDF/şema analizlerini sohbete bağlayabilirsiniz.",
        timestamp = "Şimdi",
        disciplineId = EngineeringDiscipline.MECHANICAL.id,
        isAutoDetectedDiscipline = true,
        resultOriginTag = EngineeringResultOrigin.AI_ESTIMATE.name
    )
)

data class PartRecognitionScreenState(
    val photos: List<SelectedPartPhoto> = emptyList(),
    val isPreparingPhotos: Boolean = false,
    val photoError: String? = null,
    val userNotes: String = "",
    val dimensionsInput: PartDimensionsInput = PartDimensionsInput(),
    val analysisState: PartAnalysisUiState = PartAnalysisUiState.Idle,
    val activeAnalysis: PartVisualAnalysisResult? = null,
    val activeCatalogResult: PartCatalogIntegrationResult? = null,
    val chatMessages: List<ChatMessage> = defaultWelcomeChatMessages(),
    val isChatLoading: Boolean = false,
    val chatError: String? = null,
    val lastFailedChatQuestion: String? = null,
    val selectedDiscipline: EngineeringDiscipline = EngineeringDiscipline.MECHANICAL,
    val isAutoDisciplineMode: Boolean = true,
    val lastDetectedDisciplineReason: String? = null,
    val activeConversationUuid: String? = null,
    val activeProjectTitle: String = AiConversationRepository.DEFAULT_PROJECT_TITLE,
    val activeConversationTitle: String = "Yeni Mühendislik Sohbeti",
    val conversations: List<AiConversationEntity> = emptyList(),
    val isOnline: Boolean = true,
    val actionStatusMessage: String? = null
)

class PartRecognitionViewModel(
    private val gateway: MechanicalVisionGateway,
    private val connectivityChecker: NetworkConnectivityChecker,
    private val bearingRepository: BearingCatalogRepository? = null,
    private val sealRepository: SealCatalogRepository? = null,
    private val aiConversationRepository: AiConversationRepository? = null,
    private val noteRepository: NoteRepository? = null,
    private val calculationRepository: CalculationRepository? = null,
    private val favoriteRepository: FavoriteRepository? = null
) : ViewModel() {

    var canUseCloudAi: (() -> String?)? = null
    var onAiTelemetryEvent: ((feature: String, status: String, latencyMs: Long, summary: String, errorMessage: String?) -> Unit)? = null
    var activeDocumentSummaryProvider: (() -> String?)? = null

    private var currentOwnerUid: String = AiConversationRepository.GUEST_OWNER_UID
    private var conversationsJob: Job? = null
    private var lastFailedBundle: VerifiedEngineCalculationBundle? = null
    private var lastFailedDiscipline: EngineeringDiscipline = EngineeringDiscipline.MECHANICAL
    private var lastFailedAutoDetected: Boolean = true

    companion object {
        const val MAX_PHOTOS = 4
    }

    private val _uiState = MutableStateFlow(
        PartRecognitionScreenState(isOnline = connectivityChecker.isConnected())
    )
    val uiState: StateFlow<PartRecognitionScreenState> = _uiState.asStateFlow()

    init {
        if (aiConversationRepository != null) {
            observeConversationsForOwner(currentOwnerUid)
        }
    }

    fun syncOwnerScope(ownerUid: String?) {
        val normalized = AiConversationRepository.normalizeOwnerUid(ownerUid)
        if (normalized == currentOwnerUid && conversationsJob != null) return
        currentOwnerUid = normalized
        lastFailedBundle = null
        _uiState.update {
            it.copy(
                activeConversationUuid = null,
                activeProjectTitle = AiConversationRepository.DEFAULT_PROJECT_TITLE,
                activeConversationTitle = "Yeni Mühendislik Sohbeti",
                chatMessages = defaultWelcomeChatMessages(),
                chatError = null,
                lastFailedChatQuestion = null,
                conversations = emptyList(),
                actionStatusMessage = null
            )
        }
        if (aiConversationRepository != null) {
            observeConversationsForOwner(normalized)
        }
    }

    private fun observeConversationsForOwner(normalizedUid: String) {
        conversationsJob?.cancel()
        val repo = aiConversationRepository ?: return
        conversationsJob = viewModelScope.launch {
            repo.observeConversations(normalizedUid).collect { list ->
                _uiState.update { it.copy(conversations = list) }
            }
        }
    }

    fun refreshConnectivityStatus() {
        _uiState.update { it.copy(isOnline = connectivityChecker.isConnected()) }
    }

    fun setManualDiscipline(discipline: EngineeringDiscipline) {
        _uiState.update {
            it.copy(
                selectedDiscipline = discipline,
                isAutoDisciplineMode = false,
                lastDetectedDisciplineReason = "Kullanıcı seçimi: ${discipline.titleTr}"
            )
        }
    }

    fun enableAutoDisciplineMode() {
        _uiState.update {
            it.copy(
                isAutoDisciplineMode = true,
                lastDetectedDisciplineReason = "Otomatik disiplin algılama aktif"
            )
        }
    }

    fun updateActiveProjectTitle(projectTitle: String) {
        val cleanProject = projectTitle.trim().ifBlank { AiConversationRepository.DEFAULT_PROJECT_TITLE }
        _uiState.update { it.copy(activeProjectTitle = cleanProject) }
        val activeUuid = _uiState.value.activeConversationUuid ?: return
        val repo = aiConversationRepository ?: return
        val snap = _uiState.value
        viewModelScope.launch {
            repo.updateConversationMeta(
                ownerUid = currentOwnerUid,
                conversationUuid = activeUuid,
                projectTitle = cleanProject,
                title = snap.activeConversationTitle,
                disciplineId = snap.selectedDiscipline.id,
                isAutoDiscipline = snap.isAutoDisciplineMode
            )
        }
    }

    fun startNewChat(
        projectTitle: String = _uiState.value.activeProjectTitle,
        title: String = "Yeni Mühendislik Sohbeti",
        discipline: EngineeringDiscipline = _uiState.value.selectedDiscipline,
        autoMode: Boolean = _uiState.value.isAutoDisciplineMode
    ) {
        val cleanProject = projectTitle.trim().ifBlank { AiConversationRepository.DEFAULT_PROJECT_TITLE }
        val cleanTitle = title.trim().ifBlank { "Yeni Mühendislik Sohbeti" }
        lastFailedBundle = null
        val repo = aiConversationRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    activeConversationUuid = UUID.randomUUID().toString(),
                    activeProjectTitle = cleanProject,
                    activeConversationTitle = cleanTitle,
                    selectedDiscipline = discipline,
                    isAutoDisciplineMode = autoMode,
                    lastDetectedDisciplineReason = null,
                    chatMessages = defaultWelcomeChatMessages(),
                    chatError = null,
                    lastFailedChatQuestion = null,
                    actionStatusMessage = "Yeni proje sohbeti başlatıldı ($cleanProject)"
                )
            }
            return
        }

        viewModelScope.launch {
            val created = repo.createConversation(
                ownerUid = currentOwnerUid,
                projectTitle = cleanProject,
                title = cleanTitle,
                disciplineId = discipline.id,
                isAutoDiscipline = autoMode
            )
            _uiState.update {
                it.copy(
                    activeConversationUuid = created.conversationUuid,
                    activeProjectTitle = created.projectTitle,
                    activeConversationTitle = created.title,
                    selectedDiscipline = discipline,
                    isAutoDisciplineMode = autoMode,
                    lastDetectedDisciplineReason = null,
                    chatMessages = defaultWelcomeChatMessages(),
                    chatError = null,
                    lastFailedChatQuestion = null,
                    actionStatusMessage = "Yeni sohbet oluşturuldu: ${created.projectTitle}"
                )
            }
        }
    }

    fun loadConversation(conversationUuid: String) {
        val repo = aiConversationRepository ?: return
        viewModelScope.launch {
            val conv = repo.getConversation(currentOwnerUid, conversationUuid) ?: return@launch
            val dbMessages = repo.getMessages(currentOwnerUid, conversationUuid)
            val mappedMessages = dbMessages.map { entity ->
                ChatMessage(
                    id = entity.messageUuid,
                    isUser = entity.isUser,
                    text = entity.text,
                    timestamp = entity.timestampLabel.ifBlank { "Kayıtlı" },
                    disciplineId = entity.disciplineId,
                    isAutoDetectedDiscipline = entity.isAutoDetectedDiscipline,
                    resultOriginTag = entity.resultOriginTag,
                    verifiedEngineBundle = VerifiedEngineCalculationBundle.deserializeJson(entity.engineBundleSerialized),
                    attachedContextNote = entity.attachedContextNote.takeIf { it.isNotBlank() }
                )
            }
            val resolvedDiscipline = PlatformModuleRegistry.findDisciplineById(conv.disciplineId)
                ?: EngineeringDiscipline.MECHANICAL
            _uiState.update {
                it.copy(
                    activeConversationUuid = conv.conversationUuid,
                    activeProjectTitle = conv.projectTitle,
                    activeConversationTitle = conv.title,
                    selectedDiscipline = resolvedDiscipline,
                    isAutoDisciplineMode = conv.isAutoDiscipline,
                    chatMessages = if (mappedMessages.isEmpty()) defaultWelcomeChatMessages() else mappedMessages,
                    chatError = null,
                    lastFailedChatQuestion = null,
                    actionStatusMessage = "Sohbet yüklendi: ${conv.title}"
                )
            }
        }
    }

    fun renameConversation(
        conversationUuid: String,
        newTitle: String,
        newProjectTitle: String
    ) {
        val repo = aiConversationRepository ?: return
        val cleanTitle = newTitle.trim().ifBlank { "Yeni Mühendislik Sohbeti" }
        val cleanProject = newProjectTitle.trim().ifBlank { AiConversationRepository.DEFAULT_PROJECT_TITLE }
        viewModelScope.launch {
            val existing = repo.getConversation(currentOwnerUid, conversationUuid) ?: return@launch
            repo.updateConversationMeta(
                ownerUid = currentOwnerUid,
                conversationUuid = conversationUuid,
                projectTitle = cleanProject,
                title = cleanTitle,
                disciplineId = existing.disciplineId,
                isAutoDiscipline = existing.isAutoDiscipline
            )
            val isActive = _uiState.value.activeConversationUuid == conversationUuid
            _uiState.update { state ->
                state.copy(
                    activeConversationTitle = if (isActive) cleanTitle else state.activeConversationTitle,
                    activeProjectTitle = if (isActive) cleanProject else state.activeProjectTitle,
                    actionStatusMessage = "Sohbet adı güncellendi: $cleanTitle"
                )
            }
        }
    }

    fun deleteConversation(conversationUuid: String) {
        val repo = aiConversationRepository ?: return
        viewModelScope.launch {
            repo.deleteConversation(currentOwnerUid, conversationUuid)
            val isDeletingActive = _uiState.value.activeConversationUuid == conversationUuid
            if (isDeletingActive) {
                _uiState.update {
                    it.copy(
                        activeConversationUuid = null,
                        activeConversationTitle = "Yeni Mühendislik Sohbeti",
                        chatMessages = defaultWelcomeChatMessages(),
                        chatError = null,
                        lastFailedChatQuestion = null,
                        actionStatusMessage = "Sohbet silindi."
                    )
                }
            } else {
                _uiState.update { it.copy(actionStatusMessage = "Sohbet geçmişten silindi.") }
            }
        }
    }

    fun clearActionStatusMessage() {
        _uiState.update { it.copy(actionStatusMessage = null) }
    }

    fun addProcessedPhoto(photo: SelectedPartPhoto) {
        _uiState.update { state ->
            if (state.photos.size >= MAX_PHOTOS) {
                PartImageProcessor.deleteTemporaryPhoto(photo)
                state.copy(photoError = "En fazla $MAX_PHOTOS fotoğraf yüklenebilir.")
            } else {
                state.copy(
                    photos = state.photos + photo,
                    photoError = null
                )
            }
        }
    }

    fun addUrisFromPicker(
        context: Context,
        uris: List<Uri>,
        sourceType: PhotoSourceType,
        tempFilePath: String? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingPhotos = true, photoError = null) }
            val currentCount = _uiState.value.photos.size
            val remainingSlots = (MAX_PHOTOS - currentCount).coerceAtLeast(0)
            if (remainingSlots == 0) {
                _uiState.update {
                    it.copy(
                        isPreparingPhotos = false,
                        photoError = "En fazla $MAX_PHOTOS fotoğraf seçebilirsiniz."
                    )
                }
                return@launch
            }

            val urisToProcess = uris.take(remainingSlots)
            val added = mutableListOf<SelectedPartPhoto>()
            var errorMsg: String? = null

            for ((idx, uri) in urisToProcess.withIndex()) {
                val res = PartImageProcessor.processImageUri(
                    context = context,
                    uri = uri,
                    sourceType = sourceType,
                    tempFilePath = if (idx == 0) tempFilePath else null
                )
                res.onSuccess { added.add(it) }
                    .onFailure { err ->
                        errorMsg = err.localizedMessage ?: "Fotoğraf işlenemedi."
                    }
            }

            _uiState.update { state ->
                val merged = (state.photos + added).take(MAX_PHOTOS)
                state.copy(
                    photos = merged,
                    isPreparingPhotos = false,
                    photoError = when {
                        uris.size > remainingSlots -> "En fazla $MAX_PHOTOS fotoğraf eklenebilir; ilk $remainingSlots görsel eklendi."
                        else -> errorMsg
                    }
                )
            }
        }
    }

    fun removePhoto(photoId: String) {
        _uiState.update { state ->
            val target = state.photos.find { it.id == photoId }
            if (target != null) {
                PartImageProcessor.deleteTemporaryPhoto(target)
            }
            val updated = state.photos.filterNot { it.id == photoId }
            state.copy(
                photos = updated,
                photoError = null
            )
        }
    }

    fun clearAllPhotos(context: Context? = null) {
        _uiState.value.photos.forEach { PartImageProcessor.deleteTemporaryPhoto(it) }
        if (context != null) {
            PartImageProcessor.clearTemporaryPartPhotos(context)
        }
        _uiState.update {
            it.copy(
                photos = emptyList(),
                photoError = null,
                analysisState = PartAnalysisUiState.Idle
            )
        }
    }

    fun updateUserNotes(notes: String) {
        _uiState.update { it.copy(userNotes = notes) }
    }

    fun updateDimensionsInput(newInput: PartDimensionsInput) {
        _uiState.update { it.copy(dimensionsInput = newInput) }
    }

    fun analyzeSelectedPhotos() {
        val snapshot = _uiState.value
        val photos = snapshot.photos
        if (photos.isEmpty()) {
            _uiState.update {
                it.copy(
                    analysisState = PartAnalysisUiState.Error(
                        message = "Analiz için kamera veya galeriden en az bir mekanik parça fotoğrafı yükleyin.",
                        isNetworkError = false,
                        canRetry = false
                    )
                )
            }
            return
        }

        if (!connectivityChecker.isConnected()) {
            _uiState.update {
                it.copy(
                    isOnline = false,
                    analysisState = PartAnalysisUiState.Error(
                        message = "İnternet bağlantısı bulunamadı. Görsel yapay zekâ analizi için bağlantınızı kontrol edip Tekrar Dene butonuna basın.",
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
                    analysisState = PartAnalysisUiState.Error(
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
                    isOnline = true,
                    analysisState = PartAnalysisUiState.Analyzing(photos.size)
                )
            }

            val startMs = System.currentTimeMillis()
            val bitmaps = photos.map { it.bitmap }
            val aiResult = gateway.analyzePartImages(
                images = bitmaps,
                userNotes = snapshot.userNotes,
                dimensionHint = snapshot.dimensionsInput
            )
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)

            aiResult.onSuccess { analysis ->
                onAiTelemetryEvent?.invoke(
                    "part_recognition",
                    "success",
                    latencyMs,
                    "Parça/Ekipman tanıma: ${analysis.partName} (${analysis.categoryGroup}, ${photos.size} foto)",
                    null
                )
                val catalogResult = PartCatalogMatcher.matchAnalysisWithCatalogs(
                    analysis = analysis,
                    dimensions = _uiState.value.dimensionsInput,
                    bearingRepository = bearingRepository,
                    sealRepository = sealRepository
                )
                _uiState.update {
                    it.copy(
                        analysisState = PartAnalysisUiState.Success(
                            analysis = analysis,
                            catalogIntegration = catalogResult
                        ),
                        activeAnalysis = analysis,
                        activeCatalogResult = catalogResult,
                        chatError = null
                    )
                }
            }.onFailure { err ->
                val isNet = (err as? PartVisionException)?.isNetworkError == true
                val errMsg = err.localizedMessage
                    ?: "Görsel analiz sırasında API hatası oluştu. Lütfen tekrar deneyin."
                onAiTelemetryEvent?.invoke(
                    "part_recognition",
                    "error",
                    latencyMs,
                    "Parça tanıma hatası (${photos.size} foto)",
                    errMsg
                )
                _uiState.update {
                    it.copy(
                        analysisState = PartAnalysisUiState.Error(
                            message = errMsg,
                            isNetworkError = isNet,
                            canRetry = true
                        )
                    )
                }
            }
        }
    }

    fun applyDimensionsToCatalogMatch() {
        val analysis = _uiState.value.activeAnalysis ?: return
        val dimensions = _uiState.value.dimensionsInput
        viewModelScope.launch {
            val updatedCatalog = PartCatalogMatcher.matchAnalysisWithCatalogs(
                analysis = analysis,
                dimensions = dimensions,
                bearingRepository = bearingRepository,
                sealRepository = sealRepository
            )
            _uiState.update { state ->
                val updatedUiState = if (state.analysisState is PartAnalysisUiState.Success) {
                    PartAnalysisUiState.Success(
                        analysis = analysis,
                        catalogIntegration = updatedCatalog
                    )
                } else state.analysisState

                state.copy(
                    analysisState = updatedUiState,
                    activeCatalogResult = updatedCatalog
                )
            }
        }
    }

    fun sendAnalysisSummaryToChat() {
        val analysis = _uiState.value.activeAnalysis ?: return
        val catalog = _uiState.value.activeCatalogResult
        val mappedDiscipline = when (analysis.moduleTarget) {
            com.example.domain.recognition.PartModuleTarget.ELECTRICAL_PANEL -> EngineeringDiscipline.ELECTRICAL_ELECTRONICS
            com.example.domain.recognition.PartModuleTarget.PLC_AUTOMATION -> EngineeringDiscipline.AUTOMATION_CONTROL
            com.example.domain.recognition.PartModuleTarget.MANUFACTURING_DEFECT -> EngineeringDiscipline.MANUFACTURING_PRODUCTION
            com.example.domain.recognition.PartModuleTarget.PUMP,
            com.example.domain.recognition.PartModuleTarget.CYLINDER,
            com.example.domain.recognition.PartModuleTarget.PIPE -> EngineeringDiscipline.HYDRAULIC_PNEUMATIC
            else -> EngineeringDiscipline.MECHANICAL
        }
        val summaryCardText = buildString {
            appendLine("Fotoğraftan Mühendislik Analizi Tamamlandı")
            appendLine("• Tanınan Parça / Ekipman: ${analysis.partName} (${analysis.partType})")
            appendLine("• Kategori: ${analysis.categoryGroup}")
            appendLine("• Marka / Model: ${analysis.brandAndModel}")
            appendLine("• Okunan Ürün Kodları: ${if (analysis.productCodes.isEmpty()) "Okunamadı" else analysis.productCodes.joinToString(", ")}")
            appendLine("• Güven Düzeyi: ${analysis.confidenceLevel.label} (%${(analysis.confidenceScore * 100).toInt()})")
            if (catalog != null && catalog.hasAnyCatalogMatch()) {
                appendLine("• Katalog Eşleşmesi: ${buildCatalogSummaryText(catalog)}")
            }
            appendLine()
            append("Bu analiz sohbet bağlamına eklendi. İlgili mühendislik sorunuzu yazabilirsiniz.")
        }

        val contextMsg = ChatMessage(
            isUser = false,
            text = summaryCardText,
            timestamp = "Şimdi",
            disciplineId = mappedDiscipline.id,
            isAutoDetectedDiscipline = true,
            resultOriginTag = EngineeringResultOrigin.AI_ESTIMATE.name,
            attachedContextNote = "Fotoğraf analizi: ${analysis.partName}"
        )
        _uiState.update { state ->
            state.copy(
                selectedDiscipline = if (state.isAutoDisciplineMode) mappedDiscipline else state.selectedDiscipline,
                chatMessages = state.chatMessages + contextMsg
            )
        }
    }

    fun askAiChat(question: String, allowOfflineHandbookFallback: Boolean = true) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        val stateBefore = _uiState.value
        val onlineNow = connectivityChecker.isConnected()

        val detection = if (stateBefore.isAutoDisciplineMode) {
            KaplanAiDisciplineDetector.detect(trimmed, stateBefore.selectedDiscipline)
        } else null
        val effectiveDiscipline = detection?.discipline ?: stateBefore.selectedDiscipline
        val isAutoDetected = detection != null
        val detectionReason = detection?.reasonTr ?: "Kullanıcı seçimi: ${effectiveDiscipline.titleTr}"

        val engineBundle = KaplanAiCalculationBridge.tryEvaluate(trimmed, effectiveDiscipline)
        val activeAnalysis = stateBefore.activeAnalysis
        val activeCatalog = stateBefore.activeCatalogResult
        val catalogSummary = activeCatalog?.let { buildCatalogSummaryText(it) }
        val activeDocSummary = activeDocumentSummaryProvider?.invoke()
        val attachedNote = buildList {
            activeAnalysis?.let { add("Foto: ${it.partName}") }
            if (!activeDocSummary.isNullOrBlank()) add("Teknik Belge Bağlı")
        }.joinToString(" • ").ifBlank { null }

        val userMsg = ChatMessage(
            isUser = true,
            text = trimmed,
            timestamp = "Şimdi",
            disciplineId = effectiveDiscipline.id,
            isAutoDetectedDiscipline = isAutoDetected,
            resultOriginTag = "USER",
            attachedContextNote = attachedNote
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                isChatLoading = true,
                chatError = null,
                lastFailedChatQuestion = null,
                selectedDiscipline = effectiveDiscipline,
                lastDetectedDisciplineReason = detectionReason,
                isOnline = onlineNow,
                actionStatusMessage = null
            )
        }

        if (!onlineNow) {
            if (engineBundle != null && allowOfflineHandbookFallback) {
                val offlineEngineMsg = ChatMessage(
                    isUser = false,
                    text = "Çevrimdışı Doğrulanmış Hesaplama Motoru Çalıştırıldı (${engineBundle.moduleTitleTr}).\n\n${engineBundle.technicalExplanationTr}\n\nNot: Çevrimdışı modda bulut KAPLAN AI yorumu üretilmedi; sayısal sonuçlar yerel mühendislik motorundan doğrulanmıştır.",
                    timestamp = "Şimdi",
                    disciplineId = effectiveDiscipline.id,
                    isAutoDetectedDiscipline = isAutoDetected,
                    resultOriginTag = EngineeringResultOrigin.ENGINE_VERIFIED.name,
                    verifiedEngineBundle = engineBundle,
                    attachedContextNote = attachedNote
                )
                appendAssistantMessageAndPersist(userMsg, offlineEngineMsg)
                return
            }
            if (allowOfflineHandbookFallback && activeAnalysis == null) {
                val missingParamHint = KaplanAiCalculationBridge.detectMissingParametersHint(trimmed, effectiveDiscipline)
                if (missingParamHint != null) {
                    val hintMsg = ChatMessage(
                        isUser = false,
                        text = "[Çevrimdışı Eksik Parametre Rehberi • ${effectiveDiscipline.titleTr}]\n${missingParamHint.toUserGuidanceText()}",
                        timestamp = "Şimdi",
                        disciplineId = effectiveDiscipline.id,
                        isAutoDetectedDiscipline = isAutoDetected,
                        resultOriginTag = EngineeringResultOrigin.ENGINE_VERIFIED.name,
                        attachedContextNote = attachedNote
                    )
                    appendAssistantMessageAndPersist(userMsg, hintMsg)
                    return
                }
                val offlineFormulaReply =
                    KaplanAiCalculationBridge.matchOfflineHandbookForAllDisciplines(trimmed, effectiveDiscipline)
                        ?: matchOfflineFormulaHandbook(trimmed)
                if (offlineFormulaReply != null) {
                    val offlineMsg = ChatMessage(
                        isUser = false,
                        text = "[Çevrimdışı Formül Rehberi • ${effectiveDiscipline.titleTr}]\n$offlineFormulaReply",
                        timestamp = "Şimdi",
                        disciplineId = effectiveDiscipline.id,
                        isAutoDetectedDiscipline = isAutoDetected,
                        resultOriginTag = EngineeringResultOrigin.ENGINE_VERIFIED.name,
                        attachedContextNote = attachedNote
                    )
                    appendAssistantMessageAndPersist(userMsg, offlineMsg)
                    return
                }
            }
            lastFailedBundle = engineBundle
            lastFailedDiscipline = effectiveDiscipline
            lastFailedAutoDetected = isAutoDetected
            _uiState.update {
                it.copy(
                    isChatLoading = false,
                    isOnline = false,
                    chatError = "İnternet bağlantısı yok. KAPLAN AI yanıtı için ağ bağlantınızı kontrol edip tekrar deneyin.",
                    lastFailedChatQuestion = trimmed
                )
            }
            return
        }

        val blockReason = canUseCloudAi?.invoke()
        if (!blockReason.isNullOrBlank()) {
            if (engineBundle != null) {
                val localOnlyMsg = ChatMessage(
                    isUser = false,
                    text = "Doğrulanmış yerel hesaplama motoru çalıştırıldı; bulut AI yorumu kapalı: $blockReason",
                    timestamp = "Şimdi",
                    disciplineId = effectiveDiscipline.id,
                    isAutoDetectedDiscipline = isAutoDetected,
                    resultOriginTag = EngineeringResultOrigin.ENGINE_VERIFIED.name,
                    verifiedEngineBundle = engineBundle
                )
                appendAssistantMessageAndPersist(userMsg, localOnlyMsg, extraError = blockReason)
            } else {
                _uiState.update {
                    it.copy(
                        isChatLoading = false,
                        chatError = blockReason,
                        lastFailedChatQuestion = null
                    )
                }
            }
            return
        }

        val historyTurns = stateBefore.chatMessages
            .drop(1) // skip welcome banner
            .map { AiChatTurn(isUser = it.isUser, text = it.text) }

        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val replyResult = gateway.askDisciplineQuestion(
                question = trimmed,
                discipline = effectiveDiscipline,
                isAutoDetected = isAutoDetected,
                activeAnalysis = activeAnalysis,
                catalogSummary = catalogSummary,
                activeDocumentSummary = activeDocSummary,
                verifiedEngineBundle = engineBundle,
                chatHistory = historyTurns
            )
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)

            replyResult.onSuccess { answer ->
                lastFailedBundle = null
                onAiTelemetryEvent?.invoke(
                    "chat",
                    "success",
                    latencyMs,
                    "[${effectiveDiscipline.titleTr}] ${trimmed.take(70)}",
                    null
                )
                val originTag = if (engineBundle != null) {
                    "MIXED"
                } else {
                    EngineeringResultOrigin.AI_ESTIMATE.name
                }
                val assistantMsg = ChatMessage(
                    isUser = false,
                    text = answer,
                    timestamp = "Şimdi",
                    disciplineId = effectiveDiscipline.id,
                    isAutoDetectedDiscipline = isAutoDetected,
                    resultOriginTag = originTag,
                    verifiedEngineBundle = engineBundle,
                    attachedContextNote = attachedNote
                )
                appendAssistantMessageAndPersist(userMsg, assistantMsg)
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "KAPLAN AI yanıt veremedi. Lütfen tekrar deneyin."
                onAiTelemetryEvent?.invoke(
                    "chat",
                    "error",
                    latencyMs,
                    "[${effectiveDiscipline.titleTr}] Hata: ${trimmed.take(55)}",
                    errMsg
                )
                if (engineBundle != null) {
                    val engineFallbackMsg = ChatMessage(
                        isUser = false,
                        text = "Doğrulanmış hesaplama motoru sonucu üretildi; ancak bulut AI yorumu alınamadı ($errMsg).",
                        timestamp = "Şimdi",
                        disciplineId = effectiveDiscipline.id,
                        isAutoDetectedDiscipline = isAutoDetected,
                        resultOriginTag = EngineeringResultOrigin.ENGINE_VERIFIED.name,
                        verifiedEngineBundle = engineBundle
                    )
                    lastFailedBundle = engineBundle
                    lastFailedDiscipline = effectiveDiscipline
                    lastFailedAutoDetected = isAutoDetected
                    appendAssistantMessageAndPersist(
                        userMsg = userMsg,
                        assistantMsg = engineFallbackMsg,
                        extraError = errMsg,
                        failedQuestion = trimmed
                    )
                } else {
                    lastFailedBundle = null
                    lastFailedDiscipline = effectiveDiscipline
                    lastFailedAutoDetected = isAutoDetected
                    _uiState.update { state ->
                        state.copy(
                            isChatLoading = false,
                            chatError = errMsg,
                            lastFailedChatQuestion = trimmed
                        )
                    }
                }
            }
        }
    }

    fun retryLastChatQuestion() {
        val lastQuestion = _uiState.value.lastFailedChatQuestion ?: return
        val onlineNow = connectivityChecker.isConnected()
        _uiState.update { it.copy(isOnline = onlineNow) }
        if (!onlineNow) {
            _uiState.update {
                it.copy(
                    isChatLoading = false,
                    chatError = "İnternet bağlantısı yok. KAPLAN AI yanıtı için ağ bağlantınızı kontrol edip tekrar deneyin."
                )
            }
            return
        }
        val blockReason = canUseCloudAi?.invoke()
        if (!blockReason.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isChatLoading = false,
                    chatError = blockReason
                )
            }
            return
        }

        val activeAnalysis = _uiState.value.activeAnalysis
        val activeCatalog = _uiState.value.activeCatalogResult
        val catalogSummary = activeCatalog?.let { buildCatalogSummaryText(it) }
        val activeDocSummary = activeDocumentSummaryProvider?.invoke()
        val effectiveDiscipline = lastFailedDiscipline
        val isAutoDetected = lastFailedAutoDetected
        val engineBundle = lastFailedBundle ?: KaplanAiCalculationBridge.tryEvaluate(lastQuestion, effectiveDiscipline)

        _uiState.update { it.copy(isChatLoading = true, chatError = null) }

        val historyTurns = _uiState.value.chatMessages
            .drop(1)
            .dropLast(1)
            .map { AiChatTurn(isUser = it.isUser, text = it.text) }

        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            val replyResult = gateway.askDisciplineQuestion(
                question = lastQuestion,
                discipline = effectiveDiscipline,
                isAutoDetected = isAutoDetected,
                activeAnalysis = activeAnalysis,
                catalogSummary = catalogSummary,
                activeDocumentSummary = activeDocSummary,
                verifiedEngineBundle = engineBundle,
                chatHistory = historyTurns
            )
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            replyResult.onSuccess { answer ->
                lastFailedBundle = null
                onAiTelemetryEvent?.invoke(
                    "chat",
                    "success",
                    latencyMs,
                    "[${effectiveDiscipline.titleTr}] ${lastQuestion.take(70)}",
                    null
                )
                val assistantMsg = ChatMessage(
                    isUser = false,
                    text = answer,
                    timestamp = "Şimdi",
                    disciplineId = effectiveDiscipline.id,
                    isAutoDetectedDiscipline = isAutoDetected,
                    resultOriginTag = if (engineBundle != null) "MIXED" else EngineeringResultOrigin.AI_ESTIMATE.name,
                    verifiedEngineBundle = engineBundle
                )
                persistAssistantReplyOnly(assistantMsg)
                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages + assistantMsg,
                        isChatLoading = false,
                        chatError = null,
                        lastFailedChatQuestion = null
                    )
                }
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "KAPLAN AI yanıt veremedi. Tekrar deneyin."
                onAiTelemetryEvent?.invoke(
                    "chat",
                    "error",
                    latencyMs,
                    "[${effectiveDiscipline.titleTr}] Retry hata",
                    errMsg
                )
                _uiState.update { state ->
                    state.copy(
                        isChatLoading = false,
                        chatError = errMsg
                    )
                }
            }
        }
    }

    private fun appendAssistantMessageAndPersist(
        userMsg: ChatMessage,
        assistantMsg: ChatMessage,
        extraError: String? = null,
        failedQuestion: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                chatMessages = state.chatMessages + assistantMsg,
                isChatLoading = false,
                chatError = extraError,
                lastFailedChatQuestion = failedQuestion
            )
        }
        val repo = aiConversationRepository ?: return
        val snapshot = _uiState.value
        viewModelScope.launch {
            val conv = repo.ensureConversationExists(
                ownerUid = currentOwnerUid,
                conversationUuid = snapshot.activeConversationUuid,
                projectTitle = snapshot.activeProjectTitle,
                title = snapshot.activeConversationTitle,
                disciplineId = assistantMsg.disciplineId,
                isAutoDiscipline = assistantMsg.isAutoDetectedDiscipline
            )
            if (_uiState.value.activeConversationUuid != conv.conversationUuid) {
                _uiState.update { it.copy(activeConversationUuid = conv.conversationUuid) }
            }
            repo.appendMessage(
                ownerUid = currentOwnerUid,
                conversationUuid = conv.conversationUuid,
                messageUuid = userMsg.id,
                isUser = true,
                text = userMsg.text,
                disciplineId = userMsg.disciplineId,
                isAutoDetectedDiscipline = userMsg.isAutoDetectedDiscipline,
                resultOriginTag = "USER",
                attachedContextNote = userMsg.attachedContextNote.orEmpty(),
                timestampLabel = userMsg.timestamp
            )
            repo.appendMessage(
                ownerUid = currentOwnerUid,
                conversationUuid = conv.conversationUuid,
                messageUuid = assistantMsg.id,
                isUser = false,
                text = assistantMsg.text,
                disciplineId = assistantMsg.disciplineId,
                isAutoDetectedDiscipline = assistantMsg.isAutoDetectedDiscipline,
                resultOriginTag = assistantMsg.resultOriginTag,
                engineBundleSerialized = assistantMsg.verifiedEngineBundle?.serializeJson().orEmpty(),
                attachedContextNote = assistantMsg.attachedContextNote.orEmpty(),
                timestampLabel = assistantMsg.timestamp
            )
        }
    }

    private fun persistAssistantReplyOnly(assistantMsg: ChatMessage) {
        val repo = aiConversationRepository ?: return
        val snapshot = _uiState.value
        val activeUuid = snapshot.activeConversationUuid ?: return
        viewModelScope.launch {
            repo.appendMessage(
                ownerUid = currentOwnerUid,
                conversationUuid = activeUuid,
                messageUuid = assistantMsg.id,
                isUser = false,
                text = assistantMsg.text,
                disciplineId = assistantMsg.disciplineId,
                isAutoDetectedDiscipline = assistantMsg.isAutoDetectedDiscipline,
                resultOriginTag = assistantMsg.resultOriginTag,
                engineBundleSerialized = assistantMsg.verifiedEngineBundle?.serializeJson().orEmpty(),
                attachedContextNote = assistantMsg.attachedContextNote.orEmpty(),
                timestampLabel = assistantMsg.timestamp
            )
        }
    }

    fun confirmSaveEngineResultToHistory(messageId: String) {
        val repo = calculationRepository ?: return
        val msg = _uiState.value.chatMessages.firstOrNull { it.id == messageId } ?: return
        val bundle = msg.verifiedEngineBundle ?: return
        val questionText = findPrecedingUserQuestion(messageId)
        viewModelScope.launch {
            repo.save(bundle.toCalculationEntity(questionText))
            _uiState.update { state ->
                state.copy(
                    chatMessages = state.chatMessages.map {
                        if (it.id == messageId) it.copy(isSavedToCalcHistory = true) else it
                    },
                    actionStatusMessage = "Doğrulanmış hesaplama geçmişe kaydedildi."
                )
            }
        }
    }

    fun confirmSaveEngineResultToFavorites(messageId: String) {
        val favRepo = favoriteRepository ?: return
        val msg = _uiState.value.chatMessages.firstOrNull { it.id == messageId } ?: return
        val bundle = msg.verifiedEngineBundle ?: return
        val questionText = findPrecedingUserQuestion(messageId)
        viewModelScope.launch {
            favRepo.addCalculationFavorite(
                calculation = bundle.toCalculationEntity(questionText),
                explicitModuleKey = bundle.moduleKey
            )
            _uiState.update { state ->
                state.copy(
                    chatMessages = state.chatMessages.map {
                        if (it.id == messageId) it.copy(isSavedToCalcHistory = true, isSavedToFavorites = true) else it
                    },
                    actionStatusMessage = "Doğrulanmış hesaplama favorilere eklendi."
                )
            }
        }
    }

    fun exportMessageToNotes(messageId: String) {
        val repo = noteRepository ?: return
        val msg = _uiState.value.chatMessages.firstOrNull { it.id == messageId } ?: return
        val payload = buildReportPayloadForMessage(msg)
        val (title, content) = KaplanAiReportBuilder.buildNoteDraft(payload)
        viewModelScope.launch {
            repo.saveOrUpdateNote(
                id = null,
                noteUuid = UUID.randomUUID().toString(),
                title = title,
                content = content,
                category = "İş ve Proje Notları",
                tagsCsv = "kaplan-ai,${payload.discipline.id}",
                isPinned = false,
                createdAt = System.currentTimeMillis()
            )
            _uiState.update { state ->
                state.copy(
                    chatMessages = state.chatMessages.map {
                        if (it.id == messageId) it.copy(isSavedToNotes = true) else it
                    },
                    actionStatusMessage = "AI cevabı Not Defterim'e aktarıldı."
                )
            }
        }
    }

    fun exportMessageToTechnicalPdf(
        context: Context,
        messageId: String,
        shareIntent: Boolean = true
    ): File? {
        val msg = _uiState.value.chatMessages.firstOrNull { it.id == messageId } ?: return null
        val payload = buildReportPayloadForMessage(msg)
        val file = KaplanAiReportBuilder.exportToPdfReport(context, payload, shareIntent)
        _uiState.update {
            it.copy(
                actionStatusMessage = if (file != null) {
                    "KAPLAN AI teknik raporu PDF olarak oluşturuldu."
                } else {
                    "PDF raporu oluşturulamadı."
                }
            )
        }
        return file
    }

    private fun buildReportPayloadForMessage(msg: ChatMessage): KaplanAiTechnicalReportPayload {
        val discipline = PlatformModuleRegistry.findDisciplineById(msg.disciplineId)
            ?: _uiState.value.selectedDiscipline
        val questionText = findPrecedingUserQuestion(msg.id)
        val title = msg.verifiedEngineBundle?.moduleTitleTr
            ?: questionText.take(45).ifBlank { "KAPLAN AI Teknik Analiz Raporu" }
        return KaplanAiTechnicalReportPayload(
            reportTitle = title,
            discipline = discipline,
            projectTitle = _uiState.value.activeProjectTitle,
            userQuestion = questionText.ifBlank { "Genel mühendislik değerlendirmesi" },
            aiEvaluationText = msg.text,
            engineBundle = msg.verifiedEngineBundle,
            attachedContextSummary = msg.attachedContextNote
        )
    }

    private fun findPrecedingUserQuestion(assistantMessageId: String): String {
        val msgs = _uiState.value.chatMessages
        val idx = msgs.indexOfFirst { it.id == assistantMessageId }
        if (idx <= 0) return ""
        return msgs.subList(0, idx).lastOrNull { it.isUser }?.text.orEmpty()
    }

    fun clearActivePartContext() {
        _uiState.update {
            it.copy(
                activeAnalysis = null,
                activeCatalogResult = null,
                analysisState = PartAnalysisUiState.Idle
            )
        }
    }

    fun exportAnalysisToPdf(context: Context): File? {
        val success = _uiState.value.analysisState as? PartAnalysisUiState.Success ?: return null
        val analysis = success.analysis
        val catalog = success.catalogIntegration
        val dims = _uiState.value.dimensionsInput

        val inputsList = buildList {
            add("Yüklenen Fotoğraf Sayısı" to "${_uiState.value.photos.size} adet")
            if (_uiState.value.userNotes.isNotBlank()) {
                add("Kullanıcı Notu" to _uiState.value.userNotes.trim())
            }
            addAll(dims.toReadablePairs())
        }

        val stepsList = buildList {
            add("1. Görsel Özellikler: ${analysis.physicalFeatures.joinToString("; ").ifBlank { "Belirtilmedi" }}")
            add("2. Muhtemel Kullanım Alanları: ${analysis.probableApplications.joinToString("; ").ifBlank { "Belirtilmedi" }}")
            add("3. Görsel Netlik / Kalite Notu: ${analysis.imageQualityNote}")
            if (analysis.undeterminedDetails.isNotEmpty()) {
                add("4. Belirlenemeyen Hususlar: ${analysis.undeterminedDetails.joinToString("; ")}")
            }
            if (analysis.alternatives.isNotEmpty()) {
                add("5. Alternatif Adaylar: ${analysis.alternatives.joinToString { "${it.name} (${it.category})" }}")
            }
            if (catalog.moduleGuidance.isNotBlank()) {
                add("6. Modül & Katalog Yönlendirmesi: ${catalog.moduleGuidance}")
            }
        }

        val resultsList = buildList {
            add("Tanınan Parça" to analysis.partName)
            add("Ana Kategori" to analysis.categoryGroup)
            add("Parça Tipi" to analysis.partType)
            add("Marka / Model" to analysis.brandAndModel)
            add("Okunan Ürün Kodları" to (if (analysis.productCodes.isEmpty()) "Okunamadı" else analysis.productCodes.joinToString(", ")))
            add("Güven Düzeyi" to "${analysis.confidenceLevel.label} (%${(analysis.confidenceScore * 100).toInt()})")
            add("Önerilen Modül" to analysis.moduleTarget.displayLabel)
            if (catalog.bearingCodeMatches.isNotEmpty()) {
                add("Rulman Kod Eşleşmeleri" to catalog.bearingCodeMatches.take(5).joinToString { "${it.manufacturer} ${it.code}" })
            }
            if (catalog.bearingExactMatches.isNotEmpty()) {
                add("Rulman Tam Ölçü Eşleşmeleri" to catalog.bearingExactMatches.take(5).joinToString { "${it.bearing.manufacturer} ${it.bearing.code}" })
            }
            if (catalog.sealCodeMatches.isNotEmpty()) {
                add("Keçe Kod Eşleşmeleri" to catalog.sealCodeMatches.take(5).joinToString { "${it.manufacturer} ${it.code}" })
            }
            if (catalog.sealExactMatches.isNotEmpty()) {
                add("Keçe Tam Ölçü Eşleşmeleri" to catalog.sealExactMatches.take(5).joinToString { "${it.seal.manufacturer} ${it.seal.code} (${it.seal.material})" })
            }
        }

        val pdfFile = PdfReportGenerator.generateAndShareReport(
            context = context,
            calculationTitle = "Fotoğraftan Parça Tanıma - ${analysis.partName}",
            category = "KAPLAN AI GÖRSEL ANALİZ (${analysis.categoryGroup})",
            inputs = inputsList.ifEmpty { listOf("Giriş" to "Yalnızca görsel analiz") },
            formulas = listOf(
                "Multimodal Yapay Zekâ Görsel Tanıma (Firebase AI Logic)",
                "Katalog & Standart Çapraz Doğrulama (DIN / ISO / Üretici Katalogları)"
            ),
            steps = stepsList,
            results = resultsList,
            technicalNotes = "${catalog.isVisualOnlyNotice}\nİstenen Kumpas Ölçüleri: ${analysis.recommendedDimensionsPrompt}"
        )

        if (pdfFile != null) {
            Toast.makeText(context, "Parça analizi PDF raporu oluşturuldu", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "PDF raporu oluşturulamadı", Toast.LENGTH_SHORT).show()
        }
        return pdfFile
    }

    private fun buildCatalogSummaryText(catalog: PartCatalogIntegrationResult): String {
        val parts = mutableListOf<String>()
        if (catalog.bearingCodeMatches.isNotEmpty()) {
            parts.add("Rulman kod eşleşmeleri: " + catalog.bearingCodeMatches.take(3).joinToString { "${it.manufacturer} ${it.code} (${it.innerDiameterMm}×${it.outerDiameterMm}×${it.widthMm} mm)" })
        }
        if (catalog.bearingExactMatches.isNotEmpty()) {
            parts.add("Rulman ölçü tam eşleşmeleri: " + catalog.bearingExactMatches.take(3).joinToString { "${it.bearing.manufacturer} ${it.bearing.code}" })
        }
        if (catalog.sealCodeMatches.isNotEmpty()) {
            parts.add("Keçe kod eşleşmeleri: " + catalog.sealCodeMatches.take(3).joinToString { "${it.manufacturer} ${it.code} (${it.material})" })
        }
        if (catalog.sealExactMatches.isNotEmpty()) {
            parts.add("Keçe ölçü tam eşleşmeleri: " + catalog.sealExactMatches.take(3).joinToString { "${it.seal.manufacturer} ${it.seal.code} (${it.seal.material})" })
        }
        if (parts.isEmpty() && catalog.moduleGuidance.isNotBlank()) {
            parts.add(catalog.moduleGuidance)
        }
        return parts.joinToString(" | ")
    }

    private fun matchOfflineFormulaHandbook(prompt: String): String? {
        val p = prompt.lowercase()
        return when {
            p.contains("h7") || p.contains("g6") || p.contains("tolerans") || p.contains("geçme") -> {
                "ISO 286 standardına göre H7/g6 'Hassas Kayar / Boşluklu Geçme' sınıfıdır.\n\n" +
                    "• Delik H7: EI = 0, ES = +IT7 (örn. Ø50 için +25 µm).\n" +
                    "• Mil g6: Üst sapma es = -2.5·D^0.34 (Ø50 için -9 µm), alt sapma ei = -25 µm.\n" +
                    "• Kullanım Alanları: Hassas makine kızakları, takım tezgahı milleri ve yatak muyluları."
            }
            p.contains("von mises") || p.contains("eşdeğer gerilme") -> {
                "Von Mises Eşdeğer Gerilme Kriteri:\n\n" +
                    "σ_eş = √(σ_b² + 3·τ²)\n" +
                    "• σ_b = Eğilme gerilmesi (Mb / Wb)\n" +
                    "• τ = Burulma kayma gerilmesi (T / Wp)\n" +
                    "• Emniyet Şartı: σ_eş ≤ Re / s"
            }
            p.contains("4140") || p.contains("c45") -> {
                "4140 (42CrMo4) ile C45 (1.1191) Karşılaştırması:\n\n" +
                    "1. C45: %0.45 C karbonlu ıslah çeliği; akma ~370-490 MPa, orta yükteki miller ve kamalar.\n" +
                    "2. 4140: Cr-Mo alaşımlı ıslah çeliği; ıslahlı akma 750-900 MPa, yüksek torklu şaft ve ağır dişliler."
            }
            p.contains("darcy") || p.contains("basınç kaybı") -> {
                "Darcy-Weisbach Basınç Kaybı Formülü:\n\nhf = f × (L / d) × (v² / 2g)\n" +
                    "Laminer akışta (Re < 2300) f = 64/Re, türbülanslı akışta Haaland/Colebrook denklemi kullanılır."
            }
            p.contains("silindir") || p.contains("itme") || p.contains("çekme") -> {
                "Silindir Kuvveti:\n\n• İtme: F_itme = P × (π·D² / 4)\n• Çekme: F_çekme = P × (π·(D² - d²) / 4)"
            }
            p.contains("akümülatör") || p.contains("p0") -> {
                "DIN 24552 Akümülatör Ön Dolum Basıncı:\n\n• P0 ≤ 0.9 × P1 (enerji depolama 0.9·P1, darbe sönümleme 0.6–0.8·P1)."
            }
            else -> null
        }
    }

    override fun onCleared() {
        _uiState.value.photos.forEach { PartImageProcessor.deleteTemporaryPhoto(it) }
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val bearingRepository: BearingCatalogRepository?,
        private val sealRepository: SealCatalogRepository?,
        private val aiConversationRepository: AiConversationRepository? = null,
        private val noteRepository: NoteRepository? = null,
        private val calculationRepository: CalculationRepository? = null,
        private val favoriteRepository: FavoriteRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val connectivity = AndroidNetworkConnectivityChecker(context.applicationContext)
            val gateway = FirebasePartVisionGateway(connectivityChecker = connectivity)
            return PartRecognitionViewModel(
                gateway = gateway,
                connectivityChecker = connectivity,
                bearingRepository = bearingRepository,
                sealRepository = sealRepository,
                aiConversationRepository = aiConversationRepository,
                noteRepository = noteRepository,
                calculationRepository = calculationRepository,
                favoriteRepository = favoriteRepository
            ) as T
        }
    }
}
