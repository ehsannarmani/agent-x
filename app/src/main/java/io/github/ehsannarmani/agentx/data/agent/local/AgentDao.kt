package io.github.ehsannarmani.agentx.data.agent.local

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

    // --- Workspaces ---
    @Query("SELECT * FROM workspaces ORDER BY lastOpenedAt DESC")
    fun getAllWorkspaces(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE id = :id LIMIT 1")
    suspend fun getWorkspaceById(id: String): WorkspaceEntity?

    @Query("SELECT * FROM workspaces ORDER BY lastOpenedAt DESC LIMIT 1")
    suspend fun getMostRecentWorkspace(): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateWorkspace(workspace: WorkspaceEntity)

    @Query("SELECT * FROM workspaces ORDER BY lastOpenedAt DESC")
    suspend fun getAllWorkspacesList(): List<WorkspaceEntity>

    @Query("UPDATE workspaces SET id = :newId, guestPath = :newGuestPath WHERE id = :oldId")
    suspend fun updateWorkspaceIdAndGuestPath(oldId: String, newId: String, newGuestPath: String)

    @Query("UPDATE agent_sessions SET workspaceId = :newId WHERE workspaceId = :oldId")
    suspend fun updateSessionWorkspaceId(oldId: String, newId: String)

    @Query("UPDATE workspaces SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun updateWorkspaceLastOpened(id: String, timestamp: Long)

    @Query("UPDATE workspaces SET name = :newName WHERE id = :id")
    suspend fun renameWorkspace(id: String, newName: String)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteWorkspace(id: String)

    // --- Sessions / Conversations ---
    @Query("SELECT * FROM agent_sessions ORDER BY updatedAt DESC")
    fun getAllSessions(): Flow<List<AgentSessionEntity>>

    @Query("SELECT * FROM agent_sessions WHERE workspaceId = :workspaceId ORDER BY updatedAt DESC")
    fun getSessionsForWorkspace(workspaceId: String): Flow<List<AgentSessionEntity>>

    @Query("SELECT * FROM agent_sessions WHERE workspaceId = :workspaceId ORDER BY updatedAt DESC")
    suspend fun getSessionsForWorkspaceSync(workspaceId: String): List<AgentSessionEntity>

    @Query("SELECT * FROM agent_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): AgentSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSession(session: AgentSessionEntity)

    @Query("UPDATE agent_sessions SET title = :newTitle, updatedAt = :timestamp WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: String, newTitle: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE agent_sessions SET modelId = :modelId, updatedAt = :timestamp WHERE id = :sessionId")
    suspend fun updateSessionModel(sessionId: String, modelId: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE agent_sessions SET currentWorkingDirectory = :workingDir, updatedAt = :timestamp WHERE id = :sessionId")
    suspend fun updateSessionWorkingDirectory(sessionId: String, workingDir: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM agent_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM agent_sessions WHERE workspaceId = :workspaceId")
    suspend fun deleteSessionsForWorkspace(workspaceId: String)

    @Query("""
        DELETE FROM agent_sessions 
        WHERE workspaceId = :workspaceId 
          AND (:currentSessionId IS NOT NULL AND :currentSessionId != '' AND id != :currentSessionId)
          AND id NOT IN (SELECT DISTINCT sessionId FROM agent_messages)
    """)
    suspend fun deleteEmptySessionsExcept(workspaceId: String, currentSessionId: String)

    @Query("SELECT DISTINCT sessionId FROM agent_messages")
    fun getSessionIdsWithMessages(): Flow<List<String>>

    @Query("SELECT DISTINCT sessionId FROM agent_messages")
    suspend fun getSessionIdsWithMessagesSync(): List<String>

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
        WorkspaceEntity::class,
        AgentSessionEntity::class,
        AgentMessageEntity::class,
        AgentEventEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
}
