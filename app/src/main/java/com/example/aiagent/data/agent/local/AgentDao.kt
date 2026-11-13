package com.example.aiagent.data.agent.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {

    // --- Sessions ---
    @Query("SELECT * FROM agent_sessions ORDER BY updatedAt DESC")
    fun getAllSessions(): Flow<List<AgentSessionEntity>>

    @Query("SELECT * FROM agent_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): AgentSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSession(session: AgentSessionEntity)

    @Query("DELETE FROM agent_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    // --- Messages ---
    @Query("SELECT * FROM agent_messages WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    fun getMessagesForSession(sessionId: String): Flow<List<AgentMessageEntity>>

    @Query("SELECT * FROM agent_messages WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    suspend fun getMessagesForSessionSync(sessionId: String): List<AgentMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AgentMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<AgentMessageEntity>)

    @Query("DELETE FROM agent_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Transaction
    suspend fun replaceSessionMessages(sessionId: String, messages: List<AgentMessageEntity>) {
        deleteMessagesForSession(sessionId)
        insertMessages(messages)
    }

    // --- Events ---
    @Query("SELECT * FROM agent_events WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getEventsForSession(sessionId: String): Flow<List<AgentEventEntity>>

    @Query("SELECT * FROM agent_events WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getEventsForSessionSync(sessionId: String): List<AgentEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: AgentEventEntity)

    @Query("DELETE FROM agent_events WHERE sessionId = :sessionId")
    suspend fun deleteEventsForSession(sessionId: String)
}

@Database(
    entities = [
        AgentSessionEntity::class,
        AgentMessageEntity::class,
        AgentEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
}
