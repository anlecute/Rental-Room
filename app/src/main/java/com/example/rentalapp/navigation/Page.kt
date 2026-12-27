package com.example.rentalapp.navigation

internal enum class Page(vararg val keys: String) {
    ROOMS,
    ADD,
    DETAILS("roomId"),
    EDIT("roomId"),
    CHECK_IN("roomId"),
    CHECK_OUT("roomId"),
    ACCOUNT("roomId", "rentalId"),
    HISTORY("roomId"),
    INVENTORY("roomId"),
    INVENTORY_FORM("roomId", "itemId"),
    UTILITIES,
    UTILITY_RATES,
    UTILITY_HISTORY("roomId"),
    READING("roomId"),
    BILLS,
    ROOM_BILLS("roomId"),
    BILL_DETAILS("billId"),
    MAINTENANCE,
    ROOM_REPAIRS("roomId"),
    UPDATE("requestId"),
    REPORT,
    TENANT_HOME("roomId", "rentalId"),
    TENANT_BILLS("roomId", "rentalId"),
    TENANT_MAINTENANCE("roomId", "rentalId"),
    TENANT_REPORT("roomId", "rentalId"),
    PAYMENT,
    SETTINGS,
    EDIT_READING("roomId", "rentalId", "period"),
    DASHBOARD;

    val isTenant: Boolean get() = name.startsWith("TENANT_")
    val route: String get() = path { "{$it}" }

    fun path(value: (String) -> String = { "" }): String {
        if (keys.isEmpty()) return name.lowercase()
        return name.lowercase() + keys.joinToString("&", prefix = "?") { "$it=${value(it)}" }
    }
}
