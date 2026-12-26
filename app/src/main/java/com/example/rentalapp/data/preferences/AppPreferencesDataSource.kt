package com.example.rentalapp.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AppPreferencesDataSource @Inject constructor(private val dataStore: DataStore<Preferences>) {
    val preferences: Flow<UserPreferences> = dataStore.data.map { preferences ->
        UserPreferences(
            notificationsEnabled = preferences[PreferenceKeys.ENABLE_NOTIFICATIONS] ?: true,
            paymentRemindersEnabled = preferences[PreferenceKeys.PAYMENT_REMINDERS] ?: true,
            utilityRemindersEnabled = preferences[PreferenceKeys.UTILITY_REMINDERS] ?: true,
            maintenanceNotificationsEnabled =
                preferences[PreferenceKeys.MAINTENANCE_NOTIFICATIONS] ?: true,
            reminderDay = (preferences[PreferenceKeys.REMINDER_DAY] ?: 1).coerceIn(
                MIN_DAY,
                MAX_DAY
            ),
            defaultRoomFilter =
                preferences[PreferenceKeys.DEFAULT_ROOM_FILTER]?.uppercase()?.let { value ->
                    value.takeIf { it == "ALL" || it == "OCCUPIED" || it == "VACANT" } ?: "ALL"
                } ?: "ALL"
        )
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.ENABLE_NOTIFICATIONS] = enabled }
    }

    suspend fun setPaymentRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PAYMENT_REMINDERS] = enabled }
    }

    suspend fun setUtilityRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.UTILITY_REMINDERS] = enabled }
    }

    suspend fun setMaintenanceNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.MAINTENANCE_NOTIFICATIONS] = enabled }
    }

    suspend fun setReminderDay(day: Int) {
        dataStore.edit { it[PreferenceKeys.REMINDER_DAY] = day.coerceIn(MIN_DAY, MAX_DAY) }
    }

    suspend fun setDefaultRoomFilter(filter: String) {
        val normalized = filter.uppercase()
        val valid = normalized == "ALL" || normalized == "OCCUPIED" || normalized == "VACANT"
        dataStore.edit { it[PreferenceKeys.DEFAULT_ROOM_FILTER] = if (valid) normalized else "ALL" }
    }

    private companion object {
        const val MIN_DAY = 1
        const val MAX_DAY = 28
    }
}
