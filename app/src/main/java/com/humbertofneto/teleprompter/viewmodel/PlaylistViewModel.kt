package com.humbertofneto.teleprompter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.humbertofneto.teleprompter.database.AppDatabase
import com.humbertofneto.teleprompter.database.Playlist
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.repository.PlaylistRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PlaylistRepository

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _currentPlaylistSongs = MutableStateFlow<List<Song>>(emptyList())
    val currentPlaylistSongs: StateFlow<List<Song>> = _currentPlaylistSongs.asStateFlow()

    private val _currentPlaylistId = MutableStateFlow<Int?>(null)
    val currentPlaylistId: StateFlow<Int?> = _currentPlaylistId.asStateFlow()

    // Playlist playback state
    private val _playingPlaylistId = MutableStateFlow<Int?>(null)
    val playingPlaylistId: StateFlow<Int?> = _playingPlaylistId

    private val _playingSongs = MutableStateFlow<List<Song>>(emptyList())
    val playingSongs: StateFlow<List<Song>> = _playingSongs

    private val _currentSongIndex = MutableStateFlow<Int>(0)
    val currentSongIndex: StateFlow<Int> = _currentSongIndex

    private var loadSongsJob: Job? = null
    private var playbackSyncJob: Job? = null

    init {
        val playlistDao = AppDatabase.getDatabase(application).playlistDao()
        repository = PlaylistRepository(playlistDao)
        loadPlaylists()
    }

    private fun loadPlaylists() {
        viewModelScope.launch {
            repository.allPlaylists
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
                .collect { playlistList ->
                    _playlists.value = playlistList
                }
        }
    }

    fun loadPlaylistSongs(playlistId: Int) {
        _currentPlaylistId.value = playlistId
        loadSongsJob?.cancel()
        loadSongsJob = viewModelScope.launch {
            try {
                repository.getPlaylistSongs(playlistId)
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
                    .collect { songs ->
                        _currentPlaylistSongs.value = songs
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            try {
                val playlist = Playlist(name = name)
                repository.insertPlaylist(playlist)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updatePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            try {
                repository.updatePlaylist(playlist)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            try {
                repository.deletePlaylist(playlist)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addSongToPlaylist(playlistId: Int, songId: Int) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
        }
    }

    fun addMultipleSongsToPlaylist(playlistId: Int, songIds: List<Int>) {
        viewModelScope.launch {
            repository.addMultipleSongsToPlaylist(playlistId, songIds)
        }
    }

    fun createPlaylistAndAddSong(playlistName: String, songId: Int) {
        viewModelScope.launch {
            val playlist = Playlist(name = playlistName)
            val playlistId = repository.insertPlaylist(playlist).toInt()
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

    fun getPlaylistSongsFlow(playlistId: Int) = repository.getPlaylistSongs(playlistId)

    // Playlist playback functions
    fun startPlaylistPlayback(playlistId: Int, songs: List<Song>, startIndex: Int = 0) {
        _playingPlaylistId.value = playlistId
        _playingSongs.value = songs
        _currentSongIndex.value = startIndex

        // Observe playlist changes during playback to keep order in sync
        playbackSyncJob?.cancel()
        playbackSyncJob = viewModelScope.launch {
            try {
                repository.getPlaylistSongs(playlistId).collect { updatedSongs ->
                    // Only update if we're still playing this playlist
                    if (_playingPlaylistId.value == playlistId) {
                        if (updatedSongs.isEmpty()) {
                            // Playlist was completely emptied during playback - stop playback
                            stopPlaylistPlayback()
                        } else {
                            // Cache values to avoid repeated .value calls
                            val currentIndex = _currentSongIndex.value
                            val currentSongId = _playingSongs.value.getOrNull(currentIndex)?.id

                            // Update the songs list
                            _playingSongs.value = updatedSongs

                            // Try to maintain the current song position
                            if (currentSongId != null) {
                                val newIndex = updatedSongs.indexOfFirst { it.id == currentSongId }
                                if (newIndex != -1) {
                                    _currentSongIndex.value = newIndex
                                } else {
                                    // Current song was removed from playlist during playback
                                    // Move to previous song or first song if was first
                                    _currentSongIndex.value = (currentIndex - 1).coerceAtLeast(0)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun nextSong(): Int? {
        val songs = _playingSongs.value
        val currentIndex = _currentSongIndex.value

        // Defensive: ensure currentIndex is valid and there is a next song
        if (songs.isEmpty() || currentIndex < 0 || currentIndex >= songs.size) {
            return null
        }

        if (currentIndex < songs.size - 1) {
            _currentSongIndex.value = currentIndex + 1
            return songs[currentIndex + 1].id
        }
        return null
    }

    fun previousSong(): Int? {
        val songs = _playingSongs.value
        val currentIndex = _currentSongIndex.value

        // Defensive: ensure currentIndex is valid and there is a previous song
        if (songs.isEmpty() || currentIndex <= 0 || currentIndex >= songs.size) {
            return null
        }

        _currentSongIndex.value = currentIndex - 1
        return songs[currentIndex - 1].id
    }

    fun updateCurrentIndex(index: Int) {
        _currentSongIndex.value = index
    }

    fun stopPlaylistPlayback() {
        playbackSyncJob?.cancel()
        playbackSyncJob = null
        _playingPlaylistId.value = null
        _playingSongs.value = emptyList()
        _currentSongIndex.value = 0
    }
}
