package com.example.rentalapp.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")
    val PAYMENT_REMINDERS = booleanPreferencesKey("payment_reminders")
    val UTILITY_REMINDERS = booleanPreferencesKey("utility_reminders")
    val MAINTENANCE_NOTIFICATIONS = booleanPreferencesKey("maintenance_notifications")
    val REMINDER_DAY = intPreferencesKey("reminder_day")
    val DEFAULT_ROOM_FILTER = stringPreferencesKey("default_room_filter")
}
