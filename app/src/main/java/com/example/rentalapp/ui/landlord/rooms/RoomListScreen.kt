package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalapp.R
import com.example.rentalapp.ui.components.AppDropdown
import com.example.rentalapp.ui.components.AppTextField
import com.example.rentalapp.ui.components.AppTopBar
import com.example.rentalapp.ui.components.LandlordBottomBar
import com.example.rentalapp.ui.components.LandlordTab
import com.example.rentalapp.ui.theme.AppBackground
import com.example.rentalapp.ui.theme.AppSizes
import com.example.rentalapp.ui.theme.AppSpacing
import com.example.rentalapp.ui.theme.CardBackground
import com.example.rentalapp.ui.theme.Primary
import com.example.rentalapp.ui.theme.TextSecondary
import com.example.rentalapp.ui.theme.ThumbnailBackground

@Composable
fun RoomListScreen(
    modifier: Modifier = Modifier,
    rooms: List<RoomUiModel> = emptyList(),
    onAddRoom: () -> Unit = {},
    onRoomClick: (RoomUiModel) -> Unit = {},
    onRentalClick: (RoomUiModel) -> Unit = onRoomClick,
    onTabSelected: (LandlordTab) -> Unit = {},
    viewModel: RoomListViewModel = hiltViewModel()
) {
    val listState by viewModel.uiState.collectAsStateWithLifecycle()
    val filter = when (listState.filter) {
        RoomListFilter.ALL -> RoomFilter.ALL
        RoomListFilter.OCCUPIED -> RoomFilter.OCCUPIED
        RoomListFilter.VACANT -> RoomFilter.VACANT
    }
    val query = listState.query
    val visible = rooms.filter {
        val search = query.trim()
        filter.matches(it) &&
            (
                it.number.contains(search, ignoreCase = true) ||
                    it.tenant?.contains(search, ignoreCase = true) == true
                )
    }
    val filterLabels = RoomFilter.entries.associateWith { option ->
        stringResource(
            R.string.room_filter_count,
            stringResource(option.labelRes),
            rooms.count(option::matches)
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(title = stringResource(R.string.room_list_title), actions = {
                Text(
                    pluralStringResource(R.plurals.room_count, rooms.size, rooms.size),
                    modifier = Modifier.padding(end = AppSpacing.screen)
                )
            })
        },
        bottomBar = { LandlordBottomBar(LandlordTab.ROOMS, onTabSelected) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRoom,
                containerColor = Primary,
                contentColor = CardBackground
            ) {
                Text(stringResource(R.string.add_room_title))
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(
                padding
            ).padding(horizontal = AppSpacing.screen).imePadding(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)
        ) {
            Spacer(Modifier.height(0.dp))
            AppTextField(
                value = query,
                onValueChange = {
                    viewModel.setQuery(it)
                },
                label = stringResource(
                    R.string.search
                ),
                placeholder = stringResource(R.string.room_search_placeholder)
            )
            AppDropdown(
                label = stringResource(R.string.status),
                options = RoomFilter.entries,
                selectedOption = filter,
                onOptionSelected = { selected ->
                    viewModel.setFilter(
                        when (selected) {
                            RoomFilter.ALL -> RoomListFilter.ALL
                            RoomFilter.OCCUPIED -> RoomListFilter.OCCUPIED
                            RoomFilter.VACANT -> RoomListFilter.VACANT
                        }
                    )
                },
                optionLabel = { filterLabels.getValue(it) }
            )
            if (visible.isEmpty()) {
                Text(
                    if (query.isNotBlank()) {
                        stringResource(
                            R.string.room_list_no_match
                        )
                    } else {
                        stringResource(R.string.room_list_empty)
                    },
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = AppSpacing.screen)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = AppSpacing.fabClearance)
                ) {
                    items(visible, key = { it.id }) { room ->
                        Row(
                            Modifier.fillMaxWidth().padding(
                                bottom = AppSpacing.hairline
                            ).background(
                                CardBackground,
                                RoundedCornerShape(AppSizes.inputRadius)
                            ).clickable {
                                onRoomClick(room)
                            }.padding(AppSpacing.screen),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(
                                    AppSizes.thumbnail
                                ).background(
                                    ThumbnailBackground,
                                    RoundedCornerShape(AppSizes.thumbnailRadius)
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MeetingRoom,
                                    contentDescription = null,
                                    tint = Primary
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = AppSpacing.compact)) {
                                Text(room.number, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    room.tenant ?: stringResource(R.string.room_status_vacant),
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            RentalAction(room, onRentalClick)
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = stringResource(R.string.room_view),
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RentalAction(room: RoomUiModel, onRentalClick: (RoomUiModel) -> Unit) {
    val label = if (room.occupied) R.string.check_out else R.string.check_in
    TextButton(onClick = { onRentalClick(room) }) { Text(stringResource(label)) }
}
