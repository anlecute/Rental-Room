package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rentalapp.data.repository.DemoTenantRoomRepository
import com.example.rentalapp.data.repository.RentalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@HiltViewModel
internal class RentalWorkspaceModel @Inject constructor(
    val repository: RentalRepository,
    val tenantRoomRepository: DemoTenantRoomRepository
) : ViewModel() {
    var failed by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)

    init {
        reload()
    }

    fun reload() {
        failed = false
        viewModelScope.launch {
            try {
                repository.load()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
    }
}
