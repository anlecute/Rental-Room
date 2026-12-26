package com.example.rentalapp.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.preferences
                .catch { error ->
                    mutableState.update { it.copy(error = error.message) }
                }
                .collect { preferences ->
                    mutableState.update { it.copy(preferences = preferences, error = null) }
                }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) = update {
        repository.setNotificationsEnabled(enabled)
    }
    fun setPaymentRemindersEnabled(enabled: Boolean) =
        update { repository.setPaymentRemindersEnabled(enabled) }
    fun setUtilityRemindersEnabled(enabled: Boolean) =
        update { repository.setUtilityRemindersEnabled(enabled) }
    fun setMaintenanceNotificationsEnabled(enabled: Boolean) =
        update { repository.setMaintenanceNotificationsEnabled(enabled) }
    fun setReminderDay(day: Int) = update { repository.setReminderDay(day) }
    fun setDefaultRoomFilter(filter: String) = update { repository.setDefaultRoomFilter(filter) }

    private fun update(action: suspend () -> Unit) {
        if (mutableState.value.saving) return
        viewModelScope.launch {
            mutableState.update { it.copy(saving = true, error = null) }
            try {
                action()
            } catch (error: IOException) {
                mutableState.update { it.copy(error = error.message) }
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }
}
