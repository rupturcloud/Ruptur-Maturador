package com.meuapp.autoreply.ui.rules

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meuapp.autoreply.data.model.MatchType
import com.meuapp.autoreply.data.model.ReplyRule
import com.meuapp.autoreply.data.repository.ReplyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RulesUiState(
    val rules: List<ReplyRule> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class RulesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReplyRepository.getInstance(application)

    private val _uiState = MutableStateFlow(RulesUiState())
    val uiState: StateFlow<RulesUiState> = _uiState.asStateFlow()

    init {
        observeRules()
    }

    private fun observeRules() {
        viewModelScope.launch {
            repository.getAllRulesFlow()
                .catch { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
                .collect { rules ->
                    _uiState.update { it.copy(rules = rules, isLoading = false) }
                }
        }
    }

    fun toggleRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setRuleEnabled(ruleId, enabled)
        }
    }

    fun deleteRule(rule: ReplyRule) {
        viewModelScope.launch {
            repository.deleteRule(rule)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

// ViewModel for Create/Edit Rule
data class CreateRuleUiState(
    val trigger: String = "",
    val response: String = "",
    val matchType: MatchType = MatchType.CONTAINS,
    val isEnabled: Boolean = true,
    val replyOnce: Boolean = false,
    val delayMs: Long = 0,
    val priority: Int = 0,
    val useAI: Boolean = false,
    val isEditing: Boolean = false,
    val editingRuleId: Long? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val error: String? = null
)

class CreateRuleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReplyRepository.getInstance(application)

    private val _uiState = MutableStateFlow(CreateRuleUiState())
    val uiState: StateFlow<CreateRuleUiState> = _uiState.asStateFlow()

    fun loadRule(ruleId: Long) {
        viewModelScope.launch {
            val rule = repository.getRuleById(ruleId)
            if (rule != null) {
                _uiState.update {
                    it.copy(
                        trigger = rule.trigger,
                        response = rule.response,
                        matchType = rule.matchType,
                        isEnabled = rule.isEnabled,
                        replyOnce = rule.replyOnce,
                        delayMs = rule.delayMs,
                        priority = rule.priority,
                        useAI = rule.useAI,
                        isEditing = true,
                        editingRuleId = ruleId
                    )
                }
            }
        }
    }

    fun updateTrigger(trigger: String) {
        _uiState.update { it.copy(trigger = trigger) }
    }

    fun updateResponse(response: String) {
        _uiState.update { it.copy(response = response) }
    }

    fun updateMatchType(matchType: MatchType) {
        _uiState.update { it.copy(matchType = matchType) }
    }

    fun updateEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isEnabled = enabled) }
    }

    fun updateReplyOnce(replyOnce: Boolean) {
        _uiState.update { it.copy(replyOnce = replyOnce) }
    }

    fun updateDelay(delayMs: Long) {
        _uiState.update { it.copy(delayMs = delayMs) }
    }

    fun updatePriority(priority: Int) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun updateUseAI(useAI: Boolean) {
        _uiState.update { it.copy(useAI = useAI) }
    }

    fun saveRule() {
        val state = _uiState.value

        // Validation
        if (state.matchType != MatchType.ALL && state.trigger.isBlank()) {
            _uiState.update { it.copy(error = "Informe o texto de gatilho") }
            return
        }
        // Only require response if not using AI
        if (!state.useAI && state.response.isBlank()) {
            _uiState.update { it.copy(error = "Informe a resposta") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }

            try {
                val rule = ReplyRule(
                    id = state.editingRuleId ?: 0,
                    trigger = state.trigger,
                    response = state.response,
                    matchType = state.matchType,
                    isEnabled = state.isEnabled,
                    replyOnce = state.replyOnce,
                    delayMs = state.delayMs,
                    priority = state.priority,
                    useAI = state.useAI
                )

                if (state.isEditing) {
                    repository.updateRule(rule)
                } else {
                    repository.insertRule(rule)
                }

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
