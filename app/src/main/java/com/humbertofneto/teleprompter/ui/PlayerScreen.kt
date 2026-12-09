package com.humbertofneto.teleprompter.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
        {start_of_verse}
        [G]Twas grace that [C]taught my [G]heart to fear
        And [Em]grace my [D]fears re[G]lieved
        How [G]precious [C]did that [G]grace appear
        The [Em]hour I [D]first be[G]lieved
        {end_of_verse}
        {start_of_verse}
        [G]Through many [C]dangers [G]toils and snares
        I [Em]have al[D]ready [G]come
        Tis [G]grace hath [C]brought me [G]safe thus far
        And [Em]grace will [D]lead me [G]home
        {end_of_verse}
        {start_of_chorus}
        [C]Grace, [G]grace, God's [D]grace
        [C]Grace that will [G]pardon and [D]cleanse with[G]in
        {end_of_chorus}
        {start_of_verse}
        [G]When we've been [C]there ten [G]thousand years
        [Em]Bright shining [D]as the [G]sun
        We've [G]no less [C]days to [G]sing God's praise
        Than [Em]when we [D]first be[G]gun
        {end_of_verse}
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

    // Auto-scroll effect using coroutine scope
    LaunchedEffect(isPlaying, scrollSpeed) {
        if (isPlaying) {
            var lastScrollValue = scrollState.value
            while (isPlaying) {
                delay(500) // Half second intervals
                // Check if user manually scrolled (value changed unexpectedly)
                val expectedScroll = lastScrollValue + (scrollSpeed * 100).toInt()
                if (scrollState.value == lastScrollValue) {
                    // User didn't scroll manually, apply auto-scroll
                    scrollState.scrollTo(expectedScroll)
                    lastScrollValue = scrollState.value
                } else {
                    // User scrolled manually, update tracking
                    lastScrollValue = scrollState.value
                }
            }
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

            // Sections with cards
            var verseCount = 0
            currentSong.sections.forEach { section ->
                // Count verses for numbering
                if (section.type == com.humbertofneto.teleprompter.model.SectionType.VERSE) {
                    verseCount++
                }

                // Determine section label and colors
                val (sectionLabel, borderColor, backgroundColor) = when (section.type) {
                    com.humbertofneto.teleprompter.model.SectionType.VERSE ->
                        Triple("VERSE $verseCount", Color(0xFF4CAF50), Color(0xFF1B5E20).copy(alpha = 0.1f))
                    com.humbertofneto.teleprompter.model.SectionType.CHORUS ->
                        Triple("CHORUS", Color(0xFF2196F3), Color(0xFF0D47A1).copy(alpha = 0.1f))
                    com.humbertofneto.teleprompter.model.SectionType.BRIDGE ->
                        Triple("BRIDGE", Color(0xFFFF9800), Color(0xFFE65100).copy(alpha = 0.1f))
                    com.humbertofneto.teleprompter.model.SectionType.INTRO ->
                        Triple("INTRO", Color(0xFF9C27B0), Color(0xFF4A148C).copy(alpha = 0.1f))
                    com.humbertofneto.teleprompter.model.SectionType.OUTRO ->
                        Triple("OUTRO", Color(0xFF9C27B0), Color(0xFF4A148C).copy(alpha = 0.1f))
                    else ->
                        Triple(section.type.name, Color.Gray, Color.Gray.copy(alpha = 0.1f))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    border = BorderStroke(2.dp, borderColor),
                    colors = CardDefaults.cardColors(
                        containerColor = backgroundColor
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        // Section header
                        Text(
                            text = sectionLabel,
                            fontSize = (fontSize - 1).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = borderColor
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Section lines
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
                    }
                }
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
                    Button(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(80.dp)
                    ) {
                        Text(
                            text = if (isPlaying) "⏸" else "▶",
                            fontSize = 32.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Speed: ${String.format("%.1f", scrollSpeed)}x")
                        Row {
                            Button(
                                onClick = { if (scrollSpeed > 0.1f) scrollSpeed -= 0.1f }
                            ) {
                                Text("-")
                            }
                            Button(
                                onClick = { if (scrollSpeed < 5f) scrollSpeed += 0.1f }
                            ) {
                                Text("+")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            isPlaying = false
                            scope.launch {
                                scrollState.animateScrollTo(0)
                            }
                        }
                    ) {
                        Text("↑ Top", fontSize = 16.sp)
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
                            Button(onClick = { transposeSemitones-- }) {
                                Text("-")
                            }
                            Button(onClick = { transposeSemitones++ }) {
                                Text("+")
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Font: ${fontSize}sp")
                        Row {
                            Button(
                                onClick = { if (fontSize > 10) fontSize-- }
                            ) {
                                Text("-")
                            }
                            Button(
                                onClick = { if (fontSize < 32) fontSize++ }
                            ) {
                                Text("+")
                            }
                        }
                    }
                }
            }
        }
    }
}
