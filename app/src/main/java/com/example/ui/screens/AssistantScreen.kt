package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.membership.AiCapacityConfig
import com.example.data.repository.AiConversationRepository
import com.example.data.repository.BearingCatalogRepository
import com.example.data.repository.CalculationRepository
import com.example.data.repository.FavoriteRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.SealCatalogRepository
import com.example.domain.docanalysis.DocModuleTransferProposal
import com.example.domain.docanalysis.FirebaseTechDocumentVisionGateway
import com.example.domain.docanalysis.MlKitDocumentOcrService
import com.example.domain.docanalysis.TechDocumentUiState
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.domain.recognition.AndroidNetworkConnectivityChecker
import com.example.domain.recognition.FirebasePartVisionGateway
import com.example.domain.recognition.MechanicalPartTaxonomy
import com.example.ui.components.KaplanBrandWordmark
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen

@Composable
fun AssistantScreen(
    onNavigateBack: () -> Unit,
    bearingCatalogRepository: BearingCatalogRepository? = null,
    sealCatalogRepository: SealCatalogRepository? = null,
    partViewModel: PartRecognitionViewModel? = null,
    techDocViewModel: TechDocumentViewModel? = null,
    onNavigateToRoute: (String) -> Unit = {},
    onTransferDocProposal: (DocModuleTransferProposal) -> Unit = {},
    initialModeTab: Int = 0,
    canUseCloudAi: (() -> String?)? = null,
    onAiTelemetryEvent: ((feature: String, status: String, latencyMs: Long, summary: String, errorMessage: String?) -> Unit)? = null,
    prefillQuestion: String? = null,
    onPrefillConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
    aiConversationRepository: AiConversationRepository? = null,
    noteRepository: NoteRepository? = null,
    calculationRepository: CalculationRepository? = null,
    favoriteRepository: FavoriteRepository? = null,
    currentOwnerUid: String? = null,
    aiCapacityConfig: AiCapacityConfig = AiCapacityConfig()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val layoutInfo = LocalKaplanLayoutInfo.current

    val vmStoreOwner = LocalViewModelStoreOwner.current
    val resolvedViewModel = partViewModel ?: if (vmStoreOwner != null) {
        viewModel(
            viewModelStoreOwner = vmStoreOwner,
            factory = PartRecognitionViewModel.Factory(
                context = context,
                bearingRepository = bearingCatalogRepository,
                sealRepository = sealCatalogRepository,
                aiConversationRepository = aiConversationRepository,
                noteRepository = noteRepository,
                calculationRepository = calculationRepository,
                favoriteRepository = favoriteRepository
            )
        )
    } else {
        remember(bearingCatalogRepository, sealCatalogRepository, aiConversationRepository, noteRepository, calculationRepository, favoriteRepository) {
            val conn = AndroidNetworkConnectivityChecker(context.applicationContext)
            PartRecognitionViewModel(
                gateway = FirebasePartVisionGateway(conn),
                connectivityChecker = conn,
                bearingRepository = bearingCatalogRepository,
                sealRepository = sealCatalogRepository,
                aiConversationRepository = aiConversationRepository,
                noteRepository = noteRepository,
                calculationRepository = calculationRepository,
                favoriteRepository = favoriteRepository
            )
        }
    }

    val resolvedDocViewModel = techDocViewModel ?: if (vmStoreOwner != null) {
        viewModel(
            viewModelStoreOwner = vmStoreOwner,
            factory = TechDocumentViewModel.Factory(
                context = context,
                bearingRepository = bearingCatalogRepository,
                sealRepository = sealCatalogRepository
            )
        )
    } else {
        remember(bearingCatalogRepository, sealCatalogRepository) {
            val conn = AndroidNetworkConnectivityChecker(context.applicationContext)
            TechDocumentViewModel(
                gateway = FirebaseTechDocumentVisionGateway(conn),
                connectivityChecker = conn,
                ocrService = MlKitDocumentOcrService(),
                bearingRepository = bearingCatalogRepository,
                sealRepository = sealCatalogRepository
            )
        }
    }

    val state by resolvedViewModel.uiState.collectAsStateWithLifecycle()
    val docState by resolvedDocViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(currentOwnerUid) {
        resolvedViewModel.syncOwnerScope(currentOwnerUid)
    }

    LaunchedEffect(resolvedViewModel, resolvedDocViewModel, canUseCloudAi, onAiTelemetryEvent, docState.uiState) {
        resolvedViewModel.canUseCloudAi = canUseCloudAi
        resolvedViewModel.onAiTelemetryEvent = onAiTelemetryEvent
        resolvedDocViewModel.canUseCloudAi = canUseCloudAi
        resolvedDocViewModel.onAiTelemetryEvent = onAiTelemetryEvent
        resolvedViewModel.activeDocumentSummaryProvider = {
            (docState.uiState as? TechDocumentUiState.Success)?.let { succ ->
                val a = succ.analysis
                "${succ.document.fileName} (${a.docType.label}) | Parça/Başlık: ${a.partNameOrTitle} | Özet: ${a.aiTechnicalSummary}"
            }
        }
    }

    var activeTab by rememberSaveable(initialModeTab) { mutableIntStateOf(initialModeTab.coerceIn(0, 2)) }
    LaunchedEffect(initialModeTab) {
        activeTab = initialModeTab.coerceIn(0, 2)
    }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showCapacityDialog by remember { mutableStateOf(false) }
    var userMessageInput by remember { mutableStateOf("") }
    LaunchedEffect(prefillQuestion) {
        if (!prefillQuestion.isNullOrBlank()) {
            userMessageInput = prefillQuestion
            activeTab = 0
            onPrefillConsumed()
        }
    }

    LaunchedEffect(state.actionStatusMessage) {
        state.actionStatusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            resolvedViewModel.clearActionStatusMessage()
        }
    }

    val activeQuickQuestions = remember(state.activeAnalysis, state.selectedDiscipline) {
        if (state.activeAnalysis != null) {
            MechanicalPartTaxonomy.followUpQuestions
        } else {
            quickPromptsForDiscipline(state.selectedDiscipline)
        }
    }

    LaunchedEffect(state.chatMessages.size, activeTab) {
        if (activeTab == 0 && state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    KaplanCarbonBackdrop(modifier = modifier.imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "KAPLAN AI Asistanı",
                subtitle = "KAPLAN AI • ÇOK DİSİPLİNLİ MÜHENDİSLİK",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // 6 AI Processing Category Tabs
            LazyRow(
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = if (layoutInfo.isCompact) 3.dp else 6.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0B0E))
            ) {
                val categories = listOf(
                    Triple("Sohbet", Icons.Default.Forum, 0),
                    Triple("Hesaplama Yardımı", Icons.Default.Build, 0),
                    Triple("Tasarım Önerisi", Icons.Default.Category, 0),
                    Triple("Standart Bilgisi", Icons.Default.MenuBook, 0),
                    Triple("Malzeme Önerisi", Icons.Default.Layers, 0),
                    Triple("Çizim Analizi", Icons.Default.Description, 2)
                )
                items(categories) { (label, icon, targetTab) ->
                    val isSelected = (targetTab == 2 && activeTab == 2) || (targetTab == 0 && activeTab == 0 && label == "Sohbet") || (targetTab == 0 && activeTab == 0 && label != "Sohbet")
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected && label == "Sohbet") KaplanOrangePrimary else Color(0xFF17191F)
                        ),
                        border = BorderStroke(
                            1.3.dp,
                            if (isSelected && label == "Sohbet") Color(0xFFFFD54F) else Color(0xFF2D3139)
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = if (layoutInfo.isCompact) 44.dp else 56.dp)
                            .clickable {
                                if (targetTab == 2) activeTab = 2
                                else {
                                    activeTab = 0
                                    userMessageInput = when (label) {
                                        "Hesaplama Yardımı" -> "Bir milin burulma momentine göre gerekli çapını hesaplar mısın?"
                                        "Tasarım Önerisi" -> "Dişli kutusu tasarımı için önerileriniz nelerdir?"
                                        "Standart Bilgisi" -> "ISO ve DIN standartları hakkında bilgi ver."
                                        "Malzeme Önerisi" -> "Mil imalatı için C45 çeliği özellikleri nelerdir?"
                                        else -> ""
                                    }
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected && label == "Sohbet") Color(0xFF060709) else KaplanOrangePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = if (isSelected && label == "Sohbet") Color(0xFF060709) else Color(0xFFE5E7EB),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

        if (activeTab == 2) {
            TechDocumentSection(
                state = docState,
                onSelectDocumentUri = { uri -> resolvedDocViewModel.loadDocumentFromUri(context, uri) },
                onStartPageChanged = { pageText -> resolvedDocViewModel.updateStartPageInput(pageText) },
                onAnalyzeClick = { resolvedDocViewModel.analyzeCurrentDocument() },
                onClearDocument = { resolvedDocViewModel.clearDocument(context) },
                onRequestModuleTransfer = { proposal -> resolvedDocViewModel.requestModuleTransfer(proposal) },
                onConfirmModuleTransfer = {
                    resolvedDocViewModel.confirmModuleTransfer { approvedProposal ->
                        onTransferDocProposal(approvedProposal)
                    }
                },
                onDismissModuleTransfer = { resolvedDocViewModel.dismissModuleTransfer() },
                onExportPdf = { resolvedDocViewModel.exportAnalysisToPdf(context) },
                modifier = Modifier.weight(1f)
            )
        } else if (activeTab == 1) {
            PartRecognitionSection(
                state = state,
                onAddPickerUris = { uris, source, tempPath ->
                    resolvedViewModel.addUrisFromPicker(context, uris, source, tempPath)
                },
                onRemovePhoto = { id -> resolvedViewModel.removePhoto(id) },
                onClearPhotos = { resolvedViewModel.clearAllPhotos(context) },
                onUserNotesChanged = { notes -> resolvedViewModel.updateUserNotes(notes) },
                onAnalyzeClick = { resolvedViewModel.analyzeSelectedPhotos() },
                onDimensionsChanged = { dims -> resolvedViewModel.updateDimensionsInput(dims) },
                onApplyDimensions = { resolvedViewModel.applyDimensionsToCatalogMatch() },
                onOpenTargetModule = { route -> onNavigateToRoute(route) },
                onExportPdf = { resolvedViewModel.exportAnalysisToPdf(context) },
                onAskInChat = {
                    resolvedViewModel.sendAnalysisSummaryToChat()
                    activeTab = 0
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            AiWorkspaceHeaderBar(
                isOnline = state.isOnline,
                activeProjectTitle = state.activeProjectTitle,
                conversationCount = state.conversations.size,
                onNewChat = { resolvedViewModel.startNewChat() },
                onOpenHistory = { showHistoryDialog = true },
                aiServiceEnabled = aiCapacityConfig.aiServiceEnabled,
                onOpenCapacityInfo = { showCapacityDialog = true }
            )

            AiDisciplineSelectorBar(
                selectedDiscipline = state.selectedDiscipline,
                isAutoMode = state.isAutoDisciplineMode,
                detectedReason = state.lastDetectedDisciplineReason,
                onSelectAuto = { resolvedViewModel.enableAutoDisciplineMode() },
                onSelectDiscipline = { disc -> resolvedViewModel.setManualDiscipline(disc) }
            )

            // Active Visual Context Banner
            state.activeAnalysis?.let { activePart ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF17191F))
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = layoutInfo.singleColumnMaxWidth)
                            .fillMaxWidth()
                            .testTag("p4_chat_active_context_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aktif Görsel Bağlam: ${activePart.partName}",
                                color = KaplanSuccessGreen,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activePart.categoryGroup} • ${if (activePart.productCodes.isEmpty()) "Kod yok" else activePart.productCodes.joinToString(", ")}",
                                color = KaplanMetallicGray,
                                fontSize = 10.5.sp
                            )
                        }
                        TextButton(
                            onClick = { activeTab = 1 },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Sonuç", color = KaplanOrangePrimary, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = { resolvedViewModel.clearActivePartContext() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Aktif görsel bağlamını kapat",
                                tint = KaplanMetallicGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Active Technical Document Context Banner
            (docState.uiState as? TechDocumentUiState.Success)?.let { docSucc ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF17191F))
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = layoutInfo.singleColumnMaxWidth)
                            .fillMaxWidth()
                            .testTag("p5_chat_active_doc_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aktif Teknik Belge Bağlamı: ${docSucc.document.fileName}",
                                color = KaplanOrangePrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${docSucc.analysis.docType.label} • ${docSucc.analysis.partNameOrTitle}",
                                color = KaplanMetallicGray,
                                fontSize = 10.5.sp
                            )
                        }
                        TextButton(
                            onClick = { activeTab = 2 },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Belgeye Git", color = KaplanOrangePrimary, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Messages List
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.chatMessages.size <= 1) {
                        item(key = "kaplan_ai_hero_header") {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 16.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    KaplanOrangePrimary.copy(alpha = 0.28f),
                                                    Color(0xFF111317)
                                                )
                                            )
                                        )
                                        .border(1.4.dp, KaplanOrangePrimary.copy(alpha = 0.85f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_cat_ai),
                                        contentDescription = "KAPLAN AI",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                Text(
                                    text = "KAPLAN AI",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Mühendislik Asistanı",
                                    color = KaplanOrangePrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF17191F))
                                        .border(1.dp, Color(0xFF3C414D), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Merhaba!\nSize nasıl yardımcı olabilirim?",
                                        color = Color(0xFFE5E7EB),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        }
                    }

                    items(state.chatMessages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(msg.text))
                                Toast.makeText(context, "Cevap panoya kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            onOpenEngineModule = onNavigateToRoute,
                            onSaveEngineToHistory = { resolvedViewModel.confirmSaveEngineResultToHistory(msg.id) },
                            onSaveEngineToFavorites = { resolvedViewModel.confirmSaveEngineResultToFavorites(msg.id) },
                            onExportToNotes = { resolvedViewModel.exportMessageToNotes(msg.id) },
                            onExportToPdf = { resolvedViewModel.exportMessageToTechnicalPdf(context, msg.id, true) }
                        )
                    }

                    if (state.isChatLoading) {
                        item(key = "chat_loading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("p4_chat_loading"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = KaplanOrangePrimary
                                )
                                Text(
                                    text = "KAPLAN AI (${shortDisciplineLabel(state.selectedDiscipline)}) yanıt hazırlıyor...",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    state.chatError?.let { errMsg ->
                        item(key = "chat_error") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                                border = BorderStroke(1.dp, KaplanErrorRed.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("p4_chat_error_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = errMsg,
                                        color = Color(0xFFFECACA),
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { resolvedViewModel.retryLastChatQuestion() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = KaplanOrangePrimary),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_chat_retry")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tekrar Dene", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Suggestion Chips
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0B0E)),
                contentAlignment = Alignment.Center
            ) {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeQuickQuestions) { q ->
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF1D2028), Color(0xFF111317))
                                    )
                                )
                                .border(1.1.dp, KaplanOrangePrimary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .clickable(enabled = !state.isChatLoading) {
                                    resolvedViewModel.askAiChat(q)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = q,
                                color = Color(0xFFE5E7EB),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bottom Input Composer + Photo + PDF/Doc Attach + Orange Send
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF060709))
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { activeTab = 1 },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF17191F))
                            .border(1.dp, Color(0xFF3C414D), CircleShape)
                            .testTag("btn_chat_open_photo_recognition")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Fotoğraf ekle ve parça analizi aç",
                            tint = Color(0xFFD4D8DF),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = { activeTab = 2 },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF17191F))
                            .border(1.dp, Color(0xFF3C414D), CircleShape)
                            .testTag("btn_chat_open_doc_analysis")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Teknik PDF veya şema belgesi ekle",
                            tint = Color(0xFFD4D8DF),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    OutlinedTextField(
                        value = userMessageInput,
                        onValueChange = { userMessageInput = it },
                        placeholder = {
                            Text(
                                text = if (state.activeAnalysis != null) {
                                    "Görsel analiz hakkında soru sorun..."
                                } else {
                                    "Sorunuzu yazın..."
                                },
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary).let {
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF17191F),
                                unfocusedContainerColor = Color(0xFF111317),
                                focusedBorderColor = KaplanOrangePrimary,
                                unfocusedBorderColor = KaplanOrangePrimary.copy(alpha = 0.55f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = KaplanOrangePrimary
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_assistant_message")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            val trimmed = userMessageInput.trim()
                            if (trimmed.isNotEmpty() && !state.isChatLoading) {
                                userMessageInput = ""
                                resolvedViewModel.askAiChat(trimmed)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFFB74D), KaplanOrangePrimary, Color(0xFFE66000))
                                )
                            )
                            .border(1.dp, Color(0xFFFFE082), CircleShape)
                            .testTag("btn_send_assistant")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gönder",
                            tint = Color(0xFF080B10),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        }
    }

    if (showHistoryDialog) {
        AiConversationHistoryDialog(
            conversations = state.conversations,
            activeConversationUuid = state.activeConversationUuid,
            currentProjectTitle = state.activeProjectTitle,
            onDismiss = { showHistoryDialog = false },
            onCreateProjectChat = { proj ->
                resolvedViewModel.startNewChat(projectTitle = proj)
            },
            onSelectConversation = { convUuid ->
                resolvedViewModel.loadConversation(convUuid)
            },
            onDeleteConversation = { convUuid ->
                resolvedViewModel.deleteConversation(convUuid)
            },
            onRenameConversation = { convUuid, newTitle, newProj ->
                resolvedViewModel.renameConversation(convUuid, newTitle, newProj)
            }
        )
    }

    if (showCapacityDialog) {
        AiServiceCapacityDialog(
            aiCapacityConfig = aiCapacityConfig,
            isOnline = state.isOnline,
            onDismiss = { showCapacityDialog = false }
        )
    }
}

