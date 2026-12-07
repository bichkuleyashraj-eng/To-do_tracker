package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        AppLimitEntity::class,
        DailyScreenTimeEntity::class,
        HealthProfileEntity::class,
        FlashBankEntryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ToDoTrakarDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun screenTimeDao(): ScreenTimeDao
    abstract fun healthProfileDao(): HealthProfileDao
    abstract fun flashBankDao(): FlashBankDao

    companion object {
        @Volatile
        private var INSTANCE: ToDoTrakarDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `flash_bank_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entryType` TEXT NOT NULL,
                        `year` INTEGER NOT NULL,
                        `month` INTEGER NOT NULL,
                        `day` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `tag` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `reminderHour` INTEGER NOT NULL,
                        `reminderMinute` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_flash_bank_entries_year_month_day`
                    ON `flash_bank_entries` (`year`, `month`, `day`)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `focusDurationMinutes` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `autoStartFocusTimer` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): ToDoTrakarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ToDoTrakarDatabase::class.java,
                    "todo_trakar_local.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
