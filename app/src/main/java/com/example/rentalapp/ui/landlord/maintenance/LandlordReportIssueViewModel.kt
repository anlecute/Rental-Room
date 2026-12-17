package com.example.rentalapp.ui.landlord.maintenance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Lets the Landlord report a problem in any room. */
@HiltViewModel
class LandlordReportIssueViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val maintenanceRepository: MaintenanceRepository,
    private val roomNumberRepository: RoomNumberRepository,
    private val roomItemRepository: RoomItemRepository
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow<LandlordReportIssueUiState>(LandlordReportIssueUiState.Loading)
    val uiState: StateFlow<LandlordReportIssueUiState> = mutableUiState.asStateFlow()

    private var itemsJob: Job? = null

    init {
        loadRooms()
    }

    /** Loads the rooms again after an error. Does nothing in any other state. */
    fun retry() {
        if (mutableUiState.value != LandlordReportIssueUiState.Error) return
        mutableUiState.value = LandlordReportIssueUiState.Loading
        loadRooms()
    }

    /** Loads the chosen room's items again after an error. Does nothing in any other state. */
    fun retryItems() {
        val content = editableContent() ?: return
        if (content.items == RoomItemsUi.Error) content.form.roomId?.let(::loadItems)
    }

    /**
     * Replaces what was entered. Choosing another room clears the item, which belongs to the old one.
     * A field's error goes away once the field is valid.
     */
    fun changeForm(form: ReportIssueForm) {
        val content = editableContent() ?: return
        val isOtherRoom = form.roomId != content.form.roomId
        val newForm = if (isOtherRoom) form.copy(item = null) else form
        mutableUiState.value = content.copy(
            form = newForm,
            invalidFields = content.invalidFields intersect newForm.findInvalidFields()
        )
        savedState.saveForm(newForm)
        if (isOtherRoom) newForm.roomId?.let(::loadItems)
    }

    /** Saves the report if every field is valid. A failed save keeps what was entered. */
    fun saveReport() {
        val content = editableContent() ?: return
        val invalidFields = content.form.findInvalidFields()
        if (invalidFields.isNotEmpty()) {
            mutableUiState.value = content.copy(
                invalidFields = invalidFields,
                rejectedSaves = content.rejectedSaves + 1
            )
            return
        }
        val newRequest = content.form.toNewRequest()
        mutableUiState.value = content.copy(isSaving = true, saveError = null)
        viewModelScope.launch {
            val outcome = maintenanceRepository.addRequest(newRequest)
            updateContent {
                when (outcome) {
                    is Outcome.Success -> it.copy(isSaving = false, isSaved = true)
                    is Outcome.Failure -> it.copy(isSaving = false, saveError = outcome.error)
                }
            }
        }
    }

    private fun loadRooms() {
        viewModelScope.launch {
            val loaded = roomNumberRepository.observeRoomNumbers()
                .map { it.toUiState() }
                .catch { emit(LandlordReportIssueUiState.Error) }
                .first()
            mutableUiState.value = loaded
            (loaded as? LandlordReportIssueUiState.Content)?.form?.roomId?.let(::loadItems)
        }
    }

    private fun Map<String, String>.toUiState(): LandlordReportIssueUiState {
        if (isEmpty()) return LandlordReportIssueUiState.NoRooms
        val restored = savedState.restoreForm()
        return LandlordReportIssueUiState.Content(
            rooms = map { (id, number) -> RoomOptionUi(id, number) }.sortedBy { it.number },
            form = if (restored.roomId in keys) {
                restored
            } else {
                restored.copy(roomId = null, item = null)
            }
        )
    }

    private fun loadItems(roomId: String) {
        itemsJob?.cancel()
        updateContent { it.copy(items = RoomItemsUi.Loading) }
        itemsJob = viewModelScope.launch {
            val items = roomItemRepository.observeItemsForRoom(roomId)
                .map<_, RoomItemsUi> { RoomItemsUi.Loaded(it) }
                .catch { emit(RoomItemsUi.Error) }
                .first()
            updateContent { it.copy(items = items) }
        }
    }

    private fun updateContent(
        change: (LandlordReportIssueUiState.Content) -> LandlordReportIssueUiState.Content
    ) {
        val content = mutableUiState.value as? LandlordReportIssueUiState.Content ?: return
        mutableUiState.value = change(content)
    }

    /** The content, unless it is being saved or is already saved. */
    private fun editableContent(): LandlordReportIssueUiState.Content? =
        (mutableUiState.value as? LandlordReportIssueUiState.Content)
            ?.takeUnless { it.isSaving || it.isSaved }
}

