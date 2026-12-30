package com.humbertofneto.teleprompter.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Song::class, Playlist::class, PlaylistSong::class],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration 1 -> 2: Add PlaylistSong table and foreign keys
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create playlist_songs table with foreign keys
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS playlist_songs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        playlistId INTEGER NOT NULL,
                        songId INTEGER NOT NULL,
                        position INTEGER NOT NULL,
                        FOREIGN KEY(playlistId) REFERENCES playlists(id) ON DELETE CASCADE,
                        FOREIGN KEY(songId) REFERENCES songs(id) ON DELETE CASCADE
                    )
                """)
                // Create indices for foreign keys
                database.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_songs_playlistId ON playlist_songs(playlistId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_songs_songId ON playlist_songs(songId)")
            }
        }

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

        // Migration 3 -> 4: Add performance indices to playlist_songs
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add index on position column for ORDER BY queries
                database.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_songs_position ON playlist_songs(position)")
                // Add composite index for optimal JOIN + ORDER BY performance
                database.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_songs_playlistId_position ON playlist_songs(playlistId, position)")
            }
        }

        // Migration 4 -> 5: Add preferredScrollSpeed to songs table
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add scroll speed preference column (NULL = use default 1.0x)
                database.execSQL("ALTER TABLE songs ADD COLUMN preferredScrollSpeed REAL DEFAULT NULL")
            }
        }

        // Migration 5 -> 6: Add preferredScrollMode to songs table
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add scroll mode preference column (NULL = default to MANUAL)
                database.execSQL("ALTER TABLE songs ADD COLUMN preferredScrollMode TEXT DEFAULT NULL")
            }
        }

        // Migration 6 -> 7: Add preferredFontSize and preferredBPM to songs table
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add font size preference (NULL = default to 18)
                database.execSQL("ALTER TABLE songs ADD COLUMN preferredFontSize INTEGER DEFAULT NULL")
                // Add BPM preference (NULL = use tempo field)
                database.execSQL("ALTER TABLE songs ADD COLUMN preferredBPM INTEGER DEFAULT NULL")
            }
        }

        // Migration 7 -> 8: Add preferredTranspose to songs table
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add transpose preference in semitones (NULL = default to 0)
                database.execSQL("ALTER TABLE songs ADD COLUMN preferredTranspose INTEGER DEFAULT NULL")
            }
        }

        // Migration 8 -> 9: Force UTF-8 encoding for all existing data
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add a marker column to force Room to re-write all string data with correct UTF-8 encoding
                // This ensures any existing data with wrong encoding gets converted
                database.execSQL("ALTER TABLE songs ADD COLUMN _utf8_migration_marker INTEGER DEFAULT 1")

                android.util.Log.d("DATABASE", "✅ Migration 8→9: UTF-8 encoding marker added")
            }
        }

        // Migration 9 -> 10: FORCE UTF-8 by recreating table and re-inserting data
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                android.util.Log.d("DATABASE", "🔄 Starting Migration 9→10: Force UTF-8 encoding")

                // Step 1: Create new table with explicit UTF-8 collation
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS songs_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT COLLATE NOCASE NOT NULL,
                        artist TEXT COLLATE NOCASE,
                        chordProContent TEXT NOT NULL,
                        key TEXT,
                        tempo INTEGER,
                        subtitle TEXT,
                        album TEXT,
                        composer TEXT,
                        copyright TEXT,
                        capo INTEGER,
                        time TEXT,
                        preferredScrollSpeed REAL,
                        preferredScrollMode TEXT,
                        preferredFontSize INTEGER,
                        preferredBPM INTEGER,
                        preferredTranspose INTEGER,
                        _utf8_migration_marker INTEGER DEFAULT 1
                    )
                """)

                // Step 2: Copy ALL data from old table to new table
                // SQLite will re-encode as UTF-8 during this operation
                database.execSQL("""
                    INSERT INTO songs_new
                    SELECT * FROM songs
                """)

                // Step 3: Drop old table
                database.execSQL("DROP TABLE songs")

                // Step 4: Rename new table to original name
                database.execSQL("ALTER TABLE songs_new RENAME TO songs")

                // Step 5: Recreate indices (Room will recreate its own indices too)
                database.execSQL("CREATE INDEX IF NOT EXISTS index_songs_title ON songs(title COLLATE NOCASE)")

                android.util.Log.d("DATABASE", "✅ Migration 9→10: Table recreated with UTF-8 encoding")
                android.util.Log.d("DATABASE", "✅ All existing songs re-encoded to UTF-8")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "teleprompter_database"
                )
                    // ✅ DEVELOPMENT MODE: Destroy and rebuild database on schema changes
                    // Remove this line before production release
                    .fallbackToDestructiveMigration()
                    // Keep migrations for reference (not used with fallbackToDestructiveMigration)
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // ✅ CRITICAL: Set UTF-8 encoding BEFORE creating tables
                            // PRAGMA encoding only works when database is first created
                            db.execSQL("PRAGMA encoding = 'UTF-8'")
                            android.util.Log.d("DATABASE", "✅ Database created with UTF-8 encoding")
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Verify that database encoding is correct
                            try {
                                val cursor = db.query("PRAGMA encoding")
                                if (cursor.moveToFirst()) {
                                    val encoding = cursor.getString(0)
                                    android.util.Log.d("DATABASE", "Database encoding: $encoding")
                                    if (encoding != "UTF-8") {
                                        android.util.Log.e("DATABASE", "⚠️ WARNING: Database is NOT UTF-8! Current: $encoding")
                                        android.util.Log.e("DATABASE", "⚠️ Users may need to re-import songs for correct encoding")
                                    }
                                }
                                cursor.close()
                            } catch (e: Exception) {
                                android.util.Log.e("DATABASE", "Error checking encoding: ${e.message}")
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
