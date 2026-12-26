package com.example.rentalapp.data.preferences

data class UserPreferences(
    val notificationsEnabled: Boolean = true,
    val paymentRemindersEnabled: Boolean = true,
    val utilityRemindersEnabled: Boolean = true,
    val maintenanceNotificationsEnabled: Boolean = true,
    val reminderDay: Int = 1,
    val defaultRoomFilter: String = "ALL"
)
