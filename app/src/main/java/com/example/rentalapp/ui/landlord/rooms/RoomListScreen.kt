package com.example.rentalapp.ui.landlord.rooms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rentalapp.ui.components.*
import com.example.rentalapp.ui.theme.*

@Composable
fun RoomListScreen(
    rooms: List<RoomUiModel> = emptyList(),
    onAddRoom: () -> Unit = {},
    onRoomClick: (RoomUiModel) -> Unit = {},
    onTabSelected: (LandlordTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    val visible = rooms.filter {
        val matchesFilter =
            filter == "All" || (filter == "Occupied" && it.occupied) ||
                (filter == "Vacant" && !it.occupied)
        val search = query.trim()
        matchesFilter &&
            (
                it.number.contains(search, ignoreCase = true) ||
                    it.tenant?.contains(search, ignoreCase = true) == true
                )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppBackground,
        topBar = {
            AppTopBar(title = "Rooms", actions = {
                Text("${rooms.size} rooms", modifier = Modifier.padding(end = 16.dp))
            })
        },
        bottomBar = { LandlordBottomBar(LandlordTab.ROOMS, onTabSelected) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRoom,
                containerColor = Primary,
                contentColor = CardBackground
            ) {
                Text("Add Room")
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(0.dp))
            AppTextField(value = query, onValueChange = {
                query = it
            }, label = "Search", placeholder = "Room number or tenant name")
            AppDropdown(
                label = "Status",
                options = listOf(
                    "All",
                    "Occupied",
                    "Vacant"
                ),
                selectedOption = filter,
                onOptionSelected = {
                    filter =
                        it
                },
                optionLabel = { option ->
                    val count = when (option) {
                        "Occupied" -> rooms.count { it.occupied }
                        "Vacant" -> rooms.count { !it.occupied }
                        else -> rooms.size
                    }
                    "$option ($count)"
                }
            )
            if (visible.isEmpty()) {
                Text(
                    if (query.isNotBlank()) "No matching rooms." else "No rooms to display.",
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(visible, key = { it.id }) { room ->
                        Row(
                            Modifier.fillMaxWidth().padding(
                                bottom = 2.dp
                            ).background(CardBackground, RoundedCornerShape(12.dp)).clickable {
                                onRoomClick(room)
                            }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(
                                    46.dp
                                ).background(ThumbnailBackground, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MeetingRoom,
                                    contentDescription = null,
                                    tint = Primary
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(room.number, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    room.tenant ?: "Vacant",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "View room",
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
