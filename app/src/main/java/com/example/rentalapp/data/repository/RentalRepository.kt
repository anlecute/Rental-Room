package com.example.rentalapp.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Share this instance across the room, utility and maintenance screens. */
class RentalRepository internal constructor(
    context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : RoomNumberRepository,
    RoomItemRepository,
    MaintenanceRepository {
    private val helper = RentalDatabase(context)
    private val lock = Mutex()
    private val latest = MutableStateFlow<RentalSnapshot?>(null)
    val snapshots = latest.filterNotNull()

    suspend fun load() = withContext(io) {
        lock.withLock { latest.value = helper.writableDatabase.snapshot() }
    }

    internal fun close() = helper.close()

    private suspend fun <T> write(block: SQLiteDatabase.() -> T): T = withContext(io) {
        lock.withLock {
            val db = helper.writableDatabase
            db.beginTransaction()
            val result: T
            val state: RentalSnapshot
            try {
                result = db.block()
                state = db.snapshot()
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            latest.value = state
            result
        }
    }

    suspend fun saveRoom(room: RoomUiModel, isNew: Boolean) = write {
        if (isNew) {
            require(!room.occupied)
            insertRoom(room)
        } else {
            require(snapshot().rooms.any { it.id == room.id })
            runSql(
                "UPDATE rooms SET number=?,floor=?,rent=?,area=?,description=? WHERE id=?",
                room.number,
                room.floor,
                room.monthlyRent,
                room.area,
                room.description,
                room.id
            )
        }
    }

    suspend fun deleteRoom(id: String) = write {
        // Foreign keys block removal of rooms with tenants, history or reported issues.
        require(rows("SELECT id FROM inventory WHERE room_id=?", id) { it.str("id") }.isEmpty())
        check(delete("rooms", "id=?", arrayOf(id)) == 1)
    }

    suspend fun checkIn(room: RoomUiModel) = write {
        val start = requireNotNull(room.checkInDate).asDate()
        val initial =
            Meters(requireNotNull(room.electricityReading), requireNotNull(room.waterReading))
        require(!room.tenant.isNullOrBlank() && requireNotNull(room.deposit) >= 0)
        require(!room.phone.isNullOrBlank() && !room.nationalId.isNullOrBlank())
        require(activeId(room.id) == null)
        require(
            snapshot().rentals.none {
                it.roomId == room.id &&
                    it.checkOut?.isAfter(start) == true
            }
        )
        beginRental(room)
        updateMeters(room.id, initial)
    }

    suspend fun recordReading(leaseId: String, date: LocalDate, meters: Meters) = write {
        val current = snapshot()
        val lease = current.rentals.single { it.rentalId == leaseId && it.checkOut == null }
        require(!date.isBefore(requireNotNull(lease.checkIn)))
        val period = YearMonth.from(date).toString()
        val previous = current.readings[leaseId].orEmpty()
        require(previous.none { it.date.isAfter(date) })
        val prior = previous.lastOrNull { YearMonth.from(it.date).toString() < period }
        val rates =
            previous.lastOrNull { YearMonth.from(it.date).toString() == period }?.rates
                ?: current.rates(date)
        val cost = (prior?.meters ?: requireNotNull(lease.initial)).costTo(meters, rates)
        val existing = current.bills.find { it.rentalId == leaseId && it.period == period }
        require(existing?.paid != true)
        runSql(
            "INSERT OR REPLACE INTO readings VALUES(?,?,?,?,?,?,?)",
            leaseId,
            period,
            date.toString(),
            meters.electricity,
            meters.water,
            rates.electricity,
            rates.water
        )
        if (existing == null) {
            val rent = current.rooms.single { it.id == lease.roomId }.monthlyRent
            Math.addExact(rent, cost)
            runSql("INSERT INTO bills VALUES(?,?,?,?,?,NULL)", newId(), leaseId, period, rent, cost)
        } else {
            Math.addExact(existing.rent, cost)
            runSql("UPDATE bills SET utilities=? WHERE id=?", cost, existing.id)
        }
        updateMeters(lease.roomId, meters)
    }

    suspend fun confirmPayment(id: String) = write {
        val bill = snapshot().bills.single { it.id == id && !it.paid }
        require(snapshot().rentals.any { it.rentalId == bill.rentalId && it.checkOut == null })
        runSql("UPDATE bills SET paid_at=? WHERE id=?", Instant.now().toString(), id)
    }

    suspend fun checkOut(settlement: Settlement) = write {
        val lease = settlement.charges.rental
        // Reject stale confirmations, even after a later tenant moves into the same room.
        require(snapshot().charges(lease.roomId, settlement.date) == settlement.charges)
        saveReceipt(settlement)
        runSql(
            "UPDATE rentals SET finish=? WHERE id=? AND finish IS NULL",
            settlement.date.toString(),
            lease.rentalId
        )
        updateMeters(lease.roomId, settlement.finalMeters)
    }

    override fun observeRoomNumbers() = snapshots.map { state ->
        state.rooms.associate { it.id to it.number }
    }.distinctUntilChanged()

    override fun observeItemsForRoom(roomId: String) = snapshots.map { state ->
        state.inventory[roomId].orEmpty().map { RoomItem(it.id, it.name) }
    }.distinctUntilChanged()

    override fun observeRequests() = snapshots.map { state ->
        state.repairs.map { it.request }
    }.distinctUntilChanged()

    override fun observeRequestsForRoom(roomId: String) = observeRequests().map { requests ->
        requests.filter { it.roomId == roomId }
    }

    override suspend fun getRequest(id: String): Outcome<MaintenanceRequest> =
        latest.value?.repairs?.find { it.request.id == id }?.let { Outcome.Success(it.request) }
            ?: Outcome.Failure(DataError.NOT_FOUND)

    override suspend fun addRequest(
        newRequest: NewMaintenanceRequest
    ): Outcome<MaintenanceRequest> = write {
        val request = with(newRequest) {
            MaintenanceRequest(
                newId(),
                roomId,
                itemId,
                itemName,
                itemCondition,
                description,
                Instant.now(),
                estimatedCost = estimatedCost
            )
        }
        insertRepair(request, activeId(request.roomId))
        Outcome.Success(request)
    }

    override suspend fun updateRequest(
        id: String,
        status: MaintenanceStatus,
        actualCost: Long?,
        resolutionNotes: String?
    ): Outcome<MaintenanceRequest> = write {
        val old = snapshot().repairs.find { it.request.id == id }?.request
            ?: return@write Outcome.Failure(DataError.NOT_FOUND)
        val updated = old.copy(
            status = status,
            actualCost = actualCost,
            resolutionNotes = resolutionNotes,
            updatedAt = Instant.now()
        )
        runSql(
            "UPDATE repairs SET status=?,actual=?,notes=?,updated=? WHERE id=?",
            status.name,
            actualCost,
            resolutionNotes,
            updated.updatedAt.toString(),
            id
        )
        Outcome.Success(updated)
    }

    companion object {
        @Volatile private var instance: RentalRepository? = null

        fun shared(context: Context): RentalRepository = instance ?: synchronized(this) {
            instance ?: RentalRepository(context.applicationContext).also { instance = it }
        }
    }
}

private fun SQLiteDatabase.updateMeters(roomId: String, meters: Meters) {
    runSql(
        "UPDATE rooms SET electricity=?,water=? WHERE id=?",
        meters.electricity,
        meters.water,
        roomId
    )
}

private fun SQLiteDatabase.saveReceipt(settlement: Settlement) = with(settlement) {
    val id = charges.rental.rentalId
    runSql(
        "INSERT INTO settlements VALUES(?,?,?,?,?,?,?,?,?,?,?)",
        id, charges.previous.electricity, charges.previous.water,
        finalMeters.electricity, finalMeters.water,
        charges.rates.electricity, charges.rates.water, utilityCost, unpaid, deductions, balance
    )
    inspected.forEach {
        runSql(
            "UPDATE inventory SET condition=? WHERE id=? AND room_id=?",
            it.condition.name,
            it.id,
            charges.rental.roomId
        )
        runSql(
            "INSERT INTO settlement_lines VALUES(?,'item',?,?,NULL,?)",
            id,
            it.id,
            it.name,
            it.condition.name
        )
    }
    unpaidBills.forEach {
        runSql(
            "INSERT INTO settlement_lines VALUES(?,'bill',?,?,?,NULL)",
            id,
            it.id,
            it.period,
            it.total
        )
    }
    approvedRepairs.forEach { (requestId, amount) ->
        val name = charges.repairs.single { it.id == requestId }.itemName
        runSql(
            "INSERT INTO settlement_lines VALUES(?,'repair',?,?,?,NULL)",
            id,
            requestId,
            name,
            amount
        )
    }
}
