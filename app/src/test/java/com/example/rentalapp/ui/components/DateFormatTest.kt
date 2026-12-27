package com.example.rentalapp.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DateFormatTest {
    @Test
    fun `date is day, month and year with leading zeros`() {
        assertEquals(
            "05/12/2026",
            formatDate(Instant.parse("2026-12-05T02:00:00Z"), ZoneOffset.UTC)
        )
    }

    @Test
    fun `date is the local day, also across a year end`() {
        val instant = Instant.parse("2026-12-31T18:00:00Z")

        assertEquals("31/12/2026", formatDate(instant, ZoneOffset.UTC))
        assertEquals("01/01/2027", formatDate(instant, ZoneId.of("Asia/Ho_Chi_Minh")))
    }

    @Test
    fun `format does not depend on the device language`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))

            assertEquals("01/01/1970", formatDate(Instant.EPOCH, ZoneOffset.UTC))
        } finally {
            Locale.setDefault(original)
        }
    }
}
