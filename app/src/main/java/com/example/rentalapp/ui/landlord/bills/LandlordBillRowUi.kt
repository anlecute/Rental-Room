package com.example.rentalapp.ui.landlord.bills

/** One bill row in the landlord Bills list. */
data class LandlordBillRowUi(
    val billId: String,
    val roomId: String,
    val roomNumber: String,
    val tenantName: String,
    val billingMonth: String,
    val totalAmount: Long,
    val isPaid: Boolean,
    val isSettled: Boolean = false
)

/** Filter options for the landlord Bills list. */
enum class BillFilter {
    ALL,
    UNPAID,
    PAID
}