@Composable
private fun ModeTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val bg = if (selected) KaplanOrangePrimary else Color(0xFF111317)
    val borderColor = if (selected) Color(0xFFFFD54F) else Color(0xFF2D3139)
    val contentTint = if (selected) Color(0xFF060709) else Color(0xFFD4D8DF)
    val iconTint = if (selected) Color(0xFF060709) else KaplanOrangePrimary
    if (layoutInfo.isUltraNarrowPhone || (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont)) {
        Column(
            modifier = modifier
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = contentTint,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    } else {
        Row(
            modifier = modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = contentTint,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onCopy: () -> Unit,
    onOpenEngineModule: (String) -> Unit = {},
    onSaveEngineToHistory: () -> Unit = {},
    onSaveEngineToFavorites: () -> Unit = {},
    onExportToNotes: () -> Unit = {},
    onExportToPdf: () -> Unit = {}
) {
    val isUser = message.isUser
    val layoutInfo = LocalKaplanLayoutInfo.current
    val maxBubbleWidth = (layoutInfo.availableWidth * 0.86f).coerceIn(220.dp, 620.dp)
    val discTitle = PlatformModuleRegistry.findDisciplineById(message.disciplineId)?.titleTr
        ?: "Mühendislik"
    val isWelcomeBanner = message.id == "kaplan_welcome_banner"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser && !layoutInfo.isUltraNarrowPhone) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_kaplan_logo),
                    contentDescription = "KAPLAN MEKANİK PRO Resmi Logosu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Card(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 2.dp,
                bottomEnd = if (isUser) 2.dp else 14.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) Color(0xFF1D2028) else Color(0xFF111317)
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) KaplanOrangePrimary.copy(alpha = 0.65f) else Color(0xFF2D3139)
            ),
            modifier = Modifier.widthIn(max = maxBubbleWidth)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KAPLAN AI • $discTitle",
                                color = KaplanOrangePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                            if (!isWelcomeBanner) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = KaplanOrangePrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.padding(top = 3.dp)
                                ) {
                                    Text(
                                        text = if (message.verifiedEngineBundle != null) {
                                            "MOTOR + AI AYRIMI"
                                        } else {
                                            "KAPLAN AI DEĞERLENDİRME"
                                        },
                                        color = KaplanOrangePrimary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("result_origin_ai_badge")
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Kopyala",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                message.verifiedEngineBundle?.let { bundle ->
                    VerifiedEngineCalculationCard(
                        bundle = bundle,
                        isSavedToHistory = message.isSavedToCalcHistory,
                        isSavedToFavorites = message.isSavedToFavorites,
                        onOpenModule = { onOpenEngineModule(bundle.targetRoute) },
                        onSaveHistory = onSaveEngineToHistory,
                        onSaveFavorite = onSaveEngineToFavorites
                    )
                }

                if (!isUser && message.verifiedEngineBundle != null) {
                    HorizontalDivider(color = KaplanBorderGray)
                    Text(
                        text = "KAPLAN AI DEĞERLENDİRME & YORUM",
                        color = KaplanOrangePrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.White,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                )

                if (!isUser && !isWelcomeBanner) {
                    HorizontalDivider(color = KaplanBorderGray.copy(alpha = 0.6f))
                    AiMessageExportActionsRow(
                        isSavedToNotes = message.isSavedToNotes,
                        onExportToNotes = onExportToNotes,
                        onExportToPdf = onExportToPdf
                    )
                }
            }
        }
    }
}

