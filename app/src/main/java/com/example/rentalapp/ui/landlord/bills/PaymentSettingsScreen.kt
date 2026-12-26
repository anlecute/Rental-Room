package com.example.rentalapp.ui.landlord.bills

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.rentalapp.R
import com.example.rentalapp.data.model.PaymentSettings
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.InfoCard
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.rememberFormBack
import com.example.rentalapp.ui.landlord.rooms.LedgerPage

@Composable
internal fun PaymentSettingsScreen(
    initial: PaymentSettings?,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: (PaymentSettings) -> Unit
) {
    var bank by rememberSaveable { mutableStateOf(initial?.bank.orEmpty()) }
    var account by rememberSaveable { mutableStateOf(initial?.account.orEmpty()) }
    var holder by rememberSaveable { mutableStateOf(initial?.holder.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val draft = PaymentSettings(bank.trim(), account.trim(), holder.trim())
    val dirty = draft != (initial ?: PaymentSettings("", "", ""))
    val back = rememberFormBack(dirty, onBack, saving)
    LedgerPage(stringResource(R.string.payment_settings), back) {
        InfoCard(stringResource(R.string.payment_destination)) {
            AppTextField(
                bank,
                { bank = it },
                stringResource(R.string.bank_name),
                enabled = !saving,
                errorMessage = if (submitted &&
                    !draft.validBank
                ) {
                    stringResource(R.string.bank_text_error)
                } else {
                    null
                }
            )
            AppTextField(
                account,
                { account = it },
                stringResource(R.string.bank_account),
                enabled = !saving,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                errorMessage = if (submitted &&
                    !draft.validAccount
                ) {
                    stringResource(R.string.bank_number_error)
                } else {
                    null
                }
            )
            AppTextField(
                holder,
                { holder = it },
                stringResource(R.string.bank_holder),
                enabled = !saving,
                errorMessage = if (submitted &&
                    !draft.validHolder
                ) {
                    stringResource(R.string.bank_text_error)
                } else {
                    null
                }
            )
        }
        PrimaryButton(
            text = stringResource(R.string.payment_save),
            isLoading = saving,
            enabled = !saving && dirty,
            onClick = {
                submitted = true
                if (draft.valid) onSave(draft)
            }
        )
    }
}
