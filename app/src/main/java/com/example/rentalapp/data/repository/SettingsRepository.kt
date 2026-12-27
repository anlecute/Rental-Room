package com.example.rentalapp.data.repository

import com.example.rentalapp.data.preferences.AppPreferencesDataSource
import com.example.rentalapp.data.preferences.UserPreferences
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SettingsRepository @Inject constructor(private val dataSource: AppPreferencesDataSource) {
    val preferences: Flow<UserPreferences> = dataSource.preferences

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        dataSource.setNotificationsEnabled(enabled)

    suspend fun setPaymentRemindersEnabled(enabled: Boolean) =
        dataSource.setPaymentRemindersEnabled(enabled)

    suspend fun setUtilityRemindersEnabled(enabled: Boolean) =
        dataSource.setUtilityRemindersEnabled(enabled)

    suspend fun setMaintenanceNotificationsEnabled(enabled: Boolean) =
        dataSource.setMaintenanceNotificationsEnabled(enabled)

    suspend fun setReminderDay(day: Int) = dataSource.setReminderDay(day)

    suspend fun setDefaultRoomFilter(filter: String) = dataSource.setDefaultRoomFilter(filter)
}
