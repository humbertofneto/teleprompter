package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextOverflow
import com.humbertofneto.teleprompter.database.Song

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

    // Drag & drop states
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dropTargetIndex by remember { mutableStateOf<Int?>(null) }

    // Auto-scroll state for drag & drop
    var autoScrollDirection by remember { mutableIntStateOf(0) } // -1 = up, 0 = none, 1 = down

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Auto-scroll while dragging
    LaunchedEffect(autoScrollDirection) {
        while (autoScrollDirection != 0) {
            val scrollAmount = autoScrollDirection * 60f // pixels per frame - increased for better responsiveness
            listState.scroll {
                scrollBy(scrollAmount)
            }
            delay(16.milliseconds) // ~60fps
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // RESPONSIVE SIZING - Calculate based on actual screen width
    @Suppress("UnusedBoxWithConstraintsScope")
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxHeight.toPx() }

        // Base size calculation - similar to LibraryScreen
        val baseFontPx = (screenWidth.value / 25).coerceIn(14f, 20f)

        // Responsive sizes
        val headerPadding = if (isLandscape) 8.dp else 16.dp
        val titleSize = (baseFontPx * 1.3f).sp
        val countSize = (baseFontPx * 0.7f).sp

        // Song item responsive sizes
        val songTitleSize = baseFontPx.sp
        val songSubtitleSize = (baseFontPx * 0.75f).sp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // Header - compact in landscape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(headerPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
            ) {
                // Back button - Green circle with arrow icon
                val backButtonSize = if (isLandscape) 32.dp else 40.dp
                val iconSize = if (isLandscape) 18.dp else 22.dp

                Box(
                    modifier = Modifier
                        .size(backButtonSize)
                        .clip(CircleShape)
                        .background(Color(0xFF43A047))
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { onBackClick() })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = playlistName,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "- ${songs.size} songs",
                        fontSize = countSize,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }
        }

        if (songs.isEmpty()) {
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
                        text = "No Songs Yet",
                        fontSize = emptyTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(emptySpacerSmall))
                    Text(
                        text = "Add songs to this playlist",
                        fontSize = emptyTextSize,
                        color = Color(0xFF9E9E9E)
                    )
                    Spacer(modifier = Modifier.height(emptySpacerLarge))
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF43A047)
                        )
                    ) {
                        Text("+ Add Songs", fontSize = buttonTextSize)
                    }
                }
            }
        } else {
            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isSmallScreen = maxWidth < 400.dp
                val padding = if (isLandscape) 8.dp else if (isSmallScreen) 12.dp else 16.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Song list with drag & drop reordering
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(padding)
                    ) {
                        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                            val isDragging = draggingIndex == index
                            val showDropIndicatorBefore = dropTargetIndex == index && draggingIndex != null && draggingIndex != index

                            // Windows Taskbar-style animation - open space ONLY at exact drop position
                            // Space opens BEFORE the target index (above it)
                            val shouldOpenSpace = draggingIndex != null && dropTargetIndex != null &&
                                index == dropTargetIndex && draggingIndex != index
                            val extraSpacing by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (shouldOpenSpace) 48.dp else 0.dp,
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                ),
                                label = "spacing"
                            )

                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            Column(
                                modifier = Modifier.animateItemPlacement(
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                    )
                                )
                            ) {
                                // Animated extra spacing - creates "open space" effect
                                if (extraSpacing > 0.dp) {
                                    Spacer(modifier = Modifier.height(extraSpacing))
                                }

                                // Drop indicator bar - shows WHERE the dragged item will be inserted
                                if (showDropIndicatorBefore) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .height(4.dp)
                                            .background(Color(0xFF43A047), shape = RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                PlaylistSongItem(
                                    position = index + 1,
                                    song = song,
                                    onClick = { onPlaySong(song.id) },
                                    onRemove = { onRemoveSong(song) },
                                    isDragging = isDragging,
                                    onDragStart = {
                                        draggingIndex = index
                                        dragOffset = 0f
                                        dropTargetIndex = index
                                        android.util.Log.d("PLAYLIST_DRAG", "Start drag: index=$index")
                                    },
                                    onDrag = { delta ->
                                        if (draggingIndex == index) {
                                            dragOffset += delta

                                            // Auto-scroll detection: check if dragging near screen edges
                                            val autoScrollZone = 150f // pixels from edge to trigger auto-scroll
                                            val firstVisibleItemIndex = listState.firstVisibleItemIndex
                                            val firstVisibleItemOffset = listState.firstVisibleItemScrollOffset
                                            val estimatedItemHeightPx = 100f // Simpler estimate
                                            val dragScreenY = (index - firstVisibleItemIndex) * estimatedItemHeightPx - firstVisibleItemOffset + dragOffset

                                            autoScrollDirection = when {
                                                dragScreenY < autoScrollZone && listState.canScrollBackward -> -1 // Near top
                                                dragScreenY > screenHeightPx - autoScrollZone && listState.canScrollForward -> 1 // Near bottom
                                                else -> 0 // No auto-scroll
                                            }

                                            // Simple gap-based target calculation
                                            // If dragging down (positive offset), target increases
                                            // If dragging up (negative offset), target decreases
                                            // Each item is ~100px, so divide offset by 100
                                            val positionChange = (dragOffset / 100f).toInt()
                                            var newTarget = (index + positionChange).coerceIn(0, songs.size - 1)

                                            // Adjust: if moving down and crossed halfway, go to next position
                                            val remainder = dragOffset % 100f
                                            if (positionChange > 0 && remainder > 50f && newTarget < songs.size - 1) {
                                                newTarget += 1
                                            } else if (positionChange < 0 && remainder < -50f && newTarget > 0) {
                                                newTarget -= 1
                                            }

                                            newTarget = newTarget.coerceIn(0, songs.size - 1)

                                            if (dropTargetIndex != newTarget) {
                                                android.util.Log.d("PLAYLIST_DRAG", "🎯 Target: $index → $newTarget (offset=${dragOffset.toInt()}px)")
                                                dropTargetIndex = newTarget
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (draggingIndex == index) {
                                            val toIndex = dropTargetIndex ?: index

                                            if (index != toIndex) {
                                                android.util.Log.d("PLAYLIST_DRAG", "Drop: $index → $toIndex")

                                                // Reorder: count elements before toIndex (excluding index itself)
                                                // This gives correct insert position after removal
                                                val newOrder = songs.toMutableList()
                                                val movedSong = newOrder.removeAt(index)
                                                val elementsBefore = (0 until toIndex).count { it != index }
                                                newOrder.add(elementsBefore, movedSong)

                                                android.util.Log.d("PLAYLIST_DRAG", "Final index: $elementsBefore (toIndex=$toIndex, index=$index)")
                                                onReorder(newOrder.map { it.id })
                                            }
                                        }

                                        // Reset drag state
                                        draggingIndex = null
                                        dragOffset = 0f
                                        dropTargetIndex = null
                                        autoScrollDirection = 0 // Stop auto-scroll
                                    },
                                    onDragCancel = {
                                        android.util.Log.d("PLAYLIST_DRAG", "Drag cancelled")
                                        draggingIndex = null
                                        dragOffset = 0f
                                        dropTargetIndex = null
                                        autoScrollDirection = 0 // Stop auto-scroll
                                    },
                                    isSmallScreen = isSmallScreen,
                                    isLandscape = isLandscape,
                                    titleSize = songTitleSize,
                                    subtitleSize = songSubtitleSize
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Drop indicator at the end (after last item)
                                if (index == songs.size - 1 && dropTargetIndex == songs.size - 1 && draggingIndex != null && draggingIndex != songs.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .height(4.dp)
                                            .background(Color(0xFF43A047), shape = RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                    }

                    // Bottom buttons - Responsive
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                    ) {
                        val bottomPadding = if (isSmallScreen) 16.dp else 20.dp
                        val buttonFontSize = if (isSmallScreen) 14.sp else 16.sp
                        val buttonHeight = if (isSmallScreen) 44.dp else 48.dp

                        // In landscape: buttons side by side; in portrait: stacked
                        if (isLandscape) {
                            Row(
                                modifier = Modifier.padding(
                                    start = padding,
                                    end = padding,
                                    top = padding,
                                    bottom = bottomPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(buttonHeight),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFF43A047)
                                    )
                                ) {
                                    Text("+ Add Songs", fontSize = buttonFontSize)
                                }

                                Button(
                                    onClick = onPlayAll,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(buttonHeight),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF43A047)
                                    )
                                ) {
                                    Text("▶ Play All", fontSize = buttonFontSize)
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(
                                    start = padding,
                                    end = padding,
                                    top = padding,
                                    bottom = bottomPadding
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(buttonHeight),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFF43A047)
                                    )
                                ) {
                                    Text("+ Add Songs", fontSize = buttonFontSize)
                                }

                                Button(
                                    onClick = onPlayAll,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(buttonHeight),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF43A047)
                                    )
                                ) {
                                    Text("▶ Play All", fontSize = buttonFontSize)
                                }
                            }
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
    } // Close BoxWithConstraints
}

