package com.meuapp.autoreply.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import com.meuapp.autoreply.data.model.AIProvider
import com.meuapp.autoreply.data.model.MatchType
import com.meuapp.autoreply.data.repository.ReplyRepository
import com.meuapp.autoreply.util.Constants
import com.meuapp.autoreply.util.NotificationHelper
import com.meuapp.autoreply.util.PreferencesManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

/**
 * Core service that listens to WhatsApp notifications and sends auto-replies.
 * This is the heart of the application.
 */
class NotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val repliedContacts = mutableMapOf<String, Long>()
    private val processedNotifications = mutableSetOf<String>()

    private lateinit var preferencesManager: PreferencesManager
    private lateinit var repository: ReplyRepository
    private val aiService = AIService()

    companion object {
        const val TAG = "AstraNotifListener"

        @Volatile
        var isServiceRunning = false
            private set

        @Volatile
        var instance: NotificationListener? = null
            private set

        fun requestRebind(context: Context) {
            try {
                requestRebind(ComponentName(context, NotificationListener::class.java))
                Log.d(TAG, "Rebind requested")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to request rebind", e)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        isServiceRunning = true
        preferencesManager = PreferencesManager.getInstance(this)
        repository = ReplyRepository.getInstance(this)
        Log.d(TAG, "=== NotificationListener CREATED ===")
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        isServiceRunning = false
        scope.cancel()
        Log.d(TAG, "=== NotificationListener DESTROYED ===")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isServiceRunning = true
        Log.d(TAG, "=== Listener CONNECTED - Ready to receive notifications ===")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isServiceRunning = false
        Log.d(TAG, "=== Listener DISCONNECTED ===")
        // Try to reconnect
        requestRebind(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        Log.d(TAG, "--- Notification received from: ${sbn.packageName} ---")

        try {
            processNotification(sbn)
        } catch (e: Exception) {
            Log.e(TAG, "Error processing notification", e)
        }
    }

    private fun processNotification(sbn: StatusBarNotification) {
        val packageName = sbn.packageName

        // Log all notifications for debugging
        Log.d(TAG, "Package: $packageName")

        // Check if it's from WhatsApp
        if (!isWhatsAppPackage(packageName)) {
            Log.d(TAG, "Not WhatsApp, ignoring")
            return
        }

        Log.d(TAG, ">>> WhatsApp notification detected! <<<")

        // Check if bot is enabled
        val botEnabled = preferencesManager.isBotEnabled()
        Log.d(TAG, "Bot enabled: $botEnabled")
        if (!botEnabled) {
            Log.d(TAG, "Bot is disabled, ignoring")
            return
        }

        // Check if this app (WhatsApp/Business) is enabled
        val appEnabled = isAppEnabled(packageName)
        Log.d(TAG, "App enabled for $packageName: $appEnabled")
        if (!appEnabled) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // Extract notification info
        val title = extras.getString(Notification.EXTRA_TITLE)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getString(Notification.EXTRA_TEXT)
            ?: ""

        Log.d(TAG, "Title: $title")
        Log.d(TAG, "Text: $text")

        if (title.isEmpty() || text.isEmpty()) {
            Log.d(TAG, "Empty title or text, ignoring")
            return
        }

        // Skip WhatsApp system notifications
        if (isSystemNotification(title, text)) {
            Log.d(TAG, "System notification, ignoring")
            return
        }

        // Check if notification has reply action
        val hasReplyAction = hasDirectReplyAction(notification)
        Log.d(TAG, "Has reply action: $hasReplyAction")
        if (!hasReplyAction) {
            Log.d(TAG, "No reply action found, ignoring")
            return
        }

        // Create unique notification ID to avoid duplicates
        val notificationId = "${sbn.key}_${sbn.postTime}_${text.hashCode()}"
        if (processedNotifications.contains(notificationId)) {
            Log.d(TAG, "Already processed this notification")
            return
        }

        // Detect if it's a group message
        val isGroup = isGroupMessage(extras, title, text)
        Log.d(TAG, "Is group: $isGroup")

        // Check group settings
        if (isGroup && !preferencesManager.shouldReplyToGroups()) {
            Log.d(TAG, "Group message but groups disabled, ignoring")
            return
        }

        // Extract contact name (for groups, get sender name from text)
        val contactName = if (isGroup && text.contains(": ")) {
            text.substringBefore(": ").trim()
        } else {
            title
        }

        // Extract actual message (for groups, remove sender prefix)
        val message = if (isGroup && text.contains(": ")) {
            text.substringAfter(": ").trim()
        } else {
            text
        }

        Log.d(TAG, "Contact: $contactName")
        Log.d(TAG, "Message: $message")

        // Check schedule
        if (!isWithinSchedule()) {
            Log.d(TAG, "Outside schedule, ignoring")
            return
        }

        // Check whitelist/blacklist
        if (!shouldReplyToContact(contactName)) {
            Log.d(TAG, "Contact filtered out, ignoring")
            return
        }

        // NOTE: Cooldown check moved to processMessage() to allow AI conversations to flow
        // AI rules should not have cooldown, only fixed response rules

        // Mark as processed
        processedNotifications.add(notificationId)

        // Clean old processed notifications
        if (processedNotifications.size > 500) {
            processedNotifications.clear()
        }

        Log.d(TAG, ">>> PROCESSING MESSAGE - Will send reply <<<")

        // Process in background
        scope.launch {
            processMessage(sbn, contactName, message)
        }
    }

    private fun isWhatsAppPackage(packageName: String): Boolean {
        return packageName == Constants.WHATSAPP_PACKAGE ||
                packageName == Constants.WHATSAPP_BUSINESS_PACKAGE
    }

    private fun isAppEnabled(packageName: String): Boolean {
        return runBlocking {
            when (packageName) {
                Constants.WHATSAPP_PACKAGE -> preferencesManager.whatsappEnabledFlow.first()
                Constants.WHATSAPP_BUSINESS_PACKAGE -> preferencesManager.whatsappBusinessEnabledFlow.first()
                else -> false
            }
        }
    }

    private fun hasDirectReplyAction(notification: Notification): Boolean {
        val actions = notification.actions ?: return false
        for (action in actions) {
            val remoteInputs = action.remoteInputs
            if (remoteInputs != null && remoteInputs.isNotEmpty()) {
                Log.d(TAG, "Found action with remote input: ${action.title}")
                return true
            }
        }

        // Also check WearableExtender for reply action
        val wearableExtender = NotificationCompat.WearableExtender(notification)
        for (action in wearableExtender.actions) {
            val remoteInputs = action.remoteInputs
            if (remoteInputs != null && remoteInputs.isNotEmpty()) {
                Log.d(TAG, "Found wearable action with remote input: ${action.title}")
                return true
            }
        }

        return false
    }

    private fun isSystemNotification(title: String, text: String): Boolean {
        val systemKeywords = listOf(
            "WhatsApp",
            "WhatsApp Web",
            "mensagens de",
            "novas mensagens",
            "nova mensagem",
            "Verificando",
            "Backup",
            "Conectando",
            "Chamada",
            "Ligação",
            "chamadas perdidas"
        )

        // Check if title matches system patterns
        if (systemKeywords.any { title.equals(it, ignoreCase = true) }) {
            return true
        }

        // Check for message count patterns like "5 novas mensagens"
        if (text.matches(Regex("\\d+ novas? mensagens?"))) {
            return true
        }

        return false
    }

    private fun isGroupMessage(extras: Bundle, title: String, text: String): Boolean {
        // Check Android's built-in group flag
        if (extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)) {
            return true
        }

        // Check for conversation title (usually set for groups)
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
        if (conversationTitle != null) {
            return true
        }

        // Heuristic: group messages have "Sender: Message" in text
        // but title is the group name, not matching sender
        if (text.contains(": ") && !text.startsWith("http")) {
            val sender = text.substringBefore(": ").trim()
            // If sender in text is different from title, it's likely a group
            if (sender.isNotEmpty() && !title.contains(sender)) {
                return true
            }
        }

        return false
    }

    private suspend fun processMessage(
        sbn: StatusBarNotification,
        contact: String,
        message: String
    ) {
        Log.d(TAG, "Processing message from $contact: $message")

        // Find matching rule first
        val matchedRule = findMatchingRule(message)
        Log.d(TAG, "Found matching rule: ${matchedRule?.trigger ?: "none"}, useAI: ${matchedRule?.useAI}")

        var reply: String? = null
        var ruleDelayMs: Long = 0

        if (matchedRule != null) {
            ruleDelayMs = matchedRule.delayMs

            if (matchedRule.useAI) {
                // AI rules - only short anti-duplicate check, allow continuous conversation
                if (hasRepliedVeryRecently(contact)) {
                    Log.d(TAG, "AI rule - duplicate notification within 3s, ignoring")
                    return
                }
                Log.d(TAG, "AI rule - allowing conversation to continue")

                val aiApiKey = preferencesManager.getAiApiKey()
                if (aiApiKey.isNotBlank()) {
                    Log.d(TAG, "Rule uses AI, generating AI response...")
                    reply = generateAIResponse(contact, message)
                    if (reply != null) {
                        Log.d(TAG, "AI generated reply: $reply")
                    } else {
                        Log.d(TAG, "AI failed to generate reply")
                    }
                } else {
                    Log.d(TAG, "Rule uses AI but no API key configured")
                }
            } else {
                // Fixed response rules - CHECK cooldown to avoid spam
                if (hasRepliedRecently(contact)) {
                    Log.d(TAG, "Fixed response rule - cooldown active, ignoring")
                    return
                }

                // Rule uses fixed response
                reply = matchedRule.response
                Log.d(TAG, "Using fixed response: $reply")
                // Process variables in response
                reply = processVariables(reply, contact)
            }
        } else {
            // No matching rule, check for default reply (with cooldown)
            if (hasRepliedRecently(contact)) {
                Log.d(TAG, "Default reply - cooldown active, ignoring")
                return
            }

            val defaultReply = preferencesManager.getDefaultReply()
            if (!defaultReply.isNullOrBlank()) {
                reply = processVariables(defaultReply, contact)
                Log.d(TAG, "Using default reply: $reply")
            }
        }

        if (reply != null) {
            // Apply rule-specific delay or global delay
            val delayMs = if (ruleDelayMs > 0) ruleDelayMs else preferencesManager.getReplyDelay()
            Log.d(TAG, "Applying delay: ${delayMs}ms")
            if (delayMs > 0) {
                delay(delayMs)
            }

            Log.d(TAG, "Final reply: $reply")

            // Send reply
            val success = sendReply(sbn.notification, reply)
            Log.d(TAG, "Reply sent success: $success")

            if (success) {
                // Mark as replied for cooldown (only for non-AI rules)
                // AI rules use a very short "anti-duplicate" window instead
                if (matchedRule?.useAI == true) {
                    // Short 3-second window just to prevent duplicate notifications
                    markAsRepliedShort(contact)
                } else {
                    markAsReplied(contact)
                }

                // Log the message
                repository.logMessage(contact, message, reply)

                // Update notification count
                withContext(Dispatchers.Main) {
                    val todayCount = repository.getTodayCount()
                    NotificationHelper.updateNotification(this@NotificationListener, true, todayCount)
                }

                Log.d(TAG, "=== REPLY SENT SUCCESSFULLY to $contact ===")
            } else {
                Log.e(TAG, "=== FAILED TO SEND REPLY ===")
            }
        } else {
            Log.d(TAG, "No reply available (no matching rule or AI failed)")
        }
    }

    private suspend fun generateAIResponse(contact: String, message: String): String? {
        return try {
            val provider = preferencesManager.getAiProvider()
            val apiKey = preferencesManager.getAiApiKey()
            val model = preferencesManager.getAiModel()
            val systemPrompt = preferencesManager.getAiSystemPrompt()

            // Get conversation history for this contact (last 10 exchanges)
            val historyLogs = repository.getConversationHistory(contact, 10)
            val conversationHistory = AIService.buildConversationHistory(historyLogs)

            Log.d(TAG, "Calling AI: provider=$provider, model=${model.ifBlank { "default" }}")
            Log.d(TAG, "Conversation history: ${conversationHistory.size} messages")

            aiService.generateResponse(
                provider = provider,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                contactName = contact,
                userMessage = message,
                conversationHistory = conversationHistory,
                model = model.ifBlank { null }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error generating AI response", e)
            null
        }
    }

    private suspend fun findMatchingRule(message: String): com.meuapp.autoreply.data.model.ReplyRule? {
        val rules = repository.getAllActiveRules()
        Log.d(TAG, "Active rules count: ${rules.size}")

        // Sort by priority (higher first)
        val sortedRules = rules.sortedByDescending { it.priority }

        for (rule in sortedRules) {
            Log.d(TAG, "Checking rule: trigger='${rule.trigger}', type=${rule.matchType}, useAI=${rule.useAI}")

            val matches = when (rule.matchType) {
                MatchType.EXACT -> message.equals(rule.trigger, ignoreCase = true)
                MatchType.CONTAINS -> message.contains(rule.trigger, ignoreCase = true)
                MatchType.STARTS_WITH -> message.startsWith(rule.trigger, ignoreCase = true)
                MatchType.ALL -> true
            }

            Log.d(TAG, "Rule matches: $matches")

            if (matches) {
                return rule
            }
        }

        return null
    }

    private suspend fun findMatchingReply(message: String): String? {
        val rules = repository.getAllActiveRules()
        Log.d(TAG, "Active rules count: ${rules.size}")

        // Sort by priority (higher first)
        val sortedRules = rules.sortedByDescending { it.priority }

        for (rule in sortedRules) {
            Log.d(TAG, "Checking rule: trigger='${rule.trigger}', type=${rule.matchType}")

            val matches = when (rule.matchType) {
                MatchType.EXACT -> message.equals(rule.trigger, ignoreCase = true)
                MatchType.CONTAINS -> message.contains(rule.trigger, ignoreCase = true)
                MatchType.STARTS_WITH -> message.startsWith(rule.trigger, ignoreCase = true)
                MatchType.ALL -> true
            }

            Log.d(TAG, "Rule matches: $matches")

            if (matches) {
                return rule.response
            }
        }

        // Return default reply if configured
        val defaultReply = preferencesManager.getDefaultReply()
        Log.d(TAG, "Default reply: $defaultReply")
        return defaultReply
    }

    private fun sendReply(notification: Notification, message: String): Boolean {
        Log.d(TAG, "Attempting to send reply: $message")

        // Try standard actions first
        val actions = notification.actions
        if (actions != null) {
            for (action in actions) {
                val remoteInputs = action.remoteInputs
                if (remoteInputs != null && remoteInputs.isNotEmpty()) {
                    Log.d(TAG, "Trying action: ${action.title}")
                    if (sendReplyViaAction(action, message)) {
                        return true
                    }
                }
            }
        }

        // Try WearableExtender actions
        val wearableExtender = NotificationCompat.WearableExtender(notification)
        for (action in wearableExtender.actions) {
            val remoteInputs = action.remoteInputs
            if (remoteInputs != null && remoteInputs.isNotEmpty()) {
                Log.d(TAG, "Trying wearable action: ${action.title}")
                if (sendReplyViaWearableAction(action, message)) {
                    return true
                }
            }
        }

        Log.e(TAG, "No suitable reply action found")
        return false
    }

    private fun sendReplyViaAction(action: Notification.Action, message: String): Boolean {
        return try {
            val remoteInputs = action.remoteInputs
            val intent = Intent()
            val bundle = Bundle()

            for (remoteInput in remoteInputs) {
                Log.d(TAG, "RemoteInput key: ${remoteInput.resultKey}")
                bundle.putCharSequence(remoteInput.resultKey, message)
            }

            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(this, 0, intent)
            Log.d(TAG, "Reply sent via standard action")
            true
        } catch (e: PendingIntent.CanceledException) {
            Log.e(TAG, "PendingIntent was cancelled", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send reply via action", e)
            false
        }
    }

    private fun sendReplyViaWearableAction(action: NotificationCompat.Action, message: String): Boolean {
        return try {
            val remoteInputs = action.remoteInputs ?: return false
            val intent = Intent()
            val bundle = Bundle()

            for (remoteInput in remoteInputs) {
                Log.d(TAG, "Wearable RemoteInput key: ${remoteInput.resultKey}")
                bundle.putCharSequence(remoteInput.resultKey, message)
            }

            val androidRemoteInputs = remoteInputs.map {
                RemoteInput.Builder(it.resultKey).build()
            }.toTypedArray()

            RemoteInput.addResultsToIntent(androidRemoteInputs, intent, bundle)
            action.actionIntent?.send(this, 0, intent)
            Log.d(TAG, "Reply sent via wearable action")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send reply via wearable action", e)
            false
        }
    }

    private fun processVariables(response: String, contactName: String): String {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val now = Date()

        return response
            .replace("{nome}", contactName.split(" ").firstOrNull() ?: contactName)
            .replace("{nome_completo}", contactName)
            .replace("{hora}", timeFormat.format(now))
            .replace("{data}", dateFormat.format(now))
    }

    private fun isWithinSchedule(): Boolean {
        if (!preferencesManager.isScheduleEnabled()) return true

        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_WEEK)
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)

        // Check day of week
        val activeDays = preferencesManager.getActiveDays()
        if (currentDay !in activeDays) return false

        // Check time
        val (startHour, startMinute) = preferencesManager.getScheduleStart()
        val (endHour, endMinute) = preferencesManager.getScheduleEnd()

        val currentMinutes = currentHour * 60 + currentMinute
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute

        return currentMinutes in startMinutes..endMinutes
    }

    private fun shouldReplyToContact(contact: String): Boolean {
        // Check whitelist mode first
        if (preferencesManager.isWhitelistMode()) {
            return preferencesManager.isInWhitelist(contact)
        }

        // Check blacklist
        if (preferencesManager.isInBlacklist(contact)) {
            return false
        }

        return true
    }

    private fun hasRepliedRecently(contact: String): Boolean {
        val lastReply = repliedContacts[contact] ?: return false
        val cooldown = preferencesManager.getCooldown()
        return System.currentTimeMillis() - lastReply < cooldown
    }

    // Short anti-duplicate check for AI conversations (3 seconds)
    private val aiRepliedContacts = mutableMapOf<String, Long>()
    private val AI_DUPLICATE_WINDOW_MS = 3000L // 3 seconds

    private fun hasRepliedVeryRecently(contact: String): Boolean {
        val lastReply = aiRepliedContacts[contact] ?: return false
        return System.currentTimeMillis() - lastReply < AI_DUPLICATE_WINDOW_MS
    }

    private fun markAsReplied(contact: String) {
        repliedContacts[contact] = System.currentTimeMillis()

        // Clean old entries
        val cutoff = System.currentTimeMillis() - 3600000 // 1 hour
        repliedContacts.entries.removeIf { it.value < cutoff }
    }

    private fun markAsRepliedShort(contact: String) {
        aiRepliedContacts[contact] = System.currentTimeMillis()

        // Clean old entries (older than 1 minute)
        val cutoff = System.currentTimeMillis() - 60000
        aiRepliedContacts.entries.removeIf { it.value < cutoff }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Clean up if needed
    }
}
