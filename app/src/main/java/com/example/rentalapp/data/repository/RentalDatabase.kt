package com.example.rentalapp.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.security.TenantPasswordHasher
import com.example.rentalapp.ui.landlord.rooms.RoomData
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import com.example.rentalapp.ui.landlord.rooms.sampleRooms
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

private const val SCHEMA_VERSION = 11
private const val BILL_CHARGES_VERSION = 3
// The v10 entity schema is unchanged from v9, so its Room identity hash remains the same.
private const val ROOM_SCHEMA_IDENTITY_HASH = "ef3984c3649a27d4607b15b081517fff"

internal val displayDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
internal fun String.asDate(): LocalDate = LocalDate.parse(this, displayDate)
internal fun newId() = UUID.randomUUID().toString()

/** SQLiteOpenHelper wraps onCreate, including the import, in a single transaction. */
internal class RentalDatabase(private val context: Context) :
    SQLiteOpenHelper(
        context,
        File(context.noBackupFilesDir, "rental.db").absolutePath,
        null,
        SCHEMA_VERSION
    ) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        applySchema(db, "rental_schema.sql")
        applySchema(db, "rental_v4.sql")
        createRoomIndices(db)
        rebuildRepairs(db)
        rebuildPaymentSettings(db)
        createTenantAccounts(db)
        updateRoomIdentityHash(db)
        importRooms(db)
        seedDemoRecords(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (db.version == SCHEMA_VERSION) updateRoomIdentityHash(db)
    }

    private fun applySchema(db: SQLiteDatabase, asset: String) {
        context.assets.open(asset).bufferedReader().use { reader ->
            reader.readText().split(';').map(String::trim).filter(String::isNotEmpty).forEach {
                db.execSQL(it)
            }
        }
    }

    private fun importRooms(db: SQLiteDatabase) {
        val source = RoomData(sampleRooms(), emptyList())
        val templates = sampleRooms().associateBy { it.number }
        val mapped = mutableMapOf<String, String>()
        source.rooms.forEach { room ->
            // Never infer a tenant or a debt from a matching room number alone.
            val template = templates[room.number]
            val demo = template != null && template.copy(id = room.id) == room &&
                source.history.none { it.roomId == room.id }
            val initial = if (demo && room.occupied) room.withDemoValues() else room
            db.insertRoom(initial)
            if (initial.occupied) {
                // Only the original fixtures have a known rent-only invoice.
                db.beginRental(initial, if (demo) initial.paymentStatus else null)
            }
            if (demo) mapped["room-" + room.number.removePrefix("P.")] = room.id
        }
        source.history.forEach {
            db.runSql(
                "INSERT INTO rentals(id,room_id,tenant,start,finish,deposit) VALUES(?,?,?,?,?,?)",
                newId(),
                it.roomId,
                it.tenant,
                it.checkInDate?.asDate()?.toString(),
                it.checkOutDate.asDate().toString(),
                it.deposit
            )
        }
        db.seedInventory(mapped)
    }

    private fun seedDemoRecords(db: SQLiteDatabase) {
        val currentPeriod = YearMonth.now()
        val previousPeriod = currentPeriod.minusMonths(1)
        db.runSql(
            "INSERT OR REPLACE INTO rates(period,electricity,water) VALUES(?,?,?)",
            currentPeriod.toString(), 3500, 18000
        )

        val roomIds = listOf(
            "room-101", "room-102", "room-201", "room-202", "room-203", "room-301"
        )
        val usernames = mapOf(
            "room-101" to "tranthimai101",
            "room-102" to "leminhtuan102",
            "room-201" to "phamthuha201",
            "room-202" to "hoangthilan202",
            "room-203" to "nguyenvanan203",
            "room-301" to "dangbaongoc301"
        )
        val currentlyPaid = setOf("room-102", "room-202", "room-301")
        val readings = mapOf(
            "room-101" to Meters(160, 6),
            "room-102" to Meters(120, 5),
            "room-202" to Meters(90, 4),
            "room-301" to Meters(75, 2)
        )

        roomIds.forEach { roomId ->
            val rentalId = requireNotNull(db.activeId(roomId))
            val (salt, hash) = TenantPasswordHasher.create("12345678")
            db.runSql(
                "INSERT INTO tenant_accounts(rental_id,username,password_salt,password_hash) " +
                    "VALUES(?,?,?,?)",
                rentalId, usernames.getValue(roomId), salt, hash
            )
            val rent = db.rows("SELECT rent FROM rooms WHERE id=?", roomId) {
                it.num("rent")
            }.single()
            val previousUtilities = when (roomId) {
                "room-101" -> 540_000L
                "room-102" -> 485_000L
                "room-201" -> 610_000L
                "room-202" -> 425_000L
                "room-203" -> 575_000L
                else -> 390_000L
            }
            db.runSql(
                "INSERT INTO bills(id,rental_id,period,rent,utilities,paid_at) " +
                    "VALUES(?,?,?,?,?,?)",
                "demo-${roomId}-bill-${previousPeriod}",
                rentalId,
                previousPeriod.toString(),
                rent,
                previousUtilities,
                Instant.now().minusSeconds(30L * 24L * 60L * 60L).toString()
            )
            db.runSql(
                "INSERT INTO bills(id,rental_id,period,rent,utilities,paid_at) " +
                    "VALUES(?,?,?,?,0,?)",
                "demo-${roomId}-bill-${currentPeriod}",
                rentalId,
                currentPeriod.toString(),
                rent,
                if (roomId in currentlyPaid) Instant.now().toString() else null
            )
            readings[roomId]?.let { usage ->
                val initial = db.rows(
                    "SELECT initial_e,initial_w FROM rentals WHERE id=?", rentalId
                ) { Meters(it.num("initial_e"), it.num("initial_w")) }.single()
                val finalMeters = Meters(
                    initial.electricity + usage.electricity,
                    initial.water + usage.water
                )
                val utilityCost = usage.electricity * 3500L + usage.water * 18000L
                db.runSql(
                    "INSERT INTO readings VALUES(?,?,?,?,?,?,?)",
                    rentalId,
                    currentPeriod.toString(),
                    LocalDate.now().toString(),
                    finalMeters.electricity,
                    finalMeters.water,
                    3500,
                    18000
                )
                db.runSql(
                    "UPDATE rooms SET electricity=?,water=? WHERE id=?",
                    finalMeters.electricity, finalMeters.water, roomId
                )
                db.runSql(
                    "UPDATE bills SET utilities=? WHERE rental_id=? AND period=?",
                    utilityCost, rentalId, currentPeriod.toString()
                )
            }
        }

        val pastStart = previousPeriod.minusMonths(6).atDay(1)
        val pastEnd = previousPeriod.minusMonths(1).atEndOfMonth()
        db.runSql(
            "INSERT INTO rentals(id,room_id,tenant,phone,national_id,start,finish,deposit," +
                "initial_e,initial_w,legacy_payment) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            "demo-history-p302", "room-302", "Vu Minh Khoa", "0900000302", "07900000302",
            pastStart.toString(), pastEnd.toString(), 3_000_000L, 800L, 48L, "Paid"
        )
        db.runSql(
            "INSERT INTO bills(id,rental_id,period,rent,utilities,paid_at) " +
                "VALUES(?,?,?,?,?,?)",
            "demo-history-p302-bill", "demo-history-p302", previousPeriod.minusMonths(2).toString(),
            3_000_000L, 430_000L, Instant.now().toString()
        )
        db.runSql(
            "INSERT INTO payment_settings(id,bank,account,holder) VALUES(1,?,?,?)",
            "Vietcombank", "0123456789", "RENTAL DEMO"
        )
        db.runSql(
            "INSERT INTO bill_charges(id,bill_id,kind,label,amount) VALUES(?,?,?,?,?)",
            "demo-charge-internet", "demo-room-203-bill-${currentPeriod}",
            "INTERNET", "Internet", 150_000L
        )
    }

    private fun resetToDemoData(db: SQLiteDatabase) {
        listOf(
            "settlement_lines", "settlements", "meter_changes", "bill_charges", "repairs",
            "tenant_accounts", "bills", "readings", "inventory", "rentals", "rooms",
            "payment_settings", "rates"
        ).forEach { table -> db.execSQL("DELETE FROM $table") }
        listOf("rooms-v1.json", "rooms-v1.json.bak").forEach { name ->
            File(context.noBackupFilesDir, name).delete()
        }
        importRooms(db)
        seedDemoRecords(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                "ALTER TABLE inventory ADD COLUMN quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0)"
            )
            db.execSQL("ALTER TABLE inventory ADD COLUMN owner TEXT")
            db.execSQL("ALTER TABLE inventory ADD COLUMN notes TEXT")
        }
        if (oldVersion < BILL_CHARGES_VERSION) {
            db.execSQL(
                "ALTER TABLE inventory ADD COLUMN active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))"
            )
            db.execSQL(
                "CREATE TABLE bill_charges (" +
                    "id TEXT PRIMARY KEY NOT NULL, bill_id TEXT NOT NULL REFERENCES bills(id), " +
                    "kind TEXT NOT NULL, label TEXT NOT NULL, " +
                    "amount INTEGER NOT NULL CHECK(amount >= 0))"
            )
        }
        if (oldVersion < 4) applySchema(db, "rental_v4.sql")
        if (oldVersion < 5) createRoomIndices(db)
        if (oldVersion < 8) rebuildRepairs(db)
        if (oldVersion < 8) rebuildPaymentSettings(db)
        if (oldVersion < 9) createTenantAccounts(db)
        if (oldVersion < 10) resetToDemoData(db)
        if (oldVersion < 11) migrateDemoTenantUsernames(db)
        updateRoomIdentityHash(db)
        db.rawQuery("PRAGMA foreign_key_check", null).use { check(!it.moveToFirst()) }
        check(newVersion == SCHEMA_VERSION) { "Missing rental database migration to $newVersion" }
    }

    private fun migrateDemoTenantUsernames(db: SQLiteDatabase) {
        val usernames = mapOf(
            "mai101" to "tranthimai101",
            "tuan102" to "leminhtuan102",
            "ha201" to "phamthuha201",
            "lan202" to "hoangthilan202",
            "an203" to "nguyenvanan203",
            "ngoc301" to "dangbaongoc301"
        )
        usernames.forEach { (old, new) ->
            db.runSql("UPDATE tenant_accounts SET username=? WHERE username=?", new, old)
        }
    }

    private fun createRoomIndices(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS one_active_rental " +
                "ON rentals(room_id) WHERE finish IS NULL"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_rooms_number ON rooms(number)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_rentals_room_id_finish " +
                "ON rentals(room_id,finish)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_rentals_room_id_id " +
                "ON rentals(room_id,id)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_inventory_room_id_id " +
                "ON inventory(room_id,id)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_bills_rental_id_period " +
                "ON bills(rental_id,period)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_bill_charges_bill_id ON bill_charges(bill_id)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_repairs_rental_id_room_id " +
                "ON repairs(rental_id,room_id)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_repairs_room_id ON repairs(room_id)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_repairs_room_id_rental_id " +
                "ON repairs(room_id,rental_id)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_repairs_item_id_room_id " +
                "ON repairs(item_id,room_id)"
        )
    }

    private fun rebuildRepairs(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS repairs_migration")
        db.execSQL(
            "CREATE TABLE repairs_migration (" +
                "id TEXT NOT NULL PRIMARY KEY, room_id TEXT NOT NULL, rental_id TEXT, " +
                "item_id TEXT, name TEXT NOT NULL, condition TEXT, " +
                "description TEXT NOT NULL, created TEXT NOT NULL, updated TEXT NOT NULL, " +
                "status TEXT NOT NULL, estimated INTEGER, actual INTEGER, notes TEXT, " +
                "FOREIGN KEY(room_id) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                "FOREIGN KEY(room_id,rental_id) REFERENCES rentals(room_id,id) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                "FOREIGN KEY(item_id,room_id) REFERENCES inventory(id,room_id) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION)"
        )
        db.execSQL(
            "INSERT INTO repairs_migration " +
                "(id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                "status,estimated,actual,notes) " +
                "SELECT id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                "status,estimated,actual,notes FROM repairs"
        )
        db.execSQL("DROP TABLE repairs")
        db.execSQL("ALTER TABLE repairs_migration RENAME TO repairs")
        db.execSQL("CREATE INDEX index_repairs_rental_id_room_id ON repairs(rental_id,room_id)")
        db.execSQL("CREATE INDEX index_repairs_room_id ON repairs(room_id)")
        db.execSQL("CREATE INDEX index_repairs_room_id_rental_id ON repairs(room_id,rental_id)")
        db.execSQL("CREATE INDEX repairs_by_rental ON repairs(rental_id,room_id)")
        db.execSQL("CREATE INDEX index_repairs_item_id_room_id ON repairs(item_id,room_id)")
    }

    private fun rebuildPaymentSettings(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS payment_settings_migration")
        db.execSQL(
            "CREATE TABLE payment_settings_migration (" +
                "id INTEGER NOT NULL PRIMARY KEY CHECK(id = 1), " +
                "bank TEXT NOT NULL CHECK(length(trim(bank)) BETWEEN 2 AND 100), " +
                "account TEXT NOT NULL CHECK(" +
                "length(account) BETWEEN 4 AND 34 AND account NOT GLOB '*[^0-9]*'), " +
                "holder TEXT NOT NULL CHECK(length(trim(holder)) BETWEEN 2 AND 100))"
        )
        db.execSQL(
            "INSERT INTO payment_settings_migration(id,bank,account,holder) " +
                "SELECT id,bank,account,holder FROM payment_settings"
        )
        db.execSQL("DROP TABLE payment_settings")
        db.execSQL("ALTER TABLE payment_settings_migration RENAME TO payment_settings")
    }

    private fun createTenantAccounts(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS tenant_accounts (" +
                "rental_id TEXT NOT NULL PRIMARY KEY REFERENCES rentals(id), " +
                "username TEXT NOT NULL, password_salt TEXT NOT NULL, " +
                "password_hash TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_tenant_accounts_username " +
                "ON tenant_accounts(username)"
        )
    }

    private fun updateRoomIdentityHash(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS room_master_table " +
                "(id INTEGER PRIMARY KEY,identity_hash TEXT)"
        )
        db.execSQL(
            "INSERT OR REPLACE INTO room_master_table(id,identity_hash) VALUES(42,?)",
            arrayOf(ROOM_SCHEMA_IDENTITY_HASH)
        )
    }
}

