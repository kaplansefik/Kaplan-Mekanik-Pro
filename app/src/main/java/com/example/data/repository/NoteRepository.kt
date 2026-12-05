package com.example.data.repository

import com.example.data.db.NoteDao
import com.example.data.db.NoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

object NoteCategories {
    const val ALL = "Tümü"
    val entries: List<String> = listOf(
        "Genel Notlar",
        "Makine Bakımı",
        "Arıza Kayıtları",
        "Ölçüler ve Teknik Bilgiler",
        "Malzeme Bilgileri",
        "İş ve Proje Notları"
    )
}

enum class NoteSortOrder(val label: String) {
    LAST_MODIFIED_DESC("Son Düzenlenen"),
    CREATED_DESC("En Yeni Oluşturulan"),
    CREATED_ASC("En Eski Oluşturulan"),
    TITLE_ASC("Başlığa Göre (A-Z)")
}

class NoteRepository(private val noteDao: NoteDao) {
    private val writeMutex = Mutex()

    val allNotes: Flow<List<NoteEntity>> = noteDao.getAllNotes()

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    /**
     * Atomically creates or updates a note keyed by [id] / [noteUuid] so rapid auto-saves
     * or concurrent lifecycle flushes cannot accidentally insert duplicate note records.
     */
    suspend fun saveOrUpdateNote(
        id: Long?,
        noteUuid: String,
        title: String,
        content: String,
        category: String,
        tagsCsv: String,
        isPinned: Boolean,
        createdAt: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): NoteEntity = writeMutex.withLock {
        val normalizedCategory = category.trim().ifEmpty { NoteEntity.DEFAULT_NOTE_CATEGORY }
        val normalizedTags = normalizeTagsCsv(tagsCsv)
        val existing = (if (id != null && id > 0L) noteDao.getNoteById(id) else null)
            ?: noteDao.getNoteByUuid(noteUuid)

        if (existing != null) {
            val updated = existing.copy(
                title = title,
                content = content,
                category = normalizedCategory,
                tagsCsv = normalizedTags,
                isPinned = isPinned,
                updatedAt = nowMillis
            )
            noteDao.update(updated)
            updated
        } else {
            val fresh = NoteEntity(
                noteUuid = noteUuid,
                title = title,
                content = content,
                category = normalizedCategory,
                tagsCsv = normalizedTags,
                isPinned = isPinned,
                createdAt = createdAt,
                updatedAt = nowMillis
            )
            val insertedRowId = noteDao.insert(fresh)
            if (insertedRowId > 0L) {
                fresh.copy(id = insertedRowId)
            } else {
                // Defensive fallback if an identical UUID raced into DB
                noteDao.getNoteByUuid(noteUuid)?.let { existingByUuid ->
                    val merged = existingByUuid.copy(
                        title = title,
                        content = content,
                        category = normalizedCategory,
                        tagsCsv = normalizedTags,
                        isPinned = isPinned,
                        updatedAt = nowMillis
                    )
                    noteDao.update(merged)
                    merged
                } ?: fresh
            }
        }
    }

    /**
     * Creates an explicit user-requested duplicate of an existing note with a new UUID.
     */
    suspend fun createCopy(source: NoteEntity, nowMillis: Long = System.currentTimeMillis()): NoteEntity =
        writeMutex.withLock {
            val baseTitle = source.title.ifBlank { "Başlıksız Not" }
            val copyEntity = NoteEntity(
                noteUuid = UUID.randomUUID().toString(),
                title = "$baseTitle (Kopya)",
                content = source.content,
                category = source.category,
                tagsCsv = source.tagsCsv,
                isPinned = false,
                createdAt = nowMillis,
                updatedAt = nowMillis
            )
            val rowId = noteDao.insert(copyEntity)
            if (rowId > 0L) copyEntity.copy(id = rowId) else copyEntity
        }

    suspend fun setPinned(id: Long, pinned: Boolean) {
        if (id > 0L) {
            noteDao.setPinned(id, pinned)
        }
    }

    suspend fun deleteById(id: Long) {
        if (id > 0L) {
            noteDao.deleteById(id)
        }
    }

    companion object {
        fun normalizeTagsCsv(raw: String): String =
            raw.split(",")
                .map { it.trim().removePrefix("#") }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .joinToString(", ")

        fun filterAndSortNotes(
            notes: List<NoteEntity>,
            query: String,
            selectedCategory: String,
            selectedTag: String?,
            sortOrder: NoteSortOrder
        ): List<NoteEntity> {
            val q = query.trim()
            val filtered = notes.filter { note ->
                val matchesCategory = selectedCategory == NoteCategories.ALL ||
                    note.category.equals(selectedCategory, ignoreCase = true)
                val matchesTag = selectedTag.isNullOrBlank() ||
                    note.parsedTags().any { it.equals(selectedTag, ignoreCase = true) }
                val matchesQuery = q.isEmpty() ||
                    note.title.contains(q, ignoreCase = true) ||
                    note.content.contains(q, ignoreCase = true) ||
                    note.category.contains(q, ignoreCase = true) ||
                    note.tagsCsv.contains(q, ignoreCase = true)
                matchesCategory && matchesTag && matchesQuery
            }

            val comparator = when (sortOrder) {
                NoteSortOrder.LAST_MODIFIED_DESC -> compareByDescending<NoteEntity> { it.isPinned }
                    .thenByDescending { it.updatedAt }
                NoteSortOrder.CREATED_DESC -> compareByDescending<NoteEntity> { it.isPinned }
                    .thenByDescending { it.createdAt }
                NoteSortOrder.CREATED_ASC -> compareByDescending<NoteEntity> { it.isPinned }
                    .thenBy { it.createdAt }
                NoteSortOrder.TITLE_ASC -> compareByDescending<NoteEntity> { it.isPinned }
                    .thenBy { it.title.ifBlank { "Başlıksız Not" }.lowercase() }
            }
            return filtered.sortedWith(comparator)
        }
    }
}
