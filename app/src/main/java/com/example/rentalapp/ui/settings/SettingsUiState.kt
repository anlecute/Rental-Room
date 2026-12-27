package com.example.rentalapp.ui.settings

import com.example.rentalapp.data.preferences.UserPreferences

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val saving: Boolean = false,
    val error: String? = null
)
