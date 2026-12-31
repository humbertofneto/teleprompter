package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextOverflow
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.database.Playlist
import com.humbertofneto.teleprompter.ui.components.LandscapeTabRow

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
    onCreatePlaylistAndAddSong: (String, Int) -> Unit = { _, _ -> },
    onEditSong: (Int) -> Unit = {},
    selectedTab: Int = 1,
    onTabChange: (Int) -> Unit = {}
) {
    var showSongMenuDialog by remember { mutableStateOf(false) }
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

    // RESPONSIVE SIZING - Calculate based on actual screen width
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = maxWidth

        // Base size calculation - similar to PlayerScreen
        // Minimum reduced to 12f to prevent text truncation on small screens
        val baseFontPx = (screenWidth.value / 25).coerceIn(12f, 20f)

        // Responsive sizes based on screen width
        val appHeaderPadding = if (isLandscape) 8.dp else 16.dp
        val appHeaderSize = (baseFontPx * 1.4f).sp
        val headerPadding = if (isLandscape) 8.dp else 16.dp
        val titleSize = (baseFontPx * 1.0f).sp
        val countSize = (baseFontPx * 0.7f).sp

        // Song item responsive sizes
        val songTitleSize = baseFontPx.sp
        val songMetadataSize = (baseFontPx * 0.8f).sp
        val songKeySize = (baseFontPx * 0.7f).sp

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

        // Header + Search Bar - side by side in landscape, stacked in portrait
        if (isLandscape) {
            // LANDSCAPE: Title + Search in same row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(horizontal = headerPadding, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Title section - takes ~40% width
                    Row(
                        modifier = Modifier.weight(0.4f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Songs",
                            fontSize = titleSize,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "- ${songs.size} songs",
                            fontSize = countSize,
                            color = Color(0xFF9E9E9E)
                        )
                    }

                    // Search bar - takes ~60% width
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search...", color = Color(0xFFAAAAAA)) },
                        modifier = Modifier
                            .weight(0.6f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF2E2E2E),
                            unfocusedContainerColor = Color(0xFF2E2E2E),
                            disabledContainerColor = Color(0xFF2E2E2E),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFF43A047),
                            focusedBorderColor = Color(0xFF43A047),
                            unfocusedBorderColor = Color(0xFF616161)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp)
                    )
                }
            }
        } else {
            // PORTRAIT: Title and Search stacked (original layout)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(
                        start = headerPadding,
                        end = headerPadding,
                        bottom = headerPadding
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "My Library",
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "- ${songs.size} songs",
                        fontSize = countSize,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }

            // Search bar below title in portrait
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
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
        }

        // Songs list - takes remaining space
        Box(modifier = Modifier.weight(1f)) {
            if (songs.isEmpty()) {
                // Empty state - responsive
                val emptyPadding = if (isLandscape) 16.dp else 32.dp
                val emptyTitleSize = if (isLandscape) 16.sp else 20.sp
                val emptyTextSize = if (isLandscape) 12.sp else 14.sp
                val emptySpacerHeight = if (isLandscape) 4.dp else 8.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(emptyPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No songs yet",
                            fontSize = emptyTitleSize,
                            color = Color(0xFF9E9E9E)
                        )
                        Spacer(modifier = Modifier.height(emptySpacerHeight))
                        Text(
                            text = "Go to Home to import songs",
                            fontSize = emptyTextSize,
                            color = Color(0xFF616161)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    items(songs) { song ->
                        SongItem(
                            song = song,
                            onClick = { onSongClick(song.id) },
                            onLongClick = {
                                selectedSong = song
                                showSongMenuDialog = true
                            },
                            onDeleteClick = { handleDeleteClick(song) },
                            isLandscape = isLandscape,
                            titleSize = songTitleSize,
                            metadataSize = songMetadataSize,
                            keySize = songKeySize
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        // Landscape Tab Row - BOTTOM of screen
        if (isLandscape) {
            LandscapeTabRow(selectedTab = selectedTab, onTabChange = onTabChange)
        }
    }

    // Song Menu Dialog (Edit or Add to Playlist)
    if (showSongMenuDialog && selectedSong != null) {
        AlertDialog(
            onDismissRequest = { showSongMenuDialog = false },
            containerColor = Color(0xE61E1E1E),
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "\"${selectedSong!!.title}\"",
                    color = Color.White,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Edit button
                    Button(
                        onClick = {
                            showSongMenuDialog = false
                            onEditSong(selectedSong!!.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047)
                        )
                    ) {
                        Text("Edit Song")
                    }

                    // Add to Playlist button
                    Button(
                        onClick = {
                            showSongMenuDialog = false
                            showAddToPlaylistDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF42A5F5)
                        )
                    ) {
                        Text("Add to Playlist")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSongMenuDialog = false }) {
                    Text("Cancel", color = Color(0xFF9E9E9E))
                }
            }
        )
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
                modifier = Modifier.widthIn(max = 320.dp),
                title = { Text("Delete Song?", color = Color.White) },
                text = {
                    Text(
                        "This song is in $playlistCount playlist${if (playlistCount > 1) "s" else ""}. " +
                        "Deleting it will remove it from all playlists. Continue?",
                        color = Color.White
                    )
                },
                containerColor = Color(0xE61E1E1E),
                shape = RoundedCornerShape(16.dp),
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
    } // Close BoxWithConstraints
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    song: Song,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDeleteClick: () -> Unit,
    isLandscape: Boolean = false,
    titleSize: TextUnit,
    metadataSize: TextUnit,
    keySize: TextUnit
) {
    val cardPadding = if (isLandscape) 10.dp else 16.dp
    val deleteIconSize = if (isLandscape) 28.dp else 32.dp
    val deleteTextSize = if (isLandscape) 14.sp else 18.sp

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xE61E1E1E)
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
                .padding(cardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLandscape) {
                // LANDSCAPE: Single line layout
                // Format: "Title - Artist - G" (Key in green)
                Text(
                    text = buildAnnotatedString {
                        // Title
                        append(song.title)

                        // Artist
                        if (song.artist != null) {
                            append(" - ")
                            append(song.artist)
                        }

                        // Key in green
                        if (song.key != null) {
                            append(" - ")
                            withStyle(style = SpanStyle(color = Color(0xFF43A047))) {
                                append("${song.key}")
                            }
                        }
                    },
                    fontSize = titleSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // PORTRAIT: Title with Key on same line to save vertical space
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            // Title
                            append(song.title)

                            // Key in green (same line as title)
                            if (song.key != null) {
                                append(" - ")
                                withStyle(style = SpanStyle(color = Color(0xFF43A047))) {
                                    append("${song.key}")
                                }
                            }
                        },
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (song.artist != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            fontSize = metadataSize,
                            color = Color(0xFF9E9E9E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Delete button (trash icon)
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(deleteIconSize)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete song",
                    tint = Color(0xFFE57373),
                    modifier = Modifier.fillMaxSize(0.7f)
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

    @Suppress("UnusedBoxWithConstraintsScope")
    BoxWithConstraints {
        val isSmallScreen = maxWidth < 360.dp
        val titleSize = if (isSmallScreen) 16.sp else 18.sp
        val textSize = if (isSmallScreen) 12.sp else 14.sp
        val buttonTextSize = if (isSmallScreen) 12.sp else 14.sp
        val maxDialogHeight = minOf(maxHeight * 0.7f, 400.dp)
        val cardPadding = if (isSmallScreen) 10.dp else 12.dp

        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text("Add \"${song.title}\"", fontSize = titleSize, color = Color.White, maxLines = 1)
            },
            containerColor = Color(0xE61E1E1E),
            shape = RoundedCornerShape(16.dp),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            text = {
                Column(modifier = Modifier.heightIn(max = maxDialogHeight).fillMaxWidth()) {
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
                            placeholder = { Text("New playlist name...", fontSize = textSize, color = Color(0xFF757575)) },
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
                            textStyle = TextStyle(fontSize = textSize)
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
                                            .padding(cardPadding),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = playlist.name,
                                            fontSize = textSize,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1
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
                                placeholder = { Text("New playlist name...", fontSize = textSize, color = Color(0xFF757575)) },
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
                                textStyle = TextStyle(fontSize = textSize)
                            )
                        } else {
                            TextButton(
                                onClick = { showCreateField = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("+ Create new playlist", fontSize = buttonTextSize, color = Color(0xFF43A047))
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
                Text("Cancel", fontSize = buttonTextSize, color = Color(0xFF9E9E9E))
            }
        }
        )
    }
}
