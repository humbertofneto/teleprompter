package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.database.Playlist
import kotlinx.coroutines.launch

@Composable
fun GigScreen(
    playlists: List<Playlist>,
    onPlaylistClick: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onGetPlaylistSongCount: (Int) -> kotlinx.coroutines.flow.Flow<Int> = { kotlinx.coroutines.flow.flowOf(0) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // App Header - Hide in landscape
        if (!isLandscape) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GigScroll",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF43A047)
                )
            }
        }

        // Content
        if (playlists.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No Playlists Yet",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Create your first gig playlist",
                        fontSize = 14.sp,
                        color = Color(0xFF9E9E9E)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047)
                        )
                    ) {
                        Text("+ Create Playlist")
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isSmallScreen = maxWidth < 400.dp
                val padding = if (isLandscape) 8.dp else if (isSmallScreen) 12.dp else 16.dp
                val titleSize = if (isLandscape) 14.sp else if (isSmallScreen) 18.sp else 20.sp
                val subtitleSize = if (isLandscape) 10.sp else if (isSmallScreen) 12.sp else 14.sp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header with count - Compact in landscape
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .padding(padding)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                if (!isLandscape) {
                                    Text(
                                        text = "My Gigs",
                                        fontSize = titleSize,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = "${playlists.size} playlists",
                                    fontSize = subtitleSize,
                                    color = Color(0xFF9E9E9E)
                                )
                            }
                        }
                    }

                    // Playlist list - Grid in landscape, List in portrait
                    if (isLandscape) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(padding),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(playlists) { playlist ->
                                PlaylistItem(
                                    playlist = playlist,
                                    onClick = { onPlaylistClick(playlist.id) },
                                    onDelete = { handleDeletePlaylist(playlist) },
                                    isCompact = true
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(padding)
                        ) {
                            items(playlists) { playlist ->
                                PlaylistItem(
                                    playlist = playlist,
                                    onClick = { onPlaylistClick(playlist.id) },
                                    onDelete = { handleDeletePlaylist(playlist) },
                                    isCompact = isSmallScreen
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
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
            containerColor = Color(0xFF1E1E1E),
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
}

@Composable
fun PlaylistItem(
    playlist: Playlist,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    isCompact: Boolean = false
) {
    val cardPadding = if (isCompact) 8.dp else 16.dp
    val titleSize = if (isCompact) 12.sp else 18.sp
    val subtitleSize = if (isCompact) 10.sp else 12.sp
    val iconSize = if (isCompact) 24.dp else 32.dp
    val iconFontSize = if (isCompact) 14.sp else 18.sp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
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

            // Delete button
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(iconSize)
            ) {
                Text(
                    text = "✕",
                    fontSize = iconFontSize,
                    color = Color(0xFFE57373)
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            BoxWithConstraints {
                val titleSize = if (maxWidth < 360.dp) 16.sp else 18.sp
                Text("Create Playlist", color = Color.White, fontSize = titleSize)
            }
        },
        text = {
            BoxWithConstraints {
                val isSmallScreen = maxWidth < 360.dp
                val textSize = if (isSmallScreen) 12.sp else 14.sp

                Column {
                    Text("Enter playlist name:", color = Color.White, fontSize = textSize)
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    placeholder = { Text("e.g., Friday Night Show", color = Color(0xFF757575)) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF2E2E2E),
                        unfocusedContainerColor = Color(0xFF2E2E2E),
                        cursorColor = Color(0xFF43A047),
                        focusedIndicatorColor = Color(0xFF43A047),
                        unfocusedIndicatorColor = Color(0xFF616161)
                    )
                )
                }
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
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF9E9E9E))
            }
        }
    )
}

// Keep old name for backward compatibility
@Composable
fun SetlistScreen() = GigScreen(emptyList(), {}, {}, {})
