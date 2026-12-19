package com.example.rentalapp.ui.landlord.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.repository.InventoryRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

/** Lists the inventory items of one room. */
@HiltViewModel(assistedFactory = InventoryListViewModel.Factory::class)
class InventoryListViewModel @AssistedInject constructor(
    @Assisted private val roomId: String,
    inventoryRepository: InventoryRepository
) : ViewModel() {
    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val uiState: StateFlow<InventoryListUiState> = inventoryRepository
        .observeItemsForRoom(roomId)
        .map(::toUiState)
        .retryWhen { _, _ ->
            emit(InventoryListUiState.Error)
            retries.first()
            emit(InventoryListUiState.Loading)
            true
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = InventoryListUiState.Loading
        )

    /** Loads the list again after an error. Does nothing in any other state. */
    fun retry() {
        retries.tryEmit(Unit)
    }

    /** Creates the ViewModel for one room. */
    @AssistedFactory
    interface Factory {
        fun create(roomId: String): InventoryListViewModel
    }

    private companion object {
        /** Keeps the data through a rotation, and stops loading when the app is in the background. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

private fun toUiState(items: List<InventoryItem>): InventoryListUiState {
    if (items.isEmpty()) return InventoryListUiState.Empty
    return InventoryListUiState.Content(
        items = items.map {
            InventoryItemRowUi(
                id = it.id,
                itemName = it.itemName,
                quantity = it.quantity,
                itemCondition = it.itemCondition
            )
        }
    )
}
