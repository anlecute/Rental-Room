package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

// Digits of a dd/MM/yyyy date, and how many of them come before each slash.
private const val DATE_DIGITS = 8
private const val DAY_END = 2
private const val MONTH_END = 4

/** Keep up to eight ASCII digits, including when a formatted date is pasted. */
internal fun roomDateDigits(value: String): String =
    value.filter { it in '0'..'9' }.take(DATE_DIGITS)

internal fun formatRoomDate(value: String): String {
    val digits = roomDateDigits(value)
    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)
            if (index + 1 == DAY_END || index + 1 == MONTH_END) append('/')
        }
    }
}

/** Format only what is displayed, so cursor movement and backspace work around slashes. */
internal object RoomDateTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = formatRoomDate(digits)
        val offsets = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val position = offset.coerceIn(0, digits.length)
                return position + (if (position >= DAY_END) 1 else 0) +
                    (if (position >= MONTH_END) 1 else 0)
            }

            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset.coerceIn(0, formatted.length)).count { it in '0'..'9' }
        }
        return TransformedText(AnnotatedString(formatted), offsets)
    }
}
