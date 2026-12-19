package com.example.rentalapp.ui.maintenance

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.StatusBadge
import com.example.rentalapp.ui.components.formatVnd
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.components.tone
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.BorderLight
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.ThumbnailBackground

/** From this font scale on, content that normally sits side by side is stacked. */
internal const val LARGE_FONT_SCALE = 1.3f

/**
 * The requests as one card, followed by the card with their total cost.
 *
 * @param showRoomNumber whether each row starts its description with the room number.
 * @param onRequestClick called with the id of a tapped request, or `null` when rows can't be opened.
 */
@Composable
fun MaintenanceRequestList(
    requests: List<MaintenanceRequestRowUi>,
    totalCost: MaintenanceTotalCost?,
    modifier: Modifier = Modifier,
    showRoomNumber: Boolean = false,
    onRequestClick: ((requestId: String) -> Unit)? = null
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
        itemsIndexed(requests, key = { _, request -> request.id }) { index, request ->
            val isLast = index == requests.lastIndex
            RequestRow(
                request = request,
                showRoomNumber = showRoomNumber,
                onClick = onRequestClick?.let { { it(request.id) } },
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
                totalCost = totalCost,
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
    showRoomNumber: Boolean,
    onClick: (() -> Unit)?,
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
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    // Read as one item, as a clickable row is.
                    Modifier.semantics(mergeDescendants = true) {}
                }
            )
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
                text = if (showRoomNumber) {
                    stringResource(
                        R.string.maintenance_room_and_description,
                        request.roomNumber ?: stringResource(R.string.maintenance_unknown_room),
                        request.description
                    )
                } else {
                    request.description
                },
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
