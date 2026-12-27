package com.example.rentalapp.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.rentalapp.R
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import kotlinx.coroutines.launch

private enum class LoginRole { LANDLORD, TENANT }

@Composable
fun LoginScreen(
    onLandlordLogin: suspend (username: String, password: String) -> Boolean,
    onTenantLogin: suspend (username: String, password: String) -> Boolean,
    modifier: Modifier = Modifier
) {
    var role by rememberSaveable { mutableStateOf(LoginRole.LANDLORD) }
    var identity by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    var loading by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(modifier = modifier.fillMaxSize(), containerColor = AppBackground) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppSpacing.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
                ) {
                    Text(
                        stringResource(R.string.login_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(stringResource(R.string.login_subtitle))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                        FilterChip(
                            selected = role == LoginRole.LANDLORD,
                            onClick = {
                                role = LoginRole.LANDLORD
                                identity = ""
                                password = ""
                                error = false
                            },
                            label = { Text(stringResource(R.string.login_landlord_role)) }
                        )
                        FilterChip(
                            selected = role == LoginRole.TENANT,
                            onClick = {
                                role = LoginRole.TENANT
                                identity = ""
                                password = ""
                                error = false
                            },
                            label = { Text(stringResource(R.string.login_tenant_role)) }
                        )
                    }
                    OutlinedTextField(
                        value = identity,
                        onValueChange = {
                            identity = it
                            error = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                stringResource(
                                    if (role == LoginRole.LANDLORD) {
                                        R.string.login_username
                                    } else R.string.login_username
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = if (role == LoginRole.TENANT) {
                                KeyboardCapitalization.Words
                            } else {
                                KeyboardCapitalization.None
                            }
                        )
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            error = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.login_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    if (error) {
                        Text(
                            stringResource(R.string.login_invalid_credentials),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                error = try {
                                    val valid = if (role == LoginRole.LANDLORD) {
                                        onLandlordLogin(identity.trim(), password)
                                    } else {
                                        onTenantLogin(identity.trim(), password)
                                    }
                                    !valid
                                } catch (_: Exception) {
                                    true
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = identity.isNotBlank() && password.isNotEmpty() && !loading
                    ) {
                        Text(stringResource(R.string.login_action))
                    }
                }
            }
        }
    }
}
