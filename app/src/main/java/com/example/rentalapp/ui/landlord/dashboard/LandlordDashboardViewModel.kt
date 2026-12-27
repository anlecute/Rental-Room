package com.example.rentalapp.ui.landlord.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MonthlyElectricity
import com.example.rentalapp.data.model.RoomBill
import com.example.rentalapp.data.model.RoomSummary
import com.example.rentalapp.data.repository.InventoryRepository
import com.example.rentalapp.data.repository.PropertyRepository
import com.example.rentalapp.ui.components.ElectricityBar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

/** Combines rooms, bills, electricity use and inventory items for the Dashboard. */
@HiltViewModel
class LandlordDashboardViewModel @Inject constructor(
    propertyRepository: PropertyRepository,
    inventoryRepository: InventoryRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<LandlordDashboardUiState> = combine(
        propertyRepository.observeRooms(),
        propertyRepository.observeCurrentBills(),
        propertyRepository.observeBuildingElectricity(),
        inventoryRepository.observeAllItems(),
        ::toUiState
    ).retryWhen { _, _ ->
        emit(LandlordDashboardUiState.Error)
        retries.first()
        emit(LandlordDashboardUiState.Loading)
        true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LandlordDashboardUiState.Loading
    )

    /** Loads the dashboard again after an error. Does nothing in any other state. */
    fun retry() {
        retries.tryEmit(Unit)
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
    items: List<InventoryItem>
): LandlordDashboardUiState {
    val roomsById = rooms.associateBy { it.id }
    val unpaidBills = bills.filterNot { it.isPaid }
    return LandlordDashboardUiState.Content(
        billingMonth = bills.firstOrNull()?.billingMonth.orEmpty(),
        collected = bills.filter { it.isPaid }.sumOf { it.total },
        totalDue = bills.sumOf { it.total },
        occupiedCount = rooms.count { it.occupied },
        totalRooms = rooms.size,
        vacantRoomNumbers = rooms.filterNot { it.occupied }.map { it.number },
        unpaidRooms = unpaidBills.map { bill ->
            val room = roomsById[bill.roomId]
            UnpaidRoomUi(
                roomId = bill.roomId,
                roomNumber = room?.number,
                tenantName = room?.tenantName,
                billingMonth = bill.billingMonth,
                amount = bill.total
            )
        },
        unpaidTotal = unpaidBills.sumOf { it.total },
        missingUtilityRooms = bills
            .filter { it.electricityKwh == null || it.waterM3 == null }
            .map { bill ->
                val room = roomsById[bill.roomId]
                MissingUtilityRoomUi(
                    roomId = bill.roomId,
                    roomNumber = room?.number,
                    tenantName = room?.tenantName
                )
            },
        damagedOrLostItems = items
            .filter { it.itemCondition != ItemCondition.GOOD }
            .map { item ->
                val room = roomsById[item.roomId]
                DamagedItemUi(
                    roomId = item.roomId,
                    itemId = item.id,
                    roomNumber = room?.number,
                    itemName = item.itemName,
                    itemCondition = item.itemCondition,
                    tenantName = room?.tenantName
                )
            },
        electricityHistory = electricity.map { ElectricityBar(it.monthLabel, it.kwh) }
    )
}
