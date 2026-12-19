package com.example.rentalapp.ui.landlord.dashboard

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.ui.components.ElectricityBar

/** What the Landlord Dashboard shows. */
sealed interface LandlordDashboardUiState {
    data object Loading : LandlordDashboardUiState

    data object Error : LandlordDashboardUiState

    /**
     * @property billingMonth billing period as `MM/yyyy`, or empty when there are no bills.
     * @property collected amount already paid this month, in whole VND.
     * @property totalDue total amount to collect this month, in whole VND.
     * @property unpaidRooms rooms with an unpaid bill, in bill order.
     * @property unpaidTotal total unpaid amount, in whole VND.
     * @property missingUtilityRooms rooms without electricity or water readings.
     * @property damagedOrLostItems items that are damaged or lost.
     * @property electricityHistory building electricity use for the last five months.
     */
    @Immutable
    data class Content(
        val billingMonth: String,
        val collected: Long,
        val totalDue: Long,
        val occupiedCount: Int,
        val totalRooms: Int,
        val vacantRoomNumbers: List<String>,
        val unpaidRooms: List<UnpaidRoomUi>,
        val unpaidTotal: Long,
        val missingUtilityRooms: List<MissingUtilityRoomUi>,
        val damagedOrLostItems: List<DamagedItemUi>,
        val electricityHistory: List<ElectricityBar>
    ) : LandlordDashboardUiState
}

/** One unpaid room in the Dashboard list. */
data class UnpaidRoomUi(
    val roomId: String,
    val roomNumber: String?,
    val tenantName: String?,
    val billingMonth: String,
    val amount: Long
)

/** One room that still needs utility readings. */
data class MissingUtilityRoomUi(
    val roomId: String,
    val roomNumber: String?,
    val tenantName: String?
)

/** One damaged or lost inventory item. */
data class DamagedItemUi(
    val roomId: String,
    val itemId: String,
    val roomNumber: String?,
    val itemName: String,
    val itemCondition: ItemCondition,
    val tenantName: String?
)
