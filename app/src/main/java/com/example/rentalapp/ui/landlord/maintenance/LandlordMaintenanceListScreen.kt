package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.maintenance.MaintenanceCost
import com.example.rentalapp.ui.maintenance.MaintenanceRequestList
import com.example.rentalapp.ui.maintenance.MaintenanceRequestRowUi
import com.example.rentalapp.ui.maintenance.MaintenanceTotalCost
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme

/** Every room's maintenance requests, for the Landlord. */
@Composable
fun LandlordMaintenanceListScreen(
    onRequestClick: (requestId: String) -> Unit,
    onReportIssueClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LandlordMaintenanceListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LandlordMaintenanceListContent(
        uiState = uiState,
        onRequestClick = onRequestClick,
        onReportIssueClick = onReportIssueClick,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Composable
internal fun LandlordMaintenanceListContent(
    uiState: LandlordMaintenanceListUiState,
    onRequestClick: (requestId: String) -> Unit,
    onReportIssueClick: () -> Unit,
    onRetryClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = { AppTopBar(title = stringResource(R.string.landlord_maintenance_list_title)) },
        bottomBar = { LandlordBottomBar(LandlordTab.MAINTENANCE, onTabSelected) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onReportIssueClick,
                shape = CircleShape,
                containerColor = Primary,
                contentColor = CardBackground
            ) {
                Text(
                    text = stringResource(R.string.landlord_report_issue_title),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            LandlordMaintenanceListUiState.Loading -> LoadingIndicator(contentModifier)

            LandlordMaintenanceListUiState.Empty -> EmptyState(
                message = stringResource(R.string.maintenance_list_empty),
                modifier = contentModifier
            )

            LandlordMaintenanceListUiState.Error -> ErrorState(
                message = stringResource(R.string.maintenance_list_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is LandlordMaintenanceListUiState.Content -> MaintenanceRequestList(
                requests = uiState.requests,
                totalCost = uiState.totalCost,
                showRoomNumber = true,
                onRequestClick = onRequestClick,
                modifier = contentModifier
            )
        }
    }
}

@Preview
@Composable
private fun LandlordMaintenanceListPreview() {
    RentalAppTheme {
        LandlordMaintenanceListContent(
            uiState = LandlordMaintenanceListUiState.Content(
                requests = listOf(
                    MaintenanceRequestRowUi(
                        id = "1",
                        itemName = "Room key",
                        roomNumber = "P.203",
                        description = "Lost 1 key, needs a replacement",
                        status = MaintenanceStatus.PENDING,
                        cost = MaintenanceCost(amount = 60_000, isEstimate = true)
                    ),
                    MaintenanceRequestRowUi(
                        id = "2",
                        itemName = "Rice cooker",
                        roomNumber = "P.201",
                        description = "Doesn't turn on",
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
            onRequestClick = {},
            onReportIssueClick = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
