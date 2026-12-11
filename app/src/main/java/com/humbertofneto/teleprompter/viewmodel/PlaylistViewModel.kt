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
    val playingPlaylistId: StateFlow<Int?> get() = _playingPlaylistId

    private val _playingSongs = MutableStateFlow<List<Song>>(emptyList())
    val playingSongs: StateFlow<List<Song>> get() = _playingSongs

    private val _currentSongIndex = MutableStateFlow<Int>(0)
    val currentSongIndex: StateFlow<Int> get() = _currentSongIndex

    private var loadSongsJob: Job? = null
    private var playbackSyncJob: Job? = null

    init {
        val playlistDao = AppDatabase.getDatabase(application).playlistDao()
        repository = PlaylistRepository(playlistDao)
        loadPlaylists()
        android.util.Log.e("PLAYLIST_FIX", ">>> PlaylistViewModel CREATED: instance=${this.hashCode()}")
    }

    private fun loadPlaylists() {
        viewModelScope.launch {
            repository.allPlaylists
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList()
                )
                .collect { playlistList ->
                    _playlists.value = playlistList
                }
        }
    }

    fun loadPlaylistSongs(playlistId: Int) {
        _currentPlaylistId.value = playlistId
        loadSongsJob?.cancel()
        loadSongsJob = viewModelScope.launch {
            repository.getPlaylistSongs(playlistId)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList()
                )
                .collect { songs ->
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

    // Playlist playback functions
    fun startPlaylistPlayback(playlistId: Int, songs: List<Song>, startIndex: Int = 0) {
        android.util.Log.e("PLAYLIST_FIX", ">>> startPlaylistPlayback CALLED on instance=${this.hashCode()}: playlistId=$playlistId, songs=${songs.size}, index=$startIndex")
        _playingPlaylistId.value = playlistId
        _playingSongs.value = songs
        _currentSongIndex.value = startIndex
        android.util.Log.e("PLAYLIST_FIX", ">>> VALUES SET on instance=${this.hashCode()}: _playingPlaylistId=${_playingPlaylistId.value}, _playingSongs.size=${_playingSongs.value.size}, _currentSongIndex=${_currentSongIndex.value}")

        // Observe playlist changes during playback to keep order in sync
        playbackSyncJob?.cancel()
        playbackSyncJob = viewModelScope.launch {
            repository.getPlaylistSongs(playlistId)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList()
                )
                .collect { updatedSongs ->
                    // Only update if we're still playing this playlist
                    if (_playingPlaylistId.value == playlistId) {
                        if (updatedSongs.isEmpty()) {
                            // Playlist was completely emptied during playback - stop playback
                            stopPlaylistPlayback()
                        } else {
                            val currentSongId = _playingSongs.value.getOrNull(_currentSongIndex.value)?.id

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
                                    _currentSongIndex.value = (_currentSongIndex.value - 1).coerceAtLeast(0)
                                }
                            }
                        }
                    }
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

    fun stopPlaylistPlayback() {
        playbackSyncJob?.cancel()
        playbackSyncJob = null
        _playingPlaylistId.value = null
        _playingSongs.value = emptyList()
        _currentSongIndex.value = 0
    }
}
