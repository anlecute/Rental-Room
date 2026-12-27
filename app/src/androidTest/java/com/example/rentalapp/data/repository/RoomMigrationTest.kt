package com.example.rentalapp.data.repository

import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.rentalapp.data.local.database.DatabaseMigrations
import com.example.rentalapp.data.local.database.RentalRoomDatabase
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomMigrationTest {
    @Test
    fun migratesVersion4DatabaseToRoomWithoutLosingRecords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseFile = File(context.cacheDir, "room-migration-${UUID.randomUUID()}.db")
        val legacy = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        try {
            val schema = listOf("rental_schema.sql", "rental_v4.sql").joinToString(";") { asset ->
                context.assets.open(asset).bufferedReader().use { it.readText() }
            }
            schema.split(';').map(String::trim).filter(String::isNotEmpty).forEach(legacy::execSQL)
            legacy.execSQL(
                "INSERT INTO rooms(id,number,floor,rent,description) " +
                    "VALUES('room','101',1,1000,'')"
            )
            legacy.execSQL(
                "INSERT INTO rentals(id,room_id,tenant,start,deposit) " +
                    "VALUES('rental','room','Tenant','2026-12-01',500)"
            )
            legacy.execSQL(
                "INSERT INTO bills(id,rental_id,period,rent,utilities) " +
                    "VALUES('bill','rental','2026-12',1000,50)"
            )
            legacy.execSQL(
                "INSERT INTO repairs(id,room_id,rental_id,name,description,created,updated,status) " +
                    "VALUES('repair','room','rental','Desk','Broken','2026-12-01','2026-12-01','OPEN')"
            )
            legacy.execSQL(
                "INSERT INTO payment_settings(id,bank,account,holder) " +
                    "VALUES(1,'Example Bank','12345678','Test Owner')"
            )
            legacy.version = 4
        } finally {
            legacy.close()
        }

        val room =
            Room.databaseBuilder(
                context,
                RentalRoomDatabase::class.java,
                databaseFile.absolutePath
            )
                .addMigrations(*DatabaseMigrations.ALL)
                .allowMainThreadQueries()
                .build()
        try {
            val db = room.openHelper.writableDatabase
            assertEquals(9, db.version)
            db.query("SELECT tenant FROM rentals WHERE id='rental'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Tenant", cursor.getString(0))
            }
            db.query("SELECT paid_at FROM bills WHERE id='bill'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
            }
            db.query("SELECT rental_id FROM repairs WHERE id='repair'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("rental", cursor.getString(0))
            }
            db.query("SELECT holder FROM payment_settings WHERE id=1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Test Owner", cursor.getString(0))
            }
            db.query("PRAGMA foreign_key_check").use { cursor ->
                assertTrue(!cursor.moveToNext())
            }
        } finally {
            room.close()
            databaseFile.delete()
        }
    }

    @Test
    fun legacyRepositoryUpgradesVersion7WithoutDowngradingRoomDatabase() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(base.cacheDir, "legacy-v7-${UUID.randomUUID()}").apply { mkdirs() }
        val databaseFile = File(folder, "rental.db")
        val context = object : ContextWrapper(base) {
            override fun getNoBackupFilesDir(): File = folder
        }
        val legacy = SQLiteDatabase.openOrCreateDatabase(databaseFile, null)
        try {
            listOf("rental_schema.sql", "rental_v4.sql").forEach { asset ->
                val sql = base.assets.open(asset).bufferedReader().use { it.readText() }
                sql.split(';').map(String::trim).filter(String::isNotEmpty).forEach(legacy::execSQL)
            }
            legacy.execSQL(
                "INSERT INTO rooms(id,number,floor,rent,description) " +
                    "VALUES('room','101',1,1000,'')"
            )
            legacy.execSQL(
                "INSERT INTO rentals(id,room_id,tenant,start,deposit) " +
                    "VALUES('rental','room','Tenant','2026-12-01',500)"
            )
            legacy.execSQL(
                "INSERT INTO payment_settings(id,bank,account,holder) " +
                    "VALUES(1,'Example Bank','12345678','Test Owner')"
            )
            legacy.version = 7
        } finally {
            legacy.close()
        }

        val repository = RentalRepository(context)
        val room = Room.databaseBuilder(context, RentalRoomDatabase::class.java, databaseFile.path)
            .addMigrations(*DatabaseMigrations.ALL)
            .allowMainThreadQueries()
            .build()
        try {
            repository.load()
            assertEquals("Tenant", repository.snapshots.first().active("room")?.tenant)
            assertEquals(9, room.openHelper.writableDatabase.version)
        } finally {
            repository.close()
            room.close()
            folder.deleteRecursively()
        }
    }
}
