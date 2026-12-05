package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.NoteEntity
import com.example.data.repository.NoteCategories
import com.example.data.repository.NoteRepository
import com.example.data.repository.NoteSortOrder
import com.example.domain.pdf.NotePdfGenerator
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanOrangeActionButton
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    noteRepository: NoteRepository,
    onNavigateBack: () -> Unit,
    notesViewModel: NotesViewModel? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val layoutInfo = LocalKaplanLayoutInfo.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val vmStoreOwner = LocalViewModelStoreOwner.current
    val resolvedViewModel = notesViewModel ?: if (vmStoreOwner != null) {
        viewModel(
            viewModelStoreOwner = vmStoreOwner,
            factory = NotesViewModel.Factory(noteRepository)
        )
    } else {
        remember(noteRepository) { NotesViewModel(noteRepository) }
    }

    val state by resolvedViewModel.uiState.collectAsStateWithLifecycle()

    // Flush any pending typed text when app backgrounds or screen disposes
    DisposableEffect(lifecycleOwner, resolvedViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                resolvedViewModel.flushPendingSaveSyncAsync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            resolvedViewModel.flushPendingSaveSyncAsync()
        }
    }

    // Compact layout back gesture closes editor back to notes list
    val activeEditor = state.activeEditor
    if (!layoutInfo.isTwoPane && activeEditor != null) {
        BackHandler {
            resolvedViewModel.closeEditor()
        }
    }

    val copyEditorToClipboard: (NoteEditorState) -> Unit = { editor ->
        val textToCopy = buildString {
            val heading = editor.title.ifBlank { "Başlıksız Not" }
            appendLine(heading)
            if (editor.content.isNotBlank()) {
                appendLine()
                append(editor.content)
            }
        }
        clipboardManager.setText(AnnotatedString(textToCopy))
        Toast.makeText(context, "Not panoya kopyalandı", Toast.LENGTH_SHORT).show()
    }

    val shareEditorText: (NoteEditorState) -> Unit = { editor ->
        resolvedViewModel.saveNow {
            val ok = NotePdfGenerator.shareNoteAsText(context, editor.toPreviewEntity())
            if (!ok) {
                Toast.makeText(context, "Paylaşım uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportEditorPdf: (NoteEditorState) -> Unit = { editor ->
        resolvedViewModel.saveNow {
            val pdfFile = NotePdfGenerator.generateAndShareNotePdf(context, editor.toPreviewEntity())
            if (pdfFile != null) {
                Toast.makeText(context, "PDF oluşturuldu: ${pdfFile.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "PDF oluşturulamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        val showEditorFullScreen = !layoutInfo.isTwoPane && activeEditor != null
        KaplanTopAppBar(
            title = if (showEditorFullScreen) "Not Düzenle" else "Not Defterim",
            subtitle = if (showEditorFullScreen) "OTOMATİK KAYIT & ÇEVRİMDIŞI ARŞİV" else "KİŞİSEL MÜHENDİSLİK NOTLARI",
            canNavigateBack = true,
            onNavigateBack = {
                if (showEditorFullScreen) {
                    resolvedViewModel.closeEditor()
                } else {
                    resolvedViewModel.flushPendingSaveSyncAsync()
                    onNavigateBack()
                }
            }
        )

        if (layoutInfo.isTwoPane) {
            // Canonical Tablet List-Detail Layout
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                NotesListPane(
                    state = state,
                    onSearchChange = resolvedViewModel::updateSearchQuery,
                    onSelectCategory = resolvedViewModel::selectCategoryFilter,
                    onSelectTag = resolvedViewModel::selectTagFilter,
                    onSelectSortOrder = resolvedViewModel::selectSortOrder,
                    onCreateNote = resolvedViewModel::createNewNote,
                    onOpenNote = resolvedViewModel::openNote,
                    onTogglePin = resolvedViewModel::togglePinFromList,
                    onRequestDelete = resolvedViewModel::requestDeleteNote,
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(KaplanBorderGray)
                )

                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    if (activeEditor != null) {
                        NoteEditorPane(
                            editor = activeEditor,
                            onTitleChange = resolvedViewModel::updateEditorTitle,
                            onContentChange = resolvedViewModel::updateEditorContent,
                            onCategoryChange = resolvedViewModel::updateEditorCategory,
                            onTagsChange = resolvedViewModel::updateEditorTags,
                            onSaveClick = {
                                resolvedViewModel.saveNow {
                                    Toast.makeText(context, "Not kaydedildi", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onTogglePin = resolvedViewModel::togglePinActiveEditor,
                            onCopyText = { copyEditorToClipboard(activeEditor) },
                            onDuplicateNote = {
                                resolvedViewModel.duplicateActiveNote()
                                Toast.makeText(context, "Not kopyası oluşturuldu", Toast.LENGTH_SHORT).show()
                            },
                            onShareText = { shareEditorText(activeEditor) },
                            onExportPdf = { exportEditorPdf(activeEditor) },
                            onRequestDelete = resolvedViewModel::requestDeleteActiveEditor
                        )
                    } else {
                        EmptyEditorPlaceholder(onCreateNote = resolvedViewModel::createNewNote)
                    }
                }
            }
        } else if (activeEditor != null) {
            NoteEditorPane(
                editor = activeEditor,
                onTitleChange = resolvedViewModel::updateEditorTitle,
                onContentChange = resolvedViewModel::updateEditorContent,
                onCategoryChange = resolvedViewModel::updateEditorCategory,
                onTagsChange = resolvedViewModel::updateEditorTags,
                onSaveClick = {
                    resolvedViewModel.saveNow {
                        Toast.makeText(context, "Not kaydedildi", Toast.LENGTH_SHORT).show()
                    }
                },
                onTogglePin = resolvedViewModel::togglePinActiveEditor,
                onCopyText = { copyEditorToClipboard(activeEditor) },
                onDuplicateNote = {
                    resolvedViewModel.duplicateActiveNote()
                    Toast.makeText(context, "Not kopyası oluşturuldu", Toast.LENGTH_SHORT).show()
                },
                onShareText = { shareEditorText(activeEditor) },
                onExportPdf = { exportEditorPdf(activeEditor) },
                onRequestDelete = resolvedViewModel::requestDeleteActiveEditor,
                modifier = Modifier.weight(1f)
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                NotesListPane(
                    state = state,
                    onSearchChange = resolvedViewModel::updateSearchQuery,
                    onSelectCategory = resolvedViewModel::selectCategoryFilter,
                    onSelectTag = resolvedViewModel::selectTagFilter,
                    onSelectSortOrder = resolvedViewModel::selectSortOrder,
                    onCreateNote = resolvedViewModel::createNewNote,
                    onOpenNote = resolvedViewModel::openNote,
                    onTogglePin = resolvedViewModel::togglePinFromList,
                    onRequestDelete = resolvedViewModel::requestDeleteNote,
                    modifier = Modifier
                        .widthIn(max = layoutInfo.wideContentMaxWidth)
                        .fillMaxSize()
                )
            }
        }
    }
    }

    // Delete Confirmation Dialog
    state.notePendingDelete?.let { pending ->
        val displayTitle = pending.title.ifBlank { "Başlıksız Not" }
        AlertDialog(
            onDismissRequest = resolvedViewModel::dismissDeleteConfirmation,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 460.dp),
            containerColor = KaplanAnthracite,
            titleContentColor = Color.White,
            textContentColor = KaplanMetallicSilver,
            title = {
                Text(
                    text = "Notu Sil",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("\"$displayTitle\" notunu kalıcı olarak silmek istediğinize emin misiniz? Bu işlem geri alınamaz.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        resolvedViewModel.confirmDeletePendingNote()
                        Toast.makeText(context, "Not silindi", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KaplanErrorRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_confirm_delete_note")
                ) {
                    Text("Evet, Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = resolvedViewModel::dismissDeleteConfirmation,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_cancel_delete_note")
                ) {
                    Text("İptal", color = KaplanMetallicSilver)
                }
            }
        )
    }
}

@Composable
private fun NotesListPane(
    state: NotesUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectSortOrder: (NoteSortOrder) -> Unit,
    onCreateNote: () -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onRequestDelete: (NoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .imePadding()
            .padding(horizontal = layoutInfo.horizontalPadding, vertical = 10.dp)
    ) {
        // Primary Action Row: New Note + Sort
        val stackPrimaryActions = layoutInfo.isUltraNarrowPhone || (layoutInfo.isNarrowPhone && layoutInfo.isLargeFont)
        if (stackPrimaryActions) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KaplanOrangeActionButton(
                    text = "Yeni Not Oluştur",
                    icon = Icons.Default.NoteAdd,
                    onClick = onCreateNote,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_create_note")
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { sortMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KaplanBorderGray),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KaplanDarkSurface,
                            contentColor = KaplanMetallicSilver
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_sort_notes")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sıralama",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sırala", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KaplanOrangeActionButton(
                    text = "Yeni Not Oluştur",
                    icon = Icons.Default.NoteAdd,
                    onClick = onCreateNote,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_create_note")
                )

                Box {
                    OutlinedButton(
                        onClick = { sortMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KaplanBorderGray),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KaplanDarkSurface,
                            contentColor = KaplanMetallicSilver
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_sort_notes")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sıralama",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sırala", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (sortMenuExpanded) {
            Box(modifier = Modifier.fillMaxWidth()) {
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    modifier = Modifier.background(KaplanAnthracite)
                ) {
                    NoteSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    color = if (state.sortOrder == order) KaplanOrangePrimary else Color.White,
                                    fontWeight = if (state.sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                onSelectSortOrder(order)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Field
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = "Başlık, içerik veya etikette ara...",
                    color = Color(0xFF7D8594),
                    fontSize = 12.5.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Ara", tint = KaplanOrangePrimary)
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Aramayı temizle", tint = Color.White)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_notes_search")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allCategories = listOf(NoteCategories.ALL) + NoteCategories.entries
            allCategories.forEach { cat ->
                val selected = state.selectedCategory.equals(cat, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = {
                        Text(
                            text = cat,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = KaplanDarkSurface,
                        labelColor = Color.White,
                        selectedContainerColor = KaplanOrangePrimary,
                        selectedLabelColor = Color(0xFF060709)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = KaplanBorderGray,
                        selectedBorderColor = KaplanOrangePrimary
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                )
            }
        }

        // Dynamic Tag Filter Row (if notes contain tags)
        if (state.availableTags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.availableTags.forEach { tag ->
                    val selected = state.selectedTag.equals(tag, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) KaplanOrangePrimary.copy(alpha = 0.2f) else KaplanDarkSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) KaplanOrangePrimary else KaplanBorderGray
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTag(tag) }
                    ) {
                        Text(
                            text = "#$tag",
                            color = if (selected) KaplanOrangePrimary else KaplanMetallicGray,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Summary header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${state.filteredNotes.size} Not • ${state.sortOrder.label}",
                color = KaplanMetallicGray,
                fontSize = 11.5.sp
            )
            if (state.selectedCategory != NoteCategories.ALL || state.selectedTag != null || state.searchQuery.isNotBlank()) {
                Text(
                    text = "Filtreleri Sıfırla",
                    color = KaplanOrangePrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable {
                            onSearchChange("")
                            onSelectCategory(NoteCategories.ALL)
                            onSelectTag(null)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.filteredNotes.isEmpty()) {
            EmptyNotesState(
                hasAnyNotes = state.allNotes.isNotEmpty(),
                onCreateNote = onCreateNote,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Recent Edited Strip (only on unfiltered view with notes)
                if (state.searchQuery.isBlank() &&
                    state.selectedCategory == NoteCategories.ALL &&
                    state.selectedTag == null &&
                    state.recentEditedNotes.isNotEmpty()
                ) {
                    item(key = "recent_header") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = KaplanOrangePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Son Düzenlenen Notlar",
                                color = KaplanOrangePrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    item(key = "recent_strip") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.recentEditedNotes, key = { "recent_${it.id}" }) { note ->
                                RecentNotePill(
                                    note = note,
                                    dateText = dateFormatter.format(Date(note.updatedAt)),
                                    onClick = { onOpenNote(note) }
                                )
                            }
                        }
                    }
                }

                // Pinned Notes Section
                if (state.pinnedNotes.isNotEmpty()) {
                    item(key = "pinned_header") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = null,
                                tint = KaplanWarningAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sabitlenen Notlar (${state.pinnedNotes.size})",
                                color = KaplanWarningAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(state.pinnedNotes, key = { "pin_${it.id}" }) { note ->
                        NoteListItemCard(
                            note = note,
                            isSelected = state.activeEditor?.id == note.id,
                            dateFormatter = dateFormatter,
                            onClick = { onOpenNote(note) },
                            onTogglePin = { onTogglePin(note) },
                            onDeleteClick = { onRequestDelete(note) }
                        )
                    }
                }

                // Unpinned / All Notes Section
                if (state.unpinnedNotes.isNotEmpty()) {
                    item(key = "all_notes_header") {
                        Text(
                            text = if (state.pinnedNotes.isNotEmpty()) "Diğer Notlar (${state.unpinnedNotes.size})" else "Kayıtlı Notlar (${state.unpinnedNotes.size})",
                            color = KaplanMetallicGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(state.unpinnedNotes, key = { "note_${it.id}" }) { note ->
                        NoteListItemCard(
                            note = note,
                            isSelected = state.activeEditor?.id == note.id,
                            dateFormatter = dateFormatter,
                            onClick = { onOpenNote(note) },
                            onTogglePin = { onTogglePin(note) },
                            onDeleteClick = { onRequestDelete(note) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentNotePill(
    note: NoteEntity,
    dateText: String,
    onClick: () -> Unit
) {
    KaplanMetallicCard(
        cornerRadius = 10.dp,
        onClick = onClick,
        modifier = Modifier.widthIn(min = 165.dp, max = 220.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = note.title.ifBlank { "Başlıksız Not" },
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${note.category} • $dateText",
                color = KaplanMetallicGray,
                fontSize = 10.sp,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteListItemCard(
    note: NoteEntity,
    isSelected: Boolean,
    dateFormatter: SimpleDateFormat,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = when {
        isSelected -> KaplanOrangePrimary
        note.isPinned -> KaplanWarningAmber
        else -> null
    }

    KaplanMetallicCard(
        accentColor = accent,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title.ifBlank { "Başlıksız Not" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 3
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        color = Color(0xFF1D2028),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, KaplanBorderGray)
                    ) {
                        Text(
                            text = note.category,
                            color = KaplanMetallicSilver,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_pin_card_${note.id}")
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) "Sabitlemeyi kaldır" else "Sabitle",
                            tint = if (note.isPinned) KaplanWarningAmber else KaplanMetallicGray,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("btn_delete_card_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Notu sil",
                            tint = KaplanErrorRed.copy(alpha = 0.9f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note.content,
                    color = KaplanMetallicSilver,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 3
                )
            }

            val tags = note.parsedTags()
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tags.joinToString("  ") { "#$it" },
                    color = KaplanOrangePrimary.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Oluşturma: ${dateFormatter.format(Date(note.createdAt))}",
                    color = KaplanMetallicGray,
                    fontSize = 10.sp
                )
                Text(
                    text = "Düzenleme: ${dateFormatter.format(Date(note.updatedAt))}",
                    color = KaplanMetallicGray,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun EmptyNotesState(
    hasAnyNotes: Boolean,
    onCreateNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        KaplanMetallicCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = null,
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (hasAnyNotes) "Aramaya Uygun Not Bulunamadı" else "Henüz Kayıtlı Notunuz Yok",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (hasAnyNotes) {
                        "Arama kelimesini veya seçili kategori/etiket filtresini değiştirebilirsiniz."
                    } else {
                        "Bakım kayıtları, arıza notları, ölçüler ve proje bilgilerinizi çevrimdışı olarak saklayın."
                    },
                    color = KaplanMetallicGray,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center
                )
                if (!hasAnyNotes) {
                    Spacer(modifier = Modifier.height(14.dp))
                    KaplanOrangeActionButton(
                        text = "İlk Notu Oluştur",
                        icon = Icons.Default.NoteAdd,
                        onClick = onCreateNote,
                        modifier = Modifier.fillMaxWidth(0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyEditorPlaceholder(
    onCreateNote: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = KaplanOrangePrimary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Bir Not Seçin veya Yeni Not Oluşturun",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tüm değişiklikler yazarken otomatik olarak yerel veritabanına kaydedilir.",
                color = KaplanMetallicGray,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            KaplanOrangeActionButton(
                text = "Yeni Not Oluştur",
                icon = Icons.Default.NoteAdd,
                onClick = onCreateNote,
                modifier = Modifier.widthIn(min = 200.dp, max = 260.dp)
            )
        }
    }
}
