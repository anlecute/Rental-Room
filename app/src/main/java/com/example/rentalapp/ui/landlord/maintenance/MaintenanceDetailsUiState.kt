package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceStatus
import java.time.Instant

/** What Maintenance Details shows. */
sealed interface MaintenanceDetailsUiState {
    data object Loading : MaintenanceDetailsUiState

    data object NotFound : MaintenanceDetailsUiState

    data object Error : MaintenanceDetailsUiState

    /**
     * @property savedForm the stored values, which [form] started from.
     * @property saveError why the last save failed, or `null`.
     * @property isSaved the update is stored, so the screen can close.
     */
    @Immutable
    data class Content(
        val request: MaintenanceRequestInfoUi,
        val savedForm: MaintenanceUpdateForm,
        val form: MaintenanceUpdateForm = savedForm,
        val isActualCostInvalid: Boolean = false,
        val isSaving: Boolean = false,
        val saveError: DataError? = null,
        val isSaved: Boolean = false
    ) : MaintenanceDetailsUiState {
        val hasUnsavedChanges: Boolean get() = !isSaved && form != savedForm
    }
}

/**
 * What was reported. The Landlord can't change it here.
 *
 * @property roomNumber display number of the room, or `null` when the room is unknown.
 * @property itemCondition `null` means "Not specified".
 * @property estimatedCost `null` means "Not specified", which is different from 0.
 */
@Immutable
data class MaintenanceRequestInfoUi(
    val roomNumber: String?,
    val itemName: String,
    val itemCondition: ItemCondition?,
    val description: String,
    val estimatedCost: Long?,
    val createdAt: Instant
)

/**
 * What the Landlord enters.
 *
 * @property actualCost the text as typed. Empty means "Not specified".
 */
data class MaintenanceUpdateForm(
    val status: MaintenanceStatus,
    val actualCost: String,
    val resolutionNotes: String
)
