package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import com.humbertofneto.teleprompter.database.Playlist
import com.humbertofneto.teleprompter.ui.components.LandscapeTabRow
import kotlinx.coroutines.launch

@Composable
fun GigScreen(
    playlists: List<Playlist>,
    onPlaylistClick: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onGetPlaylistSongCount: (Int) -> kotlinx.coroutines.flow.Flow<Int> = { kotlinx.coroutines.flow.flowOf(0) },
    selectedTab: Int = 2,
    onTabChange: (Int) -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var playlistToDelete by remember { mutableStateOf<Pair<Playlist, Int>?>(null) }
    val scope = rememberCoroutineScope()

    fun handleDeletePlaylist(playlist: Playlist) {
        scope.launch {
            onGetPlaylistSongCount(playlist.id).collect { count ->
                if (count > 0) {
                    // Has songs - show confirmation dialog
                    playlistToDelete = Pair(playlist, count)
                    showDeleteConfirmDialog = true
                } else {
                    // Empty playlist - delete immediately
                    onDeletePlaylist(playlist)
                }
            }
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // RESPONSIVE SIZING - Calculate based on actual screen width
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = maxWidth

        // Base size calculation - similar to LibraryScreen
        val baseFontPx = (screenWidth.value / 25).coerceIn(14f, 20f)

        // Responsive sizes
        val appHeaderPadding = if (isLandscape) 8.dp else 16.dp
        val appHeaderSize = (baseFontPx * 1.4f).sp

        // Playlist item responsive sizes
        val playlistTitleSize = baseFontPx.sp
        val playlistSubtitleSize = (baseFontPx * 0.75f).sp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // App Header - smaller in landscape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(appHeaderPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "GigScroll",
                fontSize = appHeaderSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF43A047)
            )
        }

        // Content - takes remaining space
        Box(modifier = Modifier.weight(1f)) {
            if (playlists.isEmpty()) {
                // Empty state - responsive
                val emptyPadding = if (isLandscape) 16.dp else 32.dp
                val emptyTitleSize = if (isLandscape) 16.sp else 20.sp
                val emptyTextSize = if (isLandscape) 12.sp else 14.sp
                val emptySpacerSmall = if (isLandscape) 4.dp else 8.dp
                val emptySpacerLarge = if (isLandscape) 12.dp else 24.dp
                val buttonTextSize = if (isLandscape) 12.sp else 14.sp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(emptyPadding),
                    contentAlignment = Alignment.Center
                ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No Playlists Yet",
                        fontSize = emptyTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(emptySpacerSmall))
                    Text(
                        text = "Create your first gig playlist",
                        fontSize = emptyTextSize,
                        color = Color(0xFF9E9E9E)
                    )
                    Spacer(modifier = Modifier.height(emptySpacerLarge))
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047)
                        )
                    ) {
                        Text("+ Create Playlist", fontSize = buttonTextSize)
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isSmallScreen = maxWidth < 400.dp
                val padding = if (isLandscape) 8.dp else if (isSmallScreen) 12.dp else 16.dp
                val titleSize = if (isLandscape) 16.sp else if (isSmallScreen) 18.sp else 20.sp
                val subtitleSize = if (isLandscape) 12.sp else if (isSmallScreen) 12.sp else 14.sp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header with count - inline in landscape
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .padding(padding)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "My Gigs",
                                fontSize = titleSize,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "- ${playlists.size} playlists",
                                fontSize = subtitleSize,
                                color = Color(0xFF9E9E9E)
                            )
                        }
                    }

                    // Playlist list
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(padding)
                    ) {
                        items(playlists) { playlist ->
                            PlaylistItem(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist.id) },
                                onDelete = { handleDeletePlaylist(playlist) },
                                isSmallScreen = isSmallScreen,
                                isLandscape = isLandscape,
                                titleSize = playlistTitleSize,
                                subtitleSize = playlistSubtitleSize
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    // Create button (bottom) - Responsive
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .padding(
                                start = padding,
                                end = padding,
                                top = padding,
                                bottom = if (isSmallScreen) 16.dp else 20.dp
                            )
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isSmallScreen) 44.dp else 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF43A047)
                            )
                        ) {
                            Text("+ Create Playlist", fontSize = if (isSmallScreen) 14.sp else 16.sp)
                        }
                    }
                }
            }
        }  // End else
        }  // End weight(1f) Box

        // Landscape Tab Row - Bottom
        if (isLandscape) {
            LandscapeTabRow(selectedTab = selectedTab, onTabChange = onTabChange)
        }
    }

    // Create Playlist Dialog
    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog && playlistToDelete != null) {
        val (playlist, songCount) = playlistToDelete!!
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmDialog = false
                playlistToDelete = null
            },
            modifier = Modifier.widthIn(max = 320.dp),
            containerColor = Color(0xE61E1E1E),
            shape = RoundedCornerShape(16.dp),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Delete Playlist?", color = Color.White) },
            text = {
                Text(
                    "\"${playlist.name}\" has $songCount song${if (songCount > 1) "s" else ""}. Are you sure you want to delete it?",
                    color = Color.White
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePlaylist(playlist)
                        showDeleteConfirmDialog = false
                        playlistToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE57373)
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        playlistToDelete = null
                    }
                ) {
                    Text("Cancel", color = Color(0xFF9E9E9E))
                }
            }
        )
    }
    } // Close BoxWithConstraints
}

