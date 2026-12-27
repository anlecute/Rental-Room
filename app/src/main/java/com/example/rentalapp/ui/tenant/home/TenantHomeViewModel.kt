package com.example.rentalapp.ui.tenant.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MonthlyElectricity
import com.example.rentalapp.data.model.RoomBill
import com.example.rentalapp.data.model.RoomSummary
import com.example.rentalapp.data.repository.PropertyRepository
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.ui.components.ElectricityBar
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

/** Combines one room's information, bill, electricity use and maintenance requests. */
@HiltViewModel(assistedFactory = TenantHomeViewModel.Factory::class)
class TenantHomeViewModel @AssistedInject constructor(
    @Assisted private val roomId: String,
    propertyRepository: PropertyRepository,
    rentalRepository: RentalRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<TenantHomeUiState> = combine(
        propertyRepository.observeRooms(),
        propertyRepository.observeCurrentBills(),
        propertyRepository.observeRoomElectricity(roomId),
        rentalRepository.snapshots.map { it.activeRequests(roomId) }
    ) { rooms, bills, electricity, requests ->
        toUiState(rooms, bills, electricity, requests, roomId)
    }.retryWhen { _, _ ->
        emit(TenantHomeUiState.Error)
        retries.first()
        emit(TenantHomeUiState.Loading)
        true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TenantHomeUiState.Loading
    )

    /** Loads the home again after an error. Does nothing in any other state. */
    fun retry() {
        retries.tryEmit(Unit)
    }

    /** Creates the ViewModel for one room. */
    @AssistedFactory
    interface Factory {
        fun create(roomId: String): TenantHomeViewModel
    }

    private companion object {
        /** Keeps the data through a rotation, and stops loading when the app is in the background. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun toUiState(
    rooms: List<RoomSummary>,
    bills: List<RoomBill>,
    electricity: List<MonthlyElectricity>,
    requests: List<MaintenanceRequest>,
    roomId: String
): TenantHomeUiState {
    val room = rooms.find { it.id == roomId } ?: return TenantHomeUiState.NotFound
    val bill = bills.find { it.roomId == roomId }
    return TenantHomeUiState.Content(
        roomNumber = room.number,
        floor = room.floor,
        tenantName = room.tenantName,
        securityDeposit = room.securityDeposit,
        bill = bill?.let {
            TenantBillUi(
                billingMonth = it.billingMonth,
                amountDue = it.total,
                isPaid = it.isPaid,
                electricityKwh = it.electricityKwh,
                electricityCost = it.electricityCost,
                waterM3 = it.waterM3,
                waterCost = it.waterCost
            )
        },
        electricityHistory = electricity.map { ElectricityBar(it.monthLabel, it.kwh) },
        maintenanceRequests = requests.map {
            TenantMaintenanceRowUi(id = it.id, itemName = it.itemName, status = it.status)
        }
    )
}
