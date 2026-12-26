package com.example.rentalapp.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Holds the room selected for the local, single-device Tenant demo. */
class DemoTenantRoomRepository(private val snapshots: Flow<RentalSnapshot>) : TenantRoomRepository {
    private val selected = MutableStateFlow<Pair<String, String>?>(null)

    fun selectRoom(roomId: String, rentalId: String) {
        selected.value = roomId to rentalId
    }

    private val session = combine(selected, snapshots) { selection, snapshot ->
        selection?.takeIf { (room, lease) -> snapshot.active(room)?.rentalId == lease }
    }

    override fun observeTenantRoomId(): Flow<String?> = session.map {
        it?.first
    }.distinctUntilChanged()

    override fun observeTenantRentalId(): Flow<String?> = session.map {
        it?.second
    }.distinctUntilChanged()
}