@Composable
fun PlaylistSongItem(
    position: Int,
    song: Song,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    isDragging: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    isSmallScreen: Boolean = false,
    isLandscape: Boolean = false,
    titleSize: TextUnit,
    subtitleSize: TextUnit
) {
    val cardPadding = if (isSmallScreen || isLandscape) 8.dp else 16.dp
    val positionWidth = if (isSmallScreen || isLandscape) 24.dp else 32.dp
    val iconSize = if (isSmallScreen || isLandscape) 26.dp else 32.dp
    val iconFontSize = if (isSmallScreen || isLandscape) 14.sp else 18.sp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDragging) 0.5f else 1f)
            .scale(if (isDragging) 1.02f else 1f)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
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
            // Position number
            Text(
                text = "$position.",
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9E9E9E),
                modifier = Modifier.width(positionWidth)
            )

            // Song info
            if (isLandscape) {
                // LANDSCAPE: Single line - "Title - Artist - G" (Key in green)
                Text(
                    text = buildAnnotatedString {
                        // Title
                        append(song.title)

                        // Artist
                        if (!song.artist.isNullOrBlank()) {
                            append(" - ")
                            append(song.artist)
                        }

                        // Key in green
                        if (!song.key.isNullOrBlank()) {
                            append(" - ")
                            withStyle(style = SpanStyle(color = Color(0xFF43A047))) {
                                append(song.key)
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
                // PORTRAIT: Multi-line layout
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!song.artist.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song.artist,
                            fontSize = subtitleSize,
                            color = Color(0xFF9E9E9E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Key badge (only in portrait)
                if (!song.key.isNullOrBlank()) {
                    Text(
                        text = song.key,
                        fontSize = subtitleSize,
                        color = Color(0xFF43A047),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // Remove button (trash icon)
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(iconSize)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Remove from playlist",
                    tint = Color(0xFFE57373),
                    modifier = Modifier.fillMaxSize(0.7f)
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

    @Suppress("UnusedBoxWithConstraintsScope")
    BoxWithConstraints {
        val isSmallScreen = maxWidth < 360.dp
        val titleSize = if (isSmallScreen) 16.sp else 18.sp
        val selectedSize = if (isSmallScreen) 11.sp else 12.sp
        val titleTextSize = if (isSmallScreen) 13.sp else 14.sp
        val artistSize = if (isSmallScreen) 11.sp else 12.sp
        val textSize = if (isSmallScreen) 12.sp else 14.sp
        val buttonTextSize = if (isSmallScreen) 12.sp else 14.sp
        val dialogHeight = minOf(maxHeight * 0.7f, 400.dp)
        val cardPadding = if (isSmallScreen) 10.dp else 12.dp

        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Color(0xE61E1E1E),
            shape = RoundedCornerShape(16.dp),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Column {
                    Text("Add Songs", fontSize = titleSize, color = Color.White)
                    if (selectedSongs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${selectedSongs.size} selected",
                            fontSize = selectedSize,
                            color = Color(0xFF43A047),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            },
            text = {
                Column {
                    if (availableSongs.isEmpty()) {
                        Text("All songs are already in this playlist", fontSize = textSize, color = Color(0xFF9E9E9E))
                    } else {
                        LazyColumn(modifier = Modifier.height(dialogHeight)) {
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
                                            .padding(cardPadding),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                fontSize = titleTextSize,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                            if (!song.artist.isNullOrBlank()) {
                                                Text(
                                                    text = song.artist,
                                                    fontSize = artistSize,
                                                    color = Color(0xFF9E9E9E),
                                                    maxLines = 1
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
                        Text("Add ${selectedSongs.size} Song${if (selectedSongs.size > 1) "s" else ""}", fontSize = buttonTextSize)
                    }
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
