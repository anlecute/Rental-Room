package com.example.rentalapp.data.model

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RentalLedgerTest {
    private val date = LocalDate.of(2026, 12, 20)
    private val lease = Rental("lease", "room", "Test", date.minusDays(5), 500000L, Meters(5, 4))
    private val item = RoomAsset("fan", "Fan", ItemCondition.GOOD)
    private val issue = MaintenanceRequest(
        "request", "room", "fan", "Fan", ItemCondition.DAMAGED, "Broken", Instant.EPOCH,
        status = MaintenanceStatus.COMPLETED, actualCost = 80000
    )
    private val charges = RentalCharges(
        lease,
        Meters(100, 20),
        Meters(3500, 18000),
        listOf(
            RentalBill("paid", "lease", "2026-11", 100000, 20000, true),
            RentalBill("unpaid", "lease", "2026-12", 200000, 40000, false)
        ),
        listOf(issue),
        listOf(item),
        date.minusDays(1)
    )

    private fun quote(
        data: RentalCharges = charges,
        meters: Meters = Meters(110, 21),
        approved: Map<String, Long> = emptyMap()
    ) = Settlement(data, date, meters, listOf(item), approved)

    @Test
    fun onlyTheUnbilledDeltaAndExplicitlyAgreedAmountsAreCharged() {
        val result = quote()
        assertEquals(53000L, result.utilityCost)
        assertEquals(240000L, result.unpaid)
        assertEquals(207000L, result.balance)
        assertEquals(187000L, quote(approved = mapOf("request" to 20000L)).balance)
        assertEquals(0L, quote(meters = charges.previous).utilityCost)
    }

    @Test
    fun balanceCanBeNegative() {
        assertEquals(-293000L, quote(charges.copy(rental = lease.copy(deposit = 0))).balance)
    }

    @Test
    fun rejectsUnconfirmedForeignAndExcessiveRepairCharges() {
        listOf(
            issue.copy(actualCost = null),
            issue.copy(status = MaintenanceStatus.PENDING),
            issue.copy(roomId = "different"),
            issue.copy(actualCost = 1L)
        ).forEach {
            assertThrows(IllegalArgumentException::class.java) {
                quote(charges.copy(repairs = listOf(it)), approved = mapOf("request" to 20000L))
            }
        }
    }

    @Test
    fun rejectsStaleDatesMissingInventoryRegressingMetersAndDuplicateBills() {
        assertThrows(IllegalArgumentException::class.java) {
            quote(charges.copy(lastReading = date.plusDays(1)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            quote(charges.copy(inventory = emptyList()))
        }
        assertThrows(IllegalArgumentException::class.java) { quote(meters = Meters(20, 20)) }
        assertThrows(IllegalArgumentException::class.java) {
            quote(
                charges.copy(
                    bills =
                        charges.bills + charges.bills
                )
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            quote(charges.copy(bills = listOf(charges.bills.first().copy(rentalId = "different"))))
        }
        assertThrows(ArithmeticException::class.java) { quote(meters = Meters(Long.MAX_VALUE, 21)) }
    }
}
