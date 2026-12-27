package com.example.rentalapp.ui.landlord.utilities

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.repository.RentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UtilityReadingsUiState(val saving: Boolean = false, val error: String? = null)

@HiltViewModel
class UtilityReadingsViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val repository: RentalRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(UtilityReadingsUiState())
    val uiState: StateFlow<UtilityReadingsUiState> = mutableState.asStateFlow()

    fun save(
        rentalId: String,
        date: LocalDate,
        meters: Meters,
        changes: List<MeterChange>,
        onSuccess: () -> Unit
    ) {
        if (mutableState.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                repository.recordReading(rentalId, date, meters, changes)
                savedState["saved"] = true
                onSuccess()
            } catch (error: Exception) {
                mutableState.update { it.copy(error = error.message) }
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }
}
