package com.example.rentalapp.ui.components

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun `amount is grouped by thousands and ends with VND`() {
        assertEquals("3,574,500 VND", formatVnd(3_574_500))
        assertEquals("0 VND", formatVnd(0))
    }

    @Test
    fun `format does not depend on the device language`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("vi-VN"))

            assertEquals("60,000 VND", formatVnd(60_000))
        } finally {
            Locale.setDefault(original)
        }
    }
}
