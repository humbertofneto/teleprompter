package com.humbertofneto.teleprompter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

class MainActivity : ComponentActivity() {

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            contentResolver.openInputStream(it)?.use { inputStream ->
                val content = inputStream.bufferedReader().use { it.readText() }
                handleFileImport(content)
            }
        }
    }

    private lateinit var libraryViewModel: LibraryViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TeleprompterTheme {
                libraryViewModel = viewModel()
                val playlistViewModel: PlaylistViewModel = viewModel()
                val navController = rememberNavController()
                val songs by libraryViewModel.songs.collectAsState()
                val recentSongs by libraryViewModel.recentSongs.collectAsState()
                val searchQuery by libraryViewModel.searchQuery.collectAsState()
                val playlists by playlistViewModel.playlists.collectAsState()

                var selectedTab by remember { mutableStateOf(0) }
                val currentRoute by navController.currentBackStackEntryAsState()

                // Hide bottom nav when in Player screen
                val showBottomNav = currentRoute?.destination?.route != Screen.Player.route

                Scaffold(
                    bottomBar = {
                        if (showBottomNav) {
                            NavigationBar(
                                containerColor = Color(0xFF1E1E1E)
                            ) {
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_home_pixel),
                                            contentDescription = "Home"
                                        )
                                    },
                                    label = { Text("Home") },
                                    selected = selectedTab == 0,
                                    onClick = {
                                        selectedTab = 0
                                        if (currentRoute?.destination?.route != "tabs") {
                                            navController.navigate("tabs") {
                                                popUpTo("tabs") { inclusive = false }
                                            }
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_library_pixel),
                                            contentDescription = "Songs"
                                        )
                                    },
                                    label = { Text("Songs") },
                                    selected = selectedTab == 1,
                                    onClick = {
                                        selectedTab = 1
                                        if (currentRoute?.destination?.route != "tabs") {
                                            navController.navigate("tabs") {
                                                popUpTo("tabs") { inclusive = false }
                                            }
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_gig_pixel),
                                            contentDescription = "Gig"
                                        )
                                    },
                                    label = { Text("Gig") },
                                    selected = selectedTab == 2,
                                    onClick = {
                                        selectedTab = 2
                                        if (currentRoute?.destination?.route != "tabs") {
                                            navController.navigate("tabs") {
                                                popUpTo("tabs") { inclusive = false }
                                            }
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_config_pixel),
                                            contentDescription = "Config"
                                        )
                                    },
                                    label = { Text("Config") },
                                    selected = selectedTab == 3,
                                    onClick = {
                                        selectedTab = 3
                                        if (currentRoute?.destination?.route != "tabs") {
                                            navController.navigate("tabs") {
                                                popUpTo("tabs") { inclusive = false }
                                            }
                                        }
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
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
                                            libraryViewModel.searchSongs(query)
                                        },
                                        onSongClick = { songId ->
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        },
                                        onAddSampleClick = {
                                            libraryViewModel.addSampleSong()
                                        },
                                        onDeleteSong = { song ->
                                            libraryViewModel.deleteSong(song)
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

                                PlayerScreen(
                                    songId = songId,
                                    onBackClick = {
                                        playlistViewModel.stopPlaylistPlayback()
                                        navController.popBackStack()
                                    },
                                    viewModel = libraryViewModel,
                                    playlistSongs = if (playingPlaylistId != null) playingSongs else null,
                                    currentSongIndex = if (playingPlaylistId != null) currentSongIndex else null,
                                    onNextSong = if (playingPlaylistId != null) {
                                        {
                                            val nextSongId = playlistViewModel.nextSong()
                                            if (nextSongId != null) {
                                                navController.navigate(Screen.Player.createRoute(nextSongId)) {
                                                    popUpTo(Screen.Player.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    } else null,
                                    onPreviousSong = if (playingPlaylistId != null) {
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
                                        navController.navigate(Screen.Player.createRoute(songId))
                                    },
                                    onPlayAll = {
                                        // Play first song in playlist
                                        if (currentPlaylistSongs.isNotEmpty()) {
                                            playlistViewModel.startPlaylistPlayback(playlistId, currentPlaylistSongs, 0)
                                            navController.navigate(Screen.Player.createRoute(currentPlaylistSongs.first().id))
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
            libraryViewModel.importSong(
                title = song.title,
                artist = song.artist,
                chordProContent = content
            )
        } catch (e: Exception) {
            // TODO: Show error message
        }
    }
}
