package com.example.rentalapp.ui.landlord.inventory

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.ItemCondition

/** What the Add or Edit Inventory Item form shows. */
sealed interface InventoryItemFormUiState {
    data object Loading : InventoryItemFormUiState

    data object NotFound : InventoryItemFormUiState

    data object Error : InventoryItemFormUiState

    /**
     * @property savedForm the stored values, which [form] started from.
     * @property saveError why the last save failed, or `null`.
     * @property isSaved the item is stored, so the screen can close.
     */
    @Immutable
    data class Content(
        val savedForm: InventoryItemForm,
        val form: InventoryItemForm = savedForm,
        val isItemNameInvalid: Boolean = false,
        val isQuantityInvalid: Boolean = false,
        val isSaving: Boolean = false,
        val saveError: DataError? = null,
        val isSaved: Boolean = false,
        val isDeleting: Boolean = false,
        val isDeleted: Boolean = false,
        val deleteError: DataError? = null
    ) : InventoryItemFormUiState {
        val hasUnsavedChanges: Boolean
            get() = !isSaved && !isDeleted && !isDeleting && form != savedForm
    }
}

/**
 * What the Landlord enters for an item.
 *
 * @property quantity the text as typed.
 */
data class InventoryItemForm(
    val itemName: String,
    val quantity: String,
    val itemCondition: ItemCondition,
    val owner: String,
    val notes: String
)
