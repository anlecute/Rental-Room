package com.example.rentalapp.ui.landlord.rooms

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.rentalapp.data.repository.RentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class RoomListFilter { ALL, OCCUPIED, VACANT }

data class RoomListUiState(val query: String = "", val filter: RoomListFilter = RoomListFilter.ALL)

@HiltViewModel
class RoomListViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val repository: RentalRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        RoomListUiState(
            query = savedState["query"] ?: "",
            filter = savedState.get<String>("filter")?.let {
                runCatching { RoomListFilter.valueOf(it) }.getOrDefault(RoomListFilter.ALL)
            } ?: RoomListFilter.ALL
        )
    )
    val uiState: StateFlow<RoomListUiState> = mutableState.asStateFlow()

    fun setQuery(query: String) {
        savedState["query"] = query
        mutableState.update { it.copy(query = query) }
    }

    fun setFilter(filter: RoomListFilter) {
        savedState["filter"] = filter.name
        mutableState.update { it.copy(filter = filter) }
    }

    val rooms get() = repository.snapshots
}
