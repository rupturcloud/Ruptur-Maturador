package com.meuapp.autoreply.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.meuapp.autoreply.data.model.AIProvider
import com.meuapp.autoreply.data.model.ContactFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "autoreply_settings")

/**
 * Manages app preferences using DataStore.
 */
class PreferencesManager(private val context: Context) {

    private val dataStore = context.dataStore

    // Keys
    private object Keys {
        val BOT_ENABLED = booleanPreferencesKey(Constants.Prefs.BOT_ENABLED)
        val REPLY_TO_GROUPS = booleanPreferencesKey(Constants.Prefs.REPLY_TO_GROUPS)
        val REPLY_DELAY = longPreferencesKey(Constants.Prefs.REPLY_DELAY)
        val COOLDOWN = longPreferencesKey(Constants.Prefs.COOLDOWN)
        val DEFAULT_REPLY = stringPreferencesKey(Constants.Prefs.DEFAULT_REPLY)
        val CONTACT_FILTER = stringPreferencesKey(Constants.Prefs.CONTACT_FILTER)
        val SCHEDULE_ENABLED = booleanPreferencesKey(Constants.Prefs.SCHEDULE_ENABLED)
        val SCHEDULE_START_HOUR = intPreferencesKey(Constants.Prefs.SCHEDULE_START_HOUR)
        val SCHEDULE_START_MINUTE = intPreferencesKey(Constants.Prefs.SCHEDULE_START_MINUTE)
        val SCHEDULE_END_HOUR = intPreferencesKey(Constants.Prefs.SCHEDULE_END_HOUR)
        val SCHEDULE_END_MINUTE = intPreferencesKey(Constants.Prefs.SCHEDULE_END_MINUTE)
        val ACTIVE_DAYS = stringPreferencesKey(Constants.Prefs.ACTIVE_DAYS)
        val BLACKLIST = stringPreferencesKey(Constants.Prefs.BLACKLIST)
        val WHITELIST = stringPreferencesKey(Constants.Prefs.WHITELIST)
        val WHITELIST_MODE = booleanPreferencesKey(Constants.Prefs.WHITELIST_MODE)
        val WHATSAPP_ENABLED = booleanPreferencesKey(Constants.Prefs.WHATSAPP_ENABLED)
        val WHATSAPP_BUSINESS_ENABLED = booleanPreferencesKey(Constants.Prefs.WHATSAPP_BUSINESS_ENABLED)

        // AI Settings
        val AI_ENABLED = booleanPreferencesKey(Constants.Prefs.AI_ENABLED)
        val AI_PROVIDER = stringPreferencesKey(Constants.Prefs.AI_PROVIDER)
        val AI_API_KEY = stringPreferencesKey(Constants.Prefs.AI_API_KEY)
        val AI_MODEL = stringPreferencesKey(Constants.Prefs.AI_MODEL)
        val AI_SYSTEM_PROMPT = stringPreferencesKey(Constants.Prefs.AI_SYSTEM_PROMPT)
    }

