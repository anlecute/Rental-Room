package com.example.rentalapp.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceRequest
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.landlord.rooms.LocalRoomStore
import com.example.rentalapp.ui.landlord.rooms.RoomData
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import com.example.rentalapp.ui.landlord.rooms.sampleRooms
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

private const val SCHEMA_VERSION = 4
private const val BILL_CHARGES_VERSION = 3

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
        importRooms(db)
    }

    private fun applySchema(db: SQLiteDatabase, asset: String) {
        context.assets.open(asset).bufferedReader().use { reader ->
            reader.readText().split(';').map(String::trim).filter(String::isNotEmpty).forEach {
                db.execSQL(it)
            }
        }
    }

    private fun importRooms(db: SQLiteDatabase) {
        val legacy = listOf("rooms-v1.json", "rooms-v1.json.bak").any {
            File(context.noBackupFilesDir, it).exists()
        }
        val source = if (legacy) {
            LocalRoomStore(
                context
            ).load()
        } else {
            RoomData(sampleRooms(), emptyList())
        }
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
        if (oldVersion < SCHEMA_VERSION) applySchema(db, "rental_v4.sql")
        db.rawQuery("PRAGMA foreign_key_check", null).use { check(!it.moveToFirst()) }
        check(newVersion == SCHEMA_VERSION) { "Missing rental database migration to $newVersion" }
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

internal fun SQLiteDatabase.beginRental(room: RoomUiModel, payment: String? = null) {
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
}

internal fun SQLiteDatabase.activeId(roomId: String): String? =
    rows("SELECT id FROM rentals WHERE room_id=? AND finish IS NULL", roomId) {
        it.str("id")
    }.singleOrNull()

private fun SQLiteDatabase.seedInventory(mapped: Map<String, String>) {
    val requests = sampleMaintenanceRequests()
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
                "INSERT INTO inventory(id,room_id,name,condition) VALUES(?,?,?,?)",
                itemId,
                id,
                name,
                (
                    issue?.itemCondition
                        ?: ItemCondition.GOOD
                    ).name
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
