package com.meuapp.autoreply.data.database

import androidx.room.*
import com.meuapp.autoreply.data.model.MessageLog
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for MessageLog entities.
 */
@Dao
interface MessageLogDao {

    @Query("SELECT * FROM message_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<MessageLog>>

    @Query("SELECT * FROM message_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLogs(limit: Int = 100): List<MessageLog>

    @Query("SELECT * FROM message_logs WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    suspend fun getLogsByDateRange(startTime: Long, endTime: Long): List<MessageLog>

    @Query("SELECT * FROM message_logs WHERE contactName LIKE '%' || :query || '%' OR receivedMessage LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    suspend fun searchLogs(query: String): List<MessageLog>

    @Query("SELECT * FROM message_logs WHERE contactName = :contactName ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getConversationHistory(contactName: String, limit: Int = 10): List<MessageLog>

    @Query("SELECT COUNT(*) FROM message_logs WHERE timestamp >= :startOfDay")
    suspend fun getTodayCount(startOfDay: Long): Int

    @Query("SELECT COUNT(*) FROM message_logs")
    suspend fun getTotalCount(): Int

    @Insert
    suspend fun insertLog(log: MessageLog)

    @Query("DELETE FROM message_logs WHERE timestamp < :before")
    suspend fun deleteOldLogs(before: Long)

    @Query("DELETE FROM message_logs")
    suspend fun deleteAllLogs()

    @Delete
    suspend fun deleteLog(log: MessageLog)
}
