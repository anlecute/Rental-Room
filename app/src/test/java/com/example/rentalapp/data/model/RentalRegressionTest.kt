package com.example.rentalapp.data.model

import com.example.rentalapp.data.repository.DemoTenantRoomRepository
import com.example.rentalapp.data.repository.RentalSnapshot
import com.example.rentalapp.data.repository.RepairRecord
import com.example.rentalapp.navigation.Page
import com.example.rentalapp.ui.bills.formatBillingMonth
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RentalRegressionTest {
    @Test
    fun replacementsAccumulatePhysicalSegmentsWithoutNegativeUsage() {
        val initial = Meters(120, 25)
        val changes = listOf(
            MeterChange(Utility.ELECTRICITY, 130, 4),
            MeterChange(Utility.WATER, 28, 0),
            MeterChange(Utility.ELECTRICITY, 7, 10)
        )
        val usage = initial.usageTo(Meters(11, 2), changes)
        assertEquals(Meters(14, 5), usage)
        assertEquals(139000L, usage.chargeAt(Meters(3500, 18000)))
        assertTrue(runCatching { initial.usageTo(Meters(9, 2), changes) }.isFailure)
        assertTrue(runCatching { initial.usageTo(Meters(12, 2), changes.reversed()) }.isFailure)
        assertTrue(runCatching { usage.chargeAt(Meters(Long.MAX_VALUE, 0)) }.isFailure)
    }

    @Test
    fun tenantSelectionExpiresWhenAnotherRentalStarts() = runBlocking {
        val old = Rental("old", "room", "A", null, null, null)
        val new = old.copy(rentalId = "new", tenant = "B")
        val request = MaintenanceRequest("a", "room", null, "Desk", null, "Broken", Instant.EPOCH)
        val initial = RentalSnapshot(
            emptyList(),
            listOf(old),
            emptyMap(),
            emptyMap(),
            emptyList(),
            listOf(RepairRecord("old", request)),
            emptyMap(),
            emptyMap()
        )
        val snapshots = MutableStateFlow(initial)
        val demo = DemoTenantRoomRepository(snapshots)
        demo.selectRoom("room", "old")
        assertEquals("old", demo.observeTenantRentalId().first())
        snapshots.value = initial.copy(
            rentals = listOf(old.copy(checkOut = LocalDate.of(2026, 1, 1)), new),
            repairs = initial.repairs + RepairRecord("new", request.copy(id = "b"))
        )
        assertNull(demo.observeTenantRoomId().first())
        assertNull(demo.observeTenantRentalId().first())
        assertEquals("b", snapshots.value.activeRequests("room").single().id)
    }

    @Test
    fun validatesTransferDetailsAndKeepsLeadingZeros() {
        val settings = PaymentSettings("Bank", "000123", "Example")
        assertTrue(settings.valid)
        assertFalse(settings.copy(bank = "  ").valid)
        assertFalse(settings.copy(holder = "123").valid)
        assertFalse(settings.copy(account = "00012X").valid)
        assertEquals("000123", settings.account)
    }

    @Test
    fun routesCarrySessionIdsAndMonthLabelsAreConsistent() {
        assertEquals(Page.entries.size, Page.entries.map { it.route }.distinct().size)
        assertEquals("dashboard", Page.DASHBOARD.route)
        val route = Page.TENANT_BILLS.path { key -> if (key == "roomId") "A" else "B" }
        assertEquals("tenant_bills?roomId=A&rentalId=B", route)
        assertEquals("01/2026", formatBillingMonth("2026-01"))
    }
}
