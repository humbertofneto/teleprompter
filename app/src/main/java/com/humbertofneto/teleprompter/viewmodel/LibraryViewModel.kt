package com.humbertofneto.teleprompter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.humbertofneto.teleprompter.database.AppDatabase
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.repository.SongRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SongRepository

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        val songDao = AppDatabase.getDatabase(application).songDao()
        repository = SongRepository(songDao)
        loadSongs()
    }

    private fun loadSongs() {
        viewModelScope.launch {
            repository.allSongs.collect { songList ->
                _songs.value = songList
            }
        }
    }

    fun searchSongs(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            if (query.isEmpty()) {
                repository.allSongs.collect { songList ->
                    _songs.value = songList
                }
            } else {
                repository.searchSongs(query).collect { songList ->
                    _songs.value = songList
                }
            }
        }
    }

    fun importSong(title: String, artist: String?, chordProContent: String) {
        viewModelScope.launch {
            val song = Song(
                title = title,
                artist = artist,
                chordProContent = chordProContent
            )
            repository.insertSong(song)
        }
    }

    fun deleteSong(song: Song) {
        viewModelScope.launch {
            repository.deleteSong(song)
        }
    }
}
