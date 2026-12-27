package com.example.rentalapp.data.repository

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.rentalapp.data.model.BillChargeType
import com.example.rentalapp.data.model.InventoryItem
import com.example.rentalapp.data.model.InventoryItemInput
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.MeterChange
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Outcome
import com.example.rentalapp.data.model.PaymentSettings
import com.example.rentalapp.data.model.Settlement
import com.example.rentalapp.data.model.Utility
import com.example.rentalapp.ui.landlord.rooms.LocalRoomStore
import com.example.rentalapp.ui.landlord.rooms.RentalHistory
import com.example.rentalapp.ui.landlord.rooms.RoomData
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RentalDatabaseTest {
    private val base = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(base.cacheDir, "ledger-test-${UUID.randomUUID()}").apply { mkdirs() }
    private val context = object : ContextWrapper(base) {
        override fun getNoBackupFilesDir(): File = folder
    }
    private var repo = RentalRepository(context)

    @After
    fun cleanTestDatabase() {
        repo.close()
        folder.deleteRecursively()
    }

    private suspend fun reopen(): RentalSnapshot {
        repo.close()
        repo = RentalRepository(context)
        repo.load()
        return repo.snapshots.first()
    }

    @Test
    fun upgradesPreserveRentalsInventoryAndUnpaidBills() = runBlocking {
        for (version in 1..3) {
            verifyUpgrade(version)
            repo.close()
            android.database.sqlite.SQLiteDatabase.deleteDatabase(File(folder, "rental.db"))
        }
    }

    private suspend fun verifyUpgrade(version: Int) {
        repo.close()
        val database = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            File(folder, "rental.db"),
            null
        )
        createOldSchema(database, version)
        repo = RentalRepository(context)
        repo.load()
        val state = repo.snapshots.first()
        assertEquals("r", state.rooms.single().id)
        assertEquals("101", state.rooms.single().number)
        assertEquals("lease", state.active("r")?.rentalId)
        assertEquals("An", state.active("r")?.tenant)
        assertEquals("bill", state.bills.single().id)
        assertTrue(!state.bills.single().paid)
        assertEquals(if (version == 3) 1060L else 1020L, state.bills.single().total)
        val item = state.inventory.getValue("r").single()
        assertEquals("item", item.id)
        assertEquals("Desk", item.name)
        assertEquals(ItemCondition.GOOD, item.condition)
        assertEquals(if (version == 1) 1 else 3, item.quantity)
        assertEquals(if (version == 1) null else "Owner", item.owner)
        assertNull(item.notes)
    }

    private fun createOldSchema(database: android.database.sqlite.SQLiteDatabase, version: Int) {
        val currentSchema = base.assets.open("rental_schema.sql").bufferedReader().use {
            it.readText()
        }
        val schema = currentSchema.lines().filterNot { line ->
            (version < 2 && line.trimStart().startsWith("quantity INTEGER")) ||
                (version < 3 && line.trimStart().startsWith("active INTEGER"))
        }.joinToString("\n")
            .let {
                if (version <
                    3
                ) {
                    it.replace(Regex("""(?s)CREATE TABLE bill_charges .*?;"""), "")
                } else {
                    it
                }
            }
        schema.split(';').map(String::trim).filter(String::isNotEmpty).forEach(database::execSQL)
        database.execSQL(
            "INSERT INTO rooms(id,number,floor,rent,description) VALUES('r','101',1,1000,'')"
        )
        database.execSQL(
            "INSERT INTO rentals(id,room_id,tenant,start,deposit,initial_e,initial_w) " +
                "VALUES('lease','r','An','2026-12-01',100,0,0)"
        )
        database.execSQL(
            "INSERT INTO inventory(id,room_id,name,condition) VALUES('item','r','Desk','GOOD')"
        )
        database.execSQL(
            "INSERT INTO bills(id,rental_id,period,rent,utilities) VALUES('bill','lease','2026-12',1000,20)"
        )
        if (version >= 2) database.execSQL("UPDATE inventory SET quantity=3,owner='Owner'")
        if (version ==
            3
        ) {
            database.execSQL("INSERT INTO bill_charges VALUES('fee','bill','OTHER','Fee',40)")
        }
        database.version = version
        database.close()
    }

    @Test
    fun inventoryEditsPersistAndAreSharedWithCheckoutAndMaintenance() = runBlocking {
        repo.load()
        val room = repo.snapshots.first().rooms.first()
        val inventory = SqliteInventoryRepository(repo)
        val input = InventoryItemInput("Desk", 2, ItemCondition.GOOD, "Landlord", "Wooden")
        val added = (inventory.addItem(room.id, input) as Outcome.Success<InventoryItem>).value
        assertEquals(2, added.quantity)
        assertTrue(repo.observeItemsForRoom(room.id).first().any { it.id == added.id })
        val updated = input.copy(quantity = 3, itemCondition = ItemCondition.DAMAGED)
        assertTrue(inventory.updateItem(added.id, updated) is Outcome.Success)
        val saved = reopen().inventory.getValue(room.id).single { it.id == added.id }
        assertEquals(3, saved.quantity)
        assertEquals(ItemCondition.DAMAGED, saved.condition)
        assertEquals("Wooden", saved.notes)
    }

    @Test
    fun deletingInventoryPreservesRepairHistoryAndRemovesUnreferencedItems() = runBlocking {
        repo.load()
        val state = repo.snapshots.first()
        val room = state.rooms.single { it.number == "P.203" }
        val inventory = SqliteInventoryRepository(repo)
        val linked = (
            inventory.addItem(
                room.id,
                InventoryItemInput("Desk lamp", 1, ItemCondition.GOOD)
            ) as Outcome.Success<InventoryItem>
            ).value
        repo.addRequest(NewMaintenanceRequest(room.id, "Desk lamp", "Bulb failed", linked.id))
        val unlinked = (
            inventory.addItem(
                room.id,
                InventoryItemInput("Spare chair", 1, ItemCondition.GOOD)
            ) as Outcome.Success<InventoryItem>
            ).value

        assertTrue(inventory.deleteItem(linked.id) is Outcome.Success)
        assertTrue(inventory.deleteItem(unlinked.id) is Outcome.Success)
        val reopened = reopen()
        assertTrue(reopened.inventory[room.id].orEmpty().none { it.id == linked.id })
        assertTrue(reopened.inventory[room.id].orEmpty().none { it.id == unlinked.id })
        assertTrue(reopened.repairs.any { it.request.itemId == linked.id })

        val database = android.database.sqlite.SQLiteDatabase.openDatabase(
            File(folder, "rental.db").path,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY
        )
        try {
            val linkedActive = database.rawQuery(
                "SELECT active FROM inventory WHERE id=?",
                arrayOf(linked.id)
            ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) == 0 }
            val unlinkedExists = database.rawQuery(
                "SELECT id FROM inventory WHERE id=?",
                arrayOf(unlinked.id)
            ).use { cursor -> cursor.moveToFirst() }
            assertTrue(linkedActive)
            assertTrue(!unlinkedExists)
        } finally {
            database.close()
        }
    }

    @Test
    fun rateChangesApplyByPeriodWithoutChangingSavedReadingsOrBills() = runBlocking {
        repo.load()
        val before = repo.snapshots.first()
        val room = before.rooms.single { it.number == "P.101" }
        val lease = requireNotNull(before.active(room.id))
        val initial = requireNotNull(lease.initial)
        val day = LocalDate.of(2026, 12, 20)
        repo.recordReading(
            lease.rentalId,
            day,
            Meters(initial.electricity + 1, initial.water + 1)
        )
        val recorded = repo.snapshots.first()
        val oldBill = recorded.bills.single { it.rentalId == lease.rentalId }
        repo.saveRates("2027-01", Meters(4500, 20000))

        val updated = repo.snapshots.first()
        assertEquals(Meters(3500, 18000), updated.readings.getValue(lease.rentalId).single().rates)
        assertEquals(oldBill.total, updated.bills.single { it.id == oldBill.id }.total)
        assertEquals(Meters(4500, 20000), updated.rates(LocalDate.of(2027, 1, 1)))
        assertTrue(
            runCatching {
                repo.saveRates("2027-13", Meters(1, 1))
            }.isFailure
        )
    }

    @Test
    fun additionalBillChargesPersistAndAreIncludedInTotal() = runBlocking {
        repo.load()
        val state = repo.snapshots.first()
        val room = state.rooms.single { it.number == "P.203" }
        val bill = state.charges(room.id, LocalDate.of(2026, 12, 20))!!.bills.single()
        assertTrue(!bill.paid)

        repo.addBillCharge(bill.id, BillChargeType.INTERNET, "Internet", 120_000)
        val saved = reopen().bills.single { it.id == bill.id }
        assertEquals(120_000L, saved.extraCharges.single().amount)
        assertEquals(bill.total + 120_000L, saved.total)

        repo.confirmPayment(bill.id)
        assertTrue(
            runCatching {
                repo.addBillCharge(bill.id, BillChargeType.PARKING, "Parking", 50_000)
            }.isFailure
        )
        assertEquals(
            120_000L,
            reopen().bills.single {
                it.id == bill.id
            }.extraCharges.single().amount
        )
    }

    @Test
    fun importsOnlyOnceAndKeepsTheOriginalRoomId() = runBlocking {
        val source = LocalRoomStore(context)
        val room = RoomUiModel("P.101", 1, 1200000)
        source.save(
            RoomData(listOf(room), listOf(RentalHistory(room.id, "A", null, "15/12/2026", 0)))
        )
        repo.load()
        val imported = repo.snapshots.first()
        assertEquals(room, imported.rooms.single())
        assertTrue(imported.repairs.isEmpty())
        assertTrue(imported.bills.isEmpty())
        repo.saveRoom(room.copy(number = "A1"), false)
        val saved = reopen()
        assertEquals(room.id, saved.rooms.single().id)
        assertEquals("A1", saved.rooms.single().number)
        assertEquals(imported.rentals, saved.rentals)
        assertEquals(room, source.load().rooms.single())
    }

    @Test
    fun paymentInvalidatesAnOpenQuoteAndSurvivesReopening() = runBlocking {
        repo.load()
        val before = repo.snapshots.first()
        val room = before.rooms.single { it.number == "P.203" }
        val day = LocalDate.of(2026, 12, 18)
        val charges = requireNotNull(before.charges(room.id, day))
        val bill = charges.bills.single()
        val quote = Settlement(charges, day, charges.previous, charges.inventory, emptyMap())
        assertEquals("Unpaid", room.paymentStatus)
        assertEquals(2, repo.observeRequestsForRoom(room.id).first().size)
        assertEquals(3, repo.observeItemsForRoom(room.id).first().size)
        repo.confirmPayment(bill.id)
        assertTrue(runCatching { repo.checkOut(quote) }.isFailure)
        assertTrue(runCatching { repo.confirmPayment(bill.id) }.isFailure)
        val after = reopen()
        assertEquals("Paid", after.rooms.single { it.id == room.id }.paymentStatus)
        assertEquals(charges.rental, after.active(room.id))
        assertTrue(after.receipts.isEmpty())
        val paid = requireNotNull(after.charges(room.id, day))
        val nextQuote = Settlement(paid, day, paid.previous, paid.inventory, emptyMap())
        assertEquals(0L, nextQuote.unpaid)
        assertEquals(0L, nextQuote.deductions)
        assertEquals(3000000L, nextQuote.balance)
        repo.checkOut(nextQuote)
        val receipt = reopen().receipts.getValue(charges.rental.rentalId)
        assertEquals(0L, receipt.unpaid)
        assertEquals(nextQuote.balance, receipt.balance)
    }

    @Test
    fun checkoutIsAtomicAndDoesNotChargeTheNextTenant() = runBlocking {
        repo.load()
        val initial = repo.snapshots.first()
        assertEquals(4, initial.repairs.size)
        val room = initial.rooms.single { it.number == "P.103" }
        val tenant = room.copy(
            tenant = "An",
            checkInDate = "01/12/2026",
            deposit = 4000000,
            phone = "123",
            nationalId = "abc",
            electricityReading = 100,
            waterReading = 20
        )
        repo.checkIn(tenant, "tenant-an", "securepass1")
        val lease = requireNotNull(repo.snapshots.first().active(room.id))
        val day = LocalDate.of(2026, 12, 20)
        repo.recordReading(lease.rentalId, day, Meters(120, 22))
        repo.recordReading(lease.rentalId, day, Meters(110, 21))
        repo.addRequest(NewMaintenanceRequest(room.id, "Window", "Handle"))
        val issue = repo.observeRequestsForRoom(room.id).first().single()
        repo.updateRequest(issue.id, MaintenanceStatus.COMPLETED, 20000, "Fixed")
        val current = reopen()
        val charges = requireNotNull(current.charges(room.id, day))
        assertEquals(1, current.readings.getValue(lease.rentalId).size)
        assertEquals(53000L, charges.bills.single().utilities)
        assertEquals(issue.id, current.activeRequests(room.id).single().id)
        val quote = Settlement(
            charges,
            day,
            Meters(112, 21),
            charges.inventory.map {
                it.copy(condition = ItemCondition.LOST)
            },
            mapOf(issue.id to 10000L)
        )
        assertEquals(10000L, quote.deductions)
        repo.checkOut(quote)
        val saved = reopen()
        assertNull(saved.active(room.id))
        assertEquals(930000L, saved.receipts.getValue(lease.rentalId).balance)
        assertEquals(ItemCondition.LOST, saved.inventory.getValue(room.id).single().condition)
        repo.checkIn(
            tenant.copy(tenant = "B", checkInDate = "21/12/2026"),
            "tenant-b",
            "securepass1"
        )
        assertTrue(runCatching { repo.checkOut(quote) }.isFailure)
        val next = requireNotNull(reopen().charges(room.id, day.plusDays(2)))
        assertTrue(next.rental.rentalId != lease.rentalId)
        assertTrue(next.bills.isEmpty())
        assertTrue(next.repairs.isEmpty())
        val reopened = repo.snapshots.first()
        val stale =
            NewMaintenanceRequest(room.id, "Desk", "Loose", expectedRentalId = lease.rentalId)
        assertTrue(repo.addRequest(stale) is Outcome.Failure)
        assertTrue(reopened.activeRequests(room.id).isEmpty())
        assertTrue(repo.observeRequestsForRental(room.id, next.rental.rentalId).first().isEmpty())
        assertEquals(10000L, reopened.receipts.getValue(lease.rentalId).deductions)
        assertTrue(reopened.readings[next.rental.rentalId].isNullOrEmpty())
    }

    @Test
    fun renamedRoomAndBankDetailsAreSharedAcrossModules() = runBlocking {
        repo.load()
        val room = RoomUiModel("New A", 2, 500000)
        repo.saveRoom(room, true)
        repo.addRequest(NewMaintenanceRequest(room.id, "Door", "Broken handle"))
        repo.saveRoom(room.copy(number = "New B"), false)
        val bank = PaymentSettings("Example Bank", "00001234", "Test Owner")
        repo.savePaymentSettings(bank)
        assertTrue(runCatching { repo.savePaymentSettings(bank.copy(account = "12A")) }.isFailure)
        val saved = reopen()
        assertEquals(bank, saved.payment)
        assertEquals("New B", saved.rooms.single { it.id == room.id }.number)
        assertEquals(
            "New B",
            SqlitePropertyRepository(repo).observeRooms().first().single {
                it.id ==
                    room.id
            }.number
        )
        val request = repo.observeRequestsForRoom(room.id).first().single()
        assertEquals("New B", repo.observeRoomNumbers().first()[request.roomId])
    }

    @Test
    fun correctionRepricesOnlyAffectedReadingsAndLocksPaidHistory() = runBlocking {
        repo.load()
        val room = RoomUiModel("Meter", 1, 1000)
        repo.saveRoom(room, true)
        repo.checkIn(
            room.copy(
                tenant = "First",
                phone = "123",
                nationalId = "A",
                deposit = 500000,
                checkInDate = "01/01/2026",
                electricityReading = 100,
                waterReading = 20
            ),
            "tenant-first",
            "securepass1"
        )
        val id = requireNotNull(repo.snapshots.first().active(room.id)).rentalId
        val first = LocalDate.of(2026, 1, 31)
        val next = LocalDate.of(2026, 2, 28)
        val swap = MeterChange(Utility.ELECTRICITY, 110, 2)
        repo.recordReading(id, first, Meters(7, 21), listOf(swap))
        repo.recordReading(id, next, Meters(20, 23))
        val nextBill = repo.snapshots.first().forRoom(room.id).first()
        repo.addBillCharge(nextBill.id, BillChargeType.PARKING, "Parking", 200)
        repo.saveRates("2026-01", Meters(1, 1))
        repo.recordReading(id, first, Meters(9, 21))
        val saved = reopen()
        val bills = saved.forRoom(room.id)
        assertEquals(2, bills.size)
        assertEquals(77500L, bills.last().utilities)
        assertEquals(74500L, bills.first().utilities)
        assertEquals(75700L, bills.first().total)
        assertEquals(listOf(swap), saved.readings.getValue(id).first().changes)
        assertEquals(20L, saved.rooms.single { it.id == room.id }.electricityReading)
        assertTrue(runCatching { repo.recordReading(id, first, Meters(21, 21)) }.isFailure)
        assertEquals(bills, reopen().forRoom(room.id))
        repo.confirmPayment(nextBill.id)
        assertTrue(runCatching { repo.recordReading(id, first, Meters(8, 21)) }.isFailure)
        assertTrue(runCatching { repo.recordReading(id, next, Meters(25, 23)) }.isFailure)
        assertEquals(75700L, reopen().forRoom(room.id).first().total)
    }
}
