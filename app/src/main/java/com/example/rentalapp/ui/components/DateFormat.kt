package com.example.rentalapp.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.US)

/** Formats the day of [instant] in [zone] for display, e.g. `05/12/2026`. */
fun formatDate(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String =
    dateFormatter.format(instant.atZone(zone))
