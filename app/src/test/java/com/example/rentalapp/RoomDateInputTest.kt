package com.example.rentalapp

import androidx.compose.ui.text.AnnotatedString
import com.example.rentalapp.ui.landlord.rooms.RoomDateTransformation
import com.example.rentalapp.ui.landlord.rooms.formatRoomDate
import com.example.rentalapp.ui.landlord.rooms.roomDateDigits
import com.example.rentalapp.ui.landlord.rooms.validRoomDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomDateInputTest {
    @Test
    fun formatsTypingAndPasting() {
        assertEquals("1", formatRoomDate("1"))
        assertEquals("12/", formatRoomDate("12"))
        assertEquals("12/05/", formatRoomDate("1205"))
        assertEquals("12/05/2026", formatRoomDate("12/05/202699"))
        assertEquals("12052026", roomDateDigits("12/05/2026"))
    }

    @Test
    fun cursorOffsetsStayValidAroundSeparators() {
        for (length in 0..8) {
            val transformed = RoomDateTransformation.filter(
                AnnotatedString("12052026".take(length))
            )
            for (offset in 0..length) {
                val visual = transformed.offsetMapping.originalToTransformed(offset)
                assertTrue(visual in 0..transformed.text.length)
                assertEquals(offset, transformed.offsetMapping.transformedToOriginal(visual))
            }
        }
    }

    @Test
    fun rejectsInvalidDates() {
        assertTrue(validRoomDate("29/02/2024"))
        assertFalse(validRoomDate("29/02/2025"))
        assertFalse(validRoomDate("12/05/"))
    }
}