private fun quickPromptsForDiscipline(discipline: EngineeringDiscipline): List<String> = when (discipline) {
    EngineeringDiscipline.MECHANICAL -> listOf(
        "50 mm H7/g6 geçme toleransı nedir?",
        "15 kW 1450 rpm mil torku hesapla",
        "Von Mises gerilmesi formülü nedir?",
        "4140 çeliği ile C45 farkı nedir?"
    )
    EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> listOf(
        "22 kW 3 faz 400V motor için 45 metre kablo kesiti",
        "230V 10 ohm akım ve güç hesapla",
        "IEC 60364 gerilim düşümü sınırı nedir?"
    )
    EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> listOf(
        "100 mm silindir 160 bar itme ve çekme kuvveti",
        "63 mm silindir 200 mm strok 6 bar 15 çevrim hava tüketimi",
        "10 m3/h su 4 bar ΔP oransal valf Kv hesapla",
        "25 m3/h debi 45 mss pompa gücü hesapla",
        "Darcy-Weisbach formülü nasıl uygulanır?"
    )
    EngineeringDiscipline.AUTOMATION_CONTROL -> listOf(
        "12 mA 0-10 bar sensör değeri kaç bar?",
        "1024 PPR encoder 1500 rpm frekansı nedir?",
        "PID kontrol Kp Ki Kd ayarı nasıl yapılır?"
    )
    EngineeringDiscipline.MANUFACTURING_PRODUCTION -> listOf(
        "CNC freze Ø20 Vc=180 m/dk devir ve ilerleme",
        "3 mm S235 sac büküm V-kalıp ve tonaj hesabı",
        "Taylor takım ömrü formülü nedir?"
    )
    EngineeringDiscipline.MAINTENANCE_RELIABILITY -> listOf(
        "2000 saat çalışma 4 arıza 8 saat onarım MTBF",
        "ISO 10816 titreşim sınırları nelerdir?",
        "BPFO ve BPFI rulman arıza frekansı nedir?"
    )
    EngineeringDiscipline.CIVIL_STRUCTURAL -> listOf(
        "IPE 200 profil kesit özellikleri",
        "6 metre basit kiriş 12 kN/m yayılı yük hesabı",
        "TS 500 döşeme kalınlığı ön boyut kuralı"
    )
    EngineeringDiscipline.SHARED_ENGINEERING_TOOLS,
    EngineeringDiscipline.KAPLAN_AI -> listOf(
        "100 bar kaç psi?",
        "25 °C kaç K?",
        "4140 çeliği akma dayanımı özellikleri"
    )
}
