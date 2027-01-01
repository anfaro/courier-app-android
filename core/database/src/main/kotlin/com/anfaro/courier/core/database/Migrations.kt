package com.anfaro.courier.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Manual Room migrations.
 *
 * 2 -> 3 was previously an AutoMigration, but 3.json was never committed
 * to the schemas directory, so automigrations beyond 2 have no source
 * schema to diff against. These statements reconstruct the exact v3
 * schema (salary tables + customer geocode metadata) and the v4
 * addition (session_deliveries.statusAt) without schema files.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE customers ADD COLUMN locationAccuracy INTEGER")
        db.execSQL("ALTER TABLE customers ADD COLUMN geocodeSource TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `salary_payouts` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                "`periodStart` TEXT NOT NULL, `periodEnd` TEXT NOT NULL, `expectedPayDate` TEXT, " +
                "`status` TEXT NOT NULL, `expectedSnapshot` INTEGER, `transferredAmount` INTEGER, " +
                "`bonusReceived` INTEGER, `receivedDate` TEXT, `method` TEXT, `note` TEXT, " +
                "`serverVersion` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_salary_payouts_userId_periodStart` " +
                "ON `salary_payouts` (`userId`, `periodStart`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_salary_payouts_createdAt` ON `salary_payouts` (`createdAt`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `salary_adjustments` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                "`periodStart` TEXT NOT NULL, `type` TEXT NOT NULL, `amount` INTEGER NOT NULL, " +
                "`label` TEXT NOT NULL, `note` TEXT, `createdBy` TEXT, `serverVersion` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_salary_adjustments_userId_periodStart` " +
                "ON `salary_adjustments` (`userId`, `periodStart`)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `expenses` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                "`date` TEXT NOT NULL, `category` TEXT NOT NULL, `amount` INTEGER NOT NULL, `note` TEXT, " +
                "`serverVersion` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_expenses_userId_date` ON `expenses` (`userId`, `date`)",
        )
    }
}

/** 4 -> 5: adds customers.kind (system/backfill classification). */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE customers ADD COLUMN kind TEXT NOT NULL DEFAULT 'normal'",
        )
    }
}

/** 3 -> 4: adds session_deliveries.statusAt (nullable; old rows stay null). */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE session_deliveries ADD COLUMN statusAt INTEGER")
    }
}
