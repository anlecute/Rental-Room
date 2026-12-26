package com.example.rentalapp.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.rentalapp.R

/**
 * Back action of a form, for both the top bar and the system back button.
 *
 * With unsaved changes it asks "Discard changes?" before it calls [onBack]. It does nothing while
 * [isSaving], because leaving then could cancel the save.
 */
@Composable
fun rememberFormBack(isDirty: Boolean, onBack: () -> Unit, isSaving: Boolean = false): () -> Unit {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val requestBack = {
        when {
            isSaving -> Unit
            isDirty -> showDialog = true
            else -> onBack()
        }
    }
    BackHandler { requestBack() }
    if (showDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.discard_changes_title),
            message = stringResource(R.string.discard_changes_message),
            confirmLabel = stringResource(R.string.discard),
            cancelLabel = stringResource(R.string.keep_editing),
            onDismiss = { showDialog = false },
            onConfirm = {
                showDialog = false
                onBack()
            }
        )
    }
    return requestBack
}
