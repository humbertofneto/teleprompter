package com.humbertofneto.teleprompter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.database.Song
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun PlaylistDetailScreen(
    playlistName: String,
    songs: List<Song>,
    allSongs: List<Song>,
    onBackClick: () -> Unit,
    onAddSong: (Song) -> Unit,
    onAddMultipleSongs: ((List<Song>) -> Unit)? = null,
    onRemoveSong: (Song) -> Unit,
    onPlaySong: (Int) -> Unit,
    onPlayAll: () -> Unit,
    onReorder: (List<Int>) -> Unit = {}
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var localSongs by remember(songs) { mutableStateOf(songs) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Back button
                TextButton(onClick = onBackClick) {
                    Text("← Back", color = Color(0xFF43A047), fontSize = 16.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlistName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${songs.size} songs",
                        fontSize = 14.sp,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }
        }

        if (songs.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No Songs Yet",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Add songs to this playlist",
                        fontSize = 14.sp,
                        color = Color(0xFF9E9E9E)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047)
                        )
                    ) {
                        Text("+ Add Songs")
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Song list with drag-and-drop reordering
                val lazyListState = rememberReorderableLazyListState(
                    onMove = { from, to ->
                        localSongs = localSongs.toMutableList().apply {
                            add(to.index, removeAt(from.index))
                        }
                    },
                    onDragEnd = { _, _ ->
                        // Persist new order to database
                        onReorder(localSongs.map { it.id })
                    }
                )

                LazyColumn(
                    state = lazyListState.listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    itemsIndexed(localSongs, key = { _, song -> song.id }) { index, song ->
                        ReorderableItem(lazyListState, key = song.id) { isDragging ->
                            PlaylistSongItem(
                                position = index + 1,
                                song = song,
                                onClick = { onPlaySong(song.id) },
                                onRemove = { onRemoveSong(song) },
                                isDragging = isDragging,
                                dragHandle = lazyListState
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // Bottom buttons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1E1E))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPlayAll,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF43A047)
                            )
                        ) {
                            Text("▶ Play All", fontSize = 16.sp)
                        }

                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF43A047)
                            )
                        ) {
                            Text("+ Add Songs", fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    // Add Songs Dialog
    if (showAddDialog) {
        AddSongsDialog(
            allSongs = allSongs,
            playlistSongs = songs,
            onDismiss = { showAddDialog = false },
            onAddSong = onAddSong,
            onAddMultipleSongs = onAddMultipleSongs
        )
    }
}

@Composable
fun PlaylistSongItem(
    position: Int,
    song: Song,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    isDragging: Boolean = false,
    dragHandle: sh.calvin.reorderable.ReorderableLazyListState? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) Color(0xFF2E2E2E) else Color(0xFF1E1E1E)
        ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isDragging) 8.dp else 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag handle (≡)
            if (dragHandle != null) {
                IconButton(
                    onClick = {},
                    modifier = Modifier
                        .size(32.dp)
                        .then(
                            with(dragHandle) {
                                Modifier.draggableHandle()
                            }
                        )
                ) {
                    Text(
                        text = "≡",
                        fontSize = 20.sp,
                        color = Color(0xFF9E9E9E),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Position number
            Text(
                text = "$position.",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9E9E9E),
                modifier = Modifier.width(32.dp)
            )

            // Song info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (!song.artist.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song.artist.orEmpty(),
                        fontSize = 12.sp,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }

            // Key badge
            if (!song.key.isNullOrBlank()) {
                Text(
                    text = song.key.orEmpty(),
                    fontSize = 12.sp,
                    color = Color(0xFF43A047),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Remove button
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(40.dp)
            ) {
                Text(
                    text = "✕",
                    fontSize = 20.sp,
                    color = Color(0xFFE57373)
                )
            }
        }
    }
}

@Composable
fun AddSongsDialog(
    allSongs: List<Song>,
    playlistSongs: List<Song>,
    onDismiss: () -> Unit,
    onAddSong: (Song) -> Unit,
    onAddMultipleSongs: ((List<Song>) -> Unit)? = null
) {
    val availableSongs = remember(allSongs, playlistSongs) {
        allSongs.filter { song ->
            playlistSongs.none { it.id == song.id }
        }
    }

    var selectedSongs by remember { mutableStateOf<Set<Int>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Add Songs")
                if (selectedSongs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${selectedSongs.size} selected",
                        fontSize = 12.sp,
                        color = Color(0xFF43A047),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column {
                if (availableSongs.isEmpty()) {
                    Text("All songs are already in this playlist")
                } else {
                    LazyColumn(modifier = Modifier.height(400.dp)) {
                        items(availableSongs.size) { index ->
                            val song = availableSongs[index]
                            val isSelected = selectedSongs.contains(song.id)

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        selectedSongs = if (isSelected) {
                                            selectedSongs - song.id
                                        } else {
                                            selectedSongs + song.id
                                        }
                                    },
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        if (!song.artist.isNullOrBlank()) {
                                            Text(
                                                text = song.artist,
                                                fontSize = 12.sp,
                                                color = Color(0xFF9E9E9E)
                                            )
                                        }
                                    }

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
                }
            }
        },
        confirmButton = {
            if (availableSongs.isNotEmpty() && selectedSongs.isNotEmpty()) {
                Button(
                    onClick = {
                        val songsToAdd = availableSongs.filter { selectedSongs.contains(it.id) }
                        if (songsToAdd.size > 1 && onAddMultipleSongs != null) {
                            // Use bulk add for multiple songs (avoids race condition)
                            onAddMultipleSongs(songsToAdd)
                        } else {
                            // Use single add for one song
                            songsToAdd.forEach { song -> onAddSong(song) }
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF43A047)
                    )
                ) {
                    Text("Add ${selectedSongs.size} Song${if (selectedSongs.size > 1) "s" else ""}")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
