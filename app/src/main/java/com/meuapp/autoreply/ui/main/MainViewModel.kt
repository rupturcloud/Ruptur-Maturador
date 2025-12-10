package com.meuapp.autoreply.ui.main

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meuapp.autoreply.data.repository.ReplyRepository
import com.meuapp.autoreply.service.ForegroundService
import com.meuapp.autoreply.service.NotificationListener
import com.meuapp.autoreply.util.PreferencesManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MainUiState(
    val isBotEnabled: Boolean = false,
    val todayCount: Int = 0,
    val totalRules: Int = 0,
    val isNotificationAccessGranted: Boolean = false,
    val isLoading: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = PreferencesManager.getInstance(application)
    private val repository = ReplyRepository.getInstance(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadData()
        observePreferences()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val todayCount = repository.getTodayCount()
            val rulesCount = repository.getRulesCount()
            val isEnabled = preferencesManager.isBotEnabled()
            val hasAccess = isNotificationServiceEnabled()

            _uiState.update {
                it.copy(
                    isBotEnabled = isEnabled,
                    todayCount = todayCount,
                    totalRules = rulesCount,
                    isNotificationAccessGranted = hasAccess,
                    isLoading = false
                )
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.isBotEnabledFlow.collect { isEnabled ->
                _uiState.update { it.copy(isBotEnabled = isEnabled) }
            }
        }

        viewModelScope.launch {
            repository.getAllRulesFlow().collect { rules ->
                _uiState.update { it.copy(totalRules = rules.size) }
            }
        }
    }

    fun toggleBot(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setBotEnabled(enabled)

            if (enabled) {
                ForegroundService.start(getApplication())
                // Request rebind to ensure listener is connected
                NotificationListener.requestRebind(getApplication())
            } else {
                ForegroundService.stop(getApplication())
            }
        }
    }

    fun refreshData() {
        loadData()
    }

    fun checkNotificationAccess(): Boolean {
        val isGranted = isNotificationServiceEnabled()
        _uiState.update { it.copy(isNotificationAccessGranted = isGranted) }
        return isGranted
    }

    /**
     * Check if notification listener permission is granted by reading system settings
     */
    private fun isNotificationServiceEnabled(): Boolean {
        val context = getApplication<Application>()
        val packageName = context.packageName
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )

        if (!TextUtils.isEmpty(flat)) {
            val names = flat.split(":").toTypedArray()
            for (name in names) {
                val componentName = ComponentName.unflattenFromString(name)
                if (componentName != null && componentName.packageName == packageName) {
                    return true
                }
            }
        }
        return false
    }
}
