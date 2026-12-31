package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import com.humbertofneto.teleprompter.database.Song
import com.humbertofneto.teleprompter.ui.components.LandscapeTabRow

@Composable
fun HomeScreen(
    onImportClick: () -> Unit,
    recentSongs: List<Song> = emptyList(),
    onSongClick: (Int) -> Unit = {},
    onLongClickSong: (Song) -> Unit = {},
    onDeleteSong: (Song) -> Unit = {},
    selectedTab: Int = 0,
    onTabChange: (Int) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        // App Header - Responsive
        val headerPadding = if (isLandscape) 8.dp else 16.dp
        val headerFontSize = if (isLandscape) 20.sp else 28.sp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(headerPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "GigScroll",
                fontSize = headerFontSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF43A047)
            )
        }

        // Content - Responsive
        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val isSmallScreen = maxWidth < 400.dp
            val isVerySmallScreen = maxWidth < 360.dp
            val padding = if (isLandscape) 8.dp else if (isSmallScreen) 16.dp else 24.dp
            val titleSize = if (isLandscape) 16.sp else if (isSmallScreen) 20.sp else 24.sp
            val subtitleSize = if (isLandscape) 11.sp else if (isVerySmallScreen) 11.sp else if (isSmallScreen) 12.sp else 14.sp
            val buttonFontSize = if (isLandscape) 12.sp else if (isSmallScreen) 14.sp else 16.sp
            val buttonHeight = if (isLandscape) 40.dp else if (isSmallScreen) 44.dp else 48.dp
            val spacerHeight = if (isLandscape) 4.dp else if (isSmallScreen) 16.dp else 24.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Fixed header section - smaller in landscape
                Text(
                    text = "Welcome to GigScroll",
                    fontSize = titleSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (!isLandscape) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Your music companion for live performances",
                        fontSize = subtitleSize,
                        color = Color(0xFF9E9E9E),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(0.95f),
                        lineHeight = (subtitleSize.value * 1.3f).sp
                    )
                }
                Spacer(modifier = Modifier.height(spacerHeight))
                Button(
                    onClick = onImportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF43A047)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight)
                ) {
                    Text("+ Import Song", fontSize = buttonFontSize)
                }

                // Recents Section - Scrollable
                if (recentSongs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(if (isSmallScreen) 24.dp else 32.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recents",
                            fontSize = if (isSmallScreen) 18.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${recentSongs.size} songs",
                            fontSize = subtitleSize,
                            color = Color(0xFF9E9E9E)
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isSmallScreen) 12.dp else 16.dp))

                    // Recent songs list - LazyColumn for scrolling
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recentSongs) { song ->
                            RecentSongItem(
                                song = song,
                                onClick = { onSongClick(song.id) },
                                onLongClick = { onLongClickSong(song) },
                                onDeleteClick = { onDeleteSong(song) },
                                isSmallScreen = isSmallScreen,
                                isLandscape = isLandscape
                            )
                        }
                    }
                }
            }
        }

        // Landscape Tab Row - Bottom
        if (isLandscape) {
            LandscapeTabRow(selectedTab = selectedTab, onTabChange = onTabChange)
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentSongItem(
    song: Song,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    isSmallScreen: Boolean = false,
    isLandscape: Boolean = false
) {
    val cardPadding = if (isSmallScreen || isLandscape) 10.dp else 16.dp
    val titleSize = if (isSmallScreen || isLandscape) 14.sp else 16.sp
    val subtitleSize = if (isSmallScreen || isLandscape) 12.sp else 14.sp
    val deleteIconSize = if (isSmallScreen || isLandscape) 32.dp else 40.dp

    Card(
        modifier = Modifier
            .fillMaxWidth(),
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
                // LANDSCAPE: Single line - "Title - Artist - G" (Key in green)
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
                    modifier = Modifier.weight(1f)
                )
            } else {
                // PORTRAIT: Multi-line layout
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (song.artist != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            fontSize = subtitleSize,
                            color = Color(0xFF9E9E9E)
                        )
                    }
                }
                if (song.key != null) {
                    Text(
                        text = song.key,
                        fontSize = subtitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF43A047),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            // Delete button (trash icon - outlined)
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
