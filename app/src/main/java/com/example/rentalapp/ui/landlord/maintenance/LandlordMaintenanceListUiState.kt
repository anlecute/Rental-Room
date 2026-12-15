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
     * @property totalCost sum of the costs shown in [requests], or `null` when none has a cost.
     */
    @Immutable
    data class Content(val requests: List<MaintenanceRequestRowUi>, val totalCost: Long?) :
        LandlordMaintenanceListUiState
}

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
