package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import kotlinx.coroutines.flow.Flow

/** The single source of maintenance requests for both roles. */
interface MaintenanceRepository {
    /** Emits the requests of every room, newest first, and again after each change. */
    fun observeRequests(): Flow<List<MaintenanceRequest>>

    /** Emits the requests of one room, newest first, and again after each change to them. */
    fun observeRequestsForRoom(roomId: String): Flow<List<MaintenanceRequest>>

    /** Emits requests for one rental. Older implementations retain room-level behavior. */
    fun observeRequestsForRental(roomId: String, rentalId: String): Flow<List<MaintenanceRequest>> =
        observeRequestsForRoom(roomId)

    /** Returns the request, or [DataError.NOT_FOUND]. */
    suspend fun getRequest(id: String): Outcome<MaintenanceRequest>

    /** Stores a new pending request and returns it. */
    suspend fun addRequest(newRequest: NewMaintenanceRequest): Outcome<MaintenanceRequest>

    /**
     * Replaces the status, actual cost and resolution notes, and returns the updated request or
     * [DataError.NOT_FOUND].
     *
     * Passing `null` clears the cost or the notes. Blank notes are stored as `null`.
     *
     * @throws IllegalArgumentException if [actualCost] is negative.
     */
    suspend fun updateRequest(
        id: String,
        status: MaintenanceStatus,
        actualCost: Long?,
        resolutionNotes: String?
    ): Outcome<MaintenanceRequest>
}
