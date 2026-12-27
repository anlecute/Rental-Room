package com.example.rentalapp.ui.components

import androidx.compose.ui.graphics.Color
import com.example.rentalapp.ui.theme.ErrorBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.SuccessBackground
import com.example.rentalapp.ui.theme.SuccessText
import com.example.rentalapp.ui.theme.WarningBackground
import com.example.rentalapp.ui.theme.WarningText

/** Meaning of a [StatusBadge], which sets its colors. */
enum class StatusTone(internal val background: Color, internal val content: Color) {
    /** Pending, Unpaid. */
    WARNING(WarningBackground, WarningText),

    /** Completed, Paid. */
    SUCCESS(SuccessBackground, SuccessText),

    /** Lost, failed. */
    ERROR(ErrorBackground, ErrorText)
}
