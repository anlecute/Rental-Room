package com.example.rentalapp.ui.landlord.inventory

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Inventory2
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.data.model.ItemCondition
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.moduleRoomTitle
import com.example.rentalapp.ui.components.EmptyState
import com.example.rentalapp.ui.components.ErrorState
import com.example.rentalapp.ui.components.LoadingIndicator
import com.example.rentalapp.ui.components.StatusBadge
import com.example.rentalapp.ui.components.cardSliceShape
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

/** Inventory items of one room, for the Landlord. */
@Composable
fun InventoryListScreen(
    roomId: String,
    roomNumber: String,
    onBackClick: () -> Unit,
    onAddItemClick: () -> Unit,
    onItemClick: (itemId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InventoryListViewModel =
        hiltViewModel<InventoryListViewModel, InventoryListViewModel.Factory>(
            key = roomId
        ) { factory -> factory.create(roomId) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InventoryListContent(
        roomNumber = roomNumber,
        uiState = uiState,
        onBackClick = onBackClick,
        onAddItemClick = onAddItemClick,
        onItemClick = onItemClick,
        onRetryClick = viewModel::retry,
        modifier = modifier
    )
}

@Composable
internal fun InventoryListContent(
    roomNumber: String,
    uiState: InventoryListUiState,
    onBackClick: () -> Unit,
    onAddItemClick: () -> Unit,
    onItemClick: (itemId: String) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(
                title = moduleRoomTitle(
                    stringResource(R.string.inventory_list_title),
                    roomNumber
                ),
                onBackClick = onBackClick
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddItemClick,
                shape = CircleShape,
                containerColor = Primary,
                contentColor = CardBackground
            ) {
                Text(
                    text = stringResource(R.string.inventory_add_item),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (uiState) {
            InventoryListUiState.Loading -> LoadingIndicator(contentModifier)

            InventoryListUiState.Empty -> EmptyState(
                message = stringResource(R.string.inventory_list_empty),
                modifier = contentModifier
            )

            InventoryListUiState.Error -> ErrorState(
                message = stringResource(R.string.inventory_list_load_failed),
                onRetryClick = onRetryClick,
                modifier = contentModifier
            )

            is InventoryListUiState.Content -> ItemList(
                items = uiState.items,
                onItemClick = onItemClick,
                modifier = contentModifier
            )
        }
    }
}

@Composable
private fun ItemList(
    items: List<InventoryItemRowUi>,
    onItemClick: (itemId: String) -> Unit,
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
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            val isLast = index == items.lastIndex
            ItemRow(
                item = item,
                onClick = { onItemClick(item.id) },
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
    }
}

@Composable
private fun ItemRow(
    item: InventoryItemRowUi,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier
) {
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
        Box(
            modifier = Modifier
                .size(AppSizes.thumbnail)
                .background(ThumbnailBackground, RoundedCornerShape(AppSizes.thumbnailRadius)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Inventory2,
                contentDescription = null,
                tint = Primary
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Text(
                text = item.itemName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.inventory_item_quantity, item.quantity),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
        StatusBadge(
            text = stringResource(item.itemCondition.labelRes),
            tone = item.itemCondition.tone
        )
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(AppSizes.chevron)
        )
    }
}

@Preview
@Composable
private fun InventoryListPreview() {
    RentalAppTheme {
        InventoryListContent(
            roomNumber = "P.203",
            uiState = InventoryListUiState.Content(
                items = listOf(
                    InventoryItemRowUi("1", "Mini fridge", 1, ItemCondition.GOOD),
                    InventoryItemRowUi("2", "Ceiling fan", 1, ItemCondition.DAMAGED),
                    InventoryItemRowUi("3", "Room key", 2, ItemCondition.LOST)
                )
            ),
            onBackClick = {},
            onAddItemClick = {},
            onItemClick = {},
            onRetryClick = {}
        )
    }
}
