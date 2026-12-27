package com.example.rentalapp

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.rentalapp.ui.landlord.rooms.LocalRoomStore
import com.example.rentalapp.ui.landlord.rooms.RentalHistory
import com.example.rentalapp.ui.landlord.rooms.RoomData
import com.example.rentalapp.ui.landlord.rooms.RoomUiModel
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomStoreInstrumentedTest {
    @Test
    fun roomsAndHistorySurviveReloadAndRename() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val testDir = File(base.cacheDir, "room-store-test-${UUID.randomUUID()}").apply { mkdirs() }
        val testContext = object : ContextWrapper(base) {
            override fun getNoBackupFilesDir(): File = testDir
        }
        try {
            val store = LocalRoomStore(testContext)
            val occupied =
                RoomUiModel(
                    "101",
                    1,
                    2500000,
                    tenant = "An",
                    checkInDate = "01/01/2026",
                    deposit = 1000000
                )
            store.save(RoomData(listOf(occupied), emptyList()))
            assertEquals(occupied, LocalRoomStore(testContext).load().rooms.single())

            val renamed = occupied.copy(
                number = "A101",
                tenant = null,
                checkInDate = null,
                deposit = null
            )
            val history = RentalHistory(occupied.id, "An", "01/01/2026", "31/01/2026", 1000000)
            store.save(RoomData(listOf(renamed), listOf(history)))
            val loaded = LocalRoomStore(testContext).load()
            assertFalse(loaded.rooms.single().occupied)
            assertEquals("A101", loaded.rooms.single().number)
            assertEquals(loaded.rooms.single().id, loaded.history.single().roomId)
            assertEquals(history, loaded.history.single())
        } finally {
            File(testDir, "rooms-v1.json").delete()
            File(testDir, "rooms-v1.json.new").delete()
            File(testDir, "rooms-v1.json.bak").delete()
            testDir.delete()
        }
    }
}
