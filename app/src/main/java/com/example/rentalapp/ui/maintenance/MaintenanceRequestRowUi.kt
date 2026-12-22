package com.example.rentalapp.ui.maintenance

import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus

/**
 * One request in a maintenance list.
 *
 * @property roomNumber display number of the room, or `null` when the room is unknown. Only the
 * Landlord list shows it.
 * @property cost `null` means "Not specified", which is different from 0.
 */
data class MaintenanceRequestRowUi(
    val id: String,
    val itemName: String,
    val description: String,
    val status: MaintenanceStatus,
    val cost: MaintenanceCost?,
    val roomNumber: String? = null
)

/** The cost shown for a request: the actual cost once it is known, the estimate until then. */
data class MaintenanceCost(val amount: Long, val isEstimate: Boolean)

/**
 * Sum of the costs shown in a list, and what that sum covers.
 *
 * @property includesEstimates whether any part of [amount] is an estimate.
 * @property unspecifiedCount how many requests have no cost, so [amount] leaves them out.
 */
data class MaintenanceTotalCost(
    val amount: Long,
    val includesEstimates: Boolean,
    val unspecifiedCount: Int
)

/** The row for this request, with its actual cost, else its estimate, else no cost. */
internal fun MaintenanceRequest.toRowUi(roomNumber: String? = null) = MaintenanceRequestRowUi(
    id = id,
    itemName = itemName,
    description = description,
    status = status,
    cost = actualCost?.let { MaintenanceCost(amount = it, isEstimate = false) }
        ?: estimatedCost?.let { MaintenanceCost(amount = it, isEstimate = true) },
    roomNumber = roomNumber
)

/** Adds up the shown costs, or returns `null` when no row has a cost. */
internal fun List<MaintenanceRequestRowUi>.totalCost(): MaintenanceTotalCost? {
    val costs = mapNotNull { it.cost }
    if (costs.isEmpty()) return null
    return MaintenanceTotalCost(
        amount = costs.sumOf { it.amount },
        includesEstimates = costs.any { it.isEstimate },
        unspecifiedCount = size - costs.size
    )
}
