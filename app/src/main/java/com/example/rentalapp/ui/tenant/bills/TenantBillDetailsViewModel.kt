package com.example.rentalapp.ui.tenant.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.bills.formatBillingMonth
import com.example.rentalapp.ui.bills.utilityBreakdownFor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Loads the current and previous bills of the Tenant's linked room. */
@HiltViewModel
class TenantBillDetailsViewModel @Inject constructor(
    private val rentalRepository: RentalRepository,
    tenantRoomRepository: TenantRoomRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val selectedBillId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            runCatching { rentalRepository.load() }
        }
    }

    val uiState: StateFlow<TenantBillDetailsUiState> =
        combine(
            tenantRoomRepository.observeTenantRoomId(),
            rentalRepository.snapshots,
            selectedBillId
        ) { roomId, snapshot, selectedId ->
            if (roomId == null) {
                TenantBillDetailsUiState.NoLinkedRoom
            } else {
                snapshot.toTenantBillUiState(roomId = roomId, selectedBillId = selectedId)
            }
        }.onStart {
            emit(TenantBillDetailsUiState.Loading)
        }.retryWhen { _, _ ->
            emit(TenantBillDetailsUiState.Error)
            retries.first()
            emit(TenantBillDetailsUiState.Loading)
            true
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TenantBillDetailsUiState.Loading
        )

    /** Switches the displayed bill to another month in the tenant's bill history. */
    fun selectBill(billId: String) {
        selectedBillId.value = billId
    }

    /** Reloads data after an error. */
    fun retry() {
        retries.tryEmit(Unit)
        viewModelScope.launch {
            runCatching { rentalRepository.load() }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun RentalSnapshot.toTenantBillUiState(
    roomId: String,
    selectedBillId: String?
): TenantBillDetailsUiState {
    val room = rooms.find { it.id == roomId }
    val activeLease = room?.let { active(roomId) }
    val roomBills = when {
        room == null -> emptyList()
        activeLease != null -> bills.filter { it.rentalId == activeLease.rentalId }
        else -> emptyList()
    }
    return when {
        room == null -> TenantBillDetailsUiState.NoLinkedRoom

        roomBills.isEmpty() -> TenantBillDetailsUiState.Empty

        else -> {
            val items = roomBills.map { bill ->
                val month = formatBillingMonth(bill.period)
                val breakdown = utilityBreakdownFor(bill)
                TenantBillUi(
                    billId = bill.id,
                    billingMonth = month,
                    isPaid = bill.paid,
                    rentAmount = bill.rent,
                    electricityAmount = breakdown.electricityCost,
                    waterAmount = breakdown.waterCost,
                    utilitiesAmount = bill.utilities,
                    totalAmount = bill.total,
                    transferNote = "Room ${room.number} $month",
                    extraCharges = bill.extraCharges
                )
            }
            val current = items.find { it.billId == selectedBillId } ?: items.first()
            TenantBillDetailsUiState.Content(
                roomNumber = room.number,
                currentBill = current,
                bankName = payment?.bank.orEmpty(),
                bankAccountNumber = payment?.account.orEmpty(),
                accountHolderName = payment?.holder.orEmpty(),
                previousBills = items.filterNot { it.billId == current.billId }
            )
        }
    }
}
