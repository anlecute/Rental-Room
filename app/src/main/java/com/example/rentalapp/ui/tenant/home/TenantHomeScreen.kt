package com.example.rentalapp.ui.tenant.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.ElectricityBar
import com.example.rentalapp.ui.components.ElectricityChartCard
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.MetricCard
import com.example.rentalapp.ui.components.StatusBadge
import com.example.rentalapp.ui.components.StatusTone
import com.example.rentalapp.ui.components.TenantBottomBar
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.tone
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.BorderLight
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.ThumbnailBackground

/** Home of the Tenant: room, current bill, usage and maintenance requests. */
@Composable
fun TenantHomeScreen(
    roomId: String,
    onViewBillClick: () -> Unit,
    onReportIssueClick: () -> Unit,
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier,
    onLandlordViewClick: (() -> Unit)? = null,
    viewModel: TenantHomeViewModel =
        hiltViewModel<TenantHomeViewModel, TenantHomeViewModel.Factory>(
            key = roomId
        ) { factory -> factory.create(roomId) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TenantHomeContent(
        uiState = uiState,
        onViewBillClick = onViewBillClick,
        onReportIssueClick = onReportIssueClick,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        onLandlordViewClick = onLandlordViewClick,
        modifier = modifier
    )
}

@Composable
internal fun TenantHomeContent(
    uiState: TenantHomeUiState,
    onViewBillClick: () -> Unit,
    onReportIssueClick: () -> Unit,
    onRetryClick: () -> Unit,
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier,
    onLandlordViewClick: (() -> Unit)? = null
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tenant_home_title),
                actions = {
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
        bottomBar = { TenantBottomBar(TenantTab.HOME, onTabSelected) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            TenantHomeUiState.Loading -> LoadingIndicator(contentModifier)

            TenantHomeUiState.NotFound -> EmptyState(
                message = stringResource(R.string.tenant_home_room_not_found),
                modifier = contentModifier
            )

            TenantHomeUiState.Error -> ErrorState(
                message = stringResource(R.string.tenant_home_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is TenantHomeUiState.Content -> HomeContent(
                content = uiState,
                onViewBillClick = onViewBillClick,
                onReportIssueClick = onReportIssueClick,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun HomeContent(
    content: TenantHomeUiState.Content,
    onViewBillClick: () -> Unit,
    onReportIssueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
    ) {
        RoomHeroCard(content = content)
        QuickActions(
            onViewBillClick = onViewBillClick,
            onReportIssueClick = onReportIssueClick
        )
        UsageCards(bill = content.bill)
        ElectricityChartCard(
            title = stringResource(R.string.tenant_home_electricity_chart_title),
            bars = content.electricityHistory
        )
        MaintenanceSummary(requests = content.maintenanceRequests)
    }
}

@Composable
private fun RoomHeroCard(content: TenantHomeUiState.Content, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Primary, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.room_number_and_floor,
                        content.roomNumber,
                        content.floor
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = CardBackground
                )
                Text(
                    text = content.tenantName ?: stringResource(R.string.room_status_vacant),
                    style = MaterialTheme.typography.bodySmall,
                    color = CardBackground.copy(alpha = 0.9f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.deposit),
                    style = MaterialTheme.typography.labelSmall,
                    color = CardBackground.copy(alpha = 0.85f)
                )
                Text(
                    text = content.securityDeposit?.let(::formatVnd)
                        ?: stringResource(R.string.not_available),
                    style = MaterialTheme.typography.labelLarge,
                    color = CardBackground
                )
            }
        }
        HorizontalDivider(color = CardBackground.copy(alpha = 0.2f))
        val bill = content.bill
        if (bill == null) {
            Text(
                text = stringResource(R.string.tenant_home_no_bill),
                style = MaterialTheme.typography.bodyMedium,
                color = CardBackground
            )
        } else {
            Text(
                text = stringResource(R.string.tenant_home_amount_due_label, bill.billingMonth),
                style = MaterialTheme.typography.bodyMedium,
                color = CardBackground.copy(alpha = 0.9f)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatVnd(bill.amountDue),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CardBackground
                )
                StatusBadge(
                    text = stringResource(
                        if (bill.isPaid) R.string.payment_paid else R.string.payment_unpaid
                    ),
                    tone = if (bill.isPaid) StatusTone.SUCCESS else StatusTone.WARNING
                )
            }
        }
    }
}

