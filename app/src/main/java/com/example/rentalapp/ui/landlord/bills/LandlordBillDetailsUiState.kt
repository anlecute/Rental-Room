package com.example.rentalapp.ui.landlord.bills

import com.example.rentalapp.data.model.BillCharge

/** UI state of [LandlordBillDetailsScreen]. */
sealed interface LandlordBillDetailsUiState {
    data object Loading : LandlordBillDetailsUiState
    data object NotFound : LandlordBillDetailsUiState
    data object Error : LandlordBillDetailsUiState
    data class Content(
        val billId: String,
        val roomNumber: String,
        val tenantName: String,
        val billingMonth: String,
        val isPaid: Boolean,
        val canMarkAsPaid: Boolean,
        val rentAmount: Long,
        val electricityAmount: Long?,
        val waterAmount: Long?,
        val utilitiesAmount: Long,
        val totalAmount: Long,
        val extraCharges: List<BillCharge> = emptyList(),
        val canEditCharges: Boolean = false,
        val isSavingCharge: Boolean = false,
        val hasChargeSaveError: Boolean = false,
        val isConfirmingPayment: Boolean = false,
        val isSaving: Boolean = false,
        val hasSaveError: Boolean = false
    ) : LandlordBillDetailsUiState
}
