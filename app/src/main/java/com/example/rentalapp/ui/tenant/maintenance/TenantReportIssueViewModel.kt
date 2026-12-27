package com.example.rentalapp.ui.tenant.maintenance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomItemRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import com.example.rentalapp.data.repository.TenantRoomRepository
import com.example.rentalapp.ui.maintenance.ReportedItem
import com.example.rentalapp.ui.maintenance.RoomItemsUi
import com.example.rentalapp.ui.maintenance.nameToStore
import com.example.rentalapp.ui.maintenance.restoreReportedItem
import com.example.rentalapp.ui.maintenance.roomItemId
import com.example.rentalapp.ui.maintenance.saveReportedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Lets the Tenant report a problem in their own room. */
@HiltViewModel
class TenantReportIssueViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val maintenanceRepository: MaintenanceRepository,
    private val tenantRoomRepository: TenantRoomRepository,
    private val roomNumberRepository: RoomNumberRepository,
    private val roomItemRepository: RoomItemRepository
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow<TenantReportIssueUiState>(TenantReportIssueUiState.Loading)
    val uiState: StateFlow<TenantReportIssueUiState> = mutableUiState.asStateFlow()

    private var itemsJob: Job? = null

    init {
        observeRoom()
    }

    /** Loads the room again after an error. Does nothing in any other state. */
    fun retry() {
        if (mutableUiState.value != TenantReportIssueUiState.Error) return
        mutableUiState.value = TenantReportIssueUiState.Loading
        observeRoom()
    }

    /** Loads the room's items again after an error. Does nothing in any other state. */
    fun retryItems() {
        val content = editableContent() ?: return
        if (content.items == RoomItemsUi.Error) loadItems(content.room.id)
    }

    /** Replaces what was entered. A field's error goes away once the field is valid. */
    fun changeForm(form: TenantReportIssueForm) {
        val content = editableContent() ?: return
        mutableUiState.value = content.copy(
            form = form,
            invalidFields = content.invalidFields intersect form.findInvalidFields()
        )
        savedState.saveForm(form)
    }

    /** Submits the request if every field is valid. A failed submit keeps what was entered. */
    fun submitRequest() {
        val content = editableContent() ?: return
        val invalidFields = content.form.findInvalidFields()
        if (invalidFields.isNotEmpty()) {
            mutableUiState.value = content.copy(
                invalidFields = invalidFields,
                rejectedSaves = content.rejectedSaves + 1
            )
            return
        }
        val newRequest = content.form.toNewRequest(content.room.id)
            .copy(expectedRentalId = savedState["rentalId"])
        mutableUiState.value = content.copy(isSaving = true, saveError = null)
        viewModelScope.launch {
            val outcome = maintenanceRepository.addRequest(newRequest)
            updateContent {
                when (outcome) {
                    is Outcome.Success -> {
                        it.copy(isSaving = false, isSaved = true)
                    }

                    is Outcome.Failure -> it.copy(isSaving = false, saveError = outcome.error)
                }
            }
        }
    }

    /**
     * Follows the Tenant's room. Another room clears the item, which belongs to the old one, and keeps
     * the rest. Once a request is being saved, the screen stays on it.
     */
    private fun observeRoom() {
        viewModelScope.launch {
            tenantRoomRepository.observeTenantRoomId()
                .distinctUntilChanged()
                .combine(roomNumberRepository.observeRoomNumbers()) { roomId, numbers ->
                    roomId?.let { TenantRoomUi(it, numbers[it]) }
                }.distinctUntilChanged()
                .catch {
                    if (!isSubmitted()) {
                        itemsJob?.cancel()
                        mutableUiState.value = TenantReportIssueUiState.Error
                    }
                }.collect(::showRoom)
        }
    }

    private fun showRoom(room: TenantRoomUi?) {
        if (isSubmitted()) return
        val previous = mutableUiState.value as? TenantReportIssueUiState.Content
        when {
            room == null -> {
                itemsJob?.cancel()
                mutableUiState.value = TenantReportIssueUiState.NoLinkedRoom
            }

            previous?.room?.id == room.id -> mutableUiState.value = previous.copy(room = room)

            else -> showNewRoom(room, previous)
        }
    }

    /**
     * Shows [room] with the input of [previous], or else what was entered before the system stopped
     * the app. An item of another room is cleared.
     */
    private fun showNewRoom(room: TenantRoomUi, previous: TenantReportIssueUiState.Content?) {
        val form = previous?.form?.copy(item = null) ?: savedState.restoreForm().let {
            if (savedState.get<String>(ROOM_ID_KEY) == room.id) it else it.copy(item = null)
        }
        mutableUiState.value = TenantReportIssueUiState.Content(
            room = room,
            form = form,
            invalidFields = previous?.invalidFields?.intersect(form.findInvalidFields()).orEmpty()
        )
        savedState[ROOM_ID_KEY] = room.id
        savedState.saveForm(form)
        loadItems(room.id)
    }

    /** A request is being saved or is saved, so the screen keeps showing it. */
    private fun isSubmitted(): Boolean {
        val content = mutableUiState.value as? TenantReportIssueUiState.Content ?: return false
        return content.isSaving || content.isSaved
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
        change: (TenantReportIssueUiState.Content) -> TenantReportIssueUiState.Content
    ) {
        val content = mutableUiState.value as? TenantReportIssueUiState.Content ?: return
        mutableUiState.value = change(content)
    }

    /** The content, unless it is being saved or is already saved. */
    private fun editableContent(): TenantReportIssueUiState.Content? =
        (mutableUiState.value as? TenantReportIssueUiState.Content)
            ?.takeUnless { it.isSaving || it.isSaved }
}

private fun TenantReportIssueForm.findInvalidFields(): Set<TenantReportIssueField> = buildSet {
    if (item == null) add(TenantReportIssueField.ITEM)
    if (item == ReportedItem.Other && otherItemName.isBlank()) {
        add(TenantReportIssueField.OTHER_ITEM_NAME)
    }
    if (description.isBlank()) add(TenantReportIssueField.DESCRIPTION)
}

/** Only for a form without invalid fields. The Tenant gives no condition or cost. */
private fun TenantReportIssueForm.toNewRequest(roomId: String): NewMaintenanceRequest {
    val reportedItem = requireNotNull(item)
    return NewMaintenanceRequest(
        roomId = roomId,
        itemId = reportedItem.roomItemId,
        itemName = reportedItem.nameToStore(otherItemName),
        description = description.trim()
    )
}

/** The room the saved item belongs to. */
private const val ROOM_ID_KEY = "room_id"
private const val OTHER_ITEM_NAME_KEY = "other_item_name"
private const val DESCRIPTION_KEY = "description"

private fun SavedStateHandle.saveForm(form: TenantReportIssueForm) {
    saveReportedItem(form.item)
    this[OTHER_ITEM_NAME_KEY] = form.otherItemName
    this[DESCRIPTION_KEY] = form.description
}

private fun SavedStateHandle.restoreForm() = TenantReportIssueForm(
    item = restoreReportedItem(),
    otherItemName = this[OTHER_ITEM_NAME_KEY] ?: "",
    description = this[DESCRIPTION_KEY] ?: ""
)
