package com.example.rentalapp.ui.landlord.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.BillChargeType
import com.example.rentalapp.ui.bills.BillBreakdownCard
import com.example.rentalapp.ui.bills.BillStatusBadge
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.PrimaryButton
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.ErrorText
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Landlord screen showing one bill and allowing payment confirmation. */
@Composable
fun LandlordBillDetailsScreen(
    billId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LandlordBillDetailsViewModel = hiltViewModel(
        key = billId,
        creationCallback = { factory: LandlordBillDetailsViewModel.Factory ->
            factory.create(billId)
        }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LandlordBillDetailsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onMarkAsPaidClick = viewModel::requestMarkAsPaid,
        onConfirmPayment = viewModel::confirmMarkAsPaid,
        onAddCharge = viewModel::addCharge,
        onDismissConfirm = viewModel::dismissConfirmation,
        onRetryClick = viewModel::retry,
        modifier = modifier
    )
}

@Composable
internal fun LandlordBillDetailsContent(
    uiState: LandlordBillDetailsUiState,
    onBackClick: () -> Unit,
    onMarkAsPaidClick: () -> Unit,
    onConfirmPayment: () -> Unit,
    onAddCharge: (BillChargeType, String, Long) -> Unit,
    onDismissConfirm: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val billingMonth = (uiState as? LandlordBillDetailsUiState.Content)?.billingMonth.orEmpty()
    var isAddingCharge by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.landlord_bill_details_title),
                onBackClick = onBackClick,
                actions = {
                    if (billingMonth.isNotEmpty()) {
                        Text(
                            text = billingMonth,
                            color = CardBackground,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(end = AppSpacing.screen)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            LandlordBillDetailsUiState.Loading -> LoadingIndicator(modifier = contentModifier)

            LandlordBillDetailsUiState.NotFound -> EmptyState(
                message = stringResource(R.string.bill_not_found),
                modifier = contentModifier
            )

            LandlordBillDetailsUiState.Error -> ErrorState(
                message = stringResource(R.string.bill_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is LandlordBillDetailsUiState.Content -> BillDetailsBody(
                state = uiState,
                onMarkAsPaidClick = onMarkAsPaidClick,
                onConfirmPayment = onConfirmPayment,
                onAddChargeClick = { isAddingCharge = true },
                onDismissConfirm = onDismissConfirm,
                modifier = contentModifier
            )
        }
    }
    val content = uiState as? LandlordBillDetailsUiState.Content
    if (isAddingCharge && content?.canEditCharges == true) {
        AddBillChargeDialog(
            isSaving = content.isSavingCharge,
            onDismiss = { if (!content.isSavingCharge) isAddingCharge = false },
            onSave = { type, label, amount ->
                isAddingCharge = false
                onAddCharge(type, label, amount)
            }
        )
    }
}

@Composable
private fun BillDetailsBody(
    state: LandlordBillDetailsUiState.Content,
    onMarkAsPaidClick: () -> Unit,
    onConfirmPayment: () -> Unit,
    onAddChargeClick: () -> Unit,
    onDismissConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppSizes.cardRadius),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.utilities_room_label,
                                state.roomNumber
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        BillStatusBadge(
                            isPaid = state.isPaid,
                            isSettled =
                                !state.canMarkAsPaid && !state.isPaid
                        )
                    }
                    Text(
                        text = stringResource(R.string.bill_tenant_label, state.tenantName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = stringResource(R.string.bills_month, state.billingMonth),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            BillBreakdownCard(
                rentAmount = state.rentAmount,
                electricityAmount = state.electricityAmount,
                waterAmount = state.waterAmount,
                utilitiesAmount = state.utilitiesAmount,
                totalAmount = state.totalAmount,
                extraCharges = state.extraCharges
            )
        }

        if (state.canEditCharges) {
            item {
                if (state.hasChargeSaveError) {
                    Text(
                        stringResource(R.string.bill_charge_save_error),
                        color = ErrorText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.bill_add_charge),
                    onClick = onAddChargeClick,
                    enabled = !state.isSavingCharge,
                    isLoading = state.isSavingCharge
                )
            }
        }

        if (state.hasSaveError) {
            item {
                Text(
                    text = stringResource(R.string.bill_payment_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ErrorText
                )
            }
        }

        if (state.canMarkAsPaid) {
            item {
                PrimaryButton(
                    text = stringResource(R.string.bill_mark_as_paid),
                    onClick = onMarkAsPaidClick,
                    isLoading = state.isSaving
                )
            }
        }
    }

    if (state.isConfirmingPayment) {
        AlertDialog(
            onDismissRequest = onDismissConfirm,
            title = { Text(text = stringResource(R.string.bill_confirm_paid_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.bill_confirm_paid_message,
                        formatVnd(state.totalAmount)
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmPayment) {
                    Text(text = stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirm) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun AddBillChargeDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (BillChargeType, String, Long) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(BillChargeType.INTERNET) }
    var customLabel by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var hasValidationError by rememberSaveable { mutableStateOf(false) }
    val internetLabel = stringResource(R.string.bill_charge_internet)
    val parkingLabel = stringResource(R.string.bill_charge_parking)
    val cleaningLabel = stringResource(R.string.bill_charge_cleaning)
    val otherLabel = stringResource(R.string.bill_charge_other)
    val fixedLabel = when (type) {
        BillChargeType.INTERNET -> internetLabel
        BillChargeType.PARKING -> parkingLabel
        BillChargeType.CLEANING -> cleaningLabel
        BillChargeType.OTHER -> customLabel.trim()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bill_add_charge)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                AppDropdown(
                    label = stringResource(R.string.bill_charge_type),
                    options = BillChargeType.entries,
                    selectedOption = type,
                    onOptionSelected = {
                        type = it
                        hasValidationError = false
                    },
                    optionLabel = { chargeType ->
                        when (chargeType) {
                            BillChargeType.INTERNET -> internetLabel
                            BillChargeType.PARKING -> parkingLabel
                            BillChargeType.CLEANING -> cleaningLabel
                            BillChargeType.OTHER -> otherLabel
                        }
                    }
                )
                if (type == BillChargeType.OTHER) {
                    AppTextField(
                        value = customLabel,
                        onValueChange = {
                            customLabel = it
                            hasValidationError = false
                        },
                        label = stringResource(R.string.bill_charge_description)
                    )
                }
                AppTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        hasValidationError = false
                    },
                    label = stringResource(R.string.bill_charge_amount),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (hasValidationError) {
                    Text(
                        stringResource(R.string.bill_charge_invalid),
                        color = ErrorText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = amountText.toLongOrNull()
                    if (fixedLabel.isBlank() || amount == null || amount < 0) {
                        hasValidationError = true
                    } else {
                        onSave(type, fixedLabel, amount)
                    }
                },
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun LandlordBillDetailsScreenPreview() {
    RentalAppTheme {
        LandlordBillDetailsContent(
            uiState = LandlordBillDetailsUiState.Content(
                billId = "b1",
                roomNumber = "203",
                tenantName = "Le Van C",
                billingMonth = "12/2026",
                isPaid = false,
                canMarkAsPaid = true,
                rentAmount = 3_500_000L,
                electricityAmount = 420_000L,
                waterAmount = 180_000L,
                utilitiesAmount = 600_000L,
                totalAmount = 4_100_000L
            ),
            onBackClick = {},
            onMarkAsPaidClick = {},
            onConfirmPayment = {},
            onAddCharge = { _, _, _ -> },
            onDismissConfirm = {},
            onRetryClick = {}
        )
    }
}
