package com.example.rentalapp.ui.landlord.rooms

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.data.repository.RentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckOutUiState(
    val saving: Boolean = false,
    val submitted: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CheckOutViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val repository: RentalRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        CheckOutUiState(submitted = savedState["submitted"] ?: false)
    )
    val uiState: StateFlow<CheckOutUiState> = mutableState.asStateFlow()

    fun submit(settlement: Settlement, onSuccess: () -> Unit) {
        if (mutableState.value.saving) return
        savedState["submitted"] = true
        mutableState.update { it.copy(saving = true, submitted = true, error = null) }
        viewModelScope.launch {
            try {
                repository.checkOut(settlement)
                onSuccess()
            } catch (error: Exception) {
                mutableState.update { it.copy(error = error.message) }
            } finally {
                mutableState.update { it.copy(saving = false) }
            }
        }
    }
}
