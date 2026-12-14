package com.humbertofneto.teleprompter.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Song::class, Playlist::class, PlaylistSong::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration 2 -> 3: Add Phase 1 ChordPro metadata fields to songs table
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add new columns with NULL defaults (safe for existing data)
                database.execSQL("ALTER TABLE songs ADD COLUMN subtitle TEXT")
                database.execSQL("ALTER TABLE songs ADD COLUMN album TEXT")
                database.execSQL("ALTER TABLE songs ADD COLUMN composer TEXT")
                database.execSQL("ALTER TABLE songs ADD COLUMN copyright TEXT")
                database.execSQL("ALTER TABLE songs ADD COLUMN capo INTEGER")
                database.execSQL("ALTER TABLE songs ADD COLUMN time TEXT")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "teleprompter_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
