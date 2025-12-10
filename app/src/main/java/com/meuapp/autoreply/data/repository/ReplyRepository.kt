package com.meuapp.autoreply.data.repository

import android.content.Context
import com.meuapp.autoreply.data.database.AppDatabase
import com.meuapp.autoreply.data.model.MessageLog
import com.meuapp.autoreply.data.model.ReplyRule
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

/**
 * Repository for managing reply rules and message logs.
 */
class ReplyRepository(context: Context) {

    private val database = AppDatabase.getInstance(context)
    private val ruleDao = database.replyRuleDao()
    private val logDao = database.messageLogDao()

    // ===== Rules =====

    fun getAllRulesFlow(): Flow<List<ReplyRule>> = ruleDao.getAllRulesFlow()

    suspend fun getAllRules(): List<ReplyRule> = ruleDao.getAllRules()

    suspend fun getAllActiveRules(): List<ReplyRule> = ruleDao.getAllActiveRules()

    suspend fun getRuleById(id: Long): ReplyRule? = ruleDao.getRuleById(id)

    suspend fun insertRule(rule: ReplyRule): Long = ruleDao.insertRule(rule)

    suspend fun updateRule(rule: ReplyRule) {
        ruleDao.updateRule(rule.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteRule(rule: ReplyRule) = ruleDao.deleteRule(rule)

    suspend fun deleteRuleById(id: Long) = ruleDao.deleteRuleById(id)

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = ruleDao.setRuleEnabled(id, enabled)

    suspend fun getRulesCount(): Int = ruleDao.getRulesCount()

    // ===== Logs =====

    fun getAllLogsFlow(): Flow<List<MessageLog>> = logDao.getAllLogsFlow()

    suspend fun getRecentLogs(limit: Int = 100): List<MessageLog> = logDao.getRecentLogs(limit)

    suspend fun getLogsByDateRange(startTime: Long, endTime: Long): List<MessageLog> =
        logDao.getLogsByDateRange(startTime, endTime)

    suspend fun searchLogs(query: String): List<MessageLog> = logDao.searchLogs(query)

    suspend fun getConversationHistory(contactName: String, limit: Int = 10): List<MessageLog> =
        logDao.getConversationHistory(contactName, limit)

    suspend fun getTodayCount(): Int {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return logDao.getTodayCount(calendar.timeInMillis)
    }

    suspend fun getTotalCount(): Int = logDao.getTotalCount()

    suspend fun logMessage(contactName: String, receivedMessage: String, sentReply: String) {
        logDao.insertLog(
            MessageLog(
                contactName = contactName,
                receivedMessage = receivedMessage,
                sentReply = sentReply
            )
        )
    }

    suspend fun deleteOldLogs(daysToKeep: Int = 30) {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysToKeep)
        }
        logDao.deleteOldLogs(calendar.timeInMillis)
    }

    suspend fun deleteAllLogs() = logDao.deleteAllLogs()

    suspend fun deleteLog(log: MessageLog) = logDao.deleteLog(log)

    companion object {
        @Volatile
        private var INSTANCE: ReplyRepository? = null

        fun getInstance(context: Context): ReplyRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ReplyRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
