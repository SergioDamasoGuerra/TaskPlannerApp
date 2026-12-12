package com.example.taskplanner.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.repository.NotificationPreferences
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationSettingsState(val enabled: Boolean? = null, val failed: Boolean = false)

class NotificationSettingsViewModel(private val preferences: NotificationPreferences) : ViewModel() {
    private val saveFailed = MutableStateFlow(false)
    val state = combine(preferences.enabled, saveFailed) { enabled, failed ->
        NotificationSettingsState(enabled, failed)
    }.catch {
        if (it !is IOException) throw it
        emit(NotificationSettingsState(failed = true))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationSettingsState())

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                preferences.setEnabled(enabled)
                saveFailed.value = false
            } catch (_: IOException) {
                saveFailed.value = true
            }
        }
    }
}