@Composable
private fun QuickActions(
    onViewBillClick: () -> Unit,
    onReportIssueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSizes.statCardGap)
    ) {
        QuickActionCard(
            title = stringResource(R.string.tenant_home_view_bill),
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            onClick = onViewBillClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionCard(
            title = stringResource(R.string.tenant_report_issue_title),
            icon = Icons.Filled.Build,
            onClick = onReportIssueClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .clickable(onClick = onClick)
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Box(
            modifier = Modifier
                .size(AppSizes.iconBox)
                .background(ThumbnailBackground, RoundedCornerShape(AppSizes.iconBoxRadius)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(AppSizes.icon)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
    }
}

@Composable
private fun UsageCards(bill: TenantBillUi?, modifier: Modifier = Modifier) {
    val electricityKwh = bill?.electricityKwh
    val waterM3 = bill?.waterM3
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSizes.statCardGap)
    ) {
        MetricCard(
            label = stringResource(R.string.tenant_home_electricity_this_month),
            value = if (electricityKwh != null) {
                stringResource(R.string.tenant_home_kwh_value, electricityKwh)
            } else {
                stringResource(R.string.tenant_home_not_recorded)
            },
            sub = if (electricityKwh != null) {
                formatVnd(bill.electricityCost)
            } else {
                stringResource(R.string.not_available)
            },
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            label = stringResource(R.string.tenant_home_water_this_month),
            value = if (waterM3 != null) {
                stringResource(R.string.tenant_home_m3_value, waterM3)
            } else {
                stringResource(R.string.tenant_home_not_recorded)
            },
            sub = if (waterM3 != null) {
                formatVnd(bill.waterCost)
            } else {
                stringResource(R.string.not_available)
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MaintenanceSummary(
    requests: List<TenantMaintenanceRowUi>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Text(
            text = stringResource(R.string.tenant_home_maintenance_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (requests.isEmpty()) {
            Text(
                text = stringResource(R.string.tenant_home_no_maintenance),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            requests.forEachIndexed { index, request ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = request.itemName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadge(
                        text = stringResource(request.status.labelRes),
                        tone = request.status.tone
                    )
                }
                if (index != requests.lastIndex) {
                    HorizontalDivider(
                        thickness = AppSizes.dividerThickness,
                        color = BorderLight
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun TenantHomePreview() {
    RentalAppTheme {
        TenantHomeContent(
            uiState = TenantHomeUiState.Content(
                roomNumber = "P.203",
                floor = 2,
                tenantName = "Nguyen Van An",
                securityDeposit = 3_000_000,
                bill = TenantBillUi(
                    billingMonth = "12/2026",
                    amountDue = 3_574_500,
                    isPaid = false,
                    electricityKwh = 67,
                    electricityCost = 234_500,
                    waterM3 = 5,
                    waterCost = 90_000
                ),
                electricityHistory = listOf(
                    ElectricityBar(label = "Aug", kwh = 58),
                    ElectricityBar(label = "Sep", kwh = 71),
                    ElectricityBar(label = "Oct", kwh = 64),
                    ElectricityBar(label = "Nov", kwh = 80),
                    ElectricityBar(label = "Dec", kwh = 67)
                ),
                maintenanceRequests = listOf(
                    TenantMaintenanceRowUi("1", "Room key", MaintenanceStatus.PENDING),
                    TenantMaintenanceRowUi("2", "Ceiling fan", MaintenanceStatus.PENDING)
                )
            ),
            onViewBillClick = {},
            onReportIssueClick = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
