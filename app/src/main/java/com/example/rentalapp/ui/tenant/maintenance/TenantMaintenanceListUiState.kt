package com.example.rentalapp.ui.tenant.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost

/** What the Tenant Maintenance list shows. */
sealed interface TenantMaintenanceListUiState {
    data object Loading : TenantMaintenanceListUiState

    /** No room is linked to the Tenant, so there is nothing to list or report. */
    data object NoLinkedRoom : TenantMaintenanceListUiState

    data object Empty : TenantMaintenanceListUiState

    data object Error : TenantMaintenanceListUiState

    /**
     * @property requests the requests of the Tenant's room, newest first, never empty.
     * @property totalCost `null` when no request has a cost.
     */
    @Immutable
    data class Content(
        val requests: List<MaintenanceRequestRowUi>,
        val totalCost: MaintenanceTotalCost?
    ) : TenantMaintenanceListUiState
}
