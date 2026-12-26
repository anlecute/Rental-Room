package com.example.rentalapp.ui.landlord.bills

/** UI state of [LandlordBillListScreen]. */
sealed interface LandlordBillListUiState {
    data object Loading : LandlordBillListUiState
    data object Empty : LandlordBillListUiState
    data object Error : LandlordBillListUiState
    data class Content(
        val billingMonth: String,
        val paidCount: Int,
        val totalCount: Int,
        val unpaidTotal: Long,
        val selectedFilter: BillFilter,
        val bills: List<LandlordBillRowUi>
    ) : LandlordBillListUiState
}
