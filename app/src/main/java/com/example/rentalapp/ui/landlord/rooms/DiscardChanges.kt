package com.example.rentalapp.ui.landlord.rooms

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
internal fun rememberFormBack(isDirty: Boolean, onBack: () -> Unit): () -> Unit {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val requestBack = { if (isDirty) showDialog = true else onBack() }
    BackHandler { requestBack() }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Your unsaved changes will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onBack()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Keep Editing") }
            }
        )
    }
    return requestBack
}
