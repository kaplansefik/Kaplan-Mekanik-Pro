package com.example.ui.screens.shared

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.db.CalculationEntity
import com.example.domain.pdf.PdfReportGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfReportPreviewScreen(
    record: CalculationEntity?,
    bundleTitle: String = "Mühendislik Raporu",
    userDisplayName: String = "Misafir Kullanıcı",
    onToggleFavorite: (suspend (CalculationEntity, Boolean) -> Unit)? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutInfo = LocalKaplanLayoutInfo.current

    var currentPage by remember { mutableIntStateOf(1) }
    val totalPages = 4
    var zoomPercent by remember { mutableIntStateOf(100) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    var isFavorited by remember(record?.id, record?.isFavorite) {
        mutableStateOf(record?.isFavorite == true)
    }

    // Customizable Report Settings state
    var companyHeader by remember { mutableStateOf("KAPLAN MEKANİK PRO") }
    var engineerName by remember(userDisplayName) {
        mutableStateOf(userDisplayName.ifBlank { "Misafir Kullanıcı" })
    }
    var technicalNoteText by remember {
        mutableStateOf(
            "Bu rapor ön hesaplama ve teknik doğrulama amaçlıdır. Nihai imalat ve montajda ilgili ISO/DIN/TS standartları ve yetkili mühendis onayı esas alınmalıdır."
        )
    }
    var showDisclaimerFooter by remember { mutableStateOf(true) }

    val reportTitle = record?.title?.ifBlank { bundleTitle } ?: bundleTitle
    val reportCategory = record?.category?.ifBlank { "Mühendislik" } ?: "Kayıt Seçilmedi"

    val dateStr = remember(record?.timestamp) {
        if (record != null) {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(record.timestamp))
        } else {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        }
    }
    val yearStr = remember(record?.timestamp) {
        SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(record?.timestamp ?: System.currentTimeMillis()))
    }
    val reportNumber = remember(record?.id, yearStr) {
        if (record != null) {
            "KMP-$yearStr-${record.id.toString().padStart(5, '0')}"
        } else {
            "KMP-$yearStr-BOS"
        }
    }

    val inputLines = remember(record?.inputSummary) {
        parseReportLines(record?.inputSummary.orEmpty())
    }
    val formulaLines = remember(record?.formulaUsed) {
        parseReportLines(record?.formulaUsed.orEmpty())
    }
    val stepLines = remember(record?.calculationSteps) {
        parseReportLines(record?.calculationSteps.orEmpty())
    }
    val resultLines = remember(record?.resultSummary) {
        parseReportLines(record?.resultSummary.orEmpty())
    }

    val pageSearchTexts = remember(
        reportTitle,
        reportCategory,
        reportNumber,
        dateStr,
        engineerName,
        inputLines,
        formulaLines,
        stepLines,
        resultLines,
        technicalNoteText
    ) {
        mapOf(
            1 to listOf(
                reportTitle,
                reportCategory,
                reportNumber,
                dateStr,
                engineerName,
                inputLines.joinToString(" ")
            ).joinToString("\n"),
            2 to listOf(
                formulaLines.joinToString(" "),
                stepLines.joinToString(" ")
            ).joinToString("\n"),
            3 to resultLines.joinToString("\n"),
            4 to listOf(
                reportTitle,
                resultLines.joinToString(" "),
                technicalNoteText
            ).joinToString("\n")
        )
    }

    val matchingPages = remember(searchQuery, pageSearchTexts) {
        val q = searchQuery.trim()
        if (q.isBlank()) emptyList()
        else pageSearchTexts.entries
            .filter { it.value.contains(q, ignoreCase = true) }
            .map { it.key }
            .sorted()
    }

    LaunchedEffect(matchingPages) {
        if (matchingPages.isNotEmpty() && currentPage !in matchingPages) {
            currentPage = matchingPages.first()
        }
    }

    val exportInputs = remember(inputLines, record) {
        if (inputLines.isEmpty()) {
            listOf("Durum" to "Hesaplama kaydı seçilmedi")
        } else {
            inputLines.mapIndexed { idx, line ->
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim()
                else "Parametre ${idx + 1}" to line
            }
        }
    }

    val exportResults = remember(resultLines, record) {
        if (resultLines.isEmpty()) {
            listOf("Sonuç" to "Henüz hesaplama kaydı seçilmedi")
        } else {
            resultLines.mapIndexed { idx, line ->
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim()
                else "Sonuç ${idx + 1}" to line
            }
        }
    }

    val effectiveNotes = remember(engineerName, reportNumber, technicalNoteText, showDisclaimerFooter) {
        buildString {
            append("Hazırlayan: $engineerName | Rapor No: $reportNumber. ")
            append(technicalNoteText)
            if (showDisclaimerFooter) {
                append(" ($companyHeader resmi mühendislik çıktısı)")
            }
        }
    }

    val zoomFactor = zoomPercent / 100f

    KaplanCarbonBackdrop(modifier = modifier.testTag("pdf_preview_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar with Real Metadata Card (hidden in Fullscreen)
            if (!isFullscreen) {
                Surface(
                    color = Color(0xFF060709),
                    border = BorderStroke(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("btn_pdf_back")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = "Geri",
                                    tint = KaplanOrangePrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rapor Önizleme (PDF)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("pdf_preview_title")
                                )
                                Text(
                                    text = reportTitle,
                                    color = KaplanOrangePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Real Metadata Card Top Right
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF17191F)),
                            border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("pdf_metadata_card")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                Text(
                                    text = "Rapor No: $reportNumber",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tarih: $dateStr",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 9.sp
                                )
                                Text(
                                    text = "Kullanıcı: $engineerName",
                                    color = Color(0xFFD4D8DF),
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // PDF Viewer Toolbar (< 1 / 4 > - 100% + Fullscreen Search)
            Surface(
                color = Color(0xFF111317),
                border = BorderStroke(0.8.dp, Color(0xFF2D3139)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Page Navigation
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { if (currentPage > 1) currentPage-- },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("btn_pdf_prev_page")
                        ) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "Önceki Sayfa",
                                tint = if (currentPage > 1) KaplanOrangePrimary else Color.Gray
                            )
                        }
                        Surface(
                            color = Color(0xFF17191F),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF3C414D))
                        ) {
                            Text(
                                text = "$currentPage / $totalPages",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("pdf_page_indicator")
                            )
                        }
                        IconButton(
                            onClick = { if (currentPage < totalPages) currentPage++ },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("btn_pdf_next_page")
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Sonraki Sayfa",
                                tint = if (currentPage < totalPages) KaplanOrangePrimary else Color.Gray
                            )
                        }
                    }

                    // Zoom & Search/Fullscreen Controls
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { if (zoomPercent > 75) zoomPercent -= 25 },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_pdf_zoom_out")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Uzaklaştır", tint = Color(0xFF9CA3AF), modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "$zoomPercent%",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("pdf_zoom_label")
                        )
                        IconButton(
                            onClick = { if (zoomPercent < 175) zoomPercent += 25 },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_pdf_zoom_in")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Yakınlaştır", tint = Color(0xFF9CA3AF), modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_pdf_fullscreen")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isFullscreen) "Tam Ekrandan Çık" else "Tam Ekran",
                                tint = if (isFullscreen) KaplanOrangePrimary else Color(0xFFD4D8DF),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) searchQuery = ""
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_pdf_search")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Rapor İçinde Ara",
                                tint = if (showSearchBar) KaplanOrangePrimary else Color(0xFFD4D8DF),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Inline Search Bar inside PDF Preview
            if (showSearchBar) {
                Surface(
                    color = Color(0xFF111317),
                    border = BorderStroke(0.8.dp, KaplanOrangePrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Rapor içinde ara (parametre, formül, sonuç)...", color = Color(0xFF7D8594), fontSize = 11.5.sp) },
                            singleLine = true,
                            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_pdf_search")
                        )
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = if (matchingPages.isEmpty()) "0 eşleşme" else "Sayfa ${matchingPages.joinToString(",")}",
                                color = if (matchingPages.isEmpty()) KaplanWarningAmber else KaplanSuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("pdf_search_match_label")
                            )
                        }
                    }
                }
            }

            // Main Workspace: Left Page Thumbnails (hidden on fullscreen or narrow screen) + Center A4 Sheet
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isFullscreen && !layoutInfo.isUltraNarrowPhone) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(74.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF111317), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                            .padding(6.dp)
                            .testTag("pdf_thumbnails_list")
                    ) {
                        val pageLabels = mapOf(
                            1 to "Proje &\nGiriş",
                            2 to "Formül &\nAdımlar",
                            3 to "Sonuç\nTablosu",
                            4 to "Notlar &\nOnay"
                        )
                        items(listOf(1, 2, 3, 4)) { p ->
                            val isSel = currentPage == p
                            val hasMatch = p in matchingPages
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) KaplanOrangePrimary.copy(alpha = 0.2f) else Color(0xFF17191F))
                                    .border(
                                        width = if (isSel || hasMatch) 1.3.dp else 1.dp,
                                        color = when {
                                            isSel -> KaplanOrangePrimary
                                            hasMatch -> KaplanWarningAmber
                                            else -> Color(0xFF3C414D)
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { currentPage = p }
                                    .padding(4.dp)
                                    .testTag("pdf_thumbnail_page_$p")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp, 64.dp)
                                        .background(Color.White, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A4\n${pageLabels[p].orEmpty()}",
                                        color = Color(0xFF111317),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 10.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$p",
                                    color = if (isSel) KaplanOrangePrimary else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Center A4 Document Surface (Real Zoom & Scrollable Viewport)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF08090C))
                        .border(1.dp, Color(0xFF2D3139), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    val hScroll = rememberScrollState()
                    val vScroll = rememberScrollState()
                    val baseSheetWidth = maxWidth.coerceAtLeast(310.dp)
                    val sheetWidth = baseSheetWidth * zoomFactor

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(hScroll)
                            .verticalScroll(vScroll),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Card(
                            shape = RoundedCornerShape(6.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .width(sheetWidth)
                                .testTag("pdf_a4_document_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding((16 * zoomFactor.coerceAtMost(1.25f)).dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // A4 Header with Emblem & Brand
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_kaplan_emblem),
                                            contentDescription = "Rapor Logosu",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size((28 * zoomFactor).dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = companyHeader,
                                            color = Color(0xFF060709),
                                            fontWeight = FontWeight.Black,
                                            fontSize = (13 * zoomFactor).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Mühendislik Raporu",
                                            color = Color(0xFFD97706),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (9.5 * zoomFactor).sp
                                        )
                                        Text(
                                            text = reportTitle,
                                            color = Color(0xFF1D2028),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (10 * zoomFactor).sp,
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFD4D8DF), thickness = 1.4.dp)

                                if (record == null) {
                                    Surface(
                                        color = Color(0xFFFFFBEB),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Hesaplama Kaydı Seçilmedi",
                                                color = Color(0xFF92400E),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (11 * zoomFactor).sp
                                            )
                                            Text(
                                                text = "Bu A4 önizleme ekranında gerçek verileri görüntülemek için Hesaplama Geçmişi veya Raporlar sekmesinden bir hesaplama kaydı seçin.",
                                                color = Color(0xFF78350F),
                                                fontSize = (9.5 * zoomFactor).sp
                                            )
                                        }
                                    }
                                }

                                // Dynamic Page Content based on currentPage & real CalculationEntity
                                when (currentPage) {
                                    1 -> {
                                        A4SectionHeading("1. Proje ve Kayıt Bilgileri", zoomFactor)
                                        A4KeyValueRow("Hesap Başlığı", reportTitle, zoomFactor, searchQuery)
                                        A4KeyValueRow("Kategori", reportCategory, zoomFactor, searchQuery)
                                        A4KeyValueRow("Rapor No", reportNumber, zoomFactor, searchQuery)
                                        A4KeyValueRow("Kayıt Tarihi", dateStr, zoomFactor, searchQuery)
                                        A4KeyValueRow("Hazırlayan", engineerName, zoomFactor, searchQuery)

                                        Spacer(modifier = Modifier.height(4.dp))
                                        A4SectionHeading("2. Kullanıcı Giriş Parametreleri", zoomFactor)
                                        if (inputLines.isEmpty()) {
                                            Text(
                                                text = "Bu kayıt için giriş parametresi özeti bulunmuyor.",
                                                color = Color(0xFF525866),
                                                fontSize = (10 * zoomFactor).sp
                                            )
                                        } else {
                                            inputLines.forEach { line ->
                                                A4BulletLine(line, zoomFactor, searchQuery)
                                            }
                                        }
                                    }

                                    2 -> {
                                        A4SectionHeading("3. Kullanılan Formüller ve Standartlar", zoomFactor)
                                        if (formulaLines.isEmpty()) {
                                            Text(
                                                text = "Bu kayıt için ek formül metni kaydedilmemiş.",
                                                color = Color(0xFF525866),
                                                fontSize = (10 * zoomFactor).sp
                                            )
                                        } else {
                                            formulaLines.forEach { formula ->
                                                A4BulletLine(formula, zoomFactor, searchQuery)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        A4SectionHeading("4. İşlem Adımları ve Ara Değerler", zoomFactor)
                                        if (stepLines.isEmpty()) {
                                            Text(
                                                text = "Detaylı ara işlem adımları bu kayıtta saklanmamış.",
                                                color = Color(0xFF525866),
                                                fontSize = (10 * zoomFactor).sp
                                            )
                                        } else {
                                            stepLines.forEach { step ->
                                                A4BulletLine(step, zoomFactor, searchQuery)
                                            }
                                        }
                                    }

                                    3 -> {
                                        A4SectionHeading("5. Hesaplama Çıktı ve Sonuçları", zoomFactor)
                                        if (resultLines.isEmpty()) {
                                            Text(
                                                text = "Sonuç özeti bulunmuyor.",
                                                color = Color(0xFF525866),
                                                fontSize = (10 * zoomFactor).sp
                                            )
                                        } else {
                                            Surface(
                                                color = Color(0xFFFFF7ED),
                                                border = BorderStroke(1.dp, Color(0xFFEA580C)),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    resultLines.forEach { resLine ->
                                                        val parts = resLine.split(":", limit = 2)
                                                        if (parts.size == 2) {
                                                            A4KeyValueRow(
                                                                label = parts[0].trim(),
                                                                value = parts[1].trim(),
                                                                zoomFactor = zoomFactor,
                                                                highlightQuery = searchQuery,
                                                                emphasize = true
                                                            )
                                                        } else {
                                                            A4BulletLine(resLine, zoomFactor, searchQuery)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        A4SectionHeading("6. Değerlendirme ve Özet", zoomFactor)
                                        Surface(
                                            color = Color(0xFFF0FDF4),
                                            border = BorderStroke(1.dp, Color(0xFF22C55E)),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Rapor Doğrulama: $reportTitle",
                                                    color = Color(0xFF15803D),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = (10.5 * zoomFactor).sp
                                                )
                                                Text(
                                                    text = if (resultLines.isNotEmpty()) {
                                                        "Hesaplanan ana çıktı: ${resultLines.joinToString(" • ")}"
                                                    } else {
                                                        "Hesaplama kaydı seçildiğinde çıktı doğrulama özeti burada görünür."
                                                    },
                                                    color = Color(0xFF1D2028),
                                                    fontSize = (9.5 * zoomFactor).sp
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        A4SectionHeading("7. Teknik Notlar ve Yetki Beyanı", zoomFactor)
                                        Text(
                                            text = technicalNoteText,
                                            color = Color(0xFF2D3139),
                                            fontSize = (9.5 * zoomFactor).sp,
                                            lineHeight = (14 * zoomFactor).sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = Color(0xFFD4D8DF), thickness = 1.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (showDisclaimerFooter) "$companyHeader | Teknik Çıktı" else companyHeader,
                                        color = Color(0xFF525866),
                                        fontSize = (8 * zoomFactor).sp
                                    )
                                    Text(
                                        text = "Sayfa $currentPage / $totalPages",
                                        color = Color(0xFF525866),
                                        fontSize = (8 * zoomFactor).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar (hidden when Fullscreen unless user exits fullscreen)
            if (!isFullscreen) {
                Surface(
                    color = Color(0xFF060709),
                    border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. PDF İndir
                        KaplanOrangeActionButton(
                            text = "PDF İndir",
                            icon = Icons.Default.Download,
                            onClick = {
                                if (record == null) {
                                    Toast.makeText(context, "PDF oluşturmak için önce bir hesaplama kaydı seçin", Toast.LENGTH_SHORT).show()
                                } else {
                                    val file = PdfReportGenerator.createPdfFile(
                                        context = context,
                                        calculationTitle = reportTitle,
                                        category = reportCategory,
                                        inputs = exportInputs,
                                        formulas = formulaLines,
                                        steps = stepLines,
                                        results = exportResults,
                                        technicalNotes = effectiveNotes
                                    )
                                    if (file != null) {
                                        Toast.makeText(context, "PDF oluşturuldu: ${file.name}", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("btn_pdf_download")
                        )

                        // 2. Paylaş
                        OutlinedButton(
                            onClick = {
                                if (record == null) {
                                    Toast.makeText(context, "Paylaşmak için önce bir hesaplama kaydı seçin", Toast.LENGTH_SHORT).show()
                                } else {
                                    PdfReportGenerator.generateAndShareReport(
                                        context = context,
                                        calculationTitle = reportTitle,
                                        category = reportCategory,
                                        inputs = exportInputs,
                                        formulas = formulaLines,
                                        steps = stepLines,
                                        results = exportResults,
                                        technicalNotes = effectiveNotes
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, Color(0xFFD4D8DF)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("btn_pdf_share")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // 3. Yazdır (Real Android PrintManager PDF Adapter)
                        OutlinedButton(
                            onClick = {
                                if (record == null) {
                                    Toast.makeText(context, "Yazdırmak için önce bir hesaplama kaydı seçin", Toast.LENGTH_SHORT).show()
                                } else {
                                    val pdfFile = PdfReportGenerator.createPdfFile(
                                        context = context,
                                        calculationTitle = reportTitle,
                                        category = reportCategory,
                                        inputs = exportInputs,
                                        formulas = formulaLines,
                                        steps = stepLines,
                                        results = exportResults,
                                        technicalNotes = effectiveNotes
                                    )
                                    if (pdfFile != null) {
                                        printGeneratedPdfFile(context, pdfFile, reportTitle)
                                    } else {
                                        Toast.makeText(context, "Yazdırma için PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, KaplanOrangePrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("btn_pdf_print")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yazdır", color = KaplanOrangePrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // 4. Favoriye Ekle (Real DB persistence)
                        OutlinedButton(
                            onClick = {
                                if (record == null) {
                                    Toast.makeText(context, "Favoriye eklemek için bir hesaplama kaydı seçin", Toast.LENGTH_SHORT).show()
                                } else {
                                    val nextFav = !isFavorited
                                    isFavorited = nextFav
                                    scope.launch {
                                        onToggleFavorite?.invoke(record, nextFav)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (nextFav) "Rapor favorilere eklendi" else "Rapor favorilerden çıkarıldı",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            border = BorderStroke(1.dp, KaplanWarningAmber),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("btn_pdf_favorite")
                        ) {
                            Icon(
                                imageVector = if (isFavorited) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                tint = KaplanWarningAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isFavorited) "Favoride" else "Favoriye Ekle",
                                color = KaplanWarningAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 5. Rapor Ayarları
                        OutlinedButton(
                            onClick = { showSettingsDialog = true },
                            border = BorderStroke(1.dp, Color(0xFF9CA3AF)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("btn_pdf_settings")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rapor Ayarları", color = Color(0xFFD4D8DF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Rapor Ayarları Modal Dialog
    if (showSettingsDialog) {
        var draftHeader by remember(companyHeader) { mutableStateOf(companyHeader) }
        var draftEngineer by remember(engineerName) { mutableStateOf(engineerName) }
        var draftNotes by remember(technicalNoteText) { mutableStateOf(technicalNoteText) }
        var draftFooter by remember(showDisclaimerFooter) { mutableStateOf(showDisclaimerFooter) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 500.dp)
                .testTag("dialog_pdf_settings"),
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rapor Düzeni ve Ayarları", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draftHeader,
                        onValueChange = { draftHeader = it },
                        label = { Text("Kurum / Rapor Üst Başlığı", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_pdf_company_header")
                    )
                    OutlinedTextField(
                        value = draftEngineer,
                        onValueChange = { draftEngineer = it },
                        label = { Text("Hazırlayan Mühendis", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_pdf_engineer_name")
                    )
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        label = { Text("Teknik Değerlendirme Notu", color = Color(0xFF9CA3AF)) },
                        minLines = 3,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_pdf_notes")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resmi Altbilgi ve Uyarı Göster", color = Color.White, fontSize = 12.sp)
                        Switch(
                            checked = draftFooter,
                            onCheckedChange = { draftFooter = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF060709),
                                checkedTrackColor = KaplanSuccessGreen
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        companyHeader = draftHeader.ifBlank { "KAPLAN MEKANİK PRO" }
                        engineerName = draftEngineer.ifBlank { "Misafir Kullanıcı" }
                        technicalNoteText = draftNotes
                        showDisclaimerFooter = draftFooter
                        showSettingsDialog = false
                        Toast.makeText(context, "Rapor görünüm ayarları uygulandı", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                    modifier = Modifier.testTag("btn_pdf_settings_save")
                ) {
                    Text("Uygula", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun A4SectionHeading(title: String, zoomFactor: Float) {
    Text(
        text = title,
        color = Color(0xFFD97706),
        fontWeight = FontWeight.Bold,
        fontSize = (11.5 * zoomFactor).sp
    )
}

@Composable
private fun A4KeyValueRow(
    label: String,
    value: String,
    zoomFactor: Float,
    highlightQuery: String,
    emphasize: Boolean = false
) {
    val isHighlighted = highlightQuery.isNotBlank() &&
        (label.contains(highlightQuery, ignoreCase = true) || value.contains(highlightQuery, ignoreCase = true))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isHighlighted) {
                    Modifier.background(Color(0xFFFEF08A), RoundedCornerShape(4.dp))
                } else {
                    Modifier
                }
            )
            .padding(vertical = 2.dp, horizontal = if (isHighlighted) 4.dp else 0.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = Color(0xFF3C414D),
            fontSize = (10 * zoomFactor).sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            color = if (emphasize) Color(0xFFC2410C) else Color(0xFF111317),
            fontSize = (10 * zoomFactor).sp,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
private fun A4BulletLine(text: String, zoomFactor: Float, highlightQuery: String) {
    val isHighlighted = highlightQuery.isNotBlank() && text.contains(highlightQuery, ignoreCase = true)
    Text(
        text = "• $text",
        color = Color(0xFF1D2028),
        fontSize = (10 * zoomFactor).sp,
        lineHeight = (14 * zoomFactor).sp,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isHighlighted) {
                    Modifier.background(Color(0xFFFEF08A), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp)
                } else {
                    Modifier
                }
            )
    )
}

private fun parseReportLines(raw: String): List<String> =
    raw.split("\n", "|", "•")
        .map { it.trim() }
        .filter { it.isNotBlank() }

private fun printGeneratedPdfFile(context: Context, pdfFile: File, title: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (printManager == null) {
        Toast.makeText(context, "Yazdırma servisi bu cihazda kullanılamıyor", Toast.LENGTH_SHORT).show()
        return
    }

    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback?,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback?.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(pdfFile.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback?
        ) {
            if (destination == null) {
                callback?.onWriteFailed("Hedef dosya açılamadı")
                return
            }
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onWriteCancelled()
                } else {
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (e: Exception) {
                callback?.onWriteFailed(e.message ?: "PDF yazdırılamadı")
            }
        }
    }

    runCatching {
        printManager.print("Kaplan Mekanik Pro - $title", adapter, null)
    }.onFailure { err ->
        Toast.makeText(context, "Yazdırma başlatılamadı: ${err.localizedMessage ?: "Hata"}", Toast.LENGTH_SHORT).show()
    }
}
