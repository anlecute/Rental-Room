package com.example.rentalapp.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The room linked to the Tenant who uses the app. Tenant screens show only this room's data. */
interface TenantRoomRepository {
    /** Emits the id of the Tenant's room, or `null` when no room is linked, and again after each change. */
    fun observeTenantRoomId(): Flow<String?>

    /** Emits the active rental id for the selected room, when the implementation can resolve it. */
    fun observeTenantRentalId(): Flow<String?> = observeTenantRoomId()
}

/**
 * Stand-in until Tenant accounts exist: the Tenant is whoever rents the occupied room whose number
 * comes first as text, so "P.10" comes before "P.9".
 */
class FirstOccupiedTenantRoomRepository(private val snapshots: Flow<RentalSnapshot>) :
    TenantRoomRepository {
    override fun observeTenantRoomId(): Flow<String?> = snapshots
        .map { snapshot ->
            snapshot.rooms.filter { it.occupied }.minByOrNull { it.number }?.id
        }.distinctUntilChanged()
}
