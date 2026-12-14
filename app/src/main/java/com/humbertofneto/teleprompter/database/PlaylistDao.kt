package com.humbertofneto.teleprompter.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {

    @Query("SELECT * FROM playlists ORDER BY lastModified DESC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylistById(playlistId: Int): Playlist?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    // Playlist Songs operations
    @Query("""
        SELECT songs.* FROM songs
        INNER JOIN playlist_songs ON songs.id = playlist_songs.songId
        WHERE playlist_songs.playlistId = :playlistId
        ORDER BY playlist_songs.position ASC
    """)
    fun getPlaylistSongs(playlistId: Int): Flow<List<Song>>

    @Insert
    suspend fun addSongToPlaylist(playlistSong: PlaylistSong)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Int, songId: Int)

    @Update
    suspend fun updatePlaylistSongs(playlistSongs: List<PlaylistSong>)

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistSongEntries(playlistId: Int): List<PlaylistSong>

    @Query("SELECT MAX(position) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Int): Int?

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId")
    fun getPlaylistSongCount(playlistId: Int): Flow<Int>

    @Transaction
    suspend fun updatePlaylistSongsTransactional(entries: List<PlaylistSong>) {
        // Batch update - more efficient than forEach
        updatePlaylistSongs(entries)
    }

    @Transaction
    suspend fun addMultipleSongsTransactional(entries: List<PlaylistSong>) {
        entries.forEach { addSongToPlaylist(it) }
    }

    @Query("SELECT COUNT(DISTINCT playlistId) FROM playlist_songs WHERE songId = :songId")
    suspend fun getPlaylistCountForSong(songId: Int): Int
}
