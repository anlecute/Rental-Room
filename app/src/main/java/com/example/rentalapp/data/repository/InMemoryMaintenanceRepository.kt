package com.example.rentalapp.data.repository

import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/** Keeps requests only while the app runs, until the team chooses a database or backend. */
class InMemoryMaintenanceRepository(
    private val clock: Clock = Clock.systemUTC(),
    private val generateId: () -> String = { UUID.randomUUID().toString() },
    initialRequests: List<MaintenanceRequest> = sampleMaintenanceRequests()
) : MaintenanceRepository {
    private val requests = MutableStateFlow(initialRequests.sortedByDescending { it.createdAt })

    override fun observeRequests(): Flow<List<MaintenanceRequest>> = requests.asStateFlow()

    override fun observeRequestsForRoom(roomId: String): Flow<List<MaintenanceRequest>> = requests
        .map { all -> all.filter { it.roomId == roomId } }
        .distinctUntilChanged()

    override suspend fun getRequest(id: String): Outcome<MaintenanceRequest> =
        requests.value.outcomeFor(id)

    override suspend fun addRequest(
        newRequest: NewMaintenanceRequest
    ): Outcome<MaintenanceRequest> {
        val request =
            MaintenanceRequest(
                id = generateId(),
                roomId = newRequest.roomId,
                itemId = newRequest.itemId,
                itemName = newRequest.itemName,
                itemCondition = newRequest.itemCondition,
                description = newRequest.description,
                createdAt = clock.instant(),
                estimatedCost = newRequest.estimatedCost
            )
        requests.update { current ->
            (listOf(request) + current).sortedByDescending { it.createdAt }
        }
        return Outcome.Success(request)
    }

    override suspend fun updateRequest(
        id: String,
        status: MaintenanceStatus,
        actualCost: Long?,
        resolutionNotes: String?
    ): Outcome<MaintenanceRequest> {
        require(actualCost == null || actualCost >= 0) { "actualCost is negative" }
        val updatedAt = clock.instant()
        return requests
            .updateAndGet { current ->
                current.map { request ->
                    if (request.id == id) {
                        request.copy(
                            status = status,
                            actualCost = actualCost,
                            resolutionNotes = resolutionNotes?.takeIf { it.isNotBlank() },
                            updatedAt = updatedAt
                        )
                    } else {
                        request
                    }
                }
            }.outcomeFor(id)
    }

    private fun List<MaintenanceRequest>.outcomeFor(id: String): Outcome<MaintenanceRequest> =
        find { it.id == id }?.let { Outcome.Success(it) } ?: Outcome.Failure(DataError.NOT_FOUND)
}