    // Bot enabled
    val isBotEnabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.BOT_ENABLED] ?: false }

    suspend fun setBotEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BOT_ENABLED] = enabled }
    }

    fun isBotEnabled(): Boolean = runBlocking { isBotEnabledFlow.first() }

    // Reply to groups
    val replyToGroupsFlow: Flow<Boolean> = dataStore.data.map { it[Keys.REPLY_TO_GROUPS] ?: false }

    suspend fun setReplyToGroups(enabled: Boolean) {
        dataStore.edit { it[Keys.REPLY_TO_GROUPS] = enabled }
    }

    fun shouldReplyToGroups(): Boolean = runBlocking { replyToGroupsFlow.first() }

    // Reply delay
    val replyDelayFlow: Flow<Long> = dataStore.data.map { it[Keys.REPLY_DELAY] ?: Constants.DEFAULT_REPLY_DELAY_MS }

    suspend fun setReplyDelay(delayMs: Long) {
        dataStore.edit { it[Keys.REPLY_DELAY] = delayMs }
    }

    fun getReplyDelay(): Long = runBlocking { replyDelayFlow.first() }

    // Cooldown
    val cooldownFlow: Flow<Long> = dataStore.data.map { it[Keys.COOLDOWN] ?: Constants.DEFAULT_COOLDOWN_MS }

    suspend fun setCooldown(cooldownMs: Long) {
        dataStore.edit { it[Keys.COOLDOWN] = cooldownMs }
    }

    fun getCooldown(): Long = runBlocking { cooldownFlow.first() }

    // Default reply
    val defaultReplyFlow: Flow<String?> = dataStore.data.map { it[Keys.DEFAULT_REPLY] }

    suspend fun setDefaultReply(reply: String?) {
        dataStore.edit {
            if (reply.isNullOrBlank()) {
                it.remove(Keys.DEFAULT_REPLY)
            } else {
                it[Keys.DEFAULT_REPLY] = reply
            }
        }
    }

    fun getDefaultReply(): String? = runBlocking { defaultReplyFlow.first() }

    // Contact filter
    val contactFilterFlow: Flow<ContactFilter> = dataStore.data.map {
        try {
            ContactFilter.valueOf(it[Keys.CONTACT_FILTER] ?: ContactFilter.ALL.name)
        } catch (e: Exception) {
            ContactFilter.ALL
        }
    }

    suspend fun setContactFilter(filter: ContactFilter) {
        dataStore.edit { it[Keys.CONTACT_FILTER] = filter.name }
    }

    // Schedule enabled
    val scheduleEnabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.SCHEDULE_ENABLED] ?: false }

    suspend fun setScheduleEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SCHEDULE_ENABLED] = enabled }
    }

    fun isScheduleEnabled(): Boolean = runBlocking { scheduleEnabledFlow.first() }

    // Schedule start time
    val scheduleStartFlow: Flow<Pair<Int, Int>> = dataStore.data.map {
        Pair(
            it[Keys.SCHEDULE_START_HOUR] ?: 8,
            it[Keys.SCHEDULE_START_MINUTE] ?: 0
        )
    }

    suspend fun setScheduleStart(hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.SCHEDULE_START_HOUR] = hour
            it[Keys.SCHEDULE_START_MINUTE] = minute
        }
    }

    fun getScheduleStart(): Pair<Int, Int> = runBlocking { scheduleStartFlow.first() }

    // Schedule end time
    val scheduleEndFlow: Flow<Pair<Int, Int>> = dataStore.data.map {
        Pair(
            it[Keys.SCHEDULE_END_HOUR] ?: 22,
            it[Keys.SCHEDULE_END_MINUTE] ?: 0
        )
    }

    suspend fun setScheduleEnd(hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.SCHEDULE_END_HOUR] = hour
            it[Keys.SCHEDULE_END_MINUTE] = minute
        }
    }

    fun getScheduleEnd(): Pair<Int, Int> = runBlocking { scheduleEndFlow.first() }

    // Active days (stored as comma-separated list: "1,2,3,4,5,6,7")
    val activeDaysFlow: Flow<Set<Int>> = dataStore.data.map { prefs ->
        val daysString = prefs[Keys.ACTIVE_DAYS] ?: "1,2,3,4,5,6,7"
        daysString.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    suspend fun setActiveDays(days: Set<Int>) {
        dataStore.edit { it[Keys.ACTIVE_DAYS] = days.joinToString(",") }
    }

    fun getActiveDays(): Set<Int> = runBlocking { activeDaysFlow.first() }

    // Blacklist
    val blacklistFlow: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[Keys.BLACKLIST]?.split("|||")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun setBlacklist(contacts: Set<String>) {
        dataStore.edit { it[Keys.BLACKLIST] = contacts.joinToString("|||") }
    }

    suspend fun addToBlacklist(contact: String) {
        val current = blacklistFlow.first().toMutableSet()
        current.add(contact)
        setBlacklist(current)
    }

    suspend fun removeFromBlacklist(contact: String) {
        val current = blacklistFlow.first().toMutableSet()
        current.remove(contact)
        setBlacklist(current)
    }

    fun isInBlacklist(contact: String): Boolean = runBlocking {
        blacklistFlow.first().any { it.equals(contact, ignoreCase = true) }
    }

    // Whitelist
    val whitelistFlow: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[Keys.WHITELIST]?.split("|||")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun setWhitelist(contacts: Set<String>) {
        dataStore.edit { it[Keys.WHITELIST] = contacts.joinToString("|||") }
    }

    // Whitelist mode
    val whitelistModeFlow: Flow<Boolean> = dataStore.data.map { it[Keys.WHITELIST_MODE] ?: false }

    suspend fun setWhitelistMode(enabled: Boolean) {
        dataStore.edit { it[Keys.WHITELIST_MODE] = enabled }
    }

    fun isWhitelistMode(): Boolean = runBlocking { whitelistModeFlow.first() }

    fun isInWhitelist(contact: String): Boolean = runBlocking {
        whitelistFlow.first().any { it.equals(contact, ignoreCase = true) }
    }

    // WhatsApp enabled
    val whatsappEnabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.WHATSAPP_ENABLED] ?: true }

    suspend fun setWhatsappEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.WHATSAPP_ENABLED] = enabled }
    }

    // WhatsApp Business enabled
    val whatsappBusinessEnabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.WHATSAPP_BUSINESS_ENABLED] ?: true }

    suspend fun setWhatsappBusinessEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.WHATSAPP_BUSINESS_ENABLED] = enabled }
    }

    // AI enabled
    val aiEnabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.AI_ENABLED] ?: false }

    suspend fun setAiEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }

    fun isAiEnabled(): Boolean = runBlocking { aiEnabledFlow.first() }

    // AI provider
    val aiProviderFlow: Flow<AIProvider> = dataStore.data.map {
        try {
            AIProvider.valueOf(it[Keys.AI_PROVIDER] ?: AIProvider.OPENAI.name)
        } catch (e: Exception) {
            AIProvider.OPENAI
        }
    }

    suspend fun setAiProvider(provider: AIProvider) {
        dataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    fun getAiProvider(): AIProvider = runBlocking { aiProviderFlow.first() }

    // AI API Key
    val aiApiKeyFlow: Flow<String> = dataStore.data.map { it[Keys.AI_API_KEY] ?: "" }

    suspend fun setAiApiKey(apiKey: String) {
        dataStore.edit { it[Keys.AI_API_KEY] = apiKey }
    }

    fun getAiApiKey(): String = runBlocking { aiApiKeyFlow.first() }

    // AI Model
    val aiModelFlow: Flow<String> = dataStore.data.map { it[Keys.AI_MODEL] ?: "" }

    suspend fun setAiModel(model: String) {
        dataStore.edit { it[Keys.AI_MODEL] = model }
    }

    fun getAiModel(): String = runBlocking { aiModelFlow.first() }

    // AI System Prompt
    val aiSystemPromptFlow: Flow<String> = dataStore.data.map {
        it[Keys.AI_SYSTEM_PROMPT] ?: Constants.DEFAULT_AI_PROMPT
    }

    suspend fun setAiSystemPrompt(prompt: String) {
        dataStore.edit { it[Keys.AI_SYSTEM_PROMPT] = prompt }
    }

    fun getAiSystemPrompt(): String = runBlocking { aiSystemPromptFlow.first() }

    companion object {
        @Volatile
        private var INSTANCE: PreferencesManager? = null

        fun getInstance(context: Context): PreferencesManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PreferencesManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
