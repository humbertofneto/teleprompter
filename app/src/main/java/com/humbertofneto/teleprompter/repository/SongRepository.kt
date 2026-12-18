package com.humbertofneto.teleprompter.repository

import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.database.SongDao
import kotlinx.coroutines.flow.Flow

class SongRepository(private val songDao: SongDao) {

    val allSongs: Flow<List<Song>> = songDao.getAllSongs()

    val recentSongs: Flow<List<Song>> = songDao.getRecentSongs()

    suspend fun getSongById(songId: Int): Song? {
        return songDao.getSongById(songId)
    }

    fun searchSongs(query: String): Flow<List<Song>> {
        return songDao.searchSongs(query)
    }

    suspend fun insertSong(song: Song): Long {
        return songDao.insertSong(song)
    }

    suspend fun updateSong(song: Song) {
        songDao.updateSong(song)
    }

    suspend fun deleteSong(song: Song) {
        songDao.deleteSong(song)
    }

    suspend fun updateLastPlayed(songId: Int) {
        songDao.updateLastPlayed(songId, System.currentTimeMillis())
    }

    suspend fun updateScrollSpeed(songId: Int, speed: Float) {
        songDao.updateScrollSpeed(songId, speed)
    }

    suspend fun clearScrollSpeed(songId: Int) {
        songDao.clearScrollSpeed(songId)
    }

    suspend fun updateTempo(songId: Int, tempo: Int) {
        songDao.updateTempo(songId, tempo)
    }

    suspend fun updateScrollMode(songId: Int, mode: String) {
        songDao.updateScrollMode(songId, mode)
    }
}
