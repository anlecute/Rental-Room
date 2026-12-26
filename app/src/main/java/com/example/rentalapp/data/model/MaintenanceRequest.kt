package com.example.rentalapp.data.model

import java.time.Instant

/**
 * A problem reported in one room, seen by both the Landlord and that room's Tenant.
 *
 * Costs are whole VND amounts. A `null` cost means "Not specified", which is different from 0.
 *
 * @property roomId id of the room, not its display number.
 * @property itemId id of the inventory item, or `null` for a category that has none, such as "Other".
 * @property itemName name of the item or category when it was reported.
 * @property itemCondition reported condition, or `null` when the reporter didn't give one.
 * @throws IllegalArgumentException if the id, room id, item name or description is blank, or a cost is
 * negative.
 */
data class MaintenanceRequest(
    val id: String,
    val roomId: String,
    val itemId: String?,
    val itemName: String,
    val itemCondition: ItemCondition?,
    val description: String,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
    val status: MaintenanceStatus = MaintenanceStatus.PENDING,
    val estimatedCost: Long? = null,
    val actualCost: Long? = null,
    val resolutionNotes: String? = null
) {
    init {
        require(id.isNotBlank()) { "id is blank" }
        requireValidReport(roomId, itemName, description, estimatedCost)
        require(actualCost == null || actualCost >= 0) { "actualCost is negative" }
    }
}

/**
 * What a Landlord or Tenant enters to report a problem. See [MaintenanceRequest] for the fields.
 *
 * Forms must validate their input before creating this.
 *
 * @throws IllegalArgumentException if the room id, item name or description is blank, or the cost is
 * negative.
 */
data class NewMaintenanceRequest(
    val roomId: String,
    val itemName: String,
    val description: String,
    val itemId: String? = null,
    val itemCondition: ItemCondition? = null,
    val estimatedCost: Long? = null,
    val expectedRentalId: String? = null
) {
    init {
        requireValidReport(roomId, itemName, description, estimatedCost)
    }
}

private fun requireValidReport(
    roomId: String,
    itemName: String,
    description: String,
    estimatedCost: Long?
) {
    require(roomId.isNotBlank()) { "roomId is blank" }
    require(itemName.isNotBlank()) { "itemName is blank" }
    require(description.isNotBlank()) { "description is blank" }
    require(estimatedCost == null || estimatedCost >= 0) { "estimatedCost is negative" }
}
