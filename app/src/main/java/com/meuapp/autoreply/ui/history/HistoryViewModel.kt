package com.meuapp.autoreply.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meuapp.autoreply.data.model.MessageLog
import com.meuapp.autoreply.data.repository.ReplyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HistoryUiState(
    val logs: List<MessageLog> = emptyList(),
    val filteredLogs: List<MessageLog> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val error: String? = null
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReplyRepository.getInstance(application)

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        observeLogs()
    }

    private fun observeLogs() {
        viewModelScope.launch {
            repository.getAllLogsFlow()
                .catch { e ->
                    _uiState.update { it.copy(error = e.message, isLoading = false) }
                }
                .collect { logs ->
                    _uiState.update {
                        it.copy(
                            logs = logs,
                            filteredLogs = filterLogs(logs, it.searchQuery),
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                filteredLogs = filterLogs(it.logs, query)
            )
        }
    }

    private fun filterLogs(logs: List<MessageLog>, query: String): List<MessageLog> {
        if (query.isBlank()) return logs
        return logs.filter { log ->
            log.contactName.contains(query, ignoreCase = true) ||
                    log.receivedMessage.contains(query, ignoreCase = true) ||
                    log.sentReply.contains(query, ignoreCase = true)
        }
    }

    fun deleteLog(log: MessageLog) {
        viewModelScope.launch {
            repository.deleteLog(log)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.deleteAllLogs()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
