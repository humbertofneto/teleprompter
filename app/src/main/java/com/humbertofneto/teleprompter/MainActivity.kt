package com.humbertofneto.teleprompter

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.humbertofneto.teleprompter.navigation.Screen
import com.humbertofneto.teleprompter.parser.ChordProParser
import com.humbertofneto.teleprompter.ui.*
import com.humbertofneto.teleprompter.ui.theme.TeleprompterTheme
import com.humbertofneto.teleprompter.viewmodel.LibraryViewModel
import com.humbertofneto.teleprompter.viewmodel.PlaylistViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val content = inputStream.bufferedReader().use { it.readText() }
                handleFileImport(content)
            }
        }
    }

    private var libraryViewModel: LibraryViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TeleprompterTheme {
                libraryViewModel = viewModel()
                val playlistViewModel: PlaylistViewModel = viewModel()
                val navController = rememberNavController()
                val songs by libraryViewModel!!.songs.collectAsState()
                val recentSongs by libraryViewModel!!.recentSongs.collectAsState()
                val searchQuery by libraryViewModel!!.searchQuery.collectAsState()
                val playlists by playlistViewModel.playlists.collectAsState()

                var selectedTab by remember { mutableStateOf(0) }
                val currentRoute by navController.currentBackStackEntryAsState()

                // Hide bottom nav when in Player screen
                val showBottomNav = currentRoute?.destination?.route != Screen.Player.route

                Scaffold(
                    bottomBar = {
                        if (showBottomNav) {
                            @Suppress("UnusedBoxWithConstraintsScope")
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E1E1E))
                            ) {
                                // Adapt to screen size
                                val isSmallScreen = maxWidth < 400.dp
                                val iconSize = if (isSmallScreen) 20.dp else 24.dp
                                val labelFontSize = if (isSmallScreen) 10.sp else 12.sp
                                val itemHeight = if (isSmallScreen) 64.dp else 80.dp

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(itemHeight),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Home button
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                selectedTab = 0
                                                if (currentRoute?.destination?.route != "tabs") {
                                                    navController.navigate("tabs") {
                                                        popUpTo("tabs") { inclusive = false }
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_home_pixel),
                                            contentDescription = "Home",
                                            modifier = Modifier.size(iconSize),
                                            tint = if (selectedTab == 0) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Home",
                                            fontSize = labelFontSize,
                                            color = if (selectedTab == 0) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                    }

                                    // Songs button
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                selectedTab = 1
                                                if (currentRoute?.destination?.route != "tabs") {
                                                    navController.navigate("tabs") {
                                                        popUpTo("tabs") { inclusive = false }
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_library_pixel),
                                            contentDescription = "Songs",
                                            modifier = Modifier.size(iconSize),
                                            tint = if (selectedTab == 1) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Songs",
                                            fontSize = labelFontSize,
                                            color = if (selectedTab == 1) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                    }

                                    // Gig button
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                selectedTab = 2
                                                if (currentRoute?.destination?.route != "tabs") {
                                                    navController.navigate("tabs") {
                                                        popUpTo("tabs") { inclusive = false }
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_gig_pixel),
                                            contentDescription = "Gig",
                                            modifier = Modifier.size(iconSize),
                                            tint = if (selectedTab == 2) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Gig",
                                            fontSize = labelFontSize,
                                            color = if (selectedTab == 2) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                    }

                                    // Config button
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable {
                                                selectedTab = 3
                                                if (currentRoute?.destination?.route != "tabs") {
                                                    navController.navigate("tabs") {
                                                        popUpTo("tabs") { inclusive = false }
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_config_pixel),
                                            contentDescription = "Config",
                                            modifier = Modifier.size(iconSize),
                                            tint = if (selectedTab == 3) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Config",
                                            fontSize = labelFontSize,
                                            color = if (selectedTab == 3) Color(0xFF43A047) else Color(0xFF9E9E9E)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    containerColor = Color(0xFF121212)
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        // NavHost sempre presente para gerenciar navegação
                        NavHost(
                            navController = navController,
                            startDestination = "tabs"
                        ) {
                            // Rota de tabs
                            composable("tabs") {
                                // Tab content
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        onImportClick = {
                                            filePickerLauncher.launch("*/*")
                                        },
                                        recentSongs = recentSongs,
                                        onSongClick = { songId ->
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        }
                                    )
                                    1 -> LibraryScreen(
                                        songs = songs,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { query ->
                                            libraryViewModel!!.searchSongs(query)
                                        },
                                        onSongClick = { songId ->
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        },
                                        onDeleteSong = { song ->
                                            libraryViewModel!!.deleteSong(song)
                                        },
                                        onGetPlaylistCountForSong = { songId ->
                                            libraryViewModel!!.getPlaylistCountForSong(songId)
                                        },
                                        playlists = playlists,
                                        onAddToPlaylist = { playlistId, songId ->
                                            playlistViewModel.addSongToPlaylist(playlistId, songId)
                                        },
                                        onCreatePlaylistAndAddSong = { name, songId ->
                                            playlistViewModel.createPlaylistAndAddSong(name, songId)
                                        }
                                    )
                                    2 -> GigScreen(
                                        playlists = playlists,
                                        onPlaylistClick = { playlistId ->
                                            navController.navigate("playlist/$playlistId")
                                        },
                                        onCreatePlaylist = { name ->
                                            playlistViewModel.createPlaylist(name)
                                        },
                                        onDeletePlaylist = { playlist ->
                                            playlistViewModel.deletePlaylist(playlist)
                                        }
                                    )
                                    3 -> ConfigScreen()
                                }
                            }

                            // Rota do player
                            composable(
                                route = Screen.Player.route,
                                arguments = listOf(
                                    navArgument("songId") { type = NavType.IntType }
                                )
                            ) { backStackEntry ->
                                val songId = backStackEntry.arguments?.getInt("songId") ?: 0
                                val playingSongs by playlistViewModel.playingSongs.collectAsState()
                                val currentSongIndex by playlistViewModel.currentSongIndex.collectAsState()
                                val playingPlaylistId by playlistViewModel.playingPlaylistId.collectAsState()

                                // Debug: Log playlist playback state
                                LaunchedEffect(playingPlaylistId, playingSongs.size, currentSongIndex) {
                                    android.util.Log.d("MainActivity_DEBUG", "collectAsState values: playingPlaylistId=$playingPlaylistId, songs=${playingSongs.size}, index=$currentSongIndex")
                                }

                                // Check if playlist playback is active (either by ID or by songs list)
                                val hasActivePlaylist = playingPlaylistId != null || playingSongs.isNotEmpty()

                                android.util.Log.d("MainActivity_DEBUG", "Passing to PlayerScreen: hasActivePlaylist=$hasActivePlaylist, playingSongs=${if (hasActivePlaylist) playingSongs.size else "NULL"}, index=${if (hasActivePlaylist) currentSongIndex else "NULL"}")

                                PlayerScreen(
                                    songId = songId,
                                    onBackClick = {
                                        playlistViewModel.stopPlaylistPlayback()
                                        navController.popBackStack()
                                    },
                                    viewModel = libraryViewModel!!,
                                    playlistSongs = if (hasActivePlaylist) playingSongs else null,
                                    currentSongIndex = if (hasActivePlaylist) currentSongIndex else null,
                                    onNextSong = if (hasActivePlaylist) {
                                        {
                                            val nextSongId = playlistViewModel.nextSong()
                                            if (nextSongId != null) {
                                                navController.navigate(Screen.Player.createRoute(nextSongId)) {
                                                    popUpTo(Screen.Player.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    } else null,
                                    onPreviousSong = if (hasActivePlaylist) {
                                        {
                                            val previousSongId = playlistViewModel.previousSong()
                                            if (previousSongId != null) {
                                                navController.navigate(Screen.Player.createRoute(previousSongId)) {
                                                    popUpTo(Screen.Player.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    } else null
                                )
                            }

                            // Rota de detalhes da playlist
                            composable(
                                route = "playlist/{playlistId}",
                                arguments = listOf(
                                    navArgument("playlistId") { type = NavType.IntType }
                                )
                            ) { backStackEntry ->
                                val playlistId = backStackEntry.arguments?.getInt("playlistId") ?: 0
                                val currentPlaylistSongs by playlistViewModel.currentPlaylistSongs.collectAsState()
                                val currentPlaylist = playlists.find { it.id == playlistId }
                                val scope = rememberCoroutineScope()

                                // Load playlist songs
                                LaunchedEffect(playlistId) {
                                    playlistViewModel.loadPlaylistSongs(playlistId)
                                }

                                PlaylistDetailScreen(
                                    playlistName = currentPlaylist?.name ?: "Playlist",
                                    songs = currentPlaylistSongs,
                                    allSongs = songs,
                                    onBackClick = {
                                        navController.popBackStack()
                                    },
                                    onAddSong = { song ->
                                        playlistViewModel.addSongToPlaylist(playlistId, song.id)
                                    },
                                    onAddMultipleSongs = { songList ->
                                        playlistViewModel.addMultipleSongsToPlaylist(playlistId, songList.map { it.id })
                                    },
                                    onRemoveSong = { song ->
                                        playlistViewModel.removeSongFromPlaylist(playlistId, song.id)
                                    },
                                    onPlaySong = { songId ->
                                        // Find song index in playlist
                                        val songIndex = currentPlaylistSongs.indexOfFirst { it.id == songId }
                                        if (songIndex != -1) {
                                            playlistViewModel.startPlaylistPlayback(playlistId, currentPlaylistSongs, songIndex)
                                        }
                                        // Navigate after allowing StateFlow to propagate and emit
                                        scope.launch {
                                            kotlinx.coroutines.delay(100)
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        }
                                    },
                                    onPlayAll = {
                                        // Play first song in playlist
                                        if (currentPlaylistSongs.isNotEmpty()) {
                                            android.util.Log.d("PlayAll_DEBUG", "onPlayAll clicked: currentPlaylistSongs.size=${currentPlaylistSongs.size}, playlistId=$playlistId")
                                            playlistViewModel.startPlaylistPlayback(playlistId, currentPlaylistSongs, 0)
                                            android.util.Log.d("PlayAll_DEBUG", "startPlaylistPlayback called, navigating after delay")
                                            // Navigate after allowing StateFlow to propagate
                                            scope.launch {
                                                kotlinx.coroutines.delay(200)
                                                android.util.Log.d("PlayAll_DEBUG", "Now navigating to player")
                                                navController.navigate(Screen.Player.createRoute(currentPlaylistSongs.first().id))
                                            }
                                        }
                                    },
                                    onReorder = { newOrder ->
                                        playlistViewModel.reorderSongs(playlistId, newOrder)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleFileImport(content: String) {
        try {
            val parser = ChordProParser()
            val song = parser.parse(content)

            // Check if ViewModel is ready
            if (libraryViewModel == null) {
                Toast.makeText(
                    this,
                    "Import failed: App not ready, please try again",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            libraryViewModel!!.importSong(
                title = song.title,
                artist = song.artist,
                chordProContent = content
            )
            Toast.makeText(
                this,
                "Song imported: ${song.title}",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Import failed: ${e.message ?: "Unknown error"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
