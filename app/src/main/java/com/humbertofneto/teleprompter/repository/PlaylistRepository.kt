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
        var currentMaxPosition = playlistDao.getMaxPosition(playlistId) ?: -1
        songIds.forEach { songId ->
            currentMaxPosition++
            val playlistSong = PlaylistSong(
                playlistId = playlistId,
                songId = songId,
                position = currentMaxPosition
            )
            playlistDao.addSongToPlaylist(playlistSong)
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Int, songId: Int) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Int, newOrder: List<Int>) {
        val entries = playlistDao.getPlaylistSongEntries(playlistId)
        val updatedEntries = entries.mapIndexed { index, entry ->
            entry.copy(position = newOrder.indexOf(entry.songId))
        }
        updatedEntries.forEach { playlistDao.updatePlaylistSong(it) }
    }
}
