package com.example.rentalapp.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.notification.NotificationPermission
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.DestructiveButton
import com.example.rentalapp.ui.theme.AppSpacing

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }
    SettingsContent(
        state = state,
        onBack = onBack,
        onLogout = onLogout,
        onNotificationsChange = { enabled ->
            if (
                enabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationPermission.isGranted(context)
            ) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setNotificationsEnabled(enabled)
            }
        },
        onPaymentRemindersChange = viewModel::setPaymentRemindersEnabled,
        onUtilityRemindersChange = viewModel::setUtilityRemindersEnabled,
        onMaintenanceNotificationsChange = viewModel::setMaintenanceNotificationsEnabled,
        onReminderDay = viewModel::setReminderDay,
        onDefaultRoomFilter = viewModel::setDefaultRoomFilter,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onPaymentRemindersChange: (Boolean) -> Unit,
    onUtilityRemindersChange: (Boolean) -> Unit,
    onMaintenanceNotificationsChange: (Boolean) -> Unit,
    onReminderDay: (Int) -> Unit,
    onDefaultRoomFilter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_title),
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(AppSpacing.screen)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            state.error?.let { Text(text = it) }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
                ) {
                    SwitchRow(
                        label = stringResource(R.string.enable_notifications),
                        checked = state.preferences.notificationsEnabled,
                        onCheckedChange = onNotificationsChange
                    )
                    SwitchRow(
                        label = stringResource(R.string.payment_reminders),
                        checked = state.preferences.paymentRemindersEnabled,
                        onCheckedChange = onPaymentRemindersChange
                    )
                    SwitchRow(
                        label = stringResource(R.string.utility_reminders),
                        checked = state.preferences.utilityRemindersEnabled,
                        onCheckedChange = onUtilityRemindersChange
                    )
                    SwitchRow(
                        label = stringResource(R.string.maintenance_notifications),
                        checked = state.preferences.maintenanceNotificationsEnabled,
                        onCheckedChange = onMaintenanceNotificationsChange
                    )
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
                ) {
                    Text(
                        text = stringResource(
                            R.string.reminder_day,
                            state.preferences.reminderDay
                        )
                    )
                    Slider(
                        value = state.preferences.reminderDay.toFloat(),
                        onValueChange = { onReminderDay(it.toInt()) },
                        valueRange = 1f..28f,
                        steps = 26
                    )
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
                ) {
                    Text(text = stringResource(R.string.default_room_filter))
                    listOf("ALL", "OCCUPIED", "VACANT").forEach { filter ->
                        val label = stringResource(
                            when (filter) {
                                "OCCUPIED" -> R.string.filter_occupied
                                "VACANT" -> R.string.filter_vacant
                                else -> R.string.filter_all
                            }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = state.preferences.defaultRoomFilter == filter,
                                    onClick = { onDefaultRoomFilter(filter) },
                                    role = Role.RadioButton
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.preferences.defaultRoomFilter == filter,
                                onClick = null
                            )
                            Text(text = label)
                        }
                    }
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
                ) {
                    DestructiveButton(
                        text = stringResource(R.string.login_logout),
                        onClick = onLogout
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
