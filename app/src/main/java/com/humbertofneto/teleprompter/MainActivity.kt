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
                val navController = rememberNavController()
                val songs by libraryViewModel.songs.collectAsState()
                val recentSongs by libraryViewModel.recentSongs.collectAsState()
                val searchQuery by libraryViewModel.searchQuery.collectAsState()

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
                                    icon = { Text("🏠", fontSize = 20.sp) },
                                    label = { Text("Home") },
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = { Text("📚", fontSize = 20.sp) },
                                    label = { Text("Songs") },
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = { Text("🎸", fontSize = 20.sp) },
                                    label = { Text("Gig") },
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF43A047),
                                        selectedTextColor = Color(0xFF43A047),
                                        unselectedIconColor = Color(0xFF9E9E9E),
                                        unselectedTextColor = Color(0xFF9E9E9E),
                                        indicatorColor = Color(0xFF2E2E2E)
                                    )
                                )
                                NavigationBarItem(
                                    icon = { Text("⚙️", fontSize = 20.sp) },
                                    label = { Text("Config") },
                                    selected = selectedTab == 3,
                                    onClick = { selectedTab = 3 },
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
                        // Show tab content or navigation
                        if (currentRoute?.destination?.route == Screen.Player.route) {
                            // Deep navigation (Player screen)
                            NavHost(
                                navController = navController,
                                startDestination = Screen.Library.route
                            ) {
                                composable(Screen.Library.route) { }
                                composable(
                                    route = Screen.Player.route,
                                    arguments = listOf(
                                        navArgument("songId") { type = NavType.IntType }
                                    )
                                ) { backStackEntry ->
                                    val songId = backStackEntry.arguments?.getInt("songId") ?: 0
                                    PlayerScreen(
                                        songId = songId,
                                        onBackClick = {
                                            navController.popBackStack()
                                            selectedTab = 1 // Return to Songs tab
                                        },
                                        viewModel = libraryViewModel
                                    )
                                }
                            }
                        } else {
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
                                    }
                                )
                                2 -> GigScreen()
                                3 -> ConfigScreen()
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
