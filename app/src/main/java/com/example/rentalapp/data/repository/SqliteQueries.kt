package com.example.rentalapp.data.repository

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

internal fun SQLiteDatabase.runSql(sql: String, vararg values: Any?) = execSQL(sql, values)

internal fun <T> SQLiteDatabase.rows(
    sql: String,
    vararg args: String,
    read: (Cursor) -> T
): List<T> = rawQuery(sql, args).use { cursor ->
    buildList { while (cursor.moveToNext()) add(read(cursor)) }
}

internal fun Cursor.text(field: String): String? = getString(getColumnIndexOrThrow(field))
internal fun Cursor.str(field: String): String = requireNotNull(text(field))
internal fun Cursor.num(field: String): Long = getLong(getColumnIndexOrThrow(field))
internal fun Cursor.optional(field: String): Long? = text(field)?.toLong()
