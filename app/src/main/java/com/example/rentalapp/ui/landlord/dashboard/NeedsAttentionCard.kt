package com.example.rentalapp.ui.landlord.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.StatusTone
import com.example.rentalapp.ui.components.labelRes
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.SubCardBackground
import com.example.rentalapp.ui.theme.TextPrimary
import com.example.rentalapp.ui.theme.TextSecondary

/** Rooms that need utility readings, and damaged or lost items. */
@Composable
internal fun NeedsAttentionCard(
    missingUtilityRooms: List<MissingUtilityRoomUi>,
    damagedOrLostItems: List<DamagedItemUi>,
    onUtilityRoomClick: (roomId: String) -> Unit,
    onItemClick: (roomId: String, itemId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var utilitiesExpanded by rememberSaveable { mutableStateOf(true) }
    var itemsExpanded by rememberSaveable { mutableStateOf(true) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBackground, RoundedCornerShape(AppSizes.cardRadius))
            .padding(AppSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        Text(
            text = stringResource(R.string.dashboard_needs_attention_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        AttentionHeader(
            title = stringResource(R.string.dashboard_missing_utilities_title),
            count = missingUtilityRooms.size,
            tone = StatusTone.WARNING,
            expanded = utilitiesExpanded,
            onToggle = { utilitiesExpanded = !utilitiesExpanded }
        )
        if (utilitiesExpanded) {
            InnerBox {
                if (missingUtilityRooms.isEmpty()) {
                    NoneText()
                } else {
                    missingUtilityRooms.forEach { room ->
                        MissingUtilityRow(
                            room = room,
                            onClick = { onUtilityRoomClick(room.roomId) }
                        )
                    }
                }
            }
        }
        AttentionHeader(
            title = stringResource(R.string.dashboard_damaged_items_title),
            count = damagedOrLostItems.size,
            tone = StatusTone.ERROR,
            expanded = itemsExpanded,
            onToggle = { itemsExpanded = !itemsExpanded }
        )
        if (itemsExpanded) {
            InnerBox {
                if (damagedOrLostItems.isEmpty()) {
                    NoneText()
                } else {
                    damagedOrLostItems.forEach { item ->
                        DamagedItemRow(
                            item = item,
                            onClick = { onItemClick(item.roomId, item.itemId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttentionHeader(
    title: String,
    count: Int,
    tone: StatusTone,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = AppSpacing.small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountBadge(count = count, tone = tone)
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.dashboard_collapse else R.string.dashboard_expand
                ),
                tint = TextSecondary,
                modifier = Modifier.size(AppSizes.chevron)
            )
        }
    }
}

@Composable
private fun CountBadge(count: Int, tone: StatusTone, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .widthIn(min = AppSizes.countBadgeMinWidth)
            .background(tone.background, CircleShape)
            .padding(horizontal = AppSpacing.medium, vertical = AppSpacing.small),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = tone.content
        )
    }
}

@Composable
private fun InnerBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SubCardBackground, RoundedCornerShape(AppSizes.innerBoxRadius))
            .padding(AppSpacing.compact),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        content()
    }
}

@Composable
private fun NoneText() {
    Text(
        text = stringResource(R.string.dashboard_none),
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
}

@Composable
private fun MissingUtilityRow(room: MissingUtilityRoomUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = room.roomNumber ?: stringResource(R.string.unknown_room),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Text(
            text = room.tenantName ?: stringResource(R.string.room_status_vacant),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun DamagedItemRow(item: DamagedItemUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.roomNumber ?: stringResource(R.string.unknown_room),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(
                    R.string.dashboard_item_condition_format,
                    item.itemName,
                    stringResource(item.itemCondition.labelRes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Text(
            text = item.tenantName ?: stringResource(R.string.room_status_vacant),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