private fun RoomUiModel.withDemoValues(): RoomUiModel {
    val index = number.substringAfter('.').toLong()
    return copy(
        checkInDate = checkInDate ?: "01/12/2026",
        deposit = deposit ?: monthlyRent,
        electricityReading = 1042L + index,
        waterReading = 67L + index / 10
    )
}

internal fun SQLiteDatabase.insertRoom(room: RoomUiModel) {
    runSql(
        "INSERT INTO rooms(id,number,floor,rent,area,description,electricity,water) " +
            "VALUES(?,?,?,?,?,?,?,?)",
        room.id, room.number, room.floor, room.monthlyRent, room.area, room.description,
        room.electricityReading, room.waterReading
    )
}

internal fun SQLiteDatabase.beginRental(room: RoomUiModel, payment: String? = null): String {
    val id = newId()
    val date = room.checkInDate?.asDate()
    runSql(
        "INSERT INTO rentals(id,room_id,tenant,phone,national_id,start,deposit," +
            "initial_e,initial_w,legacy_payment) " +
            "VALUES(?,?,?,?,?,?,?,?,?,?)",
        id, room.id, room.tenant, room.phone, room.nationalId, date?.toString(),
        room.deposit, room.electricityReading, room.waterReading, room.paymentStatus
    )
    if (payment != null && date != null) {
        runSql(
            "INSERT INTO bills VALUES(?,?,?,?,0,?)",
            newId(),
            id,
            java.time.YearMonth.from(date).toString(),
            room.monthlyRent,
            if (payment == "Paid") Instant.now().toString() else null
        )
    }
    return id
}

