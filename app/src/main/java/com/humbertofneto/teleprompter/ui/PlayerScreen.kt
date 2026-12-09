package com.humbertofneto.teleprompter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.model.ChordProSong
import com.humbertofneto.teleprompter.model.LinePart
import com.humbertofneto.teleprompter.parser.ChordProParser
import com.humbertofneto.teleprompter.transpose.TransposeEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen() {
    // Sample song hardcoded for testing
    val sampleChordPro = """
        {title: Amazing Grace}
        {artist: John Newton}
        {key: G}
        {start_of_verse}
        [G]Amazing [C]grace how [G]sweet the sound
        That [Em]saved a [D]wretch like [G]me
        I [G]once was [C]lost but [G]now am found
        Was [Em]blind but [D]now I [G]see
        {end_of_verse}
        {start_of_chorus}
        [C]Grace, [G]grace, God's [D]grace
        [C]Grace that will [G]pardon and [D]cleanse with[G]in
        {end_of_chorus}
    """.trimIndent()

    val parser = remember { ChordProParser() }
    val transposeEngine = remember { TransposeEngine() }

    val baseSong = remember { parser.parse(sampleChordPro) }

    var transposeSemitones by remember { mutableStateOf(0) }
    var fontSize by remember { mutableStateOf(16) }
    var scrollSpeed by remember { mutableStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val currentSong = remember(baseSong, transposeSemitones) {
        if (transposeSemitones == 0) baseSong
        else transposeEngine.transposeSong(baseSong, transposeSemitones)
    }

    val scrollState = rememberScrollState()

    // Auto-scroll effect
    LaunchedEffect(isPlaying, scrollSpeed) {
        while (isPlaying) {
            delay(16) // ~60fps
            val scrollAmount = (scrollSpeed * 2).toInt()
            scrollState.animateScrollTo(scrollState.value + scrollAmount)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Song content area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Title
            Text(
                text = currentSong.title,
                fontSize = (fontSize + 4).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            currentSong.artist?.let {
                Text(
                    text = it,
                    fontSize = (fontSize - 2).sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            currentSong.key?.let {
                Text(
                    text = "Key: $it",
                    fontSize = (fontSize - 2).sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sections
            currentSong.sections.forEach { section ->
                Text(
                    text = section.type.name,
                    fontSize = (fontSize - 1).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                section.lines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        line.parts.forEach { part ->
                            when (part) {
                                is LinePart.Text -> {
                                    Text(
                                        text = part.text,
                                        fontSize = fontSize.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                is LinePart.ChordedText -> {
                                    Column {
                                        Text(
                                            text = part.chord,
                                            fontSize = (fontSize - 2).sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = part.text,
                                            fontSize = fontSize.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Control buttons
        Surface(
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // First row: Play, Speed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Speed: ${String.format("%.1f", scrollSpeed)}x")
                        Row {
                            IconButton(
                                onClick = { if (scrollSpeed > 0.5f) scrollSpeed -= 0.5f }
                            ) {
                                Icon(Icons.Filled.Remove, "Slower")
                            }
                            IconButton(
                                onClick = { if (scrollSpeed < 5f) scrollSpeed += 0.5f }
                            ) {
                                Icon(Icons.Filled.Add, "Faster")
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            isPlaying = false
                            scope.launch {
                                scrollState.animateScrollTo(0)
                            }
                        }
                    ) {
                        Icon(Icons.Filled.VerticalAlignTop, "To Top")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Second row: Transpose, Font Size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Transpose: ${if (transposeSemitones > 0) "+" else ""}$transposeSemitones")
                        Row {
                            IconButton(onClick = { transposeSemitones-- }) {
                                Icon(Icons.Filled.KeyboardArrowDown, "Down semitone")
                            }
                            IconButton(onClick = { transposeSemitones++ }) {
                                Icon(Icons.Filled.KeyboardArrowUp, "Up semitone")
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Font: ${fontSize}sp")
                        Row {
                            IconButton(
                                onClick = { if (fontSize > 10) fontSize-- }
                            ) {
                                Icon(Icons.Filled.Remove, "Smaller")
                            }
                            IconButton(
                                onClick = { if (fontSize < 32) fontSize++ }
                            ) {
                                Icon(Icons.Filled.Add, "Larger")
                            }
                        }
                    }
                }
            }
        }
    }
}
