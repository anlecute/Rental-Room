package com.example.rentalapp.ui.landlord.rooms

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class RoomData(val rooms: List<RoomUiModel>, val history: List<RentalHistory>)

/** Temporary, device-local store. One atomic file keeps rooms and history in sync. */
class LocalRoomStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "rooms-v1.json"))

    fun load(): RoomData {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) {
            val initial = RoomData(sampleRooms(), emptyList())
            save(initial)
            return initial
        }
        val root = JSONObject(file.readFully().toString(Charsets.UTF_8))
        require(root.getInt("version") == 1) { "Unsupported room data version" }
        val roomArray = root.getJSONArray("rooms")
        val historyArray = root.getJSONArray("history")
        return RoomData(
            (0 until roomArray.length()).map { readRoom(roomArray.getJSONObject(it)) },
            (0 until historyArray.length()).map { readHistory(historyArray.getJSONObject(it)) }
        )
    }

    fun save(data: RoomData) {
        val root = JSONObject().put("version", 1)
        val rooms = JSONArray()
        data.rooms.forEach { rooms.put(roomJson(it)) }
        val history = JSONArray()
        data.history.forEach { history.put(historyJson(it)) }
        root.put("rooms", rooms).put("history", history)
        val output = file.startWrite()
        try {
            output.write(root.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(output)
        } catch (error: IOException) {
            file.failWrite(output)
            throw error
        }
    }

    private fun roomJson(r: RoomUiModel) = JSONObject()
        .put("id", r.id).put("number", r.number).put("floor", r.floor).put("rent", r.monthlyRent)
        .put("area", r.area ?: JSONObject.NULL).put("description", r.description)
        .put("tenant", r.tenant ?: JSONObject.NULL).put(
            "checkInDate",
            toIso(r.checkInDate) ?: JSONObject.NULL
        )
        .put("deposit", r.deposit ?: JSONObject.NULL).put(
            "paymentStatus",
            r.paymentStatus ?: JSONObject.NULL
        )
        .put("phone", r.phone ?: JSONObject.NULL).put("nationalId", r.nationalId ?: JSONObject.NULL)
        .put("electricity", r.electricityReading ?: JSONObject.NULL).put(
            "water",
            r.waterReading ?: JSONObject.NULL
        )

    private fun readRoom(o: JSONObject) = RoomUiModel(
        number = o.getString("number"), floor = o.getInt("floor"), monthlyRent = o.getLong("rent"),
        area = if (o.isNull(
                "area"
            )
        ) {
            null
        } else {
            o.getDouble("area")
        },
        description = o.getString("description"),
        tenant = o.optionalString("tenant"), checkInDate = fromIso(o.optionalString("checkInDate")),
        deposit = o.optionalLong("deposit"), paymentStatus = o.optionalString("paymentStatus"),
        phone = o.optionalString("phone"), nationalId = o.optionalString("nationalId"),
        electricityReading = o.optionalLong("electricity"), waterReading = o.optionalLong("water"),
        id = o.getString("id")
    )

    private fun historyJson(h: RentalHistory) =
        JSONObject().put("roomId", h.roomId).put("tenant", h.tenant)
            .put(
                "checkInDate",
                toIso(h.checkInDate) ?: JSONObject.NULL
            ).put("checkOutDate", toIso(h.checkOutDate))
            .put("deposit", h.deposit ?: JSONObject.NULL)

    private fun readHistory(o: JSONObject) = RentalHistory(
        o.getString("roomId"),
        o.getString("tenant"),
        fromIso(o.optionalString("checkInDate")),
        requireNotNull(fromIso(o.getString("checkOutDate"))),
        o.optionalLong("deposit")
    )

    private fun JSONObject.optionalString(key: String): String? =
        if (isNull(key)) null else getString(key)
    private fun JSONObject.optionalLong(key: String): Long? =
        if (isNull(key)) null else getLong(key)

    private fun convertDate(value: String?, from: String, to: String): String? {
        if (value == null) return null
        val parser = SimpleDateFormat(from, Locale.US).apply { isLenient = false }
        return SimpleDateFormat(to, Locale.US).format(requireNotNull(parser.parse(value)))
    }
    private fun toIso(value: String?) = convertDate(value, "dd/MM/yyyy", "yyyy-MM-dd")
    private fun fromIso(value: String?) = convertDate(value, "yyyy-MM-dd", "dd/MM/yyyy")
}

private const val SAMPLE_RENT = 3_000_000L
private const val SAMPLE_DEPOSIT = 3_000_000L

internal fun sampleRooms(): List<RoomUiModel> {
    val checkInDate = LocalDate.now().minusMonths(1).withDayOfMonth(1)
        .format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))
    return listOf(
    RoomUiModel(
        "P.101",
        floor = 1,
        area = 26.0,
        description = "Furnished room with private bathroom",
        monthlyRent = SAMPLE_RENT,
        tenant = "Tran Thi Mai",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000101",
        nationalId = "07900000101",
        id = "room-101"
    ),
    RoomUiModel(
        "P.102",
        floor = 1,
        area = 28.0,
        description = "Furnished room with balcony",
        monthlyRent = SAMPLE_RENT,
        tenant = "Le Minh Tuan",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000102",
        nationalId = "07900000102",
        id = "room-102"
    ),
    RoomUiModel(
        "P.103", floor = 1, monthlyRent = SAMPLE_RENT, area = 24.0,
        description = "Furnished room with private bathroom", id = "room-103"
    ),
    RoomUiModel(
        "P.201",
        floor = 2,
        area = 25.0,
        description = "Furnished room with private bathroom",
        monthlyRent = SAMPLE_RENT,
        tenant = "Pham Thu Ha",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000201",
        nationalId = "07900000201",
        id = "room-201"
    ),
    RoomUiModel(
        "P.202",
        floor = 2,
        area = 27.0,
        description = "Furnished room with balcony",
        monthlyRent = SAMPLE_RENT,
        tenant = "Hoang Thi Lan",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000202",
        nationalId = "07900000202",
        id = "room-202"
    ),
    RoomUiModel(
        "P.203",
        floor = 2,
        area = 29.0,
        description = "Furnished corner room",
        monthlyRent = SAMPLE_RENT,
        tenant = "Nguyen Van An",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000203",
        nationalId = "07900000203",
        id = "room-203"
    ),
    RoomUiModel(
        "P.301",
        floor = 3,
        area = 26.0,
        description = "Furnished room with private bathroom",
        monthlyRent = SAMPLE_RENT,
        tenant = "Dang Bao Ngoc",
        checkInDate = checkInDate,
        deposit = SAMPLE_DEPOSIT,
        phone = "0900000301",
        nationalId = "07900000301",
        id = "room-301"
    ),
    RoomUiModel(
        "P.302", floor = 3, monthlyRent = SAMPLE_RENT, area = 24.0,
        description = "Furnished room, currently vacant", id = "room-302"
    )
    )
}
