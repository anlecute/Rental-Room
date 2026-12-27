package com.example.rentalapp.ui.components

import java.text.NumberFormat
import java.util.Locale

/** Formats a whole VND amount for display, e.g. `3,574,500 VND`. */
fun formatVnd(amount: Long): String =
    "${NumberFormat.getIntegerInstance(Locale.US).format(amount)} VND"
