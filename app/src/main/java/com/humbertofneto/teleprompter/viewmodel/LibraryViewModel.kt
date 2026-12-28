package com.humbertofneto.teleprompter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.humbertofneto.teleprompter.database.AppDatabase
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.repository.PlaylistRepository
import com.humbertofneto.teleprompter.repository.SongRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SongRepository
    private val playlistRepository: PlaylistRepository

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _recentSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentSongs: StateFlow<List<Song>> = _recentSongs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var searchJob: Job? = null

    // Reusable parser instance
    private val parser = com.humbertofneto.teleprompter.parser.ChordProParser()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SongRepository(database.songDao())
        playlistRepository = PlaylistRepository(database.playlistDao())
        loadSongs()
        loadRecentSongs()
    }

    private fun loadSongs() {
        viewModelScope.launch {
            repository.allSongs
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
                .collect { songList ->
                    _songs.value = songList
                }
        }
    }

    private fun loadRecentSongs() {
        viewModelScope.launch {
            repository.recentSongs
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
                .collect { songList ->
                    _recentSongs.value = songList
                }
        }
    }

    fun searchSongs(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()  // Cancel previous search
        searchJob = viewModelScope.launch {
            val flow = if (query.isEmpty()) {
                repository.allSongs
            } else {
                repository.searchSongs(query)
            }

            flow.collect { songList ->
                _songs.value = songList
            }
        }
    }

    fun importSong(title: String, artist: String?, chordProContent: String) {
        viewModelScope.launch {
            try {
                // Parse ChordPro content to extract all metadata
                val parsed = parser.parse(chordProContent)

                val song = Song(
                    title = parsed.title.ifEmpty { title },
                    artist = parsed.artist ?: artist,
                    chordProContent = chordProContent,
                    key = parsed.key,
                    tempo = parsed.tempo,
                    // Phase 1: Extended metadata
                    subtitle = parsed.subtitle,
                    album = parsed.album,
                    composer = parsed.composer,
                    copyright = parsed.copyright,
                    capo = parsed.capo,
                    time = parsed.time
                )
                repository.insertSong(song)
            } catch (e: Exception) {
                // Log error but don't crash - MainActivity will handle the return value
                e.printStackTrace()
            }
        }
    }

    fun deleteSong(song: Song) {
        viewModelScope.launch {
            try {
                repository.deleteSong(song)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun getSongById(songId: Int): Song? {
        return repository.getSongById(songId)
    }

    suspend fun getPlaylistCountForSong(songId: Int): Int {
        return playlistRepository.getPlaylistCountForSong(songId)
    }

    fun updateLastPlayed(songId: Int) {
        viewModelScope.launch {
            try {
                repository.updateLastPlayed(songId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveScrollSpeed(songId: Int, speed: Float) {
        viewModelScope.launch {
            try {
                repository.updateScrollSpeed(songId, speed)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearScrollSpeed(songId: Int) {
        viewModelScope.launch {
            try {
                repository.clearScrollSpeed(songId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateSongTempo(songId: Int, tempo: Int) {
        viewModelScope.launch {
            try {
                repository.updateTempo(songId, tempo)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateScrollMode(songId: Int, mode: String) {
        viewModelScope.launch {
            try {
                repository.updateScrollMode(songId, mode)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateScrollSpeed(songId: Int, speed: Float) {
        viewModelScope.launch {
            try {
                repository.updateScrollSpeed(songId, speed)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateFontSize(songId: Int, fontSize: Int) {
        viewModelScope.launch {
            try {
                repository.updateFontSize(songId, fontSize)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateBPM(songId: Int, bpm: Int) {
        viewModelScope.launch {
            try {
                repository.updateBPM(songId, bpm)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateKey(songId: Int, key: String) {
        viewModelScope.launch {
            try {
                repository.updateKey(songId, key)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateTranspose(songId: Int, transpose: Int) {
        viewModelScope.launch {
            try {
                repository.updateTranspose(songId, transpose)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addSampleSong() {
        val sampleChordPro = """
{title: Amazing Grace}
{artist: John Newton}
{key: G}

{start_of_verse}
[G]Amazing [C]grace how [G]sweet the sound
That [Em]saved a [D]wretch like [G]me
I [G]once was [C]lost but [G]now am found
Was [Em]blind but [D]now I [G]see
{end_of_verse}

{start_of_chorus}
[C]Grace, [G]grace, God's [D]grace
[C]Grace that will [G]pardon and [D]cleanse with[G]in
{end_of_chorus}

{start_of_verse}
[G]Twas grace that [C]taught my [G]heart to fear
And [Em]grace my [D]fears re[G]lieved
How [G]precious [C]did that [G]grace appear
The [Em]hour I [D]first be[G]lieved
{end_of_verse}

{start_of_verse}
[G]Through many [C]dangers [G]toils and snares
I [Em]have al[D]ready [G]come
Tis [G]grace hath [C]brought me [G]safe thus far
And [Em]grace will [D]lead me [G]home
{end_of_verse}

{start_of_chorus}
[C]Grace, [G]grace, God's [D]grace
[C]Grace that will [G]pardon and [D]cleanse with[G]in
{end_of_chorus}

{start_of_verse}
[G]When we've been [C]there ten [G]thousand years
[Em]Bright shining [D]as the [G]sun
We've [G]no less [C]days to [G]sing God's praise
Than [Em]when we [D]first be[G]gun
{end_of_verse}
        """.trimIndent()

        importSong("Amazing Grace", "John Newton", sampleChordPro)
    }

    /**
     * Update song content (for editing feature)
     * Parses new content, validates, and updates database
     */
    fun updateSongContent(songId: Int, newChordProContent: String) {
        viewModelScope.launch {
            try {
                // Parse to validate and extract metadata
                val parsed = parser.parse(newChordProContent)

                // Get existing song
                val song = repository.getSongById(songId) ?: return@launch

                // Create updated song with new content and extracted metadata
                val updatedSong = song.copy(
                    title = parsed.title.ifEmpty { song.title },
                    artist = parsed.artist ?: song.artist,
                    key = parsed.key ?: song.key,
                    tempo = parsed.tempo ?: song.tempo,
                    subtitle = parsed.subtitle,
                    album = parsed.album,
                    composer = parsed.composer,
                    copyright = parsed.copyright,
                    capo = parsed.capo,
                    time = parsed.time,
                    chordProContent = newChordProContent
                )

                repository.updateSong(updatedSong)
                android.util.Log.d("LIBRARY_VM", "✅ Song updated: ${updatedSong.title}")
            } catch (e: Exception) {
                android.util.Log.e("LIBRARY_VM", "❌ Failed to update song: ${e.message}")
                throw e // Re-throw so UI can handle error
            }
        }
    }
}
