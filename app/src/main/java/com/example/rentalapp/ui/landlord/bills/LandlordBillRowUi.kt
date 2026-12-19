package com.example.rentalapp.ui.landlord.bills

/** One bill row in the landlord Bills list. */
data class LandlordBillRowUi(
    val billId: String,
    val roomNumber: String,
    val tenantName: String,
    val totalAmount: Long,
    val status: BillStatus
)
