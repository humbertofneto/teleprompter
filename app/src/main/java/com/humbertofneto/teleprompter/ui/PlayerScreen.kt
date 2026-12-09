package com.humbertofneto.teleprompter.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)) // Dark background like QME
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
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )

            currentSong.artist?.let {
                Text(
                    text = it,
                    fontSize = (fontSize - 2).sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFAAAAAA)
                )
            }

            currentSong.key?.let {
                Text(
                    text = "Key: $it",
                    fontSize = (fontSize - 2).sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFAAAAAA)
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

                // Determine section label and colors (sober QME style)
                val (sectionLabel, borderColor) = when (section.type) {
                    com.humbertofneto.teleprompter.model.SectionType.VERSE ->
                        Pair("VERSE $verseCount", Color(0xFF43A047)) // Soft green
                    com.humbertofneto.teleprompter.model.SectionType.CHORUS ->
                        Pair("CHORUS", Color(0xFF43A047)) // Same green for consistency
                    com.humbertofneto.teleprompter.model.SectionType.BRIDGE ->
                        Pair("BRIDGE", Color(0xFF43A047))
                    com.humbertofneto.teleprompter.model.SectionType.INTRO ->
                        Pair("INTRO", Color(0xFF43A047))
                    com.humbertofneto.teleprompter.model.SectionType.OUTRO ->
                        Pair("OUTRO", Color(0xFF43A047))
                    else ->
                        Pair(section.type.name, Color(0xFF43A047))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    border = BorderStroke(2.dp, borderColor),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1A1A1A) // Dark background like example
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
                                                fontFamily = FontFamily.Monospace,
                                                color = Color.White
                                            )
                                        }
                                        is LinePart.ChordedText -> {
                                            Column {
                                                Text(
                                                    text = part.chord,
                                                    fontSize = (fontSize - 2).sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = Color(0xFF64B5F6), // Soft blue for chords
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = part.text,
                                                    fontSize = fontSize.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = Color.White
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

        // Control buttons - QME style reorganized
        Surface(
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF121212) // Darker background
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top row: Play button and Top button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Play/Pause Button (Pink/Red like QME)
                    FilledTonalButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(72.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFE91E63), // Pink/red
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isPlaying) "⏸" else "▶",
                            fontSize = 28.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    // Top button
                    OutlinedButton(
                        onClick = {
                            isPlaying = false
                            scope.launch {
                                scrollState.animateScrollTo(0)
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE0E0E0)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF616161))
                    ) {
                        Text("↑ Top", fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Controls row: Speed, Transpose, Font
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Speed controls
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Speed: ${String.format("%.1f", scrollSpeed)}x",
                            fontSize = 13.sp,
                            color = Color(0xFF9E9E9E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.Center) {
                            OutlinedButton(
                                onClick = { if (scrollSpeed > 0.1f) scrollSpeed -= 0.1f },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("−", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { if (scrollSpeed < 5f) scrollSpeed += 0.1f },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", fontSize = 20.sp)
                            }
                        }
                    }

                    // Transpose controls
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Transpose: ${if (transposeSemitones > 0) "+" else ""}$transposeSemitones",
                            fontSize = 13.sp,
                            color = Color(0xFF9E9E9E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.Center) {
                            OutlinedButton(
                                onClick = { transposeSemitones-- },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("♭", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { transposeSemitones++ },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("♯", fontSize = 20.sp)
                            }
                        }
                    }

                    // Font controls
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Font: ${fontSize}sp",
                            fontSize = 13.sp,
                            color = Color(0xFF9E9E9E)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.Center) {
                            OutlinedButton(
                                onClick = { if (fontSize > 10) fontSize-- },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("A−", fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { if (fontSize < 32) fontSize++ },
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFE0E0E0)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF616161)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("A+", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