@Composable
fun PlaylistItem(
    playlist: Playlist,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    isSmallScreen: Boolean = false,
    isLandscape: Boolean = false,
    titleSize: TextUnit,
    subtitleSize: TextUnit
) {
    val cardPadding = if (isSmallScreen || isLandscape) 10.dp else 16.dp
    val iconSize = if (isSmallScreen || isLandscape) 28.dp else 32.dp
    val iconFontSize = if (isSmallScreen || isLandscape) 14.sp else 18.sp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xE61E1E1E)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLandscape) {
                // LANDSCAPE: Single line - "Name - Tap to view songs" (gray subtitle)
                Text(
                    text = buildAnnotatedString {
                        // Playlist name in bold white
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                            append(playlist.name)
                        }
                        // Separator and subtitle in gray
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFF9E9E9E))) {
                            append(" - Tap to view songs")
                        }
                    },
                    fontSize = titleSize,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // PORTRAIT: Multi-line layout
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to view songs",
                        fontSize = subtitleSize,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }

            // Delete button (trash icon - outlined)
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(iconSize)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete playlist",
                    tint = Color(0xFFE57373),
                    modifier = Modifier.fillMaxSize(0.7f)
                )
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }

    BoxWithConstraints {
        val isSmallScreen = maxWidth < 360.dp
        val titleSize = if (isSmallScreen) 16.sp else 18.sp
        val textSize = if (isSmallScreen) 12.sp else 14.sp
        val placeholderText = if (isSmallScreen) "e.g., Friday Night" else "e.g., Friday Night Show"
        val buttonTextSize = if (isSmallScreen) 12.sp else 14.sp

        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.widthIn(max = 320.dp),
            containerColor = Color(0xE61E1E1E),
            shape = RoundedCornerShape(16.dp),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Create Playlist", fontSize = titleSize, color = Color.White) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Enter playlist name:", fontSize = textSize, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        placeholder = { Text(placeholderText, fontSize = textSize, color = Color(0xFF757575)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF2E2E2E),
                            unfocusedContainerColor = Color(0xFF2E2E2E),
                            cursorColor = Color(0xFF43A047),
                            focusedIndicatorColor = Color(0xFF43A047),
                            unfocusedIndicatorColor = Color(0xFF616161)
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = textSize)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedName = playlistName.trim()
                        if (trimmedName.isNotBlank()) onCreate(trimmedName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF43A047)
                    )
                ) {
                    Text("Create", fontSize = buttonTextSize)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", fontSize = buttonTextSize, color = Color(0xFF9E9E9E))
                }
            }
        )
    }
}

// Keep old name for backward compatibility
@Composable
fun SetlistScreen(
    playlists: List<Playlist> = emptyList(),
    onPlaylistClick: (Int) -> Unit = {},
    onCreatePlaylist: (String) -> Unit = {},
    onDeletePlaylist: (Playlist) -> Unit = {},
    onGetPlaylistSongCount: (Int) -> kotlinx.coroutines.flow.Flow<Int> = { kotlinx.coroutines.flow.flowOf(0) },
    selectedTab: Int = 2,
    onTabChange: (Int) -> Unit = {}
) = GigScreen(
    playlists = playlists,
    onPlaylistClick = onPlaylistClick,
    onCreatePlaylist = onCreatePlaylist,
    onDeletePlaylist = onDeletePlaylist,
    onGetPlaylistSongCount = onGetPlaylistSongCount,
    selectedTab = selectedTab,
    onTabChange = onTabChange
)
