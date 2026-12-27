package com.example.rentalapp.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE inventory ADD COLUMN quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0)"
            )
            db.execSQL("ALTER TABLE inventory ADD COLUMN owner TEXT")
            db.execSQL("ALTER TABLE inventory ADD COLUMN notes TEXT")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE inventory ADD COLUMN active INTEGER NOT NULL DEFAULT 1 CHECK(active IN (0,1))"
            )
            db.execSQL(
                "CREATE TABLE bill_charges (" +
                    "id TEXT PRIMARY KEY NOT NULL, bill_id TEXT NOT NULL REFERENCES bills(id), " +
                    "kind TEXT NOT NULL, label TEXT NOT NULL, " +
                    "amount INTEGER NOT NULL CHECK(amount >= 0))"
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE payment_settings (" +
                    "id INTEGER PRIMARY KEY CHECK(id = 1), " +
                    "bank TEXT NOT NULL CHECK(length(trim(bank)) BETWEEN 2 AND 100), " +
                    "account TEXT NOT NULL CHECK(" +
                    "length(account) BETWEEN 4 AND 34 AND account NOT GLOB '*[^0-9]*'), " +
                    "holder TEXT NOT NULL CHECK(length(trim(holder)) BETWEEN 2 AND 100))"
            )
            db.execSQL(
                "CREATE TABLE meter_changes (" +
                    "rental_id TEXT NOT NULL, period TEXT NOT NULL, " +
                    "utility TEXT NOT NULL CHECK(utility IN ('ELECTRICITY','WATER')), " +
                    "position INTEGER NOT NULL, old_final INTEGER NOT NULL, " +
                    "new_initial INTEGER NOT NULL, " +
                    "PRIMARY KEY(rental_id,period,utility,position), " +
                    "FOREIGN KEY(rental_id,period) REFERENCES readings(rental_id,period) ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX repairs_by_rental ON repairs(rental_id,room_id)")
            db.execSQL("CREATE INDEX rentals_by_room ON rentals(room_id,finish)")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // v4 and Room v5 share the data schema. Room ownership begins here.
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS one_active_rental ON rentals(room_id) WHERE finish IS NULL"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rooms_number ON rooms(number)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_rentals_room_id_finish ON rentals(room_id,finish)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_rentals_room_id_id ON rentals(room_id,id)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_inventory_room_id_id ON inventory(room_id,id)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_bills_rental_id_period ON bills(rental_id,period)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_bill_charges_bill_id ON bill_charges(bill_id)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_repairs_rental_id_room_id ON repairs(rental_id,room_id)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_repairs_room_id ON repairs(room_id)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_repairs_room_id_rental_id ON repairs(room_id,rental_id)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_repairs_item_id_room_id ON repairs(item_id,room_id)"
            )
        }
    }

    /** Rebuilds repairs so the composite foreign key matches the Room entity declaration. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS repairs_migration")
            db.execSQL(
                "CREATE TABLE repairs_migration (" +
                    "id TEXT NOT NULL PRIMARY KEY, room_id TEXT NOT NULL, rental_id TEXT, " +
                    "item_id TEXT, name TEXT NOT NULL, condition TEXT, " +
                    "description TEXT NOT NULL, created TEXT NOT NULL, updated TEXT NOT NULL, " +
                    "status TEXT NOT NULL, estimated INTEGER, actual INTEGER, notes TEXT, " +
                    "FOREIGN KEY(room_id) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                    "FOREIGN KEY(room_id,rental_id) REFERENCES rentals(room_id,id) " +
                    "ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                    "FOREIGN KEY(item_id,room_id) REFERENCES inventory(id,room_id) " +
                    "ON UPDATE NO ACTION ON DELETE NO ACTION)"
            )
            db.execSQL(
                "INSERT INTO repairs_migration " +
                    "(id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                    "status,estimated,actual,notes) " +
                    "SELECT id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                    "status,estimated,actual,notes FROM repairs"
            )
            db.execSQL("DROP TABLE repairs")
            db.execSQL("ALTER TABLE repairs_migration RENAME TO repairs")
            db.execSQL("CREATE INDEX index_repairs_rental_id_room_id ON repairs(rental_id,room_id)")
            db.execSQL("CREATE INDEX index_repairs_room_id ON repairs(room_id)")
            db.execSQL("CREATE INDEX index_repairs_room_id_rental_id ON repairs(room_id,rental_id)")
            db.execSQL("CREATE INDEX repairs_by_rental ON repairs(rental_id,room_id)")
            db.execSQL("CREATE INDEX index_repairs_item_id_room_id ON repairs(item_id,room_id)")
        }
    }

    /** Adds the explicit NOT NULL constraint Room expects on the singleton settings key. */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            migratePaymentSettings(db)
        }
    }

    /** Repairs databases whose earlier Room upgrade was recorded before validation failed. */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            migrateRepairs(db)
            migratePaymentSettings(db)
        }
    }

    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE tenant_accounts (" +
                    "rental_id TEXT NOT NULL PRIMARY KEY REFERENCES rentals(id), " +
                    "username TEXT NOT NULL, password_salt TEXT NOT NULL, " +
                    "password_hash TEXT NOT NULL)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX index_tenant_accounts_username " +
                    "ON tenant_accounts(username)"
            )
        }
    }

    // The SQLiteOpenHelper performs the one-time demo-data reset before Room opens this file.
    // Room's entity schema is unchanged in v10, so this migration intentionally does no DDL.
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) = Unit
    }

    // The raw SQLiteOpenHelper updates demo tenant usernames before Room opens the database.
    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) = Unit
    }

    val ALL = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
        MIGRATION_10_11
    )

    private fun migrateRepairs(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS repairs_migration")
        db.execSQL(
            "CREATE TABLE repairs_migration (" +
                "id TEXT NOT NULL PRIMARY KEY, room_id TEXT NOT NULL, rental_id TEXT, " +
                "item_id TEXT, name TEXT NOT NULL, condition TEXT, " +
                "description TEXT NOT NULL, created TEXT NOT NULL, updated TEXT NOT NULL, " +
                "status TEXT NOT NULL, estimated INTEGER, actual INTEGER, notes TEXT, " +
                "FOREIGN KEY(room_id) REFERENCES rooms(id) ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                "FOREIGN KEY(room_id,rental_id) REFERENCES rentals(room_id,id) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                "FOREIGN KEY(item_id,room_id) REFERENCES inventory(id,room_id) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION)"
        )
        db.execSQL(
            "INSERT INTO repairs_migration " +
                "(id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                "status,estimated,actual,notes) " +
                "SELECT id,room_id,rental_id,item_id,name,condition,description,created,updated," +
                "status,estimated,actual,notes FROM repairs"
        )
        db.execSQL("DROP TABLE repairs")
        db.execSQL("ALTER TABLE repairs_migration RENAME TO repairs")
        db.execSQL("CREATE INDEX index_repairs_rental_id_room_id ON repairs(rental_id,room_id)")
        db.execSQL("CREATE INDEX index_repairs_room_id ON repairs(room_id)")
        db.execSQL("CREATE INDEX index_repairs_room_id_rental_id ON repairs(room_id,rental_id)")
        db.execSQL("CREATE INDEX repairs_by_rental ON repairs(rental_id,room_id)")
        db.execSQL("CREATE INDEX index_repairs_item_id_room_id ON repairs(item_id,room_id)")
    }

    private fun migratePaymentSettings(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS payment_settings_migration")
        db.execSQL(
            "CREATE TABLE payment_settings_migration (" +
                "id INTEGER NOT NULL PRIMARY KEY CHECK(id = 1), " +
                "bank TEXT NOT NULL CHECK(length(trim(bank)) BETWEEN 2 AND 100), " +
                "account TEXT NOT NULL CHECK(" +
                "length(account) BETWEEN 4 AND 34 AND account NOT GLOB '*[^0-9]*'), " +
                "holder TEXT NOT NULL CHECK(length(trim(holder)) BETWEEN 2 AND 100))"
        )
        db.execSQL(
            "INSERT INTO payment_settings_migration(id,bank,account,holder) " +
                "SELECT id,bank,account,holder FROM payment_settings"
        )
        db.execSQL("DROP TABLE payment_settings")
        db.execSQL("ALTER TABLE payment_settings_migration RENAME TO payment_settings")
    }
}
