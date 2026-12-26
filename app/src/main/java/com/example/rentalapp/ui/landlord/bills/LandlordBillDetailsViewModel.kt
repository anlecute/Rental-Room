package com.example.rentalapp.ui.landlord.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.BillChargeType
import com.example.rentalapp.data.repository.RentalRepository
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.ui.bills.formatBillingMonth
import com.example.rentalapp.ui.bills.utilityBreakdownFor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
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

/** Loads one bill for the landlord and confirms payment in [RentalRepository]. */
@HiltViewModel(assistedFactory = LandlordBillDetailsViewModel.Factory::class)
class LandlordBillDetailsViewModel @AssistedInject constructor(
    @Assisted private val billId: String,
    private val rentalRepository: RentalRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val paymentAction = MutableStateFlow(PaymentActionState())

    init {
        viewModelScope.launch {
            runCatching { rentalRepository.load() }
        }
    }

    /** Adds one period-specific charge while the active bill remains unpaid. */
    fun addCharge(type: BillChargeType, label: String, amount: Long) {
        if (paymentAction.value.isSavingCharge) return
        paymentAction.value = paymentAction.value.copy(
            isSavingCharge = true,
            hasChargeSaveError = false
        )
        viewModelScope.launch {
            val saved = runCatching {
                rentalRepository.addBillCharge(billId, type, label, amount)
            }.isSuccess
            paymentAction.value = paymentAction.value.copy(
                isSavingCharge = false,
                hasChargeSaveError = !saved
            )
        }
    }

    val uiState: StateFlow<LandlordBillDetailsUiState> =
        combine(rentalRepository.snapshots, paymentAction) { snapshot, action ->
            snapshot.toBillDetailsUiState(billId = billId, action = action)
        }.onStart {
            emit(LandlordBillDetailsUiState.Loading)
        }.retryWhen { _, _ ->
            emit(LandlordBillDetailsUiState.Error)
            retries.first()
            emit(LandlordBillDetailsUiState.Loading)
            true
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LandlordBillDetailsUiState.Loading
        )

    /** Opens the payment confirmation dialog. */
    fun requestMarkAsPaid() {
        paymentAction.value = PaymentActionState(isConfirming = true)
    }

    /** Closes the payment confirmation dialog without saving. */
    fun dismissConfirmation() {
        paymentAction.value = paymentAction.value.copy(isConfirming = false)
    }

    /** Saves payment confirmation in SQLite and clears the dialog. */
    fun confirmMarkAsPaid() {
        if (paymentAction.value.isSaving) return
        paymentAction.value = PaymentActionState(isConfirming = false, isSaving = true)
        viewModelScope.launch {
            val saved = runCatching { rentalRepository.confirmPayment(billId) }.isSuccess
            paymentAction.value = PaymentActionState(hasSaveError = !saved)
        }
    }

    /** Reloads data after an error. */
    fun retry() {
        retries.tryEmit(Unit)
        viewModelScope.launch {
            runCatching { rentalRepository.load() }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(billId: String): LandlordBillDetailsViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private data class PaymentActionState(
    val isConfirming: Boolean = false,
    val isSaving: Boolean = false,
    val hasSaveError: Boolean = false,
    val isSavingCharge: Boolean = false,
    val hasChargeSaveError: Boolean = false
)

private fun RentalSnapshot.toBillDetailsUiState(
    billId: String,
    action: PaymentActionState
): LandlordBillDetailsUiState {
    val bill = bills.find { it.id == billId }
    val lease = bill?.let { b -> rentals.find { it.rentalId == b.rentalId } }
    val room = lease?.let { l -> rooms.find { it.id == l.roomId } }
    return if (bill == null || lease == null || room == null) {
        LandlordBillDetailsUiState.NotFound
    } else {
        val breakdown = utilityBreakdownFor(bill)
        LandlordBillDetailsUiState.Content(
            billId = bill.id,
            roomNumber = room.number,
            tenantName = lease.tenant,
            billingMonth = formatBillingMonth(bill.period),
            isPaid = bill.paid,
            canMarkAsPaid = !bill.paid && lease.checkOut == null,
            rentAmount = bill.rent,
            electricityAmount = breakdown.electricityCost,
            waterAmount = breakdown.waterCost,
            utilitiesAmount = bill.utilities,
            totalAmount = bill.total,
            extraCharges = bill.extraCharges,
            canEditCharges = !bill.paid && lease.checkOut == null &&
                lease.rentalId !in receipts,
            isSavingCharge = action.isSavingCharge,
            hasChargeSaveError = action.hasChargeSaveError,
            isConfirmingPayment = action.isConfirming && !bill.paid,
            isSaving = action.isSaving,
            hasSaveError = action.hasSaveError
        )
    }
}
