package com.meuapp.autoreply.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a log entry for a message that was automatically replied to.
 */
@Entity(tableName = "message_logs")
data class MessageLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Name of the contact who sent the message */
    val contactName: String,

    /** The original message received */
    val receivedMessage: String,

    /** The automatic reply that was sent */
    val sentReply: String,

    /** Timestamp when the message was processed */
    val timestamp: Long = System.currentTimeMillis()
)
