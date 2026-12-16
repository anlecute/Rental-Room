package com.example.rentalapp.ui.landlord.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

/** Combines every room's maintenance requests with their room numbers. */
@HiltViewModel
class LandlordMaintenanceListViewModel @Inject constructor(
    maintenanceRepository: MaintenanceRepository,
    roomNumberRepository: RoomNumberRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<LandlordMaintenanceListUiState> =
        combine(
            maintenanceRepository.observeRequests(),
            roomNumberRepository.observeRoomNumbers(),
            ::toUiState
        ).retryWhen { _, _ ->
            emit(LandlordMaintenanceListUiState.Error)
            retries.first()
            emit(LandlordMaintenanceListUiState.Loading)
            true
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LandlordMaintenanceListUiState.Loading
        )

    /** Loads the list again after an error. Does nothing in any other state. */
    fun retry() {
        retries.tryEmit(Unit)
    }

    private companion object {
        /** Keeps the data through a rotation, and stops loading when the app is in the background. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun toUiState(
    requests: List<MaintenanceRequest>,
    roomNumbers: Map<String, String>
): LandlordMaintenanceListUiState {
    if (requests.isEmpty()) return LandlordMaintenanceListUiState.Empty
    val rows = requests.map { it.toRowUi(roomNumbers[it.roomId]) }
    return LandlordMaintenanceListUiState.Content(requests = rows, totalCost = rows.totalCost())
}

private fun List<MaintenanceRequestRowUi>.totalCost(): MaintenanceTotalCost? {
    val costs = mapNotNull { it.cost }
    if (costs.isEmpty()) return null
    return MaintenanceTotalCost(
        amount = costs.sumOf { it.amount },
        includesEstimates = costs.any { it.isEstimate },
        unspecifiedCount = size - costs.size
    )
}

private fun MaintenanceRequest.toRowUi(roomNumber: String?) = MaintenanceRequestRowUi(
    id = id,
    itemName = itemName,
    roomNumber = roomNumber,
    description = description,
    status = status,
    cost = actualCost?.let { MaintenanceCost(amount = it, isEstimate = false) }
        ?: estimatedCost?.let { MaintenanceCost(amount = it, isEstimate = true) }
)
