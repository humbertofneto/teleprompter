package com.humbertofneto.teleprompter

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        var successCount = 0
        var failCount = 0

        uris.forEach { uri ->
            contentResolver.openInputStream(uri)?.use { inputStream ->
                // ✅ Try UTF-8 first (most common)
                var content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                
                // ✅ VALIDATION: Check for corrupted characters (� = U+FFFD replacement char)
                if (content.contains('\uFFFD')) {
                    android.util.Log.w("ENCODING", "⚠️ Detected corrupted characters with UTF-8, trying alternative encodings...")
                    android.util.Log.d("ENCODING", "First 200 chars: ${content.take(200)}")
                    
                    // Try alternative encodings (common for Portuguese files from Windows)
                    val fallbackContent = tryAlternativeEncodings(uri)
                    if (fallbackContent != null) {
                        android.util.Log.i("ENCODING", "✅ Successfully recovered using alternative encoding")
                        content = fallbackContent
                    } else {
                        android.util.Log.e("ENCODING", "❌ Could not recover - file will import with corrupted characters")
                    }
                } else {
                    android.util.Log.d("ENCODING", "✅ UTF-8 encoding validated successfully")
                }
                
                val success = handleFileImport(content)
                if (success) successCount++ else failCount++
            }
        }

        // Show single consolidated message after all imports
        val message = when {
            successCount > 0 && failCount == 0 -> {
                val songWord = if (successCount == 1) "song" else "songs"
                "$successCount $songWord imported"
            }
            successCount > 0 && failCount > 0 -> "$successCount ok, $failCount failed"
            else -> "Import failed"
        }
        // Trigger message callback
        onImportMessage?.invoke(message)
    }

    private var onImportMessage: ((String) -> Unit)? = null

    private lateinit var libraryViewModel: LibraryViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        // ✅ CRITICAL: Force UTF-8 as default charset for the entire JVM
        // This ensures all String operations use UTF-8 encoding
        System.setProperty("file.encoding", "UTF-8")
        // Force reload of default charset
        java.nio.charset.Charset.defaultCharset()
        android.util.Log.d("ENCODING", "✅ JVM default charset: ${java.nio.charset.Charset.defaultCharset()}")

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

                var selectedTab by remember { mutableIntStateOf(0) }
                val currentRoute by navController.currentBackStackEntryAsState()

                // Detect landscape orientation
                val configuration = LocalConfiguration.current
                val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

                // Message notification state
                @Suppress("SpellCheckingInspection")
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                // Set callback to show import messages
                DisposableEffect(Unit) {
                    onImportMessage = { message ->
                        scope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                    onDispose {
                        onImportMessage = null
                    }
                }

                // Hide bottom nav when in Player screen or in landscape orientation
                val showBottomNav = currentRoute?.destination?.route?.startsWith("player/") != true

                Scaffold(
                    bottomBar = {
                        if (showBottomNav && !isLandscape) {
                            @Suppress("UnusedBoxWithConstraintsScope")
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E1E1E))
                            ) {
                                // Adapt to screen size (landscape is always false here due to line 109)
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
                    snackbarHost = {
                        // Center the custom-styled Snackbar on screen
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            // Use same values as PlayerScreen overlays for consistency
                            val overlayTextSize = if (isLandscape) 18.sp else 24.sp
                            val overlayPaddingHorizontal = if (isLandscape) 24.dp else 32.dp
                            val overlayPaddingVertical = if (isLandscape) 12.dp else 16.dp

                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = Color(0x6643A047),  // Transparent green (40% opacity)
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = overlayPaddingHorizontal, vertical = overlayPaddingVertical)
                                ) {
                                    Text(
                                        text = data.visuals.message,
                                        fontSize = overlayTextSize,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    },
                    containerColor = Color(0xFF121212)
                ) { paddingValues ->
                    Box(modifier = Modifier.padding(paddingValues)) {
                        // NavHost for managing navigation
                        NavHost(
                            navController = navController,
                            startDestination = "tabs"
                        ) {
                            // Rota de tabs
                            @OptIn(ExperimentalFoundationApi::class)
                            composable("tabs") {
                                // HorizontalPager for swipe navigation between tabs
                                val pagerState = rememberPagerState(
                                    initialPage = selectedTab,
                                    pageCount = { 4 }
                                )

                                // Sync selectedTab changes (from bottom nav clicks) to pagerState
                                LaunchedEffect(selectedTab) {
                                    if (pagerState.currentPage != selectedTab) {
                                        pagerState.animateScrollToPage(selectedTab)
                                    }
                                }

                                // Sync pagerState changes (from swipes) to selectedTab
                                LaunchedEffect(pagerState.currentPage) {
                                    if (selectedTab != pagerState.currentPage) {
                                        selectedTab = pagerState.currentPage
                                    }
                                }

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                    userScrollEnabled = true  // Enable swipe gestures
                                ) { page ->
                                    when (page) {
                                    0 -> HomeScreen(
                                        onImportClick = {
                                            filePickerLauncher.launch("*/*")
                                        },
                                        recentSongs = recentSongs,
                                        onSongClick = { songId ->
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        },
                                        selectedTab = selectedTab,
                                        onTabChange = { newTab -> selectedTab = newTab }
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
                                        onDeleteSong = { song ->
                                            libraryViewModel.deleteSong(song)
                                        },
                                        onGetPlaylistCountForSong = { songId ->
                                            libraryViewModel.getPlaylistCountForSong(songId)
                                        },
                                        playlists = playlists,
                                        onAddToPlaylist = { playlistId, songId ->
                                            playlistViewModel.addSongToPlaylist(playlistId, songId)
                                        },
                                        onCreatePlaylistAndAddSong = { name, songId ->
                                            playlistViewModel.createPlaylistAndAddSong(name, songId)
                                        },
                                        onEditSong = { songId ->
                                            navController.navigate(Screen.EditSong.createRoute(songId))
                                        },
                                        selectedTab = selectedTab,
                                        onTabChange = { newTab -> selectedTab = newTab }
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
                                        },
                                        onGetPlaylistSongCount = { playlistId ->
                                            playlistViewModel.getPlaylistSongsFlow(playlistId).map { it.size }
                                        },
                                        selectedTab = selectedTab,
                                        onTabChange = { newTab -> selectedTab = newTab }
                                    )
                                        3 -> ConfigScreen()
                                    }
                                }
                            }

                            // Rota do player
                            composable(
                                route = Screen.Player.route + "?playlistId={playlistId}",
                                arguments = listOf(
                                    navArgument("songId") { type = NavType.IntType },
                                    navArgument("playlistId") {
                                        type = NavType.IntType
                                        defaultValue = -1
                                    }
                                )
                            ) { backStackEntry ->
                                val songId = backStackEntry.arguments?.getInt("songId") ?: 0
                                val playlistIdFromNav = backStackEntry.arguments?.getInt("playlistId")?.takeIf { it != -1 }

                                // Get playlist songs directly when playlistId is provided
                                val playlistSongsForNav by remember(playlistIdFromNav) {
                                    if (playlistIdFromNav != null) {
                                        playlistViewModel.getPlaylistSongsFlow(playlistIdFromNav)
                                    } else {
                                        flowOf(emptyList())
                                    }
                                }.collectAsState(initial = emptyList())

                                val currentSongIndex = remember(playlistSongsForNav, songId) {
                                    playlistSongsForNav.indexOfFirst { it.id == songId }.takeIf { it >= 0 } ?: 0
                                }

                                // Get playlist name
                                val allPlaylists by playlistViewModel.playlists.collectAsState()
                                val currentPlaylist = remember(allPlaylists, playlistIdFromNav) {
                                    if (playlistIdFromNav != null) {
                                        allPlaylists.find { it.id == playlistIdFromNav }
                                    } else null
                                }

                                PlayerScreen(
                                    songId = songId,
                                    onBackClick = {
                                        playlistViewModel.stopPlaylistPlayback()
                                        navController.popBackStack()
                                    },
                                    viewModel = libraryViewModel,
                                    playlistSongs = if (playlistIdFromNav != null) playlistSongsForNav else null,
                                    currentSongIndex = if (playlistIdFromNav != null) currentSongIndex else null,
                                    onNextSong = if (playlistIdFromNav != null && playlistSongsForNav.isNotEmpty()) {
                                        {
                                            if (currentSongIndex < playlistSongsForNav.size - 1) {
                                                val nextSongId = playlistSongsForNav[currentSongIndex + 1].id
                                                navController.navigate("player/${nextSongId}?playlistId=$playlistIdFromNav") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    } else null,
                                    onPreviousSong = if (playlistIdFromNav != null && playlistSongsForNav.isNotEmpty()) {
                                        {
                                            if (currentSongIndex > 0) {
                                                val prevSongId = playlistSongsForNav[currentSongIndex - 1].id
                                                navController.navigate("player/${prevSongId}?playlistId=$playlistIdFromNav") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    } else null,
                                    playlistName = currentPlaylist?.name,
                                    onEditSong = { editSongId ->
                                        navController.navigate(Screen.EditSong.createRoute(editSongId))
                                    }
                                )
                            }

                            // Playlist detail route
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
                                            navController.navigate("player/${songId}?playlistId=$playlistId")
                                        } else {
                                            navController.navigate(Screen.Player.createRoute(songId))
                                        }
                                    },
                                    onPlayAll = {
                                        // Play first song in playlist
                                        if (currentPlaylistSongs.isNotEmpty()) {
                                            playlistViewModel.startPlaylistPlayback(playlistId, currentPlaylistSongs, 0)
                                            navController.navigate("player/${currentPlaylistSongs.first().id}?playlistId=$playlistId")
                                        }
                                    },
                                    onReorder = { newOrder ->
                                        playlistViewModel.reorderSongs(playlistId, newOrder)
                                    }
                                )
                            }

                            // Edit song route
                            composable(
                                route = Screen.EditSong.route,
                                arguments = listOf(
                                    navArgument("songId") { type = NavType.IntType }
                                )
                            ) { backStackEntry ->
                                val songId = backStackEntry.arguments?.getInt("songId") ?: 0
                                EditSongScreen(
                                    songId = songId,
                                    onBackClick = { navController.popBackStack() },
                                    viewModel = libraryViewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Try to read file with alternative encodings if UTF-8 fails
     * Common encodings for Portuguese files from Windows systems
     */
    private fun tryAlternativeEncodings(uri: android.net.Uri): String? {
        val encodings = listOf(
            java.nio.charset.Charset.forName("Windows-1252"),  // Most common for Windows PT-BR files
            java.nio.charset.Charset.forName("ISO-8859-1"),    // Latin-1 (fallback)
            java.nio.charset.Charset.forName("CP1252")         // Windows Western European
        )
        
        for (charset in encodings) {
            try {
                contentResolver.openInputStream(uri)?.use { stream ->
                    val content = stream.bufferedReader(charset).readText()
                    // Check if this encoding worked (no replacement characters)
                    if (!content.contains('\uFFFD')) {
                        android.util.Log.i("ENCODING", "✅ Success with charset: ${charset.name()}")
                        return content
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ENCODING", "Failed with ${charset.name()}: ${e.message}")
                continue
            }
        }
        
        return null
    }

    private fun handleFileImport(content: String): Boolean {
        return try {
            val parser = ChordProParser()
            val song = parser.parse(content)

            // Check if ViewModel is initialized (defensive check)
            if (!::libraryViewModel.isInitialized) {
                return false
            }

            libraryViewModel.importSong(
                title = song.title,
                artist = song.artist,
                chordProContent = content
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
