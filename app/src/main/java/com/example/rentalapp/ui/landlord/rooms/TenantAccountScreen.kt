package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing

@Composable
fun TenantAccountScreen(
    roomNumber: String,
    tenantName: String,
    currentUsername: String?,
    onBack: () -> Unit,
    onSave: (username: String, password: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var username by rememberSaveable(currentUsername) { mutableStateOf(currentUsername.orEmpty()) }
    var password by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val usernameOk = username.trim().matches(Regex("[a-zA-Z0-9._-]{3,32}"))
    val passwordOk = password.length >= 8

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                moduleRoomTitle(stringResource(R.string.tenant_account_manage), roomNumber),
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.screen)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            Text(stringResource(R.string.tenant_account_for, tenantName, roomNumber))
            Text(stringResource(R.string.tenant_account_share_credentials))
            AppTextField(
                value = username,
                onValueChange = { username = it.trim().lowercase() },
                label = stringResource(R.string.login_username),
                errorMessage = if (submitted && !usernameOk) {
                    stringResource(R.string.tenant_account_username_invalid)
                } else null
            )
            AppTextField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.tenant_account_password_new),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                errorMessage = if (submitted && !passwordOk) {
                    stringResource(R.string.tenant_account_password_invalid)
                } else null
            )
            PrimaryButton(
                text = stringResource(R.string.tenant_account_save),
                onClick = {
                    submitted = true
                    if (usernameOk && passwordOk) onSave(username.trim().lowercase(), password)
                }
            )
        }
    }
}
