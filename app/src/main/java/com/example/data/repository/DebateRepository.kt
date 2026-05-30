package com.example.data.repository

import com.example.data.database.DebateDao
import com.example.data.database.DiscussionSession
import com.example.data.database.RoundTableMessage
import kotlinx.coroutines.flow.Flow

class DebateRepository(private val debateDao: DebateDao) {

    val allSessions: Flow<List<DiscussionSession>> = debateDao.getAllSessions()

    suspend fun getSessionById(sessionId: Long): DiscussionSession? {
        return debateDao.getSessionById(sessionId)
    }

    suspend fun createSession(title: String): Long {
        val session = DiscussionSession(title = title, timestamp = System.currentTimeMillis())
        return debateDao.insertSession(session)
    }

    suspend fun updateSessionSummary(sessionId: Long, summary: String) {
        val existing = debateDao.getSessionById(sessionId)
        if (existing != null) {
            debateDao.updateSession(existing.copy(finalSummary = summary, status = "COMPLETED"))
        }
    }

    suspend fun deleteSession(sessionId: Long) {
        debateDao.deleteSessionById(sessionId)
    }

    fun getMessagesForSession(sessionId: Long): Flow<List<RoundTableMessage>> {
        return debateDao.getMessagesForSession(sessionId)
    }

    suspend fun insertMessage(sessionId: Long, agentName: String, agentType: String, text: String): Long {
        val msg = RoundTableMessage(
            discussionId = sessionId,
            agentName = agentName,
            agentType = agentType,
            messageText = text,
            timestamp = System.currentTimeMillis()
        )
        return debateDao.insertMessage(msg)
    }
}
