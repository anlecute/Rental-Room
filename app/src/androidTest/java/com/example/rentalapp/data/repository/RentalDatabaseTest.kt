package com.example.rentalapp.data.repository

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.data.model.Meters
import com.example.rentalapp.data.model.NewMaintenanceRequest
import com.example.rentalapp.data.model.Settlement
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
        repo.checkIn(tenant)
        val lease = requireNotNull(repo.snapshots.first().active(room.id))
        val day = LocalDate.of(2026, 12, 20)
        repo.recordReading(lease.rentalId, day, Meters(120, 22))
        repo.recordReading(lease.rentalId, day, Meters(110, 21))
        repo.addRequest(NewMaintenanceRequest(room.id, "Window", "Handle"))
        val issue = repo.observeRequestsForRoom(room.id).first().single()
        repo.updateRequest(issue.id, MaintenanceStatus.COMPLETED, 20000, "Fixed")
        val current = reopen()
        val charges = requireNotNull(current.charges(room.id, day))
        assertEquals(53000L, charges.bills.single().utilities)
        val quote = Settlement(
            charges,
            day,
            Meters(112, 21),
            charges.inventory.map {
                it.copy(condition = ItemCondition.LOST)
            },
            mapOf(issue.id to 10000L)
        )
        repo.checkOut(quote)
        val saved = reopen()
        assertNull(saved.active(room.id))
        assertEquals(930000L, saved.receipts.getValue(lease.rentalId).balance)
        assertEquals(ItemCondition.LOST, saved.inventory.getValue(room.id).single().condition)
        repo.checkIn(tenant.copy(tenant = "B", checkInDate = "21/12/2026"))
        assertTrue(runCatching { repo.checkOut(quote) }.isFailure)
        val next = requireNotNull(reopen().charges(room.id, day.plusDays(2)))
        assertTrue(next.rental.rentalId != lease.rentalId)
        assertTrue(next.bills.isEmpty())
        assertTrue(next.repairs.isEmpty())
    }
}
