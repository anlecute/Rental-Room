package com.example.rentalapp.ui.maintenance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.ui.components.AppDropdown

/** The items of the room a report is for. They load once the room is known. */
sealed interface RoomItemsUi {
    data object Loading : RoomItemsUi

    data object Error : RoomItemsUi

    @Immutable
    data class Loaded(val items: List<RoomItem>) : RoomItemsUi
}

/** What a reported problem is about. */
sealed interface ReportedItem {
    data class InRoom(val item: RoomItem) : ReportedItem

    /** Something that isn't in the room's list. The form asks for its name. */
    data object Other : ReportedItem
}

/** The id of the room's item, or `null` for [ReportedItem.Other]. */
internal val ReportedItem.roomItemId: String?
    get() = (this as? ReportedItem.InRoom)?.item?.id

/** The name to store: the room item's, or [otherItemName] trimmed for [ReportedItem.Other]. */
internal fun ReportedItem.nameToStore(otherItemName: String): String = when (this) {
    is ReportedItem.InRoom -> item.name
    ReportedItem.Other -> otherItemName.trim()
}

/**
 * The Item / Category dropdown of a report: the room's items, then Other.
 *
 * @param placeholder replaces the usual placeholder, for example while no room is chosen.
 * @param errorMessage the field's validation error. A failed item load shows its own error instead.
 */
@Composable
internal fun ReportItemField(
    items: RoomItemsUi,
    selectedItem: ReportedItem?,
    onItemChange: (ReportedItem) -> Unit,
    errorMessage: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    placeholder: String? = null
) {
    val roomItems = (items as? RoomItemsUi.Loaded)?.items.orEmpty()
    val otherLabel = stringResource(R.string.report_issue_item_other)
    AppDropdown(
        label = stringResource(R.string.maintenance_item),
        options = roomItems.map { ReportedItem.InRoom(it) } + ReportedItem.Other,
        selectedOption = selectedItem,
        onOptionSelected = onItemChange,
        modifier = modifier,
        optionLabel = {
            when (it) {
                is ReportedItem.InRoom -> it.item.name
                ReportedItem.Other -> otherLabel
            }
        },
        placeholder = placeholder ?: if (items == RoomItemsUi.Loading) {
            stringResource(R.string.loading)
        } else {
            stringResource(R.string.report_issue_item_placeholder)
        },
        errorMessage = if (items == RoomItemsUi.Error) {
            stringResource(R.string.report_issue_items_load_failed)
        } else {
            errorMessage
        },
        enabled = enabled && items != RoomItemsUi.Loading
    )
}

private const val IS_OTHER_ITEM_KEY = "is_other_item"
private const val ITEM_ID_KEY = "item_id"
private const val ITEM_NAME_KEY = "item_name"

/** Keeps the chosen item through the system stopping the app in the background. */
internal fun SavedStateHandle.saveReportedItem(item: ReportedItem?) {
    val roomItem = (item as? ReportedItem.InRoom)?.item
    this[IS_OTHER_ITEM_KEY] = item == ReportedItem.Other
    this[ITEM_ID_KEY] = roomItem?.id
    this[ITEM_NAME_KEY] = roomItem?.name
}

/** The item saved by [saveReportedItem], or `null`. */
internal fun SavedStateHandle.restoreReportedItem(): ReportedItem? {
    if (get<Boolean>(IS_OTHER_ITEM_KEY) == true) return ReportedItem.Other
    val id = get<String>(ITEM_ID_KEY)
    val name = get<String>(ITEM_NAME_KEY)
    return if (id != null && name != null) ReportedItem.InRoom(RoomItem(id, name)) else null
}
