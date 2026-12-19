package com.example.rentalapp.ui.tenant.home

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.components.ElectricityBar

/** What Tenant Home shows. */
sealed interface TenantHomeUiState {
    data object Loading : TenantHomeUiState

    data object NotFound : TenantHomeUiState

    data object Error : TenantHomeUiState

    /**
     * @property bill the current bill, or `null` when the room has no bill this month.
     * @property electricityHistory the room's electricity use for the last five months.
     */
    @Immutable
    data class Content(
        val roomNumber: String,
        val floor: Int,
        val tenantName: String?,
        val securityDeposit: Long?,
        val bill: TenantBillUi?,
        val electricityHistory: List<ElectricityBar>,
        val maintenanceRequests: List<TenantMaintenanceRowUi>
    ) : TenantHomeUiState
}

/** The current bill shown on Tenant Home. */
data class TenantBillUi(
    val billingMonth: String,
    val amountDue: Long,
    val isPaid: Boolean,
    val electricityKwh: Int?,
    val electricityCost: Long,
    val waterM3: Int?,
    val waterCost: Long
)

/** One maintenance request in the Tenant Home summary. */
data class TenantMaintenanceRowUi(
    val id: String,
    val itemName: String,
    val status: MaintenanceStatus
)
