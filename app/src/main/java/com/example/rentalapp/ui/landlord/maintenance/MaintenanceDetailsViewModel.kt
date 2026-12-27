package com.example.rentalapp.ui.landlord.maintenance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.repository.MaintenanceRepository
import com.example.rentalapp.data.repository.RoomNumberRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Loads one maintenance request and saves how it was resolved. */
@HiltViewModel(assistedFactory = MaintenanceDetailsViewModel.Factory::class)
class MaintenanceDetailsViewModel @AssistedInject constructor(
    @Assisted private val requestId: String,
    private val savedState: SavedStateHandle,
    private val maintenanceRepository: MaintenanceRepository,
    private val roomNumberRepository: RoomNumberRepository
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow<MaintenanceDetailsUiState>(MaintenanceDetailsUiState.Loading)
    val uiState: StateFlow<MaintenanceDetailsUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    /** Loads the request again after an error. Does nothing in any other state. */
    fun retry() {
        if (mutableUiState.value != MaintenanceDetailsUiState.Error) return
        mutableUiState.value = MaintenanceDetailsUiState.Loading
        load()
    }

    fun changeStatus(status: MaintenanceStatus) = edit {
        it.copy(form = it.form.copy(status = status))
    }

    fun changeActualCost(actualCost: String) = edit {
        it.copy(form = it.form.copy(actualCost = actualCost), isActualCostInvalid = false)
    }

    fun changeResolutionNotes(notes: String) = edit {
        it.copy(form = it.form.copy(resolutionNotes = notes))
    }

    /** Saves the form if the cost is valid. A failed save keeps what was entered. */
    fun updateRequest() {
        val content = editableContent() ?: return
        val costText = content.form.actualCost.trim()
        val actualCost = costText.toLongOrNull()?.takeIf { it >= 0 }
        if (costText.isNotEmpty() && actualCost == null) {
            mutableUiState.value = content.copy(isActualCostInvalid = true)
            return
        }
        val saving = content.copy(isSaving = true, saveError = null)
        mutableUiState.value = saving
        viewModelScope.launch {
            val outcome = maintenanceRepository.updateRequest(
                id = requestId,
                status = content.form.status,
                actualCost = actualCost,
                resolutionNotes = content.form.resolutionNotes.trim()
            )
            mutableUiState.value = when (outcome) {
                is Outcome.Success -> {
                    saving.copy(isSaving = false, isSaved = true)
                }

                is Outcome.Failure -> saving.copy(isSaving = false, saveError = outcome.error)
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            mutableUiState.value =
                when (val outcome = maintenanceRepository.getRequest(requestId)) {
                    is Outcome.Success -> contentOf(outcome.value)

                    is Outcome.Failure -> when (outcome.error) {
                        DataError.NOT_FOUND -> MaintenanceDetailsUiState.NotFound
                    }
                }
        }
    }

    private suspend fun contentOf(request: MaintenanceRequest): MaintenanceDetailsUiState =
        roomNumberRepository.observeRoomNumbers()
            .map<_, MaintenanceDetailsUiState> { roomNumbers ->
                val content = request.toContent(roomNumbers[request.roomId])
                content.copy(form = content.savedForm.withSavedEdits())
            }
            .catch { emit(MaintenanceDetailsUiState.Error) }
            .first()

    /** Puts back what was typed before the system stopped the app in the background. */
    private fun MaintenanceUpdateForm.withSavedEdits() = MaintenanceUpdateForm(
        status = savedState.get<String>(STATUS_KEY)?.let(MaintenanceStatus::valueOf) ?: status,
        actualCost = savedState[ACTUAL_COST_KEY] ?: actualCost,
        resolutionNotes = savedState[RESOLUTION_NOTES_KEY] ?: resolutionNotes
    )

    /** The content, unless it is being saved or is already saved. */
    private fun editableContent(): MaintenanceDetailsUiState.Content? =
        (mutableUiState.value as? MaintenanceDetailsUiState.Content)
            ?.takeUnless { it.isSaving || it.isSaved }

    private fun edit(
        change: (MaintenanceDetailsUiState.Content) -> MaintenanceDetailsUiState.Content
    ) {
        val content = change(editableContent() ?: return)
        mutableUiState.value = content
        savedState[STATUS_KEY] = content.form.status.name
        savedState[ACTUAL_COST_KEY] = content.form.actualCost
        savedState[RESOLUTION_NOTES_KEY] = content.form.resolutionNotes
    }

    /** Creates the ViewModel for one request. */
    @AssistedFactory
    interface Factory {
        fun create(requestId: String): MaintenanceDetailsViewModel
    }

    private companion object {
        const val STATUS_KEY = "status"
        const val ACTUAL_COST_KEY = "actual_cost"
        const val RESOLUTION_NOTES_KEY = "resolution_notes"
    }
}

private fun MaintenanceRequest.toContent(roomNumber: String?) = MaintenanceDetailsUiState.Content(
    request = MaintenanceRequestInfoUi(
        roomNumber = roomNumber,
        itemName = itemName,
        itemCondition = itemCondition,
        description = description,
        estimatedCost = estimatedCost,
        createdAt = createdAt
    ),
    savedForm = MaintenanceUpdateForm(
        status = status,
        actualCost = actualCost?.toString().orEmpty(),
        resolutionNotes = resolutionNotes.orEmpty()
    )
)
