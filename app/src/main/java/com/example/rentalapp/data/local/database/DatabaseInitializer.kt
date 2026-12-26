package com.example.rentalapp.data.local.database

import androidx.sqlite.db.SupportSQLiteDatabase
import javax.inject.Inject

class DatabaseInitializer @Inject constructor(private val database: RentalRoomDatabase) {
    fun initialize() {
        val writable = database.openHelper.writableDatabase
        checkIntegrity(writable)
    }

    private fun checkIntegrity(database: SupportSQLiteDatabase) {
        database.query("PRAGMA foreign_key_check").use { cursor ->
            check(!cursor.moveToNext()) { "Rental database has a foreign key violation" }
        }
        database.query("PRAGMA integrity_check").use { cursor ->
            if (cursor.moveToFirst()) {
                check(cursor.getString(0) == "ok") { "Rental database failed integrity check" }
            }
        }
    }
}