internal fun SQLiteDatabase.activeId(roomId: String): String? =
    rows("SELECT id FROM rentals WHERE room_id=? AND finish IS NULL", roomId) {
        it.str("id")
    }.singleOrNull()

private fun SQLiteDatabase.seedInventory(mapped: Map<String, String>) {
    val requests = sampleMaintenanceRequests().mapIndexed { index, request ->
        val created = Instant.now().minusSeconds((index + 1L) * 24L * 60L * 60L)
        request.copy(createdAt = created, updatedAt = created)
    }
    val items = mapOf(
        "room-101" to listOf("Mini fridge", "Room key"),
        "room-201" to listOf("Rice cooker", "Room key"),
        "room-203" to listOf("Ceiling fan", "Folding chair", "Room key")
    )
    mapped.forEach { (alias, id) ->
        val repairs = requests.filter { it.roomId == alias }
        val names = items[alias] ?: listOf("Room key")
        val itemIds = names.associateWith { newId() }
        itemIds.forEach { (name, itemId) ->
            val issue = repairs.find {
                it.itemName == name && it.status == MaintenanceStatus.PENDING
            }
            runSql(
                "INSERT INTO inventory" +
                    "(id,room_id,name,condition,quantity,owner,notes,active) " +
                    "VALUES(?,?,?,?,?,?,?,1)",
                itemId,
                id,
                name,
                (
                    issue?.itemCondition
                        ?: ItemCondition.GOOD
                    ).name,
                if (name == "Room key") 2 else 1,
                "Landlord",
                "Demo inventory item"
            )
        }
        repairs.forEach { issue ->
            val lease = rows(
                "SELECT id FROM rentals WHERE room_id=? AND finish IS NULL AND start<=?",
                id,
                issue.createdAt.toString().take(10)
            ) { it.str("id") }.singleOrNull()
            insertRepair(issue.copy(roomId = id, itemId = itemIds[issue.itemName]), lease)
        }
    }
}

internal fun SQLiteDatabase.insertRepair(request: MaintenanceRequest, rentalId: String?) {
    with(request) {
        runSql(
            "INSERT INTO repairs VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
            id, roomId, rentalId, itemId, itemName, itemCondition?.name, description,
            createdAt.toString(), updatedAt.toString(), status.name,
            estimatedCost, actualCost, resolutionNotes
        )
    }
}
