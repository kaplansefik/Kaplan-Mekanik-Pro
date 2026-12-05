package com.example.data.repository

import com.example.data.db.AiChatDao
import com.example.data.db.AiConversationEntity
import com.example.data.db.AiMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class AiConversationRepository(private val dao: AiChatDao) {

    private val writeMutex = Mutex()

    companion object {
        const val GUEST_OWNER_UID = "guest_local"
        const val DEFAULT_PROJECT_TITLE = "Genel Mühendislik Projesi"

        fun normalizeOwnerUid(uid: String?): String =
            uid?.trim()?.takeIf { it.isNotBlank() } ?: GUEST_OWNER_UID
    }

    fun observeConversations(ownerUid: String?): Flow<List<AiConversationEntity>> =
        dao.observeConversations(normalizeOwnerUid(ownerUid))

    suspend fun getConversationsSnapshot(ownerUid: String?): List<AiConversationEntity> =
        dao.getConversationsSnapshot(normalizeOwnerUid(ownerUid))

    suspend fun getMessages(ownerUid: String?, conversationUuid: String): List<AiMessageEntity> =
        dao.getMessages(conversationUuid, normalizeOwnerUid(ownerUid))

    suspend fun getConversation(ownerUid: String?, conversationUuid: String): AiConversationEntity? =
        dao.getConversation(conversationUuid, normalizeOwnerUid(ownerUid))

    suspend fun createConversation(
        ownerUid: String?,
        projectTitle: String = DEFAULT_PROJECT_TITLE,
        title: String = "Yeni Mühendislik Sohbeti",
        disciplineId: String = "discipline_mechanical",
        isAutoDiscipline: Boolean = true,
        nowMillis: Long = System.currentTimeMillis()
    ): AiConversationEntity = writeMutex.withLock {
        val scopedOwner = normalizeOwnerUid(ownerUid)
        val conv = AiConversationEntity(
            conversationUuid = UUID.randomUUID().toString(),
            ownerUid = scopedOwner,
            projectTitle = projectTitle.trim().ifBlank { DEFAULT_PROJECT_TITLE },
            title = title.trim().ifBlank { "Yeni Mühendislik Sohbeti" },
            disciplineId = disciplineId,
            isAutoDiscipline = isAutoDiscipline,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )
        val rowId = dao.upsertConversation(conv)
        conv.copy(id = rowId)
    }

    suspend fun ensureConversationExists(
        ownerUid: String?,
        conversationUuid: String?,
        projectTitle: String,
        title: String,
        disciplineId: String,
        isAutoDiscipline: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): AiConversationEntity = writeMutex.withLock {
        val scopedOwner = normalizeOwnerUid(ownerUid)
        val existing = conversationUuid?.let { dao.getConversation(it, scopedOwner) }
        if (existing != null) {
            existing
        } else {
            val fresh = AiConversationEntity(
                conversationUuid = conversationUuid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                ownerUid = scopedOwner,
                projectTitle = projectTitle.trim().ifBlank { DEFAULT_PROJECT_TITLE },
                title = title.trim().ifBlank { "Yeni Mühendislik Sohbeti" },
                disciplineId = disciplineId,
                isAutoDiscipline = isAutoDiscipline,
                createdAt = nowMillis,
                updatedAt = nowMillis
            )
            val rowId = dao.upsertConversation(fresh)
            fresh.copy(id = rowId)
        }
    }

    suspend fun updateConversationMeta(
        ownerUid: String?,
        conversationUuid: String,
        projectTitle: String,
        title: String,
        disciplineId: String,
        isAutoDiscipline: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) = writeMutex.withLock {
        dao.updateConversationMetadata(
            conversationUuid = conversationUuid,
            ownerUid = normalizeOwnerUid(ownerUid),
            projectTitle = projectTitle.trim().ifBlank { DEFAULT_PROJECT_TITLE },
            title = title.trim().ifBlank { "Yeni Mühendislik Sohbeti" },
            disciplineId = disciplineId,
            isAutoDiscipline = isAutoDiscipline,
            updatedAt = nowMillis
        )
    }

    suspend fun appendMessage(
        ownerUid: String?,
        conversationUuid: String,
        messageUuid: String,
        isUser: Boolean,
        text: String,
        disciplineId: String,
        isAutoDetectedDiscipline: Boolean,
        resultOriginTag: String,
        engineBundleSerialized: String = "",
        attachedContextNote: String = "",
        timestampLabel: String = "Şimdi",
        nowMillis: Long = System.currentTimeMillis()
    ) = writeMutex.withLock {
        val scopedOwner = normalizeOwnerUid(ownerUid)
        val entity = AiMessageEntity(
            messageUuid = messageUuid,
            conversationUuid = conversationUuid,
            ownerUid = scopedOwner,
            isUser = isUser,
            text = text,
            disciplineId = disciplineId,
            isAutoDetectedDiscipline = isAutoDetectedDiscipline,
            resultOriginTag = resultOriginTag,
            engineBundleSerialized = engineBundleSerialized,
            attachedContextNote = attachedContextNote,
            timestampLabel = timestampLabel,
            createdAt = nowMillis
        )
        dao.insertMessage(entity)
        val existing = dao.getConversation(conversationUuid, scopedOwner)
        if (existing != null) {
            val refinedTitle = if (isUser && (existing.title == "Yeni Mühendislik Sohbeti" || existing.title == "Yeni Sohbet")) {
                text.trim().replace('\n', ' ').take(48).ifBlank { existing.title }
            } else {
                existing.title
            }
            dao.updateConversationMetadata(
                conversationUuid = conversationUuid,
                ownerUid = scopedOwner,
                projectTitle = existing.projectTitle,
                title = refinedTitle,
                disciplineId = disciplineId,
                isAutoDiscipline = isAutoDetectedDiscipline,
                updatedAt = nowMillis
            )
        }
    }

    suspend fun deleteConversation(ownerUid: String?, conversationUuid: String) = writeMutex.withLock {
        val scopedOwner = normalizeOwnerUid(ownerUid)
        dao.deleteMessagesForConversation(conversationUuid, scopedOwner)
        dao.deleteConversation(conversationUuid, scopedOwner)
    }
}
