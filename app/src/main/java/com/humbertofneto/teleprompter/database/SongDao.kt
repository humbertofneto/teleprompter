package com.humbertofneto.teleprompter.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {

    @Query("SELECT * FROM songs ORDER BY dateAdded DESC")
    fun getAllSongs(): Flow<List<Song>>

    @Query("""
        SELECT * FROM songs
        ORDER BY
            CASE WHEN lastPlayed IS NOT NULL THEN lastPlayed ELSE dateAdded END DESC
        LIMIT 5
    """)
    fun getRecentSongs(): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE id = :songId")
    suspend fun getSongById(songId: Int): Song?

    @Query("""
        SELECT * FROM songs
        WHERE title LIKE '%' || :searchQuery || '%'
        OR COALESCE(artist, '') LIKE '%' || :searchQuery || '%'
        OR COALESCE(album, '') LIKE '%' || :searchQuery || '%'
        OR COALESCE(composer, '') LIKE '%' || :searchQuery || '%'
        OR COALESCE(subtitle, '') LIKE '%' || :searchQuery || '%'
        ORDER BY dateAdded DESC
    """)
    fun searchSongs(searchQuery: String): Flow<List<Song>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: Song): Long

    @Update
    suspend fun updateSong(song: Song)

    @Delete
    suspend fun deleteSong(song: Song)

    @Query("UPDATE songs SET lastPlayed = :timestamp WHERE id = :songId")
    suspend fun updateLastPlayed(songId: Int, timestamp: Long)

    @Query("UPDATE songs SET preferredScrollSpeed = :speed WHERE id = :songId")
    suspend fun updateScrollSpeed(songId: Int, speed: Float)

    @Query("UPDATE songs SET preferredScrollSpeed = NULL WHERE id = :songId")
    suspend fun clearScrollSpeed(songId: Int)

    @Query("UPDATE songs SET tempo = :tempo WHERE id = :songId")
    suspend fun updateTempo(songId: Int, tempo: Int)

    @Query("UPDATE songs SET preferredScrollMode = :mode WHERE id = :songId")
    suspend fun updateScrollMode(songId: Int, mode: String)

    @Query("UPDATE songs SET preferredFontSize = :fontSize WHERE id = :songId")
    suspend fun updateFontSize(songId: Int, fontSize: Int)

    @Query("UPDATE songs SET preferredBPM = :bpm WHERE id = :songId")
    suspend fun updateBPM(songId: Int, bpm: Int)

    @Query("UPDATE songs SET key = :key WHERE id = :songId")
    suspend fun updateKey(songId: Int, key: String)

    @Query("UPDATE songs SET preferredTranspose = :transpose WHERE id = :songId")
    suspend fun updateTranspose(songId: Int, transpose: Int)

    // Update all preferences at once
    @Query("""
        UPDATE songs
        SET preferredScrollMode = :mode,
            preferredScrollSpeed = :speed,
            preferredBPM = :bpm,
            preferredFontSize = :fontSize,
            key = :key
        WHERE id = :songId
    """)
    suspend fun updateAllPreferences(
        songId: Int,
        mode: String,
        speed: Float,
        bpm: Int,
        fontSize: Int,
        key: String
    )
}
