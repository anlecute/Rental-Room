package com.example.rentalapp.ui.landlord.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.ui.bills.formatBillingMonth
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

/** Loads and filters bills for the landlord Bills list. */
@HiltViewModel
class LandlordBillListViewModel @Inject constructor(
    private val rentalRepository: RentalRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val selectedFilter = MutableStateFlow(BillFilter.ALL)
    private val roomIdFilter = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            runCatching { rentalRepository.load() }
        }
    }

    val uiState: StateFlow<LandlordBillListUiState> =
        combine(
            rentalRepository.snapshots,
            selectedFilter,
            roomIdFilter
        ) { snapshot, filter, roomId ->
            snapshot.toBillListUiState(filter = filter, roomId = roomId)
        }.onStart {
            emit(LandlordBillListUiState.Loading)
        }.retryWhen { _, _ ->
            emit(LandlordBillListUiState.Error)
            retries.first()
            emit(LandlordBillListUiState.Loading)
            true
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LandlordBillListUiState.Loading
        )

    /** Filters bills by payment status. */
    fun selectFilter(filter: BillFilter) {
        selectedFilter.value = filter
    }

    /** Restricts the list to one room when opened from Room Details, or `null` for all rooms. */
    fun filterByRoom(roomId: String?) {
        roomIdFilter.value = roomId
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

private fun RentalSnapshot.toBillListUiState(
    filter: BillFilter,
    roomId: String?
): LandlordBillListUiState {
    val scopedBills = if (roomId == null) bills else forRoom(roomId)
    val rows = scopedBills.mapNotNull { bill ->
        val lease = rentals.find { it.rentalId == bill.rentalId } ?: return@mapNotNull null
        val room = rooms.find { it.id == lease.roomId } ?: return@mapNotNull null
        LandlordBillRowUi(
            billId = bill.id,
            roomId = room.id,
            roomNumber = room.number,
            tenantName = lease.tenant,
            billingMonth = formatBillingMonth(bill.period),
            totalAmount = bill.total,
            isPaid = bill.paid,
            isSettled = !bill.paid && lease.checkOut != null
        )
    }
    return if (rows.isEmpty()) {
        LandlordBillListUiState.Empty
    } else {
        val outstanding = rows.filterNot { it.isPaid || it.isSettled }
        val filtered = when (filter) {
            BillFilter.ALL -> rows
            BillFilter.UNPAID -> outstanding
            BillFilter.PAID -> rows.filter { it.isPaid }
        }
        LandlordBillListUiState.Content(
            billingMonth = rows.first().billingMonth,
            paidCount = rows.count { it.isPaid },
            totalCount = rows.size,
            unpaidTotal = outstanding.sumOf { it.totalAmount },
            selectedFilter = filter,
            bills = filtered
        )
    }
}
