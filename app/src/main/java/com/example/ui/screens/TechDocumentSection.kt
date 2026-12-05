package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.docanalysis.DocModuleTransferProposal
import com.example.domain.docanalysis.LoadedTechDocument
import com.example.domain.docanalysis.MaterialVerificationStatus
import com.example.domain.docanalysis.TechDocCatalogCrossMatch
import com.example.domain.docanalysis.TechDocumentAnalysisResult
import com.example.domain.docanalysis.TechDocumentUiState
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.ResponsiveCalculatorLayout
import com.example.ui.components.ResponsiveTwoColumnPair
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber

@Composable
fun TechDocumentSection(
    state: TechDocumentScreenState,
    onSelectDocumentUri: (Uri) -> Unit,
    onStartPageChanged: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onClearDocument: () -> Unit,
    onRequestModuleTransfer: (DocModuleTransferProposal) -> Unit,
    onConfirmModuleTransfer: () -> Unit,
    onDismissModuleTransfer: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSelectDocumentUri(uri)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSelectDocumentUri(uri)
    }

    // User Confirmation Dialog BEFORE transferring document values into any calculation module
    state.pendingApprovalProposal?.let { proposal ->
        AlertDialog(
            onDismissRequest = onDismissModuleTransfer,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 540.dp),
            containerColor = KaplanDarkSurface,
            title = {
                Text(
                    text = "Modüle Veri Aktarım Onayı",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("p5_transfer_confirm_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Belgeden çıkarılan aşağıdaki değerler '${proposal.targetModuleName}' modülüne aktarılacaktır. Lütfen doğruluğunu onaylayın:",
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Kaynak: Sayfa ${proposal.sourcePageNumber} (${proposal.drawingZone})",
                        color = KaplanOrangePrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(KaplanAnthracite)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        proposal.extractedParameters.forEach { (k, v) ->
                            Text(
                                text = "• $k: $v",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Text(
                        text = "Not: Onayınız olmadan hiçbir hesaplama girişi değiştirilmez.",
                        color = KaplanWarningAmber,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmModuleTransfer,
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanSuccessGreen, contentColor = KaplanAnthracite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_p5_confirm_transfer")
                ) {
                    Text("Onayla ve Modüle Git", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissModuleTransfer,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_p5_cancel_transfer")
                ) {
                    Text("İptal", color = KaplanMetallicGray)
                }
            }
        )
    }

    val isBusy = state.isPreparingDocument ||
        state.uiState is TechDocumentUiState.PreparingDocument ||
        state.uiState is TechDocumentUiState.Analyzing

    ResponsiveCalculatorLayout(
        modifier = modifier,
        leftWeight = 0.92f,
        rightWeight = 1.18f,
        leftContent = {
            item(key = "p5_step_upload") {
                KaplanMetallicCard(
                    accentColor = KaplanOrangePrimary,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "P5 – TEKNİK BELGE VE ÇİZİM ANALİZİ",
                            color = KaplanOrangePrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. Teknik Çizim veya PDF Katalog Yükle",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Desteklenen biçimler: PDF (çok sayfalı), PNG, JPG, JPEG. Maksimum boyut 20 MB; tek seferde en fazla 8 sayfa analiz edilir.",
                            color = KaplanMetallicGray,
                            fontSize = 11.5.sp
                        )

                        ResponsiveTwoColumnPair(
                            first = { mod ->
                                Button(
                                    onClick = {
                                        filePickerLauncher.launch(arrayOf("*/*"))
                                    },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KaplanOrangePrimary,
                                        contentColor = Color(0xFF060709)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = mod
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_p5_pick_pdf")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PDF / Dosya Seç", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            },
                            second = { mod ->
                                OutlinedButton(
                                    onClick = {
                                        imagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF525866)),
                                    modifier = mod
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_p5_pick_image")
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Çizim Görseli (PNG/JPG)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                }
                            }
                        )

                        OutlinedTextField(
                            value = state.startPageInput,
                            onValueChange = onStartPageChanged,
                            label = { Text("Başlangıç Sayfa No (Çok Sayfalı PDF)", fontSize = 11.5.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p5_input_start_page")
                        )

                        Text(
                            text = "CAD Dosyaları (DWG / DXF / STEP): Doğrudan CAD çekirdeği bulunmadığından lütfen teknik çizimi PDF veya PNG/JPG olarak dışa aktarınız.",
                            color = KaplanMetallicGray,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            state.loadedDocument?.let { doc ->
                item(key = "p5_step_loaded_doc") {
                    LoadedDocumentPreviewCard(
                        doc = doc,
                        isBusy = isBusy,
                        onAnalyzeClick = onAnalyzeClick,
                        onClearClick = onClearDocument
                    )
                }
            }
        },
        rightContent = {
            item(key = "p5_result_panel") {
                when (val s = state.uiState) {
                    is TechDocumentUiState.Idle -> {
                        KaplanMetallicCard(
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p5_idle_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Teknik Belge & GD&T İnceleme Merkezi",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• Teknik resim anteti, ölçüler, delik/kama kanalları, yüzey pürüzlülüğü (Ra) ve kaynak sembollerini ayıklar.\n" +
                                        "• ISO 286 boyutsal geçmeler ve ISO 1101 GD&T geometrik toleranslarını sayfa referansıyla yorumlar.\n" +
                                        "• Belirtilen malzemeyi Malzeme Kütüphanesi (C45, 42CrMo4, S355J2, AISI 304 vb.) ile doğrular.\n" +
                                        "• Katalog PDF'lerinden rulman/keçe/dişli/kasnak verilerini çıkarır; hesaplama modüllerine aktarım için sizden onay ister.",
                                    color = KaplanMetallicGray,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    is TechDocumentUiState.PreparingDocument, is TechDocumentUiState.Analyzing -> {
                        val label = when (s) {
                            is TechDocumentUiState.PreparingDocument -> "${s.fileName} hazırlanıyor (PDF + OCR)..."
                            is TechDocumentUiState.Analyzing -> "${s.fileName} (${s.pageCount} sayfa) yapay zekâ ile analiz ediliyor..."
                            else -> ""
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                            border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p5_loading_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = KaplanOrangePrimary)
                                Text(text = label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Gömülü PDF metinleri, ham OCR blokları ve sayfa çizimleri inceleniyor.",
                                    color = KaplanMetallicGray,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    is TechDocumentUiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                            border = BorderStroke(1.2.dp, KaplanErrorRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p5_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            s.isUnsupportedFormat -> "Desteklenmeyen Dosya Formatı"
                                            s.isNetworkError -> "Bağlantı Hatası"
                                            else -> "Belge Analiz Hatası"
                                        },
                                        color = KaplanErrorRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(text = s.message, color = Color(0xFFFECACA), fontSize = 12.sp, lineHeight = 17.sp)
                                if (s.canRetry) {
                                    Button(
                                        onClick = onAnalyzeClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KaplanOrangePrimary,
                                            contentColor = Color(0xFF060709)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("btn_p5_retry")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    is TechDocumentUiState.Success -> {
                        TechDocumentAnalysisResultView(
                            doc = s.document,
                            analysis = s.analysis,
                            catalogMatches = s.catalogMatches,
                            onRequestModuleTransfer = onRequestModuleTransfer,
                            onExportPdf = onExportPdf
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun LoadedDocumentPreviewCard(
    doc: LoadedTechDocument,
    isBusy: Boolean,
    onAnalyzeClick: () -> Unit,
    onClearClick: () -> Unit
) {
    var showRawOcr by remember { mutableStateOf(false) }

    KaplanMetallicCard(
        accentColor = KaplanOrangePrimary,
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("p5_loaded_doc_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = doc.fileName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        val sizeKb = (doc.fileSizeBytes / 1024L).coerceAtLeast(1L)
                        Text(
                            text = "${doc.format.label} • $sizeKb KB • Sayfa ${doc.analyzedStartPage}–${doc.analyzedEndPage} / ${doc.totalPageCount}",
                            color = KaplanMetallicGray,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_p5_clear")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Belgeyi kaldır", tint = KaplanMetallicGray)
                }
            }

            if (doc.hasLowResolutionPages()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanWarningAmber.copy(alpha = 0.14f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = doc.pages.firstOrNull { it.lowResolutionWarning != null }?.lowResolutionWarning
                            ?: "Düşük çözünürlüklü sayfa tespit edildi.",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp
                    )
                }
            }

            val withBitmaps = doc.pages.filter { it.bitmap != null }
            if (withBitmaps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    withBitmaps.forEach { p ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = p.bitmap!!.asImageBitmap(),
                                contentDescription = "Sayfa ${p.pageNumber}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp, 88.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text("S.${p.pageNumber}", color = KaplanMetallicGray, fontSize = 10.sp)
                        }
                    }
                }
            }

            TextButton(
                onClick = { showRawOcr = !showRawOcr },
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("btn_p5_toggle_ocr")
            ) {
                Text(
                    text = if (showRawOcr) "Ham OCR & PDF Metin Katmanını Gizle" else "Ham OCR & PDF Metin Kanıtını Göster",
                    color = KaplanOrangePrimary,
                    fontSize = 11.5.sp
                )
            }

            if (showRawOcr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanAnthracite)
                        .padding(10.dp)
                        .testTag("p5_raw_ocr_box"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DOĞRUDAN OKUNAN METİN (OCR + PDF KATMANI — YORUMSUZ HAM VERİ)",
                        color = KaplanOrangePrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    doc.pages.forEach { page ->
                        val evidence = page.combinedRawTextEvidence()
                        Text(
                            text = if (evidence.isNotBlank()) evidence.take(900) else "Sayfa ${page.pageNumber}: ${page.ocrEngineNote}",
                            color = Color(0xFFD4D8DF),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            KaplanOrangeActionButton(
                text = "2. Teknik Belgeyi Analiz Et",
                onClick = onAnalyzeClick,
                enabled = !isBusy,
                icon = Icons.Default.AutoAwesome,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_p5_analyze")
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Belgeler geçici önbellekte işlenir ve izinsiz paylaşılmaz.",
                    color = KaplanMetallicGray,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun TechDocumentAnalysisResultView(
    doc: LoadedTechDocument,
    analysis: TechDocumentAnalysisResult,
    catalogMatches: TechDocCatalogCrossMatch,
    onRequestModuleTransfer: (DocModuleTransferProposal) -> Unit,
    onExportPdf: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("p5_result_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header & Disclaimer Card
        KaplanMetallicCard(
            accentColor = KaplanOrangePrimary,
            cornerRadius = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("YAPAY ZEKÂ TEKNİK BELGE ANALİZİ", color = KaplanOrangePrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                Text(analysis.partNameOrTitle, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Dosya: ${doc.fileName} • Resim/Doküman No: ${analysis.drawingNumber}",
                    color = KaplanMetallicGray,
                    fontSize = 11.5.sp
                )
                Text(
                    text = "Tür: ${analysis.docType.label} • Sayfa ${doc.analyzedStartPage}–${doc.analyzedEndPage} / ${doc.totalPageCount}",
                    color = Color(0xFFD4D8DF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(color = KaplanBorderGray)
                Text(analysis.aiTechnicalSummary, color = Color(0xFFE5E7EB), fontSize = 12.sp, lineHeight = 17.sp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KaplanAnthracite)
                        .padding(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = KaplanWarningAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(analysis.disclaimerNote, color = KaplanMetallicGray, fontSize = 10.5.sp)
                }
            }
        }

        // 2. Material Verification Card
        Card(
            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
            border = BorderStroke(0.8.dp, KaplanBorderGray),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("p5_material_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MALZEME & ISIL İŞLEM ANALİZİ", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Okunan Malzeme: ${analysis.materialRawText}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Isıl İşlem / Sertlik: ${analysis.heatTreatmentAndHardness}", color = KaplanMetallicGray, fontSize = 11.5.sp)

                val ver = analysis.materialVerification
                if (ver != null) {
                    val isVerified = ver.verificationStatus == MaterialVerificationStatus.VERIFIED_IN_LIBRARY
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isVerified) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isVerified) KaplanSuccessGreen else KaplanWarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ver.verificationStatus.label,
                            color = if (isVerified) KaplanSuccessGreen else KaplanWarningAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ver.matchedLibraryMaterial?.let { m ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("${m.name} (${m.standardNorm})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Akma (Rp0.2): ${m.yieldStrength} MPa • Çekme (Rm): ${m.tensileStrength} MPa • E: ${m.elasticModulus} GPa",
                                color = Color(0xFFD4D8DF),
                                fontSize = 11.sp
                            )
                            Text("Sertlik: ${m.hardness} • Kaynak: ${m.standardSource}", color = KaplanMetallicGray, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }

        // 3. Dimensions & Threads Card
        if (analysis.dimensions.isNotEmpty() || analysis.threadSpecs.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                border = BorderStroke(0.8.dp, KaplanBorderGray),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("p5_dimensions_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ÇIKARILAN ÖLÇÜLER & DİŞ BİLGİLERİ", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    analysis.dimensions.forEach { d ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(d.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${d.rawValueText}${if (d.toleranceText.isNotBlank()) " (${d.toleranceText})" else ""}",
                                    color = KaplanOrangePrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Referans: Sayfa ${d.pageNumber} • ${d.drawingZone}",
                                color = KaplanMetallicGray,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    if (analysis.threadSpecs.isNotEmpty()) {
                        Text("Diş / Vida: ${analysis.threadSpecs.joinToString(", ")}", color = Color(0xFFE5E7EB), fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 4. GD&T, Roughness & Welds Card
        if (analysis.gdtAndTolerances.isNotEmpty() || analysis.surfaceRoughness.isNotEmpty() || analysis.weldSymbols.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                border = BorderStroke(0.8.dp, KaplanBorderGray),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("p5_gdt_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TOLERANS, GD&T, YÜZEY & KAYNAK ANALİZİ", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    analysis.gdtAndTolerances.forEach { g ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${g.symbol} ${g.characteristic}: ${g.toleranceValueText}${if (g.datumReferences.isNotBlank()) " | Datum: ${g.datumReferences}" else ""}",
                                color = if (g.isUncertainFromImage) KaplanWarningAmber else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(g.meaningExplanation, color = Color(0xFFD4D8DF), fontSize = 11.sp)
                            Text(
                                text = "Standart: ${g.standardReference} • Sayfa ${g.pageNumber} (${g.drawingZone})${if (g.isUncertainFromImage) " • KESİN OKUNAMADI / TEYİT GEREKLİ" else ""}",
                                color = KaplanMetallicGray,
                                fontSize = 10.sp
                            )
                        }
                    }
                    analysis.surfaceRoughness.forEach { r ->
                        Text(
                            text = "• Yüzey Pürüzlülüğü: ${r.symbolOrRa} (${r.locationNote}) — ${r.standardReference} [S.${r.pageNumber}, ${r.drawingZone}]",
                            color = Color(0xFFE5E7EB),
                            fontSize = 11.sp
                        )
                    }
                    analysis.weldSymbols.forEach { w ->
                        Text(
                            text = "• Kaynak Sembolü: ${w.weldType} ${w.sizeOrLength} — ${w.standardReference} [S.${w.pageNumber}, ${w.drawingZone}]",
                            color = Color(0xFFE5E7EB),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // 5. Manufacturer Catalog Extraction & Cross-Match Card
        if (analysis.catalogEntries.isNotEmpty() || catalogMatches.hasAnyMatch()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                border = BorderStroke(0.8.dp, KaplanBorderGray),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("p5_catalog_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ÜRETİCİ KATALOG VERİLERİ & EŞLEŞMELER", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    analysis.catalogEntries.forEach { c ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(KaplanAnthracite)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "${c.manufacturer} ${c.productCode} (${c.partCategory})",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (c.dimensionsSummary.isNotBlank()) {
                                Text("Ölçüler: ${c.dimensionsSummary} | Malzeme: ${c.materialInfo}", color = Color(0xFFD4D8DF), fontSize = 11.sp)
                            }
                            val limits = listOfNotNull(
                                c.loadCapacityOrRating.takeIf { it.isNotBlank() }?.let { "Yük: $it" },
                                c.speedLimit.takeIf { it.isNotBlank() }?.let { "Devir: $it" },
                                c.operatingTemp.takeIf { it.isNotBlank() }?.let { "Sıcaklık: $it" },
                                c.pressureLimit.takeIf { it.isNotBlank() }?.let { "Basınç: $it" }
                            ).joinToString(" • ")
                            if (limits.isNotBlank()) {
                                Text(limits, color = Color(0xFFD4D8DF), fontSize = 10.5.sp)
                            }
                            Text("Referans: Sayfa ${c.pageNumber} • ${c.drawingZone}", color = KaplanMetallicGray, fontSize = 10.sp)
                        }
                    }

                    if (catalogMatches.matchedBearingCodes.isNotEmpty() || catalogMatches.matchedBearingDimensions.isNotEmpty()) {
                        Text(
                            text = "KAPLAN Rulman Kataloğu Doğrulaması: ${(catalogMatches.matchedBearingCodes.map { "${it.manufacturer} ${it.code}" } + catalogMatches.matchedBearingDimensions.map { "${it.bearing.manufacturer} ${it.bearing.code}" }).distinct().take(4).joinToString(", ")}",
                            color = KaplanSuccessGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (catalogMatches.matchedSealCodes.isNotEmpty() || catalogMatches.matchedSealDimensions.isNotEmpty()) {
                        Text(
                            text = "KAPLAN Keçe Kataloğu Doğrulaması: ${(catalogMatches.matchedSealCodes.map { "${it.manufacturer} ${it.code}" } + catalogMatches.matchedSealDimensions.map { "${it.seal.manufacturer} ${it.seal.code}" }).distinct().take(4).joinToString(", ")}",
                            color = KaplanSuccessGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 6. Uncertain / Unreadable Fields Warning Card
        if (analysis.uncertainOrUnreadableFields.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
                border = BorderStroke(0.9.dp, KaplanWarningAmber.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("p5_uncertain_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("BELİRSİZ / OKUNAMAYAN ALANLAR", color = KaplanWarningAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    analysis.uncertainOrUnreadableFields.forEach { warn ->
                        Text("• $warn", color = Color(0xFFFDE68A), fontSize = 11.sp)
                    }
                }
            }
        }

        // 7. User-Confirmed Module Integration & PDF Report Card
        Card(
            colors = CardDefaults.cardColors(containerColor = KaplanDarkSurface),
            border = BorderStroke(0.9.dp, KaplanBorderGray),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MODÜL AKTARIMI & PDF RAPORLAMA", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Çıkarılan veriler onayınız olmadan hiçbir hesaplama girişine yazılmaz.",
                    color = KaplanMetallicGray,
                    fontSize = 11.sp
                )

                analysis.moduleProposals.forEach { proposal ->
                    OutlinedButton(
                        onClick = { onRequestModuleTransfer(proposal) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF525866)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_p5_transfer_${proposal.targetRoute}")
                    ) {
                        Text(
                            text = "${proposal.targetModuleName} Modülüne Aktar (S.${proposal.sourcePageNumber})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(16.dp))
                    }
                }

                Button(
                    onClick = onExportPdf,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KaplanOrangePrimary,
                        contentColor = Color(0xFF060709)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_p5_export_pdf")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("KAPLAN AI Analiz Raporunu PDF Kaydet", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
    }
}
