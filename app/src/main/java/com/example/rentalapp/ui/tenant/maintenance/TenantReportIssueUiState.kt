package com.example.rentalapp.ui.tenant.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi

/** What the Tenant's Report Issue shows. */
sealed interface TenantReportIssueUiState {
    data object Loading : TenantReportIssueUiState

    /** No room is linked to the Tenant, so there is nothing to report a problem for. */
    data object NoLinkedRoom : TenantReportIssueUiState

    data object Error : TenantReportIssueUiState

    /**
     * @property room the Tenant's room. The report is always for this room.
     * @property items the items of [room].
     * @property invalidFields the fields that show an error.
     * @property rejectedSaves how often a submit was stopped by invalid fields. Each time, the screen
     * scrolls to the first of them.
     * @property saveError why the last submit failed, or `null`.
     * @property isSaved the request is stored, so the screen can close.
     */
    @Immutable
    data class Content(
        val room: TenantRoomUi,
        val items: RoomItemsUi = RoomItemsUi.Loading,
        val form: TenantReportIssueForm = TenantReportIssueForm(),
        val invalidFields: Set<TenantReportIssueField> = emptySet(),
        val rejectedSaves: Int = 0,
        val isSaving: Boolean = false,
        val saveError: DataError? = null,
        val isSaved: Boolean = false
    ) : TenantReportIssueUiState {
        val hasUnsavedChanges: Boolean get() = !isSaved && form != TenantReportIssueForm()
    }
}

/**
 * The Tenant's room.
 *
 * @property number the display number, or `null` when the room has none.
 */
data class TenantRoomUi(val id: String, val number: String?)

/**
 * What the Tenant enters. A `null` item hasn't been chosen yet.
 *
 * @property otherItemName names the item when [item] is [ReportedItem.Other].
 */
@Immutable
data class TenantReportIssueForm(
    val item: ReportedItem? = null,
    val otherItemName: String = "",
    val description: String = ""
)

/** The fields that can be invalid, from the top of the screen to the bottom. */
enum class TenantReportIssueField {
    ITEM,
    OTHER_ITEM_NAME,
    DESCRIPTION
}
