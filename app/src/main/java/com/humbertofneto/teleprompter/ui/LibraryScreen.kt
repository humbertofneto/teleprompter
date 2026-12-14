package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.database.Playlist

@Composable
fun LibraryScreen(
    songs: List<Song>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSongClick: (Int) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onGetPlaylistCountForSong: suspend (Int) -> Int = { 0 },
    playlists: List<Playlist> = emptyList(),
    onAddToPlaylist: (Int, Int) -> Unit = { _, _ -> },
    onCreatePlaylistAndAddSong: (String, Int) -> Unit = { _, _ -> }
) {
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Pair<Song, Int>?>(null) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    val scope = rememberCoroutineScope()

    fun handleDeleteClick(song: Song) {
        scope.launch {
            val playlistCount = onGetPlaylistCountForSong(song.id)
            if (playlistCount > 0) {
                // Store song + count together atomically
                deleteCandidate = Pair(song, playlistCount)
                showDeleteConfirmDialog = true
            } else {
                onDeleteSong(song)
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

        // Library info bar - Compact in landscape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(
                    start = if (isLandscape) 8.dp else 16.dp,
                    end = if (isLandscape) 8.dp else 16.dp,
                    bottom = if (isLandscape) 8.dp else 16.dp,
                    top = if (isLandscape) 8.dp else 0.dp
                )
        ) {
            Column {
                if (!isLandscape) {
                    Text(
                        text = "My Library",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = "${songs.size} songs",
                    fontSize = if (isLandscape) 12.sp else 14.sp,
                    color = Color(0xFF9E9E9E)
                )
            }
        }

        // Search bar - Compact in landscape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isLandscape) 8.dp else 16.dp)
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search songs...", color = Color(0xFF9E9E9E)) },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF1E1E1E),
                    unfocusedContainerColor = Color(0xFF1E1E1E),
                    disabledContainerColor = Color(0xFF1E1E1E),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF43A047),
                    focusedIndicatorColor = Color(0xFF43A047),
                    unfocusedIndicatorColor = Color(0xFF616161)
                ),
                singleLine = true
            )
        }

        // Songs list
        if (songs.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No songs yet",
                        fontSize = 20.sp,
                        color = Color(0xFF9E9E9E)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Go to Home to import songs",
                        fontSize = 14.sp,
                        color = Color(0xFF616161)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                items(songs) { song ->
                    SongItem(
                        song = song,
                        onClick = { onSongClick(song.id) },
                        onLongClick = {
                            selectedSong = song
                            showAddToPlaylistDialog = true
                        },
                        onDeleteClick = { handleDeleteClick(song) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    // Add to Playlist Dialog
    if (showAddToPlaylistDialog && selectedSong != null) {
        AddToPlaylistDialog(
            song = selectedSong!!,
            playlists = playlists,
            onDismiss = { showAddToPlaylistDialog = false },
            onAddToPlaylist = { playlistId ->
                onAddToPlaylist(playlistId, selectedSong!!.id)
                showAddToPlaylistDialog = false
            },
            onCreatePlaylistAndAddSong = { name ->
                onCreatePlaylistAndAddSong(name, selectedSong!!.id)
                showAddToPlaylistDialog = false
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        deleteCandidate?.let { (song, playlistCount) ->
            AlertDialog(
                onDismissRequest = {
                    showDeleteConfirmDialog = false
                    deleteCandidate = null
                },
                title = { Text("Delete Song?", color = Color.White) },
                text = {
                    Text(
                        "This song is in $playlistCount playlist${if (playlistCount > 1) "s" else ""}. " +
                        "Deleting it will remove it from all playlists. Continue?",
                        color = Color.White
                    )
                },
                containerColor = Color(0xFF1E1E1E),
                titleContentColor = Color.White,
                textContentColor = Color.White,
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteSong(song)
                            showDeleteConfirmDialog = false
                            deleteCandidate = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE57373)
                        )
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showDeleteConfirmDialog = false
                        deleteCandidate = null
                    }) {
                        Text("Cancel", color = Color(0xFF9E9E9E))
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    song: Song,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = song.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (song.artist != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = song.artist,
                        fontSize = 14.sp,
                        color = Color(0xFF9E9E9E)
                    )
                }
                if (song.key != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Key: ${song.key}",
                        fontSize = 12.sp,
                        color = Color(0xFF43A047)
                    )
                }
            }

            // Delete button
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(32.dp)
            ) {
                Text(
                    text = "✕",
                    fontSize = 18.sp,
                    color = Color(0xFFE57373)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onAddToPlaylist: (Int) -> Unit,
    onCreatePlaylistAndAddSong: (String) -> Unit
) {
    var newPlaylistName by remember { mutableStateOf("") }
    var showCreateField by remember { mutableStateOf(playlists.isEmpty()) }
    var selectedPlaylistIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BoxWithConstraints {
                val titleSize = if (maxWidth < 360.dp) 16.sp else 18.sp
                Text(
                    text = "Add \"${song.title}\"",
                    color = Color.White,
                    fontSize = titleSize,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        },
        containerColor = Color(0xFF1E1E1E),  // Dark background
        titleContentColor = Color.White,
        textContentColor = Color.White,
        text = {
            BoxWithConstraints {
                val isSmallScreen = maxWidth < 360.dp
                val textSize = if (isSmallScreen) 12.sp else 14.sp
                val dialogHeight = if (isSmallScreen) 350.dp else 400.dp

                Column(modifier = Modifier.height(dialogHeight)) {
                    if (playlists.isEmpty()) {
                        // No playlists - show only create field
                        Text(
                            text = "No playlists yet",
                            fontSize = textSize,
                            color = Color(0xFF9E9E9E)
                        )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("New playlist name...", color = Color(0xFF757575)) },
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
                        )
                    )
                } else {
                    // Has playlists - show list
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(playlists) { playlist ->
                            val isSelected = selectedPlaylistIds.contains(playlist.id)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .combinedClickable(
                                        onClick = {
                                            selectedPlaylistIds = if (isSelected) {
                                                selectedPlaylistIds - playlist.id
                                            } else {
                                                selectedPlaylistIds + playlist.id
                                            }
                                        }
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFF2E5F3E) else Color(0xFF2E2E2E)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = playlist.name,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = textSize,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFF43A047),
                                            uncheckedColor = Color(0xFF616161)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Create new playlist option
                    if (showCreateField) {
                        TextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = { Text("New playlist name...", color = Color(0xFF757575)) },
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
                            )
                        )
                    } else {
                        TextButton(
                            onClick = { showCreateField = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Create new playlist", color = Color(0xFF43A047), fontSize = textSize)
                        }
                    }
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (showCreateField && newPlaylistName.isNotBlank()) {
                        // Create new playlist and add song
                        onCreatePlaylistAndAddSong(newPlaylistName)
                    } else if (selectedPlaylistIds.isNotEmpty()) {
                        // Add to selected playlists
                        selectedPlaylistIds.forEach { playlistId ->
                            onAddToPlaylist(playlistId)
                        }
                    }
                    onDismiss()
                },
                enabled = (showCreateField && newPlaylistName.isNotBlank()) || selectedPlaylistIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF43A047)
                )
            ) {
                Text(
                    if (showCreateField && newPlaylistName.isNotBlank()) "Create & Add"
                    else "Add to ${selectedPlaylistIds.size} playlist${if (selectedPlaylistIds.size > 1) "s" else ""}"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF9E9E9E))
            }
        }
    )
}
