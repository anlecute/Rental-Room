package com.example.rentalapp.ui.landlord.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.repository.InventoryRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads one inventory item and saves the form.
 *
 * @param itemId id of the item to edit, or an empty string to add a new item to [roomId].
 */
@HiltViewModel(assistedFactory = InventoryItemFormViewModel.Factory::class)
class InventoryItemFormViewModel @AssistedInject constructor(
    @Assisted("roomId") private val roomId: String,
    @Assisted("itemId") private val itemId: String,
    private val inventoryRepository: InventoryRepository
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow<InventoryItemFormUiState>(InventoryItemFormUiState.Loading)
    val uiState: StateFlow<InventoryItemFormUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    /** Loads the item again after an error. Does nothing in any other state. */
    fun retry() {
        if (mutableUiState.value != InventoryItemFormUiState.Error) return
        mutableUiState.value = InventoryItemFormUiState.Loading
        load()
    }

    fun changeItemName(itemName: String) = edit {
        it.copy(form = it.form.copy(itemName = itemName), isItemNameInvalid = false)
    }

    fun changeQuantity(quantity: String) = edit {
        it.copy(form = it.form.copy(quantity = quantity), isQuantityInvalid = false)
    }

    fun changeCondition(itemCondition: ItemCondition) = edit {
        it.copy(form = it.form.copy(itemCondition = itemCondition))
    }

    fun changeOwner(owner: String) = edit {
        it.copy(form = it.form.copy(owner = owner))
    }

    fun changeNotes(notes: String) = edit {
        it.copy(form = it.form.copy(notes = notes))
    }

    /** Saves the form if the name and quantity are valid. A failed save keeps what was entered. */
    fun save() {
        val content = editableContent() ?: return
        val itemName = content.form.itemName.trim()
        val quantity = content.form.quantity.trim().toIntOrNull()?.takeIf { it > 0 }
        val isItemNameInvalid = itemName.isBlank()
        val isQuantityInvalid = quantity == null
        if (isItemNameInvalid || isQuantityInvalid) {
            mutableUiState.value = content.copy(
                isItemNameInvalid = isItemNameInvalid,
                isQuantityInvalid = isQuantityInvalid
            )
            return
        }
        val input = InventoryItemInput(
            itemName = itemName,
            quantity = checkNotNull(quantity),
            itemCondition = content.form.itemCondition,
            owner = content.form.owner.trim().takeIf { it.isNotBlank() },
            notes = content.form.notes.trim().takeIf { it.isNotBlank() }
        )
        val saving = content.copy(isSaving = true, saveError = null)
        mutableUiState.value = saving
        viewModelScope.launch {
            val outcome = if (itemId.isBlank()) {
                inventoryRepository.addItem(roomId, input)
            } else {
                inventoryRepository.updateItem(itemId, input)
            }
            mutableUiState.value = when (outcome) {
                is Outcome.Success -> saving.copy(isSaving = false, isSaved = true)
                is Outcome.Failure -> saving.copy(isSaving = false, saveError = outcome.error)
            }
        }
    }

    /** Deletes an existing item after the screen confirms the destructive action. */
    fun delete() {
        if (itemId.isBlank()) return
        val content = editableContent() ?: return
        mutableUiState.value = content.copy(isDeleting = true, deleteError = null)
        viewModelScope.launch {
            val outcome = inventoryRepository.deleteItem(itemId)
            mutableUiState.value = when (outcome) {
                is Outcome.Success -> content.copy(isDeleted = true)
                is Outcome.Failure -> content.copy(isDeleting = false, deleteError = outcome.error)
            }
        }
    }

    private fun load() {
        if (itemId.isBlank()) {
            mutableUiState.value = InventoryItemFormUiState.Content(savedForm = emptyForm())
            return
        }
        viewModelScope.launch {
            mutableUiState.value = when (val outcome = inventoryRepository.getItem(itemId)) {
                is Outcome.Success -> InventoryItemFormUiState.Content(
                    savedForm = outcome.value.toForm()
                )

                is Outcome.Failure -> when (outcome.error) {
                    DataError.NOT_FOUND -> InventoryItemFormUiState.NotFound
                }
            }
        }
    }

    /** The content, unless it is being saved or is already saved. */
    private fun editableContent(): InventoryItemFormUiState.Content? =
        (mutableUiState.value as? InventoryItemFormUiState.Content)
            ?.takeUnless { it.isSaving || it.isSaved || it.isDeleting || it.isDeleted }

    private fun edit(
        change: (InventoryItemFormUiState.Content) -> InventoryItemFormUiState.Content
    ) {
        val content = change(editableContent() ?: return)
        mutableUiState.value = content
    }

    /** Creates the ViewModel for one room and one item, or a new item when [itemId] is empty. */
    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("roomId") roomId: String,
            @Assisted("itemId") itemId: String
        ): InventoryItemFormViewModel
    }
}

private fun emptyForm() = InventoryItemForm(
    itemName = "",
    quantity = "1",
    itemCondition = ItemCondition.GOOD,
    owner = "",
    notes = ""
)

private fun InventoryItem.toForm() = InventoryItemForm(
    itemName = itemName,
    quantity = quantity.toString(),
    itemCondition = itemCondition,
    owner = owner.orEmpty(),
    notes = notes.orEmpty()
)
