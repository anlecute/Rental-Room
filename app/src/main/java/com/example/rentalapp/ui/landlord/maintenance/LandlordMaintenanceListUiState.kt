package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost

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
