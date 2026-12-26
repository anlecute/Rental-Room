package com.example.rentalapp.ui.tenant.maintenance

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.MaintenanceStatus
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.TenantBottomBar
import com.example.rentalapp.ui.components.TenantTab
import com.example.rentalapp.ui.maintenance.MaintenanceCost
import com.example.rentalapp.ui.maintenance.MaintenanceRequestList
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme

/** The maintenance requests of the Tenant's own room. */
@Composable
fun TenantMaintenanceListScreen(
    onReportIssueClick: () -> Unit,
    onTabSelected: (TenantTab) -> Unit,
    modifier: Modifier = Modifier,
    onLandlordViewClick: (() -> Unit)? = null,
    viewModel: TenantMaintenanceListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TenantMaintenanceListContent(
        uiState = uiState,
        onReportIssueClick = onReportIssueClick,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        onLandlordViewClick = onLandlordViewClick,
        modifier = modifier
    )
}

@Composable
internal fun TenantMaintenanceListContent(
    uiState: TenantMaintenanceListUiState,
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
                title = stringResource(R.string.tenant_maintenance_list_title),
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
        bottomBar = { TenantBottomBar(TenantTab.MAINTENANCE, onTabSelected) },
        floatingActionButton = {
            // A report needs a room, so a Tenant without one can't start it.
            if (uiState != TenantMaintenanceListUiState.NoLinkedRoom) {
                ExtendedFloatingActionButton(
                    onClick = onReportIssueClick,
                    shape = CircleShape,
                    containerColor = Primary,
                    contentColor = CardBackground
                ) {
                    Text(
                        text = stringResource(R.string.tenant_report_issue_title),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            TenantMaintenanceListUiState.Loading -> LoadingIndicator(contentModifier)

            TenantMaintenanceListUiState.NoLinkedRoom -> EmptyState(
                message = stringResource(R.string.tenant_maintenance_no_room),
                modifier = contentModifier
            )

            TenantMaintenanceListUiState.Empty -> EmptyState(
                message = stringResource(R.string.maintenance_list_empty),
                modifier = contentModifier
            )

            TenantMaintenanceListUiState.Error -> ErrorState(
                message = stringResource(R.string.maintenance_list_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is TenantMaintenanceListUiState.Content -> MaintenanceRequestList(
                requests = uiState.requests,
                totalCost = uiState.totalCost,
                modifier = contentModifier
            )
        }
    }
}

@Preview
@Composable
private fun TenantMaintenanceListPreview() {
    RentalAppTheme {
        TenantMaintenanceListContent(
            uiState = TenantMaintenanceListUiState.Content(
                requests = listOf(
                    MaintenanceRequestRowUi(
                        id = "1",
                        itemName = "Room key",
                        description = "Lost 1 key, needs a replacement",
                        status = MaintenanceStatus.PENDING,
                        cost = MaintenanceCost(amount = 60_000, isEstimate = true)
                    ),
                    MaintenanceRequestRowUi(
                        id = "2",
                        itemName = "Ceiling fan",
                        description = "Spins slowly and makes a loud noise",
                        status = MaintenanceStatus.COMPLETED,
                        cost = null
                    )
                ),
                totalCost = MaintenanceTotalCost(
                    amount = 60_000,
                    includesEstimates = true,
                    unspecifiedCount = 1
                )
            ),
            onReportIssueClick = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
