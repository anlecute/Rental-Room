package com.example.rentalapp.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.rentalapp.data.model.BillChargeType
import com.example.rentalapp.data.model.DataError
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.PaymentSettings
import com.example.rentalapp.data.model.RentalBill
import com.example.rentalapp.data.model.RoomItem
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.data.model.chargeAt
import com.example.rentalapp.data.security.TenantPasswordHasher
import com.example.rentalapp.notification.NotificationHelper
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
// One facade owns the write mutex and snapshot publication for all four repository interfaces.
@Suppress("TooManyFunctions")
class RentalRepository internal constructor(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : RoomNumberRepository,
    RoomItemRepository,
    MaintenanceRepository {
    private val helper = RentalDatabase(context)
    private val lock = Mutex()
    private val latest = MutableStateFlow<RentalSnapshot?>(null)
    val snapshots = latest.filterNotNull()

    data class TenantLoginTarget(val roomId: String, val rentalId: String)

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

    suspend fun checkIn(room: RoomUiModel, username: String, password: String) = write {
        val start = requireNotNull(room.checkInDate).asDate()
        val initial =
            Meters(requireNotNull(room.electricityReading), requireNotNull(room.waterReading))
        require(!room.tenant.isNullOrBlank() && requireNotNull(room.deposit) >= 0)
        require(!room.phone.isNullOrBlank() && !room.nationalId.isNullOrBlank())
        val normalizedUsername = normalizeTenantUsername(username)
        require(password.length >= 8) { "Password must be at least 8 characters" }
        reserveTenantUsername(normalizedUsername)
        require(activeId(room.id) == null)
        require(
            snapshot().rentals.none {
                it.roomId == room.id &&
                    it.checkOut?.isAfter(start) == true
            }
        )
        val rentalId = beginRental(room)
        val (salt, hash) = TenantPasswordHasher.create(password)
        runSql(
            "INSERT INTO tenant_accounts(rental_id,username,password_salt,password_hash) " +
                "VALUES(?,?,?,?)",
            rentalId,
            normalizedUsername,
            salt,
            hash
        )
        updateMeters(room.id, initial)
    }

    suspend fun issueTenantAccount(rentalId: String, username: String, password: String) = write {
        require(rows("SELECT id FROM rentals WHERE id=? AND finish IS NULL", rentalId) {
            it.str("id")
        }.isNotEmpty()) { "Tenant has no active rental" }
        val normalizedUsername = normalizeTenantUsername(username)
        require(password.length >= 8) { "Password must be at least 8 characters" }
        val (salt, hash) = TenantPasswordHasher.create(password)
        reserveTenantUsername(normalizedUsername, keepRentalId = rentalId)
        runSql("DELETE FROM tenant_accounts WHERE rental_id=?", rentalId)
        runSql(
            "INSERT INTO tenant_accounts(rental_id,username,password_salt,password_hash) " +
                "VALUES(?,?,?,?)", rentalId, normalizedUsername, salt, hash
        )
    }

    suspend fun authenticateTenant(username: String, password: String): TenantLoginTarget? =
        withContext(io) {
            val normalizedUsername = username.trim().lowercase()
            if (normalizedUsername.isBlank() || password.isEmpty()) return@withContext null
            helper.readableDatabase.rawQuery(
                "SELECT r.room_id,r.id,a.password_salt,a.password_hash " +
                    "FROM tenant_accounts a JOIN rentals r ON r.id=a.rental_id " +
                    "WHERE a.username=? AND r.finish IS NULL LIMIT 1",
                arrayOf(normalizedUsername)
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@withContext null
                val valid = TenantPasswordHasher.verify(
                    password,
                    cursor.getString(2),
                    cursor.getString(3)
                )
                if (!valid) null else TenantLoginTarget(cursor.getString(0), cursor.getString(1))
            }
        }

    suspend fun recordReading(
        leaseId: String,
        date: LocalDate,
        meters: Meters,
        changes: List<MeterChange>? = null
    ) = write {
        val current = snapshot()
        val lease = current.rentals.single { it.rentalId == leaseId && it.checkOut == null }
        require(!date.isBefore(requireNotNull(lease.checkIn)) && leaseId !in current.receipts)
        val period = YearMonth.from(date).toString()
        val history = current.readings[leaseId].orEmpty()
        val old = history.singleOrNull { it.period == period }
        val prior =
            history.lastOrNull { it.period < period }?.meters ?: requireNotNull(lease.initial)
        val following = history.firstOrNull { it.period > period }
        // Historical edits preserve the original date, tariff, rent and any additional charges.
        require(following == null || old?.date == date)
        require(old == null || date >= old.date)
        val reading = Reading(
            date,
            meters,
            old?.rates ?: current.rates(date),
            changes ?: old?.changes.orEmpty()
        )
        val cost = reading.usageFrom(prior).chargeAt(reading.rates)
        val bills = current.bills.filter { it.rentalId == leaseId }
        val existing = bills.singleOrNull { it.period == period }
        require(existing?.paid != true)
        if (following != null && old?.meters != meters) {
            // Only the immediate successor uses this reading as its baseline.
            val nextBill = bills.single { it.period == following.period }
            require(!nextBill.paid)
            val revised = following.usageFrom(meters).chargeAt(following.rates)
            updateUnpaidCost(nextBill, revised)
        }
        runSql(
            "INSERT OR REPLACE INTO readings VALUES(?,?,?,?,?,?,?)",
            leaseId,
            period,
            date.toString(),
            meters.electricity,
            meters.water,
            reading.rates.electricity,
            reading.rates.water
        )
        // Replacing the parent removes previous segments through ON DELETE CASCADE.
        reading.changes.forEachIndexed { index, change ->
            runSql(
                "INSERT INTO meter_changes VALUES(?,?,?,?,?,?)",
                leaseId,
                period,
                change.utility.name,
                index,
                change.oldFinal,
                change.newInitial
            )
        }
        if (existing == null) {
            val rent = current.rooms.single { it.id == lease.roomId }.monthlyRent
            Math.addExact(rent, cost)
            val billId = newId()
            runSql("INSERT INTO bills VALUES(?,?,?,?,?,NULL)", billId, leaseId, period, rent, cost)
            NotificationHelper(context).showNewBill(billId, lease.roomId, leaseId)
        } else {
            updateUnpaidCost(existing, cost)
        }
        if (following == null) updateMeters(lease.roomId, meters)
    }

    suspend fun saveRates(period: String, rates: Meters) = write {
        val effectivePeriod = YearMonth.parse(period)
        require(effectivePeriod.year > 0 && effectivePeriod.toString() == period) {
            "Invalid rate period"
        }
        runSql(
            "INSERT OR REPLACE INTO rates(period,electricity,water) VALUES(?,?,?)",
            period,
            rates.electricity,
            rates.water
        )
    }

    suspend fun savePaymentSettings(settings: PaymentSettings) = write {
        require(settings.valid)
        runSql(
            "INSERT OR REPLACE INTO payment_settings(id,bank,account,holder) VALUES(1,?,?,?)",
            settings.bank,
            settings.account,
            settings.holder
        )
    }

    suspend fun confirmPayment(id: String) = write {
        val bill = snapshot().bills.single { it.id == id && !it.paid }
        require(snapshot().rentals.any { it.rentalId == bill.rentalId && it.checkOut == null })
        runSql("UPDATE bills SET paid_at=? WHERE id=?", Instant.now().toString(), id)
    }

    suspend fun addBillCharge(billId: String, type: BillChargeType, label: String, amount: Long) =
        write {
            require(label.isNotBlank() && amount >= 0)
            val current = snapshot()
            val bill = current.bills.single { it.id == billId && !it.paid }
            require(current.rentals.any { it.rentalId == bill.rentalId && it.checkOut == null })
            require(bill.rentalId !in current.receipts)
            Math.addExact(bill.total, amount)
            runSql(
                "INSERT INTO bill_charges(id,bill_id,kind,label,amount) VALUES(?,?,?,?,?)",
                newId(),
                billId,
                type.name,
                label.trim(),
                amount
            )
        }

    suspend fun removeBillCharge(billId: String, chargeId: String) = write {
        val current = snapshot()
        val bill = current.bills.single { it.id == billId && !it.paid }
        require(current.rentals.any { it.rentalId == bill.rentalId && it.checkOut == null })
        require(bill.rentalId !in current.receipts)
        check(delete("bill_charges", "id=? AND bill_id=?", arrayOf(chargeId, billId)) == 1)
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

    internal suspend fun addInventoryItem(roomId: String, input: InventoryItemInput): String =
        write {
            require(snapshot().rooms.any { it.id == roomId })
            val id = newId()
            runSql(
                "INSERT INTO inventory(id,room_id,name,condition,quantity,owner,notes) VALUES(?,?,?,?,?,?,?)",
                id,
                roomId,
                input.itemName,
                input.itemCondition.name,
                input.quantity,
                input.owner,
                input.notes
            )
            id
        }

    internal suspend fun updateInventoryItem(id: String, input: InventoryItemInput): Boolean =
        write {
            if (snapshot().inventory.values.flatten().none { it.id == id }) return@write false
            runSql(
                "UPDATE inventory SET name=?,condition=?,quantity=?,owner=?,notes=? WHERE id=?",
                input.itemName,
                input.itemCondition.name,
                input.quantity,
                input.owner,
                input.notes,
                id
            )
            true
        }

    internal suspend fun deleteInventoryItem(id: String): Boolean = write {
        val exists = rows("SELECT id FROM inventory WHERE id=? AND active=1", id) {
            it.str("id")
        }.isNotEmpty()
        if (!exists) return@write false
        val isReferenced = rows(
            "SELECT (EXISTS(SELECT 1 FROM repairs WHERE item_id=?) OR " +
                "EXISTS(SELECT 1 FROM settlement_lines WHERE kind='item' AND source_id=?)) AS linked",
            id,
            id
        ) { it.num("linked") != 0L }.single()
        if (isReferenced) {
            runSql("UPDATE inventory SET active=0 WHERE id=?", id)
        } else {
            check(delete("inventory", "id=? AND active=1", arrayOf(id)) == 1)
        }
        true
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

    override fun observeRequestsForRental(roomId: String, rentalId: String) =
        snapshots.map { state ->
            state.repairs.filter {
                it.rentalId == rentalId && it.request.roomId == roomId
            }.map { it.request }
        }.distinctUntilChanged()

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
        val lease = activeId(request.roomId)
        if (newRequest.expectedRentalId != null && newRequest.expectedRentalId != lease) {
            return@write Outcome.Failure(DataError.NOT_FOUND)
        }
        insertRepair(request, lease)
        NotificationHelper(context).showMaintenanceRequest(request.id, request.roomId)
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
        if (status == MaintenanceStatus.COMPLETED) {
            NotificationHelper(context).showMaintenanceCompleted(id, old.roomId)
        }
        Outcome.Success(updated)
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var instance: RentalRepository? = null

        fun shared(context: Context): RentalRepository = instance ?: synchronized(this) {
            instance ?: RentalRepository(context.applicationContext).also { instance = it }
        }
    }
}

private fun SQLiteDatabase.reserveTenantUsername(username: String, keepRentalId: String? = null) {
    val owners = rows(
        "SELECT a.rental_id,r.finish FROM tenant_accounts a " +
            "JOIN rentals r ON r.id=a.rental_id WHERE a.username=?",
        username
    ) { it.str("rental_id") to it.text("finish") }
    require(owners.none { (rentalId, finish) -> rentalId != keepRentalId && finish == null }) {
        "Username is already in use"
    }
    owners.filter { (rentalId, finish) -> rentalId != keepRentalId && finish != null }
        .forEach { (rentalId) -> runSql("DELETE FROM tenant_accounts WHERE rental_id=?", rentalId) }
}

private fun normalizeTenantUsername(username: String): String = username.trim().lowercase().also {
    require(it.matches(Regex("[a-z0-9._-]{3,32}"))) {
        "Username must be 3-32 characters: letters, numbers, dot, underscore or hyphen"
    }
}

private fun SQLiteDatabase.updateUnpaidCost(bill: RentalBill, cost: Long) {
    require(!bill.paid)
    Math.addExact(bill.total - bill.utilities, cost)
    runSql("UPDATE bills SET utilities=? WHERE id=? AND paid_at IS NULL", cost, bill.id)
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
