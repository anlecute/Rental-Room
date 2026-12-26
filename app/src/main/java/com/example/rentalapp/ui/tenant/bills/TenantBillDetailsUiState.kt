package com.example.rentalapp.ui.tenant.bills

import com.example.rentalapp.data.model.BillCharge

/** One bill of the tenant's room, shown in details and previous-month history. */
data class TenantBillUi(
    val billId: String,
    val billingMonth: String,
    val isPaid: Boolean,
    val rentAmount: Long,
    val electricityAmount: Long?,
    val waterAmount: Long?,
    val utilitiesAmount: Long,
    val totalAmount: Long,
    val transferNote: String,
    val extraCharges: List<BillCharge> = emptyList()
)

/** UI state of [TenantBillDetailsScreen]. */
sealed interface TenantBillDetailsUiState {
    data object Loading : TenantBillDetailsUiState
    data object NoLinkedRoom : TenantBillDetailsUiState
    data object Empty : TenantBillDetailsUiState
    data object Error : TenantBillDetailsUiState
    data class Content(
        val roomNumber: String,
        val currentBill: TenantBillUi,
        val previousBills: List<TenantBillUi>,
        val bankName: String = "",
        val bankAccountNumber: String = "",
        val accountHolderName: String = ""
    ) : TenantBillDetailsUiState
}
