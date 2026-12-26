package com.example.rentalapp.ui.landlord.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.ElectricityBar
import com.example.rentalapp.ui.components.ElectricityChartCard
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.MetricCard
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.BorderLight
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.RentalAppTheme
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Overview of rooms, bills, tasks and electricity use, for the Landlord. */
@Composable
fun LandlordDashboardScreen(
    onBillClick: (roomId: String) -> Unit,
    onUtilityRoomClick: (roomId: String) -> Unit,
    onItemClick: (roomId: String, itemId: String) -> Unit,
    onTenantViewClick: (() -> Unit)?,
    onSettingsClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LandlordDashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LandlordDashboardContent(
        uiState = uiState,
        onBillClick = onBillClick,
        onUtilityRoomClick = onUtilityRoomClick,
        onItemClick = onItemClick,
        onTenantViewClick = onTenantViewClick,
        onSettingsClick = onSettingsClick,
        onRetryClick = viewModel::retry,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Composable
internal fun LandlordDashboardContent(
    uiState: LandlordDashboardUiState,
    onBillClick: (roomId: String) -> Unit,
    onUtilityRoomClick: (roomId: String) -> Unit,
    onItemClick: (roomId: String, itemId: String) -> Unit,
    onTenantViewClick: (() -> Unit)?,
    onSettingsClick: () -> Unit,
    onRetryClick: () -> Unit,
    onTabSelected: (LandlordTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val content = uiState as? LandlordDashboardUiState.Content
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.landlord_dashboard_title),
                actions = {
                    content?.billingMonth?.takeIf { it.isNotBlank() }?.let { month ->
                        Text(
                            text = month,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(end = AppSpacing.medium)
                        )
                    }
                    if (onTenantViewClick != null) {
                        IconButton(onClick = onTenantViewClick) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = stringResource(R.string.dashboard_tenant_view)
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title)
                        )
                    }
                }
            )
        },
        bottomBar = { LandlordBottomBar(LandlordTab.DASHBOARD, onTabSelected) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            LandlordDashboardUiState.Loading -> LoadingIndicator(contentModifier)

            LandlordDashboardUiState.Error -> ErrorState(
                message = stringResource(R.string.dashboard_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is LandlordDashboardUiState.Content -> DashboardContent(
                content = uiState,
                onBillClick = onBillClick,
                onUtilityRoomClick = onUtilityRoomClick,
                onItemClick = onItemClick,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun DashboardContent(
    content: LandlordDashboardUiState.Content,
    onBillClick: (roomId: String) -> Unit,
    onUtilityRoomClick: (roomId: String) -> Unit,
    onItemClick: (roomId: String, itemId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
    ) {
        CollectedHeroCard(
            collected = content.collected,
            totalDue = content.totalDue,
            unpaidCount = content.unpaidRooms.size,
            totalRooms = content.totalRooms
        )
        StatCards(
            occupiedCount = content.occupiedCount,
            totalRooms = content.totalRooms,
            vacantRoomNumbers = content.vacantRoomNumbers
        )
        UnpaidRoomsCard(
            unpaidRooms = content.unpaidRooms,
            unpaidTotal = content.unpaidTotal,
            onBillClick = onBillClick
        )
        NeedsAttentionCard(
            missingUtilityRooms = content.missingUtilityRooms,
            damagedOrLostItems = content.damagedOrLostItems,
            onUtilityRoomClick = onUtilityRoomClick,
            onItemClick = onItemClick
        )
        ElectricityChartCard(
            title = stringResource(R.string.dashboard_electricity_title),
            bars = content.electricityHistory
        )
    }
}

@Composable
private fun CollectedHeroCard(
    collected: Long,
    totalDue: Long,
    unpaidCount: Int,
    totalRooms: Int,
    modifier: Modifier = Modifier
) {
    val progress = if (totalDue > 0) (collected.toFloat() / totalDue).coerceIn(0f, 1f) else 0f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Primary, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        Text(
            text = stringResource(R.string.dashboard_collected_label),
            style = MaterialTheme.typography.bodyMedium,
            color = CardBackground.copy(alpha = 0.9f)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = formatVnd(collected),
                style = MaterialTheme.typography.headlineSmall,
                color = CardBackground
            )
            Text(
                text = stringResource(R.string.dashboard_total_due_format, formatVnd(totalDue)),
                style = MaterialTheme.typography.bodyMedium,
                color = CardBackground.copy(alpha = 0.85f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSizes.progressHeight)
                .background(CardBackground.copy(alpha = 0.25f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(AppSizes.progressHeight)
                    .background(CardBackground, CircleShape)
            )
        }
        Text(
            text = pluralStringResource(
                R.plurals.dashboard_unpaid_rooms_count,
                unpaidCount,
                unpaidCount,
                totalRooms
            ),
            style = MaterialTheme.typography.bodySmall,
            color = CardBackground.copy(alpha = 0.92f)
        )
    }
}

@Composable
private fun StatCards(
    occupiedCount: Int,
    totalRooms: Int,
    vacantRoomNumbers: List<String>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSizes.statCardGap)
    ) {
        MetricCard(
            label = stringResource(R.string.dashboard_occupied),
            value = stringResource(
                R.string.dashboard_occupied_value,
                occupiedCount,
                totalRooms
            ),
            sub = stringResource(R.string.dashboard_rooms_unit),
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            label = stringResource(R.string.dashboard_vacant),
            value = vacantRoomNumbers.size.toString(),
            sub = if (vacantRoomNumbers.isEmpty()) {
                stringResource(R.string.dashboard_none)
            } else {
                vacantRoomNumbers.joinToString(", ")
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UnpaidRoomsCard(
    unpaidRooms: List<UnpaidRoomUi>,
    unpaidTotal: Long,
    onBillClick: (roomId: String) -> Unit,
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
            text = stringResource(R.string.dashboard_unpaid_rooms_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (unpaidRooms.isEmpty()) {
            Text(
                text = stringResource(R.string.dashboard_all_paid),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            unpaidRooms.forEachIndexed { index, room ->
                UnpaidRoomRow(room = room, onClick = { onBillClick(room.roomId) })
                if (index != unpaidRooms.lastIndex) {
                    HorizontalDivider(
                        thickness = AppSizes.dividerThickness,
                        color = BorderLight
                    )
                }
            }
            HorizontalDivider(
                thickness = AppSizes.dividerThickness,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dashboard_total),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = formatVnd(unpaidTotal),
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary
                )
            }
        }
    }
}

@Composable
private fun UnpaidRoomRow(room: UnpaidRoomUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = AppSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.dashboard_room_and_tenant,
                    room.roomNumber ?: stringResource(R.string.unknown_room),
                    room.tenantName ?: stringResource(R.string.room_status_vacant)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = room.billingMonth,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Text(
            text = formatVnd(room.amount),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
    }
}

@Preview
@Composable
private fun LandlordDashboardPreview() {
    RentalAppTheme {
        LandlordDashboardContent(
            uiState = LandlordDashboardUiState.Content(
                billingMonth = "12/2026",
                collected = 13_650_000,
                totalDue = 20_520_000,
                occupiedCount = 6,
                totalRooms = 8,
                vacantRoomNumbers = listOf("P.103", "P.302"),
                unpaidRooms = listOf(
                    UnpaidRoomUi(
                        roomId = "room-203",
                        roomNumber = "P.203",
                        tenantName = "Nguyen Van An",
                        billingMonth = "12/2026",
                        amount = 3_574_500
                    ),
                    UnpaidRoomUi(
                        roomId = "room-201",
                        roomNumber = "P.201",
                        tenantName = "Pham Thu Ha",
                        billingMonth = "12/2026",
                        amount = 3_295_500
                    )
                ),
                unpaidTotal = 6_870_000,
                missingUtilityRooms = listOf(
                    MissingUtilityRoomUi("room-101", "P.101", "Tran Thi Mai"),
                    MissingUtilityRoomUi("room-301", "P.301", "Dang Bao Ngoc")
                ),
                damagedOrLostItems = listOf(
                    DamagedItemUi(
                        "room-203",
                        "sample-room-key",
                        "P.203",
                        "Room key",
                        ItemCondition.LOST,
                        "Nguyen Van An"
                    ),
                    DamagedItemUi(
                        "room-203",
                        "sample-ceiling-fan",
                        "P.203",
                        "Ceiling fan",
                        ItemCondition.DAMAGED,
                        "Nguyen Van An"
                    )
                ),
                electricityHistory = listOf(
                    ElectricityBar(label = "Aug", kwh = 342),
                    ElectricityBar(label = "Sep", kwh = 389),
                    ElectricityBar(label = "Oct", kwh = 371),
                    ElectricityBar(label = "Nov", kwh = 415),
                    ElectricityBar(label = "Dec", kwh = 398)
                )
            ),
            onBillClick = {},
            onUtilityRoomClick = {},
            onItemClick = { _, _ -> },
            onTenantViewClick = {},
            onSettingsClick = {},
            onRetryClick = {},
            onTabSelected = {}
        )
    }
}
