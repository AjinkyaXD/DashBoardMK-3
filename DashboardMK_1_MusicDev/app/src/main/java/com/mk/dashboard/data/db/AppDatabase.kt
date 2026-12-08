package com.mk.dashboard.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 2 (v1 -> v2: fuel_entry table + two fuel columns on counters; existing rows are kept).
 * Add new tables/columns with an explicit Migration and bump the version.
 * Never use fallbackToDestructiveMigration: this database holds the odometer and the fuel records.
 */
@Database(
    entities = [DashboardProfileEntity::class, WidgetEntity::class, CounterEntity::class, FuelEntryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dashboardDao(): DashboardDao
    abstract fun counterDao(): CounterDao
    abstract fun fuelDao(): FuelDao

    companion object {
        const val NAME = "dashboardmk.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `fuel_entry` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`timestampMs` INTEGER NOT NULL, `odometerKm` REAL NOT NULL, `litres` REAL NOT NULL, " +
                        "`pricePerLitre` REAL NOT NULL, `totalCost` REAL NOT NULL, `fullTank` INTEGER NOT NULL, " +
                        "`notes` TEXT NOT NULL)"
                )
                db.execSQL("ALTER TABLE `counters` ADD COLUMN `fuelKm` REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `counters` ADD COLUMN `fuelAnchorL` REAL NOT NULL DEFAULT -1")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
