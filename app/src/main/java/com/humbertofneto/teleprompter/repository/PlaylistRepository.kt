package com.humbertofneto.teleprompter.repository

import com.humbertofneto.teleprompter.database.Playlist
import com.humbertofneto.teleprompter.database.PlaylistDao
import com.humbertofneto.teleprompter.database.PlaylistSong
import com.humbertofneto.teleprompter.database.Song
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(private val playlistDao: PlaylistDao) {

    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()

    suspend fun getPlaylistById(playlistId: Int): Playlist? {
        return playlistDao.getPlaylistById(playlistId)
    }

    fun getPlaylistSongs(playlistId: Int): Flow<List<Song>> {
        return playlistDao.getPlaylistSongs(playlistId)
    }

    fun getPlaylistSongCount(playlistId: Int): Flow<Int> {
        return playlistDao.getPlaylistSongCount(playlistId)
    }

    suspend fun getPlaylistCountForSong(songId: Int): Int {
        return playlistDao.getPlaylistCountForSong(songId)
    }

    suspend fun insertPlaylist(playlist: Playlist): Long {
        return playlistDao.insertPlaylist(playlist)
    }

    suspend fun updatePlaylist(playlist: Playlist) {
        playlistDao.updatePlaylist(playlist.copy(lastModified = System.currentTimeMillis()))
    }

    suspend fun deletePlaylist(playlist: Playlist) {
        playlistDao.deletePlaylist(playlist)
    }

    suspend fun addSongToPlaylist(playlistId: Int, songId: Int) {
        val maxPosition = playlistDao.getMaxPosition(playlistId) ?: -1
        val playlistSong = PlaylistSong(
            playlistId = playlistId,
            songId = songId,
            position = maxPosition + 1
        )
        playlistDao.addSongToPlaylist(playlistSong)
    }

    suspend fun addMultipleSongsToPlaylist(playlistId: Int, songIds: List<Int>) {
        val currentMaxPosition = playlistDao.getMaxPosition(playlistId) ?: -1

        // Build all entries first
        val entries = songIds.mapIndexed { index, songId ->
            PlaylistSong(
                playlistId = playlistId,
                songId = songId,
                position = currentMaxPosition + 1 + index
            )
        }

        // Insert all entries in a single transaction (atomic operation)
        playlistDao.addMultipleSongsTransactional(entries)
    }

    suspend fun removeSongFromPlaylist(playlistId: Int, songId: Int) {
        // Remove the song
        playlistDao.removeSongFromPlaylist(playlistId, songId)

        // Reindex remaining songs to eliminate gaps in positions
        val remainingEntries = playlistDao.getPlaylistSongEntries(playlistId)
            .sortedBy { it.position }

        if (remainingEntries.isNotEmpty()) {
            val reindexedEntries = remainingEntries.mapIndexed { index, entry ->
                entry.copy(position = index)
            }
            playlistDao.updatePlaylistSongsTransactional(reindexedEntries)
        }

        // Update playlist lastModified timestamp
        val playlist = getPlaylistById(playlistId)
        playlist?.let { updatePlaylist(it) }
    }

    suspend fun reorderPlaylistSongs(playlistId: Int, newOrder: List<Int>) {
        val entries = playlistDao.getPlaylistSongEntries(playlistId)

        // Create map of songId -> new position for safe lookup
        val positionMap = newOrder.withIndex().associate { (index, songId) -> songId to index }

        // Update each entry with its new position
        val updatedEntries = entries.map { entry ->
            val newPosition = positionMap[entry.songId]
            if (newPosition != null) {
                entry.copy(position = newPosition)
            } else {
                // Song not in newOrder - should not happen, but keep original position for safety
                entry
            }
        }

        // Update all entries in a single transaction
        playlistDao.updatePlaylistSongsTransactional(updatedEntries)

        // Update playlist lastModified timestamp
        val playlist = getPlaylistById(playlistId)
        playlist?.let { updatePlaylist(it) }
    }
}
