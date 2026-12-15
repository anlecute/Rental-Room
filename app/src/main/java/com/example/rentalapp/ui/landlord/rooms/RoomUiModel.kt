package com.example.rentalapp.ui.landlord.rooms

/** Local Rooms data; shared models will be agreed with the team during integration. */
data class RoomUiModel(
    val number: String,
    val floor: Int,
    val monthlyRent: Long,
    val area: Double? = null,
    val description: String = "",
    val tenant: String? = null,
    val checkInDate: String? = null,
    val deposit: Long? = null,
    val paymentStatus: String? = null,
    val phone: String? = null,
    val nationalId: String? = null,
    val electricityReading: Long? = null,
    val waterReading: Long? = null,
    val id: String = java.util.UUID.randomUUID().toString()
) {
    val occupied: Boolean get() = tenant != null
}

data class RentalHistory(
    val roomId: String,
    val tenant: String,
    val checkInDate: String?,
    val checkOutDate: String,
    val deposit: Long?
)

internal fun formatVnd(amount: Long): String =
    "${java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(amount)} VND"
