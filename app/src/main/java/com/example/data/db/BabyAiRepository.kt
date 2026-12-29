package com.example.data.db

import kotlinx.coroutines.flow.Flow

class BabyAiRepository(private val dao: BabyAiDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val totalMessageCount: Flow<Int> = dao.observeTotalMessageCount()

    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getRecentMessages(conversationId: Long, limit: Int = 12): List<ChatMessageEntity> =
        dao.getRecentMessages(conversationId, limit).reversed()

    suspend fun createConversation(
        title: String,
        languageCode: String,
        modeLabel: String
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertConversation(
            ConversationEntity(
                title = title.take(60).ifBlank { "New Chat" },
                languageCode = languageCode,
                modeLabel = modeLabel,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        languageCode: String,
        engineTag: String,
        actionLabel: String? = null,
        isNotice: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        val msgId = dao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = actionLabel,
                isNotice = isNotice,
                timestamp = now
            )
        )
        val existing = dao.getConversationById(conversationId)
        if (existing != null) {
            val newTitle = if (existing.messageCount == 0 && role == "user") {
                content.trim().lineSequence().firstOrNull().orEmpty().take(48).ifBlank { "Voice Chat" }
            } else {
                existing.title
            }
            dao.updateConversation(
                existing.copy(
                    title = newTitle,
                    lastMessagePreview = content.replace("\n", " ").trim().take(90),
                    languageCode = languageCode,
                    modeLabel = engineTag,
                    messageCount = existing.messageCount + 1,
                    updatedAt = now
                )
            )
        }
        return msgId
    }

    suspend fun deleteConversation(id: Long) = dao.deleteConversation(id)
    suspend fun deleteAllConversations() = dao.deleteAllConversations()

    suspend fun addReminder(title: String, note: String, dueAtMillis: Long): Long =
        dao.insertReminder(
            ReminderEntity(
                title = title.trim(),
                note = note.trim(),
                dueAtMillis = dueAtMillis
            )
        )

    suspend fun toggleReminder(id: Long, completed: Boolean) =
        dao.setReminderCompleted(id, completed)

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)
    suspend fun deleteAllReminders() = dao.deleteAllReminders()
}