private fun ReportIssueForm.findInvalidFields(): Set<ReportIssueField> = buildSet {
    if (roomId == null) add(ReportIssueField.ROOM)
    if (item == null) add(ReportIssueField.ITEM)
    if (item == ReportedItem.Other && otherItemName.isBlank()) add(ReportIssueField.OTHER_ITEM_NAME)
    if (condition == null) add(ReportIssueField.CONDITION)
    if (estimatedCost.isNotBlank() && parseEstimatedCost() == null) {
        add(ReportIssueField.ESTIMATED_COST)
    }
    if (description.isBlank()) add(ReportIssueField.DESCRIPTION)
}

/** The cost, or `null` when it is empty or not a whole amount of 0 or more. */
private fun ReportIssueForm.parseEstimatedCost(): Long? =
    estimatedCost.trim().toLongOrNull()?.takeIf { it >= 0 }

/** Only for a form without invalid fields. */
private fun ReportIssueForm.toNewRequest(): NewMaintenanceRequest {
    val roomItem = (item as? ReportedItem.InRoom)?.item
    return NewMaintenanceRequest(
        roomId = requireNotNull(roomId),
        itemId = roomItem?.id,
        itemName = roomItem?.name ?: otherItemName.trim(),
        itemCondition = condition,
        description = description.trim(),
        estimatedCost = parseEstimatedCost()
    )
}

private const val ROOM_ID_KEY = "room_id"
private const val IS_OTHER_ITEM_KEY = "is_other_item"
private const val ITEM_ID_KEY = "item_id"
private const val ITEM_NAME_KEY = "item_name"
private const val OTHER_ITEM_NAME_KEY = "other_item_name"
private const val CONDITION_KEY = "condition"
private const val ESTIMATED_COST_KEY = "estimated_cost"
private const val DESCRIPTION_KEY = "description"

private fun SavedStateHandle.saveForm(form: ReportIssueForm) {
    val roomItem = (form.item as? ReportedItem.InRoom)?.item
    this[ROOM_ID_KEY] = form.roomId
    this[IS_OTHER_ITEM_KEY] = form.item == ReportedItem.Other
    this[ITEM_ID_KEY] = roomItem?.id
    this[ITEM_NAME_KEY] = roomItem?.name
    this[OTHER_ITEM_NAME_KEY] = form.otherItemName
    this[CONDITION_KEY] = form.condition?.name
    this[ESTIMATED_COST_KEY] = form.estimatedCost
    this[DESCRIPTION_KEY] = form.description
}

/** What was entered before the system stopped the app in the background. */
private fun SavedStateHandle.restoreForm() = ReportIssueForm(
    roomId = this[ROOM_ID_KEY],
    item = restoreItem(),
    otherItemName = this[OTHER_ITEM_NAME_KEY] ?: "",
    condition = get<String>(CONDITION_KEY)?.let(ItemCondition::valueOf),
    estimatedCost = this[ESTIMATED_COST_KEY] ?: "",
    description = this[DESCRIPTION_KEY] ?: ""
)

private fun SavedStateHandle.restoreItem(): ReportedItem? {
    if (get<Boolean>(IS_OTHER_ITEM_KEY) == true) return ReportedItem.Other
    val id = get<String>(ITEM_ID_KEY)
    val name = get<String>(ITEM_NAME_KEY)
    return if (id != null && name != null) ReportedItem.InRoom(RoomItem(id, name)) else null
}
