package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.MaintenanceStatus

/** What the Landlord Maintenance list shows. */
sealed interface LandlordMaintenanceListUiState {
    data object Loading : LandlordMaintenanceListUiState

    data object Empty : LandlordMaintenanceListUiState

    data object Error : LandlordMaintenanceListUiState

    /**
     * @property requests newest first, never empty.
     * @property totalCost `null` when no request has a cost.
     */
    @Immutable
    data class Content(
        val requests: List<MaintenanceRequestRowUi>,
        val totalCost: MaintenanceTotalCost?
    ) : LandlordMaintenanceListUiState
}

/**
 * Sum of the costs shown in the list, and what that sum covers.
 *
 * @property includesEstimates whether any part of [amount] is an estimate.
 * @property unspecifiedCount how many requests have no cost, so [amount] leaves them out.
 */
data class MaintenanceTotalCost(
    val amount: Long,
    val includesEstimates: Boolean,
    val unspecifiedCount: Int
)

/**
 * One request in the list.
 *
 * @property roomNumber display number of the room, or `null` when the room is unknown.
 * @property cost `null` means "Not specified", which is different from 0.
 */
data class MaintenanceRequestRowUi(
    val id: String,
    val itemName: String,
    val roomNumber: String?,
    val description: String,
    val status: MaintenanceStatus,
    val cost: MaintenanceCost?
)

/** The cost shown for a request: the actual cost once it is known, the estimate until then. */
data class MaintenanceCost(val amount: Long, val isEstimate: Boolean)
