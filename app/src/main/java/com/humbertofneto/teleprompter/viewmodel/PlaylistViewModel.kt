package com.humbertofneto.teleprompter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.humbertofneto.teleprompter.database.AppDatabase
import com.humbertofneto.teleprompter.database.Playlist
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.repository.PlaylistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaylistViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PlaylistRepository

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _currentPlaylistSongs = MutableStateFlow<List<Song>>(emptyList())
    val currentPlaylistSongs: StateFlow<List<Song>> = _currentPlaylistSongs.asStateFlow()

    private val _currentPlaylistId = MutableStateFlow<Int?>(null)
    val currentPlaylistId: StateFlow<Int?> = _currentPlaylistId.asStateFlow()

    init {
        val playlistDao = AppDatabase.getDatabase(application).playlistDao()
        repository = PlaylistRepository(playlistDao)
        loadPlaylists()
    }

    private fun loadPlaylists() {
        viewModelScope.launch {
            repository.allPlaylists.collect { playlistList ->
                _playlists.value = playlistList
            }
        }
    }

    fun loadPlaylistSongs(playlistId: Int) {
        _currentPlaylistId.value = playlistId
        viewModelScope.launch {
            repository.getPlaylistSongs(playlistId).collect { songs ->
                _currentPlaylistSongs.value = songs
            }
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val playlist = Playlist(name = name)
            repository.insertPlaylist(playlist)
        }
    }

    fun updatePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.updatePlaylist(playlist)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist)
        }
    }

    fun addSongToPlaylist(playlistId: Int, songId: Int) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
        }
    }

    fun removeSongFromPlaylist(playlistId: Int, songId: Int) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun reorderSongs(playlistId: Int, newOrder: List<Int>) {
        viewModelScope.launch {
            repository.reorderPlaylistSongs(playlistId, newOrder)
        }
    }
}
