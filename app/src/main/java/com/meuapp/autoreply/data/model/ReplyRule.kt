package com.meuapp.autoreply.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.meuapp.autoreply.data.database.Converters

/**
 * Represents a single auto-reply rule.
 * Each rule defines what trigger text to match and what response to send.
 */
@Entity(tableName = "reply_rules")
@TypeConverters(Converters::class)
data class ReplyRule(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** The text pattern to match in incoming messages */
    val trigger: String,

    /** The response message to send when trigger matches (ignored if useAI is true) */
    val response: String,

    /** How to match the trigger against the message */
    val matchType: MatchType = MatchType.CONTAINS,

    /** Whether this rule is currently active */
    val isEnabled: Boolean = true,

    /** If true, only respond once per contact until cooldown expires */
    val replyOnce: Boolean = false,

    /** Delay in milliseconds before sending the reply */
    val delayMs: Long = 0,

    /** Priority for rule matching (higher = checked first) */
    val priority: Int = 0,

    /** If true, use AI to generate response instead of fixed response text */
    val useAI: Boolean = false,

    /** Timestamp when the rule was created */
    val createdAt: Long = System.currentTimeMillis(),

    /** Timestamp when the rule was last updated */
    val updatedAt: Long = System.currentTimeMillis()
)
