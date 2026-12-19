package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.RoomItem

/** What the Landlord's Report Issue shows. */
sealed interface LandlordReportIssueUiState {
    data object Loading : LandlordReportIssueUiState

    /** There is no room to report a problem for. */
    data object NoRooms : LandlordReportIssueUiState

    data object Error : LandlordReportIssueUiState

    /**
     * @property items the items of the chosen room.
     * @property invalidFields the fields that show an error.
     * @property rejectedSaves how often a save was stopped by invalid fields. Each time, the screen
     * scrolls to the first of them.
     * @property saveError why the last save failed, or `null`.
     * @property isSaved the report is stored, so the screen can close.
     */
    @Immutable
    data class Content(
        val rooms: List<RoomOptionUi>,
        val items: RoomItemsUi = RoomItemsUi.Loaded(emptyList()),
        val form: ReportIssueForm = ReportIssueForm(),
        val invalidFields: Set<ReportIssueField> = emptySet(),
        val rejectedSaves: Int = 0,
        val isSaving: Boolean = false,
        val saveError: DataError? = null,
        val isSaved: Boolean = false
    ) : LandlordReportIssueUiState {
        val hasUnsavedChanges: Boolean get() = !isSaved && form != ReportIssueForm()
    }
}

/** A room that can be chosen. */
data class RoomOptionUi(val id: String, val number: String)

/** The items of the chosen room. They load after the room is chosen. */
sealed interface RoomItemsUi {
    data object Loading : RoomItemsUi

    data object Error : RoomItemsUi

    @Immutable
    data class Loaded(val items: List<RoomItem>) : RoomItemsUi
}

/** What the problem is about. */
sealed interface ReportedItem {
    data class InRoom(val item: RoomItem) : ReportedItem

    /** Something that isn't in the room's list. [ReportIssueForm.otherItemName] names it. */
    data object Other : ReportedItem
}

/**
 * What the Landlord enters. A `null` choice hasn't been made yet.
 *
 * @property estimatedCost the text as typed. Empty means "Not specified".
 */
@Immutable
data class ReportIssueForm(
    val roomId: String? = null,
    val item: ReportedItem? = null,
    val otherItemName: String = "",
    val condition: ItemCondition? = null,
    val estimatedCost: String = "",
    val description: String = ""
)

/** The fields that can be invalid, from the top of the screen to the bottom. */
enum class ReportIssueField {
    ROOM,
    ITEM,
    OTHER_ITEM_NAME,
    CONDITION,
    ESTIMATED_COST,
    DESCRIPTION
}
