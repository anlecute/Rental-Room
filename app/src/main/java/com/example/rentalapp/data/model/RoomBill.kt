package com.example.rentalapp.data.model

/**
 * Read-only bill of one room for the current billing month.
 *
 * @property billingMonth billing period as `MM/yyyy`.
 * @property total total amount in whole VND.
 * @property electricityKwh electricity used in kWh, or `null` when the reading is missing.
 * @property waterM3 water used in m³, or `null` when the reading is missing.
 */
data class RoomBill(
    val roomId: String,
    val billingMonth: String,
    val total: Long,
    val isPaid: Boolean,
    val electricityKwh: Int? = null,
    val electricityCost: Long = 0,
    val waterM3: Int? = null,
    val waterCost: Long = 0
)
