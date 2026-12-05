package com.example.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "ai_conversations",
    indices = [
        Index(value = ["conversationUuid"], unique = true),
        Index(value = ["ownerUid"])
    ]
)
data class AiConversationEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val conversationUuid: String,
    val ownerUid: String,
    val projectTitle: String = "Genel Mühendislik Projesi",
    val title: String = "Yeni Sohbet",
    val disciplineId: String = "discipline_mechanical",
    val isAutoDiscipline: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_messages",
    indices = [
        Index(value = ["messageUuid"], unique = true),
        Index(value = ["conversationUuid"]),
        Index(value = ["ownerUid"])
    ]
)
data class AiMessageEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val messageUuid: String,
    val conversationUuid: String,
    val ownerUid: String,
    val isUser: Boolean,
    val text: String,
    val disciplineId: String = "discipline_mechanical",
    val isAutoDetectedDiscipline: Boolean = true,
    val resultOriginTag: String = "AI_ESTIMATE",
    val engineBundleSerialized: String = "",
    val attachedContextNote: String = "",
    val timestampLabel: String = "Şimdi",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface AiChatDao {
    @Query(
        """
        SELECT * FROM ai_conversations
        WHERE ownerUid = :ownerUid
        ORDER BY updatedAt DESC
        """
    )
    fun observeConversations(ownerUid: String): Flow<List<AiConversationEntity>>

    @Query(
        """
        SELECT * FROM ai_conversations
        WHERE ownerUid = :ownerUid
        ORDER BY updatedAt DESC
        """
    )
    suspend fun getConversationsSnapshot(ownerUid: String): List<AiConversationEntity>

    @Query(
        """
        SELECT * FROM ai_conversations
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        LIMIT 1
        """
    )
    suspend fun getConversation(conversationUuid: String, ownerUid: String): AiConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(entity: AiConversationEntity): Long

    @Query(
        """
        UPDATE ai_conversations
        SET projectTitle = :projectTitle,
            title = :title,
            disciplineId = :disciplineId,
            isAutoDiscipline = :isAutoDiscipline,
            updatedAt = :updatedAt
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        """
    )
    suspend fun updateConversationMetadata(
        conversationUuid: String,
        ownerUid: String,
        projectTitle: String,
        title: String,
        disciplineId: String,
        isAutoDiscipline: Boolean,
        updatedAt: Long
    )

    @Query(
        """
        DELETE FROM ai_messages
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        """
    )
    suspend fun deleteMessagesForConversation(conversationUuid: String, ownerUid: String)

    @Query(
        """
        DELETE FROM ai_conversations
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        """
    )
    suspend fun deleteConversation(conversationUuid: String, ownerUid: String)

    @Query(
        """
        SELECT * FROM ai_messages
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        ORDER BY createdAt ASC, id ASC
        """
    )
    suspend fun getMessages(conversationUuid: String, ownerUid: String): List<AiMessageEntity>

    @Query(
        """
        SELECT * FROM ai_messages
        WHERE conversationUuid = :conversationUuid AND ownerUid = :ownerUid
        ORDER BY createdAt ASC, id ASC
        """
    )
    fun observeMessages(conversationUuid: String, ownerUid: String): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: AiMessageEntity): Long
}
