package com.example.rentalapp.ui.tenant.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.maintenance.toRowUi
import com.example.rentalapp.ui.maintenance.totalCost
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

/** The maintenance requests of the Tenant's own room. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TenantMaintenanceListViewModel @Inject constructor(
    maintenanceRepository: MaintenanceRepository,
    tenantRoomRepository: TenantRoomRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<TenantMaintenanceListUiState> =
        combine(
            tenantRoomRepository.observeTenantRoomId(),
            tenantRoomRepository.observeTenantRentalId()
        ) { roomId, rentalId -> roomId to rentalId }
            .distinctUntilChanged()
            .flatMapLatest { (roomId, rentalId) ->
                if (roomId == null || rentalId == null) {
                    flowOf(TenantMaintenanceListUiState.NoLinkedRoom)
                } else {
                    maintenanceRepository.observeRequestsForRental(roomId, rentalId)
                        .map(::toUiState)
                        // Another room's requests must not stay on screen while this room's load.
                        .onStart { emit(TenantMaintenanceListUiState.Loading) }
                }
            }.retryWhen { _, _ ->
                emit(TenantMaintenanceListUiState.Error)
                retries.first()
                emit(TenantMaintenanceListUiState.Loading)
                true
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = TenantMaintenanceListUiState.Loading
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

private fun toUiState(requests: List<MaintenanceRequest>): TenantMaintenanceListUiState {
    if (requests.isEmpty()) return TenantMaintenanceListUiState.Empty
    val rows = requests.map { it.toRowUi() }
    return TenantMaintenanceListUiState.Content(requests = rows, totalCost = rows.totalCost())
}
