package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.PaymentSettings
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.data.repository.DemoTenantRoomRepository
import com.example.rentalapp.data.repository.RentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RentalWorkspaceUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
internal class RentalWorkspaceModel @Inject constructor(
    val repository: RentalRepository,
    val tenantRoomRepository: DemoTenantRoomRepository
) : ViewModel() {
    var failed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
    private val mutableUiState = MutableStateFlow(RentalWorkspaceUiState())
    val uiState: StateFlow<RentalWorkspaceUiState> = mutableUiState.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        failed = false
        mutableUiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                repository.load()
                mutableUiState.update { it.copy(loading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
                mutableUiState.update { it.copy(loading = false, error = "Could not load data") }
            }
        }
    }

    suspend fun saveRoom(room: RoomUiModel, isNew: Boolean) = repository.saveRoom(room, isNew)

    suspend fun deleteRoom(roomId: String) = repository.deleteRoom(roomId)

    suspend fun checkIn(room: RoomUiModel, username: String, password: String) =
        repository.checkIn(room, username, password)

    suspend fun issueTenantAccount(rentalId: String, username: String, password: String) =
        repository.issueTenantAccount(rentalId, username, password)

    suspend fun checkOut(settlement: Settlement) = repository.checkOut(settlement)

    suspend fun recordReading(
        rentalId: String,
        date: LocalDate,
        meters: Meters,
        changes: List<MeterChange>
    ) = repository.recordReading(rentalId, date, meters, changes)

    suspend fun saveRates(period: String, rates: Meters) = repository.saveRates(period, rates)

    suspend fun savePaymentSettings(settings: PaymentSettings) =
        repository.savePaymentSettings(settings)
}
