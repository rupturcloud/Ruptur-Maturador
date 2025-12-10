package com.meuapp.autoreply.data.database

import androidx.room.*
import com.meuapp.autoreply.data.model.ReplyRule
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for ReplyRule entities.
 */
@Dao
interface ReplyRuleDao {

    @Query("SELECT * FROM reply_rules ORDER BY priority DESC, createdAt DESC")
    fun getAllRulesFlow(): Flow<List<ReplyRule>>

    @Query("SELECT * FROM reply_rules ORDER BY priority DESC")
    suspend fun getAllRules(): List<ReplyRule>

    @Query("SELECT * FROM reply_rules WHERE isEnabled = 1 ORDER BY priority DESC")
    suspend fun getAllActiveRules(): List<ReplyRule>

    @Query("SELECT * FROM reply_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): ReplyRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: ReplyRule): Long

    @Update
    suspend fun updateRule(rule: ReplyRule)

    @Delete
    suspend fun deleteRule(rule: ReplyRule)

    @Query("DELETE FROM reply_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    @Query("SELECT COUNT(*) FROM reply_rules")
    suspend fun getRulesCount(): Int

    @Query("UPDATE reply_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)
}
