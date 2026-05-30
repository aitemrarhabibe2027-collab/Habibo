package com.example.data.database

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "discussion_sessions")
data class DiscussionSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val finalSummary: String = "",
    val status: String = "ACTIVE"
)

@Entity(
    tableName = "round_table_messages",
    foreignKeys = [
        ForeignKey(
            entity = DiscussionSession::class,
            parentColumns = ["id"],
            childColumns = ["discussionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["discussionId"])]
)
data class RoundTableMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val discussionId: Long,
    val agentName: String,
    val agentType: String, // DEEPSEEK, CLAUDE, CHATGPT, QWEN, GROQ, KIMI
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface DebateDao {
    @Query("SELECT * FROM discussion_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<DiscussionSession>>

    @Query("SELECT * FROM discussion_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): DiscussionSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DiscussionSession): Long

    @Update
    suspend fun updateSession(session: DiscussionSession)

    @Query("DELETE FROM discussion_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM round_table_messages WHERE discussionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesForSession(sessionId: Long): Flow<List<RoundTableMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: RoundTableMessage): Long
}

@Database(entities = [DiscussionSession::class, RoundTableMessage::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun debateDao(): DebateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_debate_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
