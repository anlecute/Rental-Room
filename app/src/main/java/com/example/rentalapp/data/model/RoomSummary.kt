package com.example.rentalapp.data.model

/**
 * Read-only room information for the Dashboard and Tenant Home, until the Rooms module has a
 * shared repository.
 *
 * @property tenantName name of the current Tenant, or `null` when the room is vacant.
 * @property securityDeposit deposit in whole VND, or `null` when not set.
 */
data class RoomSummary(
    val id: String,
    val number: String,
    val floor: Int,
    val tenantName: String? = null,
    val securityDeposit: Long? = null
) {
    val occupied: Boolean get() = tenantName != null
}
