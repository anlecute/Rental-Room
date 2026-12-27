package com.example.rentalapp.ui.landlord.inventory

import androidx.compose.runtime.Immutable
import com.example.rentalapp.data.model.ItemCondition

/** What the Inventory list of one room shows. */
sealed interface InventoryListUiState {
    data object Loading : InventoryListUiState

    data object Empty : InventoryListUiState

    data object Error : InventoryListUiState

    @Immutable
    data class Content(val items: List<InventoryItemRowUi>) : InventoryListUiState
}

/** One item in the list. */
data class InventoryItemRowUi(
    val id: String,
    val itemName: String,
    val quantity: Int,
    val itemCondition: ItemCondition
)
