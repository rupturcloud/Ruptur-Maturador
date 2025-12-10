package com.meuapp.autoreply.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meuapp.autoreply.data.model.AIProvider
import com.meuapp.autoreply.data.model.ContactFilter
import com.meuapp.autoreply.data.model.ReplyRule
import com.meuapp.autoreply.data.repository.ReplyRepository
import com.meuapp.autoreply.util.PreferencesManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

data class SettingsUiState(
    val replyToGroups: Boolean = false,
    val replyDelay: Long = 1000,
    val cooldown: Long = 60000,
    val defaultReply: String = "",
    val contactFilter: ContactFilter = ContactFilter.ALL,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 8,
    val scheduleStartMinute: Int = 0,
    val scheduleEndHour: Int = 22,
    val scheduleEndMinute: Int = 0,
    val activeDays: Set<Int> = setOf(
        Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY,
        Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
    ),
    val whatsappEnabled: Boolean = true,
    val whatsappBusinessEnabled: Boolean = true,
    val blacklist: Set<String> = emptySet(),
    val whitelistMode: Boolean = false,
    val whitelist: Set<String> = emptySet(),
    // AI Settings
    val aiEnabled: Boolean = false,
    val aiProvider: AIProvider = AIProvider.OPENAI,
    val aiApiKey: String = "",
    val aiModel: String = "",
    val aiSystemPrompt: String = "",
    val isLoading: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = PreferencesManager.getInstance(application)
    private val repository = ReplyRepository.getInstance(application)
    private val gson = Gson()

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            combine(
                preferencesManager.replyToGroupsFlow,
                preferencesManager.replyDelayFlow,
                preferencesManager.cooldownFlow,
                preferencesManager.defaultReplyFlow,
                preferencesManager.contactFilterFlow
            ) { replyToGroups, delay, cooldown, defaultReply, filter ->
                SettingsUiState(
                    replyToGroups = replyToGroups,
                    replyDelay = delay,
                    cooldown = cooldown,
                    defaultReply = defaultReply ?: "",
                    contactFilter = filter,
                    isLoading = false
                )
            }.collect { partial ->
                _uiState.update { current ->
                    partial.copy(
                        scheduleEnabled = current.scheduleEnabled,
                        scheduleStartHour = current.scheduleStartHour,
                        scheduleStartMinute = current.scheduleStartMinute,
                        scheduleEndHour = current.scheduleEndHour,
                        scheduleEndMinute = current.scheduleEndMinute,
                        activeDays = current.activeDays,
                        whatsappEnabled = current.whatsappEnabled,
                        whatsappBusinessEnabled = current.whatsappBusinessEnabled,
                        blacklist = current.blacklist,
                        whitelistMode = current.whitelistMode,
                        whitelist = current.whitelist
                    )
                }
            }
        }

        viewModelScope.launch {
            preferencesManager.scheduleEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(scheduleEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            preferencesManager.scheduleStartFlow.collect { (hour, minute) ->
                _uiState.update {
                    it.copy(scheduleStartHour = hour, scheduleStartMinute = minute)
                }
            }
        }

        viewModelScope.launch {
            preferencesManager.scheduleEndFlow.collect { (hour, minute) ->
                _uiState.update {
                    it.copy(scheduleEndHour = hour, scheduleEndMinute = minute)
                }
            }
        }

        viewModelScope.launch {
            preferencesManager.activeDaysFlow.collect { days ->
                _uiState.update { it.copy(activeDays = days) }
            }
        }

        viewModelScope.launch {
            preferencesManager.whatsappEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(whatsappEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            preferencesManager.whatsappBusinessEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(whatsappBusinessEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            preferencesManager.blacklistFlow.collect { list ->
                _uiState.update { it.copy(blacklist = list) }
            }
        }

        viewModelScope.launch {
            preferencesManager.whitelistModeFlow.collect { mode ->
                _uiState.update { it.copy(whitelistMode = mode) }
            }
        }

        viewModelScope.launch {
            preferencesManager.whitelistFlow.collect { list ->
                _uiState.update { it.copy(whitelist = list) }
            }
        }

        // AI Settings
        viewModelScope.launch {
            preferencesManager.aiEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(aiEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            preferencesManager.aiProviderFlow.collect { provider ->
                _uiState.update { it.copy(aiProvider = provider) }
            }
        }

        viewModelScope.launch {
            preferencesManager.aiApiKeyFlow.collect { key ->
                _uiState.update { it.copy(aiApiKey = key) }
            }
        }

        viewModelScope.launch {
            preferencesManager.aiModelFlow.collect { model ->
                _uiState.update { it.copy(aiModel = model) }
            }
        }

        viewModelScope.launch {
            preferencesManager.aiSystemPromptFlow.collect { prompt ->
                _uiState.update { it.copy(aiSystemPrompt = prompt) }
            }
        }
    }

    fun setReplyToGroups(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setReplyToGroups(enabled)
        }
    }

    fun setReplyDelay(delayMs: Long) {
        viewModelScope.launch {
            preferencesManager.setReplyDelay(delayMs)
        }
    }

    fun setCooldown(cooldownMs: Long) {
        viewModelScope.launch {
            preferencesManager.setCooldown(cooldownMs)
        }
    }

    fun setDefaultReply(reply: String) {
        viewModelScope.launch {
            preferencesManager.setDefaultReply(reply.ifBlank { null })
        }
    }

    fun setContactFilter(filter: ContactFilter) {
        viewModelScope.launch {
            preferencesManager.setContactFilter(filter)
        }
    }

    fun setScheduleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setScheduleEnabled(enabled)
        }
    }

    fun setScheduleStart(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesManager.setScheduleStart(hour, minute)
        }
    }

    fun setScheduleEnd(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesManager.setScheduleEnd(hour, minute)
        }
    }

    fun toggleDay(day: Int) {
        viewModelScope.launch {
            val currentDays = _uiState.value.activeDays.toMutableSet()
            if (day in currentDays) {
                currentDays.remove(day)
            } else {
                currentDays.add(day)
            }
            preferencesManager.setActiveDays(currentDays)
        }
    }

    fun setWhatsappEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setWhatsappEnabled(enabled)
        }
    }

    fun setWhatsappBusinessEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setWhatsappBusinessEnabled(enabled)
        }
    }

    fun addToBlacklist(contact: String) {
        viewModelScope.launch {
            preferencesManager.addToBlacklist(contact)
        }
    }

    fun removeFromBlacklist(contact: String) {
        viewModelScope.launch {
            preferencesManager.removeFromBlacklist(contact)
        }
    }

    fun setWhitelistMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setWhitelistMode(enabled)
        }
    }

    fun setWhitelist(contacts: Set<String>) {
        viewModelScope.launch {
            preferencesManager.setWhitelist(contacts)
        }
    }

    // AI Settings functions
    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setAiEnabled(enabled)
        }
    }

    fun setAiProvider(provider: AIProvider) {
        viewModelScope.launch {
            preferencesManager.setAiProvider(provider)
        }
    }

    fun setAiApiKey(apiKey: String) {
        viewModelScope.launch {
            preferencesManager.setAiApiKey(apiKey)
        }
    }

    fun setAiModel(model: String) {
        viewModelScope.launch {
            preferencesManager.setAiModel(model)
        }
    }

    fun setAiSystemPrompt(prompt: String) {
        viewModelScope.launch {
            preferencesManager.setAiSystemPrompt(prompt)
        }
    }

    // Backup functions
    suspend fun exportRules(): String {
        val rules = repository.getAllRules()
        return gson.toJson(rules)
    }

    suspend fun importRules(json: String): Boolean {
        return try {
            val type = object : TypeToken<List<ReplyRule>>() {}.type
            val rules: List<ReplyRule> = gson.fromJson(json, type)
            rules.forEach { rule ->
                repository.insertRule(rule.copy(id = 0))
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
