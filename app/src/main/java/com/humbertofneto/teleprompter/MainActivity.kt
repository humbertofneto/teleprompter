package com.humbertofneto.teleprompter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.humbertofneto.teleprompter.navigation.Screen
import com.humbertofneto.teleprompter.parser.ChordProParser
import com.humbertofneto.teleprompter.ui.LibraryScreen
import com.humbertofneto.teleprompter.ui.PlayerScreen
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
                val searchQuery by libraryViewModel.searchQuery.collectAsState()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF121212))
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Library.route
                    ) {
                        composable(Screen.Library.route) {
                            LibraryScreen(
                                songs = songs,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { query ->
                                    libraryViewModel.searchSongs(query)
                                },
                                onSongClick = { songId ->
                                    navController.navigate(Screen.Player.createRoute(songId))
                                },
                                onImportClick = {
                                    filePickerLauncher.launch("*/*")
                                },
                                onAddSampleClick = {
                                    libraryViewModel.addSampleSong()
                                },
                                onDeleteSong = { song ->
                                    libraryViewModel.deleteSong(song)
                                }
                            )
                        }

                        composable(
                            route = Screen.Player.route,
                            arguments = listOf(
                                navArgument("songId") { type = NavType.IntType }
                            )
                        ) { backStackEntry ->
                            val songId = backStackEntry.arguments?.getInt("songId") ?: 0
                            PlayerScreen(
                                songId = songId,
                                onBackClick = { navController.popBackStack() }
                            )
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
