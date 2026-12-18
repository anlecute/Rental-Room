package com.example.rentalapp.data.model

/**
 * An item in a room that a problem can be reported for.
 *
 * @throws IllegalArgumentException if the id or name is blank.
 */
data class RoomItem(val id: String, val name: String) {
    init {
        require(id.isNotBlank()) { "id is blank" }
        require(name.isNotBlank()) { "name is blank" }
    }
}
