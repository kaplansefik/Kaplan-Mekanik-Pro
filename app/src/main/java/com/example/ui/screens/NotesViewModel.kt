package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.NoteEntity
import com.example.data.repository.NoteCategories
import com.example.data.repository.NoteRepository
import com.example.data.repository.NoteSortOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class NoteSaveStatus {
    IDLE,
    SAVING,
    SAVED,
    ERROR
}

data class NoteEditorState(
    val id: Long? = null,
    val noteUuid: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val category: String = NoteEntity.DEFAULT_NOTE_CATEGORY,
    val tagsCsv: String = "",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val saveStatus: NoteSaveStatus = NoteSaveStatus.IDLE,
    val isDirty: Boolean = false
) {
    fun toPreviewEntity(): NoteEntity = NoteEntity(
        id = id ?: 0L,
        noteUuid = noteUuid,
        title = title,
        content = content,
        category = category,
        tagsCsv = tagsCsv,
        isPinned = isPinned,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    fun hasMeaningfulContent(): Boolean =
        title.isNotBlank() || content.isNotBlank() || tagsCsv.isNotBlank()
}

data class NotesUiState(
    val allNotes: List<NoteEntity> = emptyList(),
    val filteredNotes: List<NoteEntity> = emptyList(),
    val pinnedNotes: List<NoteEntity> = emptyList(),
    val unpinnedNotes: List<NoteEntity> = emptyList(),
    val recentEditedNotes: List<NoteEntity> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = NoteCategories.ALL,
    val selectedTag: String? = null,
    val sortOrder: NoteSortOrder = NoteSortOrder.LAST_MODIFIED_DESC,
    val activeEditor: NoteEditorState? = null,
    val notePendingDelete: NoteEntity? = null,
    val errorMessage: String? = null
)

class NotesViewModel(
    private val repository: NoteRepository,
    private val autoSaveDelayMs: Long = 550L
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null

    init {
        viewModelScope.launch {
            repository.allNotes.collect { notes ->
                _uiState.update { current ->
                    recomputeCollections(current.copy(allNotes = notes))
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            recomputeCollections(current.copy(searchQuery = query))
        }
    }

    fun selectCategoryFilter(category: String) {
        _uiState.update { current ->
            recomputeCollections(current.copy(selectedCategory = category))
        }
    }

    fun selectTagFilter(tag: String?) {
        _uiState.update { current ->
            val nextTag = if (current.selectedTag.equals(tag, ignoreCase = true)) null else tag
            recomputeCollections(current.copy(selectedTag = nextTag))
        }
    }

    fun selectSortOrder(order: NoteSortOrder) {
        _uiState.update { current ->
            recomputeCollections(current.copy(sortOrder = order))
        }
    }

    fun createNewNote() {
        flushPendingSaveSyncAsync()
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                activeEditor = NoteEditorState(
                    id = null,
                    noteUuid = UUID.randomUUID().toString(),
                    title = "",
                    content = "",
                    category = if (it.selectedCategory != NoteCategories.ALL) {
                        it.selectedCategory
                    } else {
                        NoteEntity.DEFAULT_NOTE_CATEGORY
                    },
                    tagsCsv = "",
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now,
                    saveStatus = NoteSaveStatus.IDLE,
                    isDirty = false
                ),
                errorMessage = null
            )
        }
    }

    fun openNote(note: NoteEntity) {
        val currentEditor = _uiState.value.activeEditor
        if (currentEditor != null && currentEditor.noteUuid == note.noteUuid && currentEditor.id == note.id) {
            return
        }
        flushPendingSaveSyncAsync()
        _uiState.update {
            it.copy(
                activeEditor = NoteEditorState(
                    id = note.id,
                    noteUuid = note.noteUuid,
                    title = note.title,
                    content = note.content,
                    category = note.category,
                    tagsCsv = note.tagsCsv,
                    isPinned = note.isPinned,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    saveStatus = NoteSaveStatus.SAVED,
                    isDirty = false
                ),
                errorMessage = null
            )
        }
    }

    fun closeEditor() {
        flushPendingSaveSyncAsync()
        _uiState.update { it.copy(activeEditor = null) }
    }

    fun updateEditorTitle(title: String) {
        mutateActiveEditor { it.copy(title = title) }
    }

    fun updateEditorContent(content: String) {
        mutateActiveEditor { it.copy(content = content) }
    }

    fun updateEditorCategory(category: String) {
        mutateActiveEditor(immediateSave = true) { it.copy(category = category) }
    }

    fun updateEditorTags(tagsCsv: String) {
        mutateActiveEditor { it.copy(tagsCsv = tagsCsv) }
    }

    fun togglePinActiveEditor() {
        val editor = _uiState.value.activeEditor ?: return
        val nextPinned = !editor.isPinned
        _uiState.update { state ->
            val current = state.activeEditor ?: return@update state
            state.copy(
                activeEditor = current.copy(
                    isPinned = nextPinned,
                    isDirty = true,
                    saveStatus = if (current.hasMeaningfulContent() || current.id != null) {
                        NoteSaveStatus.SAVING
                    } else {
                        NoteSaveStatus.IDLE
                    }
                )
            )
        }
        viewModelScope.launch {
            if (editor.id != null && !editor.isDirty) {
                repository.setPinned(editor.id, nextPinned)
                _uiState.update { state ->
                    val current = state.activeEditor ?: return@update state
                    if (current.noteUuid == editor.noteUuid) {
                        state.copy(
                            activeEditor = current.copy(
                                isPinned = nextPinned,
                                saveStatus = NoteSaveStatus.SAVED,
                                isDirty = false
                            )
                        )
                    } else state
                }
            } else {
                persistActiveEditorNow()
            }
        }
    }

    fun togglePinFromList(note: NoteEntity) {
        viewModelScope.launch {
            val nextPinned = !note.isPinned
            repository.setPinned(note.id, nextPinned)
            _uiState.update { state ->
                val active = state.activeEditor
                if (active != null && active.id == note.id) {
                    state.copy(activeEditor = active.copy(isPinned = nextPinned))
                } else state
            }
        }
    }

    fun saveNow(onSaved: (() -> Unit)? = null) {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistActiveEditorNow()
            onSaved?.invoke()
        }
    }

    fun flushPendingSaveSyncAsync() {
        autoSaveJob?.cancel()
        val snapshot = _uiState.value.activeEditor ?: return
        if (!snapshot.isDirty) return
        if (snapshot.id == null && !snapshot.hasMeaningfulContent()) return

        CoroutineScope(Dispatchers.IO + NonCancellable).launch {
            saveSnapshot(snapshot)
        }
    }

    fun duplicateActiveNote() {
        val editor = _uiState.value.activeEditor ?: return
        viewModelScope.launch {
            persistActiveEditorNow()
            val persisted = _uiState.value.activeEditor ?: editor
            val sourceEntity = persisted.toPreviewEntity()
            val copy = repository.createCopy(sourceEntity)
            _uiState.update {
                it.copy(
                    activeEditor = NoteEditorState(
                        id = copy.id,
                        noteUuid = copy.noteUuid,
                        title = copy.title,
                        content = copy.content,
                        category = copy.category,
                        tagsCsv = copy.tagsCsv,
                        isPinned = copy.isPinned,
                        createdAt = copy.createdAt,
                        updatedAt = copy.updatedAt,
                        saveStatus = NoteSaveStatus.SAVED,
                        isDirty = false
                    )
                )
            }
        }
    }

    fun requestDeleteNote(note: NoteEntity) {
        _uiState.update { it.copy(notePendingDelete = note) }
    }

    fun requestDeleteActiveEditor() {
        val editor = _uiState.value.activeEditor ?: return
        _uiState.update { it.copy(notePendingDelete = editor.toPreviewEntity()) }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(notePendingDelete = null) }
    }

    fun confirmDeletePendingNote() {
        val target = _uiState.value.notePendingDelete ?: return
        autoSaveJob?.cancel()
        _uiState.update { state ->
            val clearEditor = state.activeEditor?.let {
                (target.id > 0L && it.id == target.id) || it.noteUuid == target.noteUuid
            } ?: false
            state.copy(
                notePendingDelete = null,
                activeEditor = if (clearEditor) null else state.activeEditor
            )
        }
        if (target.id > 0L) {
            viewModelScope.launch {
                repository.deleteById(target.id)
            }
        }
    }

    private fun mutateActiveEditor(
        immediateSave: Boolean = false,
        transform: (NoteEditorState) -> NoteEditorState
    ) {
        var shouldSchedule = false
        _uiState.update { state ->
            val current = state.activeEditor ?: return@update state
            val mutated = transform(current)
            val meaningful = mutated.hasMeaningfulContent() || mutated.id != null
            shouldSchedule = meaningful
            state.copy(
                activeEditor = mutated.copy(
                    isDirty = meaningful,
                    saveStatus = if (meaningful) NoteSaveStatus.SAVING else NoteSaveStatus.IDLE
                ),
                errorMessage = null
            )
        }
        if (shouldSchedule) {
            autoSaveJob?.cancel()
            autoSaveJob = viewModelScope.launch {
                if (!immediateSave && autoSaveDelayMs > 0L) {
                    delay(autoSaveDelayMs)
                }
                persistActiveEditorNow()
            }
        }
    }

    suspend fun persistActiveEditorNow() {
        val snapshot = _uiState.value.activeEditor ?: return
        if (snapshot.id == null && !snapshot.hasMeaningfulContent()) {
            _uiState.update { state ->
                val cur = state.activeEditor
                if (cur != null && cur.noteUuid == snapshot.noteUuid) {
                    state.copy(activeEditor = cur.copy(saveStatus = NoteSaveStatus.IDLE, isDirty = false))
                } else state
            }
            return
        }
        saveSnapshot(snapshot)
    }

    private suspend fun saveSnapshot(snapshot: NoteEditorState) {
        try {
            val saved = repository.saveOrUpdateNote(
                id = snapshot.id,
                noteUuid = snapshot.noteUuid,
                title = snapshot.title,
                content = snapshot.content,
                category = snapshot.category,
                tagsCsv = snapshot.tagsCsv,
                isPinned = snapshot.isPinned,
                createdAt = snapshot.createdAt
            )
            _uiState.update { state ->
                val current = state.activeEditor
                if (current != null && current.noteUuid == snapshot.noteUuid) {
                    val unchangedSinceSnapshot =
                        current.title == snapshot.title &&
                            current.content == snapshot.content &&
                            current.category == snapshot.category &&
                            current.tagsCsv == snapshot.tagsCsv &&
                            current.isPinned == snapshot.isPinned
                    state.copy(
                        activeEditor = current.copy(
                            id = saved.id,
                            createdAt = saved.createdAt,
                            updatedAt = saved.updatedAt,
                            isDirty = !unchangedSinceSnapshot,
                            saveStatus = if (unchangedSinceSnapshot) NoteSaveStatus.SAVED else NoteSaveStatus.SAVING
                        )
                    )
                } else state
            }
        } catch (e: Exception) {
            _uiState.update { state ->
                val current = state.activeEditor
                if (current != null && current.noteUuid == snapshot.noteUuid) {
                    state.copy(
                        activeEditor = current.copy(saveStatus = NoteSaveStatus.ERROR),
                        errorMessage = e.localizedMessage ?: "Not kaydedilemedi."
                    )
                } else state
            }
        }
    }

    private fun recomputeCollections(state: NotesUiState): NotesUiState {
        val tags = state.allNotes
            .flatMap { it.parsedTags() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

        val validSelectedTag = state.selectedTag?.takeIf { sel ->
            tags.any { it.equals(sel, ignoreCase = true) }
        }

        val filtered = NoteRepository.filterAndSortNotes(
            notes = state.allNotes,
            query = state.searchQuery,
            selectedCategory = state.selectedCategory,
            selectedTag = validSelectedTag,
            sortOrder = state.sortOrder
        )

        val pinned = filtered.filter { it.isPinned }
        val unpinned = filtered.filterNot { it.isPinned }
        val recent = state.allNotes
            .sortedByDescending { it.updatedAt }
            .take(4)

        return state.copy(
            filteredNotes = filtered,
            pinnedNotes = pinned,
            unpinnedNotes = unpinned,
            recentEditedNotes = recent,
            availableTags = tags,
            selectedTag = validSelectedTag
        )
    }

    override fun onCleared() {
        flushPendingSaveSyncAsync()
        super.onCleared()
    }

    class Factory(
        private val repository: NoteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotesViewModel(repository) as T
        }
    }
}
