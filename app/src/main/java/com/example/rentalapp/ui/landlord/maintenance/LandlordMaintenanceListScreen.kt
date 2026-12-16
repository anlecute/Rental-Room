package com.example.rentalapp.ui.landlord.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.rentalapp.ui.components.StatusBadge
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

/** From this font scale on, content that normally sits side by side is stacked. */
internal const val LARGE_FONT_SCALE = 1.3f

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

            is LandlordMaintenanceListUiState.Content -> RequestList(
                content = uiState,
                onRequestClick = onRequestClick,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun RequestList(
    content: LandlordMaintenanceListUiState.Content,
    onRequestClick: (requestId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.screen,
            top = AppSpacing.screen,
            end = AppSpacing.screen,
            bottom = AppSpacing.fabClearance
        )
    ) {
        itemsIndexed(content.requests, key = { _, request -> request.id }) { index, request ->
            val isLast = index == content.requests.lastIndex
            RequestRow(
                request = request,
                onClick = { onRequestClick(request.id) },
                shape = cardSliceShape(isFirst = index == 0, isLast = isLast)
            )
            if (!isLast) {
                HorizontalDivider(
                    thickness = AppSizes.dividerThickness,
                    color = BorderLight,
                    modifier = Modifier
                        .background(CardBackground)
                        .padding(horizontal = AppSpacing.screen)
                )
            }
        }
        item(key = "total_cost") {
            TotalCostCard(
                totalCost = content.totalCost,
                modifier = Modifier.padding(top = AppSpacing.cardGap)
            )
        }
    }
}

/** The rows are separate lazy items that look like one card, so only its outer corners are round. */
private fun cardSliceShape(isFirst: Boolean, isLast: Boolean): Shape {
    val square = RoundedCornerShape(0)
    val round = RoundedCornerShape(AppSizes.cardRadius)
    val top = if (isFirst) round else square
    val bottom = if (isLast) round else square
    return RoundedCornerShape(
        topStart = top.topStart,
        topEnd = top.topEnd,
        bottomEnd = bottom.bottomEnd,
        bottomStart = bottom.bottomStart
    )
}

@Composable
private fun RequestRow(
    request: MaintenanceRequestRowUi,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    // Beside the name, a large amount in large text would leave no room for the name.
    val isLargeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = AppSpacing.screen, vertical = AppSpacing.compact),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RequestThumbnail()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Text(
                text = request.itemName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.maintenance_room_and_description,
                    request.roomNumber ?: stringResource(R.string.maintenance_unknown_room),
                    request.description
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isLargeText) CostAndStatus(request)
        }
        if (!isLargeText) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                CostAndStatus(request)
            }
        }
    }
}

@Composable
private fun CostAndStatus(request: MaintenanceRequestRowUi) {
    CostText(request.cost)
    StatusBadge(text = stringResource(request.status.labelRes), tone = request.status.tone)
}

@Composable
private fun RequestThumbnail(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(AppSizes.thumbnail)
            .background(ThumbnailBackground, RoundedCornerShape(AppSizes.thumbnailRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = Icons.Filled.Handyman, contentDescription = null, tint = Primary)
    }
}

@Composable
private fun CostText(cost: MaintenanceCost?, modifier: Modifier = Modifier) {
    if (cost == null) {
        Text(
            text = stringResource(R.string.not_specified),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = modifier
        )
        return
    }
    val amount = formatVnd(cost.amount)
    Text(
        text = if (cost.isEstimate) {
            stringResource(R.string.maintenance_estimated_cost, amount)
        } else {
            amount
        },
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
        modifier = modifier
    )
}

@Composable
private fun TotalCostCard(totalCost: MaintenanceTotalCost?, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            Text(
                text = stringResource(R.string.maintenance_total_cost),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            totalCost?.let { TotalCostScope(it) }
        }
        Text(
            text = totalCost?.let {
                formatVnd(it.amount)
            } ?: stringResource(R.string.not_specified),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
    }
}

/** Says what the total covers: estimates count, and requests without a cost don't. */
@Composable
private fun TotalCostScope(totalCost: MaintenanceTotalCost, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (totalCost.includesEstimates) {
            Text(
                text = stringResource(R.string.maintenance_total_includes_estimates),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        if (totalCost.unspecifiedCount > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.maintenance_total_unspecified,
                    totalCost.unspecifiedCount,
                    totalCost.unspecifiedCount
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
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
