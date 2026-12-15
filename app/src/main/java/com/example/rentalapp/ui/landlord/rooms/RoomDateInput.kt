package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Keep up to eight ASCII digits, including when a formatted date is pasted. */
internal fun roomDateDigits(value: String): String =
    value.filter { it in '0'..'9' }.take(8)

internal fun formatRoomDate(value: String): String {
    val digits = roomDateDigits(value)
    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)
            if (index == 1 || index == 3) append('/')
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
                return position + (if (position >= 2) 1 else 0) + (if (position >= 4) 1 else 0)
            }

            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset.coerceIn(0, formatted.length)).count { it in '0'..'9' }
        }
        return TransformedText(AnnotatedString(formatted), offsets)
    }
}
