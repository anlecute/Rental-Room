package com.example.rentalapp.ui.landlord.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.ui.bills.BillStatusBadge
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.FilterChipRow
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.ListItemRow
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.SummaryCard
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Landlord screen showing bills across rooms (or filtered to one room). */
@Composable
fun LandlordBillListScreen(
    modifier: Modifier = Modifier,
    roomId: String? = null,
    onBillClick: (billId: String) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {},
    onPaymentSettings: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    viewModel: LandlordBillListViewModel = hiltViewModel()
) {
    LaunchedEffect(roomId) {
        viewModel.filterByRoom(roomId)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LandlordBillListContent(
        uiState = uiState,
        onBillClick = onBillClick,
        onFilterSelect = viewModel::selectFilter,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        onPaymentSettings = onPaymentSettings,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
internal fun LandlordBillListContent(
    uiState: LandlordBillListUiState,
    onBillClick: (billId: String) -> Unit,
    onFilterSelect: (BillFilter) -> Unit,
    onRetryClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier,
    onPaymentSettings: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.landlord_bill_list_title),
                onBackClick = onBackClick,
                actions = {
                    if (onPaymentSettings != null) {
                        TextButton(onClick = onPaymentSettings) {
                            Text(stringResource(R.string.payment_settings), color = CardBackground)
                        }
                    }
                }
            )
        },
        bottomBar = {
            LandlordBottomBar(
                selectedTab = LandlordTab.BILLS,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            LandlordBillListUiState.Loading -> LoadingIndicator(modifier = contentModifier)

            LandlordBillListUiState.Empty -> EmptyState(
                message = stringResource(R.string.bills_empty),
                modifier = contentModifier
            )

            LandlordBillListUiState.Error -> ErrorState(
                message = stringResource(R.string.bill_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is LandlordBillListUiState.Content -> BillListBody(
                state = uiState,
                onBillClick = onBillClick,
                onFilterSelect = onFilterSelect,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun BillListBody(
    state: LandlordBillListUiState.Content,
    onBillClick: (billId: String) -> Unit,
    onFilterSelect: (BillFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
    ) {
        item {
            SummaryCard {
                Text(
                    text = stringResource(R.string.bills_all_periods),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.bills_paid_count,
                        state.totalCount,
                        state.paidCount,
                        state.totalCount
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
                Text(
                    text = stringResource(
                        R.string.bills_unpaid_total,
                        formatVnd(state.unpaidTotal)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            BillFilterRow(
                selectedFilter = state.selectedFilter,
                onFilterSelect = onFilterSelect
            )
        }

        if (state.bills.isEmpty()) {
            item {
                EmptyState(message = stringResource(R.string.bills_filter_empty))
            }
        } else {
            items(state.bills, key = { it.billId }) { bill ->
                BillListRowCard(
                    bill = bill,
                    onClick = { onBillClick(bill.billId) }
                )
            }
        }
    }
}

@Composable
private fun BillFilterRow(selectedFilter: BillFilter, onFilterSelect: (BillFilter) -> Unit) {
    FilterChipRow(BillFilter.entries, selectedFilter, onFilterSelect) { filter ->
        stringResource(
            when (filter) {
                BillFilter.ALL -> R.string.bill_filter_all
                BillFilter.UNPAID -> R.string.bill_filter_unpaid
                BillFilter.PAID -> R.string.bill_filter_paid
            }
        )
    }
}

@Composable
private fun BillListRowCard(bill: LandlordBillRowUi, onClick: () -> Unit) {
    ListItemRow(onClick) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.utilities_room_label, bill.roomNumber),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = "${bill.tenantName} • ${bill.billingMonth}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(AppSpacing.small))
            Text(
                text = formatVnd(bill.totalAmount),
                style = MaterialTheme.typography.labelLarge,
                color = Primary
            )
        }

        Spacer(modifier = Modifier.width(AppSpacing.medium))

        BillStatusBadge(isPaid = bill.isPaid, isSettled = bill.isSettled)

        Spacer(modifier = Modifier.width(AppSpacing.small))

        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(AppSizes.chevron)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LandlordBillListScreenPreview() {
    RentalAppTheme {
        LandlordBillListContent(
            uiState = LandlordBillListUiState.Content(
                billingMonth = "12/2026",
                paidCount = 1,
                totalCount = 3,
                unpaidTotal = 8_500_000L,
                selectedFilter = BillFilter.ALL,
                bills = listOf(
                    LandlordBillRowUi(
                        billId = "101",
                        roomId = "r1",
                        roomNumber = "101",
                        tenantName = "Nguyen Van A",
                        billingMonth = "12/2026",
                        totalAmount = 4_250_000L,
                        isPaid = true
                    ),
                    LandlordBillRowUi(
                        billId = "102",
                        roomId = "r2",
                        roomNumber = "102",
                        tenantName = "Tran Thi B",
                        billingMonth = "12/2026",
                        totalAmount = 3_890_000L,
                        isPaid = false
                    )
                )
            ),
            onBillClick = {},
            onFilterSelect = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
