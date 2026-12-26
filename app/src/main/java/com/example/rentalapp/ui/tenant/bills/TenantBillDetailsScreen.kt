package com.example.rentalapp.ui.tenant.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.ui.bills.BillBreakdownCard
import com.example.rentalapp.ui.bills.BillStatusBadge
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.SecondaryButton
import com.example.rentalapp.ui.components.TenantBottomBar
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.SubCardBackground
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.ThumbnailBackground
import kotlinx.coroutines.launch

/** Tenant screen showing current bill details, payment instructions and previous months. */
@Composable
fun TenantBillDetailsScreen(
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onLandlordViewClick: (() -> Unit)? = null,
    viewModel: TenantBillDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TenantBillDetailsContent(
        uiState = uiState,
        onSelectBill = viewModel::selectBill,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        onBackClick = onBackClick,
        onLandlordViewClick = onLandlordViewClick,
        modifier = modifier
    )
}

@Composable
internal fun TenantBillDetailsContent(
    uiState: TenantBillDetailsUiState,
    onSelectBill: (billId: String) -> Unit,
    onRetryClick: () -> Unit,
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onLandlordViewClick: (() -> Unit)? = null
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val billingMonth = (uiState as? TenantBillDetailsUiState.Content)
        ?.currentBill?.billingMonth.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_bill_details_title),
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
                    if (onLandlordViewClick != null) {
                        TextButton(onClick = onLandlordViewClick) {
                            Text(
                                stringResource(R.string.tenant_demo_landlord_view),
                                color = CardBackground
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            TenantBottomBar(
                selectedTab = TenantTab.BILLS,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            TenantBillDetailsUiState.Loading -> LoadingIndicator(modifier = contentModifier)

            TenantBillDetailsUiState.NoLinkedRoom -> EmptyState(
                message = stringResource(R.string.bill_no_linked_room),
                modifier = contentModifier
            )

            TenantBillDetailsUiState.Empty -> EmptyState(
                message = stringResource(R.string.bills_empty),
                modifier = contentModifier
            )

            TenantBillDetailsUiState.Error -> ErrorState(
                message = stringResource(R.string.bill_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is TenantBillDetailsUiState.Content -> TenantBillBody(
                state = uiState,
                snackbarHostState = snackbarHostState,
                onSelectBill = onSelectBill,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun TenantBillBody(
    state: TenantBillDetailsUiState.Content,
    snackbarHostState: SnackbarHostState,
    onSelectBill: (billId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bill = state.currentBill
    val cardShape = RoundedCornerShape(AppSizes.cardRadius)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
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
                            text = stringResource(R.string.utilities_room_label, state.roomNumber),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        BillStatusBadge(isPaid = bill.isPaid)
                    }
                    Text(
                        text = stringResource(R.string.bills_month, bill.billingMonth),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            BillBreakdownCard(
                rentAmount = bill.rentAmount,
                electricityAmount = bill.electricityAmount,
                waterAmount = bill.waterAmount,
                utilitiesAmount = bill.utilitiesAmount,
                totalAmount = bill.totalAmount,
                extraCharges = bill.extraCharges
            )
        }

        if (!bill.isPaid) {
            item {
                if (state.bankAccountNumber.isBlank()) {
                    Text(stringResource(R.string.bill_payment_not_configured))
                } else {
                    TenantPaymentInfoCard(
                        bankName = state.bankName,
                        bankAccountNumber = state.bankAccountNumber,
                        accountHolderName = state.accountHolderName,
                        transferNote = bill.transferNote,
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }

        if (state.previousBills.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.bill_previous_months),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            items(state.previousBills, key = { it.billId }) { previous ->
                PreviousBillCard(
                    bill = previous,
                    onClick = { onSelectBill(previous.billId) }
                )
            }
        }
    }
}

@Composable
private fun TenantPaymentInfoCard(
    bankName: String,
    bankAccountNumber: String,
    accountHolderName: String,
    transferNote: String,
    snackbarHostState: SnackbarHostState
) {
    // LocalClipboardManager is used until the project migrates to LocalClipboard.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.bill_copied)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSizes.cardRadius),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            Text(
                text = stringResource(R.string.bill_payment_info_section),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SubCardBackground, RoundedCornerShape(AppSizes.innerBoxRadius))
                    .padding(AppSpacing.screen),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                ThumbnailBackground,
                                RoundedCornerShape(AppSizes.thumbnailRadius)
                            )
                            .padding(AppSpacing.compact)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = stringResource(R.string.bill_qr_label),
                            tint = Primary,
                            modifier = Modifier.size(AppSizes.chartBarMaxHeight)
                        )
                    }
                    Text(
                        text = stringResource(R.string.bill_qr_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = stringResource(R.string.bill_payment_bank, bankName),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = stringResource(R.string.bill_payment_account_number, bankAccountNumber),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = stringResource(R.string.bill_payment_account_holder, accountHolderName),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = stringResource(R.string.bill_payment_transfer_note, transferNote),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.bill_tenant_pending_notice),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            SecondaryButton(
                text = stringResource(R.string.bill_copy_account),
                onClick = {
                    clipboard.setText(AnnotatedString(bankAccountNumber))
                    scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                }
            )
            SecondaryButton(
                text = stringResource(R.string.bill_copy_note),
                onClick = {
                    clipboard.setText(AnnotatedString(transferNote))
                    scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                }
            )
        }
    }
}

@Composable
private fun PreviousBillCard(bill: TenantBillUi, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(AppSizes.cardRadius),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.screen),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                Text(
                    text = bill.billingMonth,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = formatVnd(bill.totalAmount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Primary
                )
            }
            BillStatusBadge(isPaid = bill.isPaid)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TenantBillDetailsScreenPreview() {
    RentalAppTheme {
        TenantBillDetailsContent(
            uiState = TenantBillDetailsUiState.Content(
                roomNumber = "203",
                currentBill = TenantBillUi(
                    billId = "b1",
                    billingMonth = "12/2026",
                    isPaid = false,
                    rentAmount = 3_500_000L,
                    electricityAmount = 420_000L,
                    waterAmount = 180_000L,
                    utilitiesAmount = 600_000L,
                    totalAmount = 4_100_000L,
                    transferNote = "Room 203 12/2026"
                ),
                previousBills = listOf(
                    TenantBillUi(
                        billId = "b0",
                        billingMonth = "11/2026",
                        isPaid = true,
                        rentAmount = 3_500_000L,
                        electricityAmount = 380_000L,
                        waterAmount = 160_000L,
                        utilitiesAmount = 540_000L,
                        totalAmount = 4_040_000L,
                        transferNote = "Room 203 11/2026"
                    )
                )
            ),
            onSelectBill = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
