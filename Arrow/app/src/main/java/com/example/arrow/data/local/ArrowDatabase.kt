package com.example.arrow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlayerProgressEntity::class,
        LevelProgressEntity::class,
        GameStatisticsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ArrowDatabase : RoomDatabase() {
    abstract fun playerProgressDao(): PlayerProgressDao
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun gameStatisticsDao(): GameStatisticsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE player_progress ADD COLUMN totalScore INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE level_progress ADD COLUMN bestScore INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun create(context: Context): ArrowDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ArrowDatabase::class.java,
                "arrow_puzzle_3d.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
