package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.model.LinePart
import com.humbertofneto.teleprompter.model.Line
import com.humbertofneto.teleprompter.model.Section
import com.humbertofneto.teleprompter.model.SectionType
import com.humbertofneto.teleprompter.parser.ChordProParser
import com.humbertofneto.teleprompter.transpose.TransposeEngine
import com.humbertofneto.teleprompter.viewmodel.LibraryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.text.AnnotatedString

// Data class to hold a visual chunk (portion of a line that fits on screen)
private data class VisualChunk(
    val chordsText: AnnotatedString,
    val lyricsText: String,
    val hasChords: Boolean
)

// Break a line into visual chunks that fit within maxCharsPerLine
private fun breakLineIntoChunks(line: Line, maxCharsPerLine: Int): List<VisualChunk> {
    if (maxCharsPerLine <= 0) return emptyList()

    val chunks = mutableListOf<VisualChunk>()
    var currentChordBuilder = AnnotatedString.Builder()
    var currentLyricsBuilder = StringBuilder()
    var currentLength = 0
    var hasAnyChords = false

    for (part in line.parts) {
        when (part) {
            is LinePart.Text -> {
                val text = part.text
                if (text.isEmpty()) continue

                // Simple approach: add entire text if it fits, otherwise break at spaces
                val textLength = text.length

                // If text fits entirely, add it
                if (currentLength + textLength <= maxCharsPerLine) {
                    currentChordBuilder.append(" ".repeat(textLength))
                    currentLyricsBuilder.append(text)
                    currentLength += textLength
                } else {
                    // Need to break - split at word boundaries
                    var remainingText = text
                    while (remainingText.isNotEmpty()) {
                        // Find the last space before maxCharsPerLine
                        val availableSpace = maxCharsPerLine - currentLength

                        // If no space available, start new chunk first
                        if (availableSpace <= 0) {
                            chunks.add(
                                VisualChunk(
                                    chordsText = currentChordBuilder.toAnnotatedString(),
                                    lyricsText = currentLyricsBuilder.toString(),
                                    hasChords = hasAnyChords
                                )
                            )
                            currentChordBuilder = AnnotatedString.Builder()
                            currentLyricsBuilder = StringBuilder()
                            currentLength = 0
                            hasAnyChords = false
                            continue  // Recalculate with new empty chunk
                        }

                        // If remaining text fits in available space, add it all
                        if (remainingText.length <= availableSpace) {
                            currentChordBuilder.append(" ".repeat(remainingText.length))
                            currentLyricsBuilder.append(remainingText)
                            currentLength += remainingText.length
                            break
                        }

                        // Find last space within available space
                        val breakPoint = remainingText.lastIndexOf(' ', availableSpace - 1)

                        if (breakPoint > 0) {
                            // Break at space (include the space with current chunk)
                            val chunk = remainingText.substring(0, breakPoint + 1)
                            currentChordBuilder.append(" ".repeat(chunk.length))
                            currentLyricsBuilder.append(chunk)
                            remainingText = remainingText.substring(breakPoint + 1)

                            // Start new chunk
                            chunks.add(
                                VisualChunk(
                                    chordsText = currentChordBuilder.toAnnotatedString(),
                                    lyricsText = currentLyricsBuilder.toString(),
                                    hasChords = hasAnyChords
                                )
                            )
                            currentChordBuilder = AnnotatedString.Builder()
                            currentLyricsBuilder = StringBuilder()
                            currentLength = 0
                            hasAnyChords = false
                        } else {
                            // No space found within available space
                            // If current chunk is not empty, close it and start fresh
                            if (currentLength > 0) {
                                chunks.add(
                                    VisualChunk(
                                        chordsText = currentChordBuilder.toAnnotatedString(),
                                        lyricsText = currentLyricsBuilder.toString(),
                                        hasChords = hasAnyChords
                                    )
                                )
                                currentChordBuilder = AnnotatedString.Builder()
                                currentLyricsBuilder = StringBuilder()
                                currentLength = 0
                                hasAnyChords = false
                                // Don't break - continue loop to process remainingText with new chunk
                            } else {
                                // Current chunk is empty, force add what we can
                                // This handles very long words that exceed maxCharsPerLine
                                val maxFit = minOf(remainingText.length, maxCharsPerLine)
                                val chunk = remainingText.substring(0, maxFit)
                                currentChordBuilder.append(" ".repeat(chunk.length))
                                currentLyricsBuilder.append(chunk)
                                currentLength += chunk.length

                                if (remainingText.length > maxFit) {
                                    remainingText = remainingText.substring(maxFit)
                                    // Close chunk and continue
                                    chunks.add(
                                        VisualChunk(
                                            chordsText = currentChordBuilder.toAnnotatedString(),
                                            lyricsText = currentLyricsBuilder.toString(),
                                            hasChords = hasAnyChords
                                        )
                                    )
                                    currentChordBuilder = AnnotatedString.Builder()
                                    currentLyricsBuilder = StringBuilder()
                                    currentLength = 0
                                    hasAnyChords = false
                                } else {
                                    break
                                }
                            }
                        }
                    }
                }
            }
            is LinePart.ChordedText -> {
                val chord = part.chord
                val text = part.text

                // Calculate column width for this chord+text pair
                val columnWidth = if (text.isBlank()) {
                    chord.length + 2
                } else {
                    maxOf(chord.length, text.length)
                }

                // Check if adding this chord+text would exceed limit
                // If chord+text itself is longer than max, allow it (edge case)
                if (currentLength + columnWidth > maxCharsPerLine && currentLength > 0 && columnWidth <= maxCharsPerLine) {
                    // Save current chunk
                    chunks.add(
                        VisualChunk(
                            chordsText = currentChordBuilder.toAnnotatedString(),
                            lyricsText = currentLyricsBuilder.toString(),
                            hasChords = hasAnyChords
                        )
                    )

                    // Start new chunk
                    currentChordBuilder = AnnotatedString.Builder()
                    currentLyricsBuilder = StringBuilder()
                    currentLength = 0
                    // hasAnyChords will be set to true when we add the chord below
                }

                // Add chord
                currentChordBuilder.pushStyle(
                    SpanStyle(
                        color = Color(0xFF64B5F6),
                        fontWeight = FontWeight.Bold
                    )
                )
                currentChordBuilder.append(chord)
                currentChordBuilder.pop()

                // Pad chord line
                val chordPadding = columnWidth - chord.length
                if (chordPadding > 0) {
                    currentChordBuilder.append(" ".repeat(chordPadding))
                }

                // Add text
                currentLyricsBuilder.append(text)

                // Pad lyrics line
                val textPadding = columnWidth - text.length
                if (textPadding > 0) {
                    currentLyricsBuilder.append(" ".repeat(textPadding))
                }

                currentLength += columnWidth
                hasAnyChords = true
            }
        }
    }

    // Add final chunk if not empty
    if (currentLength > 0) {
        chunks.add(
            VisualChunk(
                chordsText = currentChordBuilder.toAnnotatedString(),
                lyricsText = currentLyricsBuilder.toString(),
                hasChords = hasAnyChords
            )
        )
    }

    return chunks.ifEmpty {
        // Return empty chunk if line had no content
        listOf(VisualChunk(AnnotatedString(""), "", false))
    }
}

@Composable
fun PlayerScreen(
    songId: Int? = null,
    onBackClick: (() -> Unit)? = null,
    viewModel: LibraryViewModel? = null,
    playlistSongs: List<com.humbertofneto.teleprompter.database.Song>? = null,
    currentSongIndex: Int? = null,
    onNextSong: (() -> Unit)? = null,
    onPreviousSong: (() -> Unit)? = null,
    playlistName: String? = null,
    onEditSong: ((Int) -> Unit)? = null
) {
    // Sample song hardcoded for testing (fallback)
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

    // Load song from database if songId provided
    var chordProContent by remember { mutableStateOf(sampleChordPro) }
    var songTitle by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(songId != null) }
    var baseSong by remember { mutableStateOf<com.humbertofneto.teleprompter.model.ChordProSong?>(null) }
    var dbSong by remember { mutableStateOf<com.humbertofneto.teleprompter.database.Song?>(null) }  // Song from database

    val parser = remember { ChordProParser() }
    val transposeEngine = remember { TransposeEngine() }

    var transposeSemitones by remember { mutableIntStateOf(0) }
    var fontSize by remember { mutableIntStateOf(12) }
    var scrollSpeed by remember { mutableFloatStateOf(0.1f) }
    var scrollMode by remember { mutableStateOf("MANUAL") }  // "MANUAL" or "BPM"
    var manualBPM by remember { mutableIntStateOf(120) }  // User-adjustable BPM
    var isPlaying by remember { mutableStateOf(false) }
    var showSpeedIndicator by remember { mutableStateOf(false) }
    var showFontIndicator by remember { mutableStateOf(false) }
    var showTransposeIndicator by remember { mutableStateOf(false) }
    var showBPMIndicator by remember { mutableStateOf(false) }
    var showBPMDialog by remember { mutableStateOf(false) }
    var isEditingExistingBPM by remember { mutableStateOf(false) }
    var bpmInputText by remember { mutableStateOf("120") }
    var bpmError by remember { mutableStateOf<String?>(null) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var speedInputText by remember { mutableStateOf("1.0") }
    var speedError by remember { mutableStateOf<String?>(null) }

    // Drag & drop states (main sections)
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dropTargetIndex by remember { mutableStateOf<Int?>(null) }

    // Drag & drop states (summary circles)
    var draggingSummaryIndex by remember { mutableStateOf<Int?>(null) }
    var summaryDragOffset by remember { mutableFloatStateOf(0f) }
    var summaryDropTargetIndex by remember { mutableStateOf<Int?>(null) }

    // Auto-scroll state for drag & drop
    var autoScrollDirection by remember { mutableIntStateOf(0) } // -1 = up, 0 = none, 1 = down

    val scope = rememberCoroutineScope()

    val scrollState = rememberScrollState()

    // Auto-scroll while dragging
    LaunchedEffect(autoScrollDirection) {
        while (autoScrollDirection != 0) {
            val scrollAmount = autoScrollDirection * 60 // pixels per frame - increased for better responsiveness
            val newValue = (scrollState.value + scrollAmount).coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(newValue)
            delay(16.milliseconds) // ~60fps
        }
    }

    // State for pending section navigation (when user clicks summary circle during playback)
    // MUST be defined here (not inside BoxWithConstraints) so auto-scroll can access it
    var pendingSectionIndex by remember { mutableStateOf<Int?>(null) }
    // Frames to freeze after navigation completes (allows scroll state to settle)
    var freezeFramesRemaining by remember { mutableIntStateOf(0) }

    // Load song and update lastPlayed when songId changes
    LaunchedEffect(songId) {
        isPlaying = false
        scrollState.scrollTo(0)

        if (songId != null && viewModel != null) {
            val song = viewModel.getSongById(songId)
            dbSong = song  // Store in state variable for access throughout the composable
            if (song != null) {
                // Load preferred scroll speed (or default 0.1x)
                scrollSpeed = song.preferredScrollSpeed ?: 0.1f

                // Load BPM from database (preferredBPM overrides tempo, default 120)
                manualBPM = song.preferredBPM ?: song.tempo ?: 120

                // Load preferred scroll mode (or default MANUAL)
                scrollMode = song.preferredScrollMode ?: "MANUAL"

                // Load preferred font size (or default 12)
                fontSize = song.preferredFontSize ?: 12

                // Load preferred transpose (or default 0)
                transposeSemitones = song.preferredTranspose ?: 0

                // If song has no BPM, force MANUAL mode
                if (song.tempo == null && song.preferredBPM == null) {
                    scrollMode = "MANUAL"
                }

                chordProContent = song.chordProContent
                songTitle = song.title

                // Parse ChordPro asynchronously
                baseSong = parser.parse(chordProContent)

                // Update lastPlayed timestamp
                viewModel.updateLastPlayed(songId)
            }
            isLoading = false
        } else {
            // Sample song always uses default speed and BPM
            scrollSpeed = 0.1f
            manualBPM = 120
            scrollMode = "MANUAL"
            transposeSemitones = 0
            baseSong = parser.parse(chordProContent)
            isLoading = false
        }
    }

    val currentSong = remember(baseSong, transposeSemitones) {
        val song = baseSong  // Capture in local variable for smart cast
        if (song == null) null
        else if (transposeSemitones == 0) song
        else transposeEngine.transposeSong(song, transposeSemitones)
    }

    // CRITICAL: Build verse numbers map ONCE based on ORIGINAL order from database
    // NEVER recalculate after reordering! This preserves verse identity.
    // User wants "Verse 2" to stay "Verse 2" when moved above "Verse 1"
    val verseNumbersState = remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val lastProcessedSongIdentifier = remember { mutableStateOf<String?>(null) }

    // Use first section's ID as unique identifier for the song content
    // This ensures we only recalculate when the ACTUAL song content changes
    val songContentIdentifier = baseSong?.sections?.firstOrNull()?.id

    // Calculate ONLY when the song content actually changes (not just songId)
    // This prevents calculating with wrong baseSong when songId changes before baseSong loads
    LaunchedEffect(songContentIdentifier) {
        val currentSong = baseSong

        if (currentSong != null && songContentIdentifier != null &&
            songContentIdentifier != lastProcessedSongIdentifier.value) {

            val map = mutableMapOf<String, Int>()
            var counter = 0
            currentSong.sections.forEach { section ->
                if (section.type == SectionType.VERSE) {
                    counter++
                    map[section.id] = counter
                }
            }
            verseNumbersState.value = map
            lastProcessedSongIdentifier.value = songContentIdentifier
            android.util.Log.d("VERSE_NUMBERS", "🔢 Calculated verse numbers for songId=$songId, identifier=${songContentIdentifier.take(8)}: $map")
        } else if (currentSong == null) {
            android.util.Log.d("VERSE_NUMBERS", "⏳ Waiting for baseSong to load for songId=$songId")
        } else if (songContentIdentifier == lastProcessedSongIdentifier.value) {
            android.util.Log.d("VERSE_NUMBERS", "⏭️ Skipping recalc - already processed identifier=${songContentIdentifier?.take(8)}")
        }
    }

    val verseNumbers = verseNumbersState.value

    // Reset scroll position when transpose changes (content layout changes)
    LaunchedEffect(transposeSemitones) {
        scrollState.scrollTo(0)
    }

    // Auto-save scroll speed when it changes
    LaunchedEffect(scrollSpeed) {
        if (songId != null && viewModel != null && dbSong != null) {
            viewModel.updateScrollSpeed(songId, scrollSpeed)
        }
    }

    // Auto-save scroll mode when it changes
    LaunchedEffect(scrollMode) {
        if (songId != null && viewModel != null && dbSong != null) {
            viewModel.updateScrollMode(songId, scrollMode)
        }
    }

    // Auto-save BPM when it changes
    LaunchedEffect(manualBPM) {
        if (songId != null && viewModel != null && dbSong != null) {
            viewModel.updateBPM(songId, manualBPM)
        }
    }

    // Auto-save font size when it changes
    LaunchedEffect(fontSize) {
        if (songId != null && viewModel != null && dbSong != null) {
            viewModel.updateFontSize(songId, fontSize)
        }
    }

    // Auto-save transpose when it changes
    LaunchedEffect(transposeSemitones) {
        if (songId != null && viewModel != null && dbSong != null) {
            viewModel.updateTranspose(songId, transposeSemitones)
            // Also update the displayed key in the database (for lists)
            // currentSong has the transposed key calculated by TransposeEngine
            currentSong?.key?.let { transposedKey ->
                viewModel.updateKey(songId, transposedKey)
            }
        }
    }

    // Helper function to show speed indicator
    fun showSpeedChange() {
        scope.launch {
            showSpeedIndicator = true
            delay(1000.milliseconds)
            showSpeedIndicator = false
        }
    }

    // Helper function to show font indicator
    fun showFontChange() {
        scope.launch {
            showFontIndicator = true
            delay(1000.milliseconds)
            showFontIndicator = false
        }
    }

    // Helper function to show transpose indicator
    fun showTransposeChange() {
        scope.launch {
            showTransposeIndicator = true
            delay(1000.milliseconds)
            showTransposeIndicator = false
        }
    }

    // Helper function to show BPM indicator
    fun showBPMChange() {
        scope.launch {
            showBPMIndicator = true
            delay(1000.milliseconds)
            showBPMIndicator = false
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenWidth = configuration.screenWidthDp.dp

    // Responsive topbar font size based on screen width
    val topBarFontSize = when {
        screenWidth < 360.dp -> if (isLandscape) 12.sp else 14.sp  // Small screens
        screenWidth < 600.dp -> if (isLandscape) 14.sp else 16.sp  // Normal phones
        else -> if (isLandscape) 16.sp else 18.sp  // Tablets/large screens
    }

    val topBarPadding = if (isLandscape) 4.dp else 8.dp
    val contentPadding = if (isLandscape) 12.dp else 16.dp
    val cardInnerPadding = if (isLandscape) 12.dp else 16.dp

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212)) // Dark background like QME
        ) {
            // Back button with playlist name (if in playlist)
            if (onBackClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(topBarPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Green circle with arrow icon
                val backCircleSize = if (isLandscape) 32.dp else 40.dp
                val backIconSize = if (isLandscape) 18.dp else 22.dp

                Box(
                    modifier = Modifier
                        .size(backCircleSize)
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
                        modifier = Modifier.size(backIconSize)
                    )
                }

                // Header text: Playlist - Song or just Song
                val headerText = when {
                    playlistName != null && songTitle.isNotEmpty() -> "$playlistName - $songTitle"
                    playlistName != null -> playlistName
                    songTitle.isNotEmpty() -> songTitle
                    else -> ""
                }

                if (headerText.isNotEmpty()) {
                    Text(
                        text = headerText,
                        fontSize = topBarFontSize,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f) // Fill available space
                    )
                }
            }
        }

        // Song content area
        if (currentSong != null) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val density = LocalDensity.current
                val screenHeightPx = with(density) { maxHeight.toPx() }

                // Calculate available width considering ALL paddings: contentPadding, cardInnerPadding, border, and safety margin
                val totalHorizontalPadding = with(density) {
                    (contentPadding * 2).toPx() + (cardInnerPadding * 2).toPx() + (2.dp * 2).toPx() // border width
                }
                val availableWidthPx = with(density) {
                    (this@BoxWithConstraints.maxWidth.toPx() - totalHorizontalPadding) * 0.97f // 3% safety margin
                }
                val charWidthPx = with(density) { (fontSize * 0.63f).sp.toPx() } // Balanced monospace approx
                val maxCharsPerLine = (availableWidthPx / charWidthPx).toInt()

                // Sections with cards - track positions for active state (MOVED BEFORE SUMMARY)
                // CRITICAL: Use Section.id as key (UUID) for stable identity across reordering
                // Each Section has unique ID that never changes, even when array is reordered
                // This eliminates all timing issues - maps never need to be cleared!
                val sectionPositions = remember { mutableStateMapOf<String, Float>() }
                val sectionHeights = remember { mutableStateMapOf<String, Float>() }
                val activeSectionIndex by remember {
                    derivedStateOf {
                        if (sectionPositions.isEmpty()) return@derivedStateOf 0

                        val currentScroll = scrollState.value.toFloat()

                        // Special case: at song start, always show first section active
                        if (currentScroll < 100f) {
                            return@derivedStateOf 0
                        }

                        // Reading line: 150px below viewport top (near top but with space)
                        val readingLineY = currentScroll + 150f

                        // Active section = most advanced section that has reached the reading line
                        var activeIndex = 0
                        currentSong.sections.forEachIndexed { index, section ->
                            val position = sectionPositions[section.id]
                            if (position != null && position <= readingLineY && index > activeIndex) {
                                activeIndex = index
                            }
                        }
                        activeIndex
                    }
                }

                // Auto-scroll effect - MUST be after activeSectionIndex and sectionPositions declarations
                LaunchedEffect(isPlaying, scrollMode, manualBPM, scrollSpeed, scrollState.maxValue, currentSong, chordProContent) {
                    if (isPlaying) {
                        var lastScrollValue = scrollState.value
                        var fractionalAccumulator = 0f
                        var previousMaxValue = scrollState.maxValue
                        var lastActiveSectionTracked = activeSectionIndex
                        var skipFramesAfterJump = 0  // Skip visual updates but keep calculating

                        while (isPlaying) {
                            delay(16.milliseconds)

                            // Check whether to jump to pending section
                            val currentPending = pendingSectionIndex
                            if (currentPending != null) {
                                // ALWAYS wait for next section change (any change) before jumping
                                // This gives the user the "right timing" feeling they want
                                val shouldJump = activeSectionIndex != lastActiveSectionTracked

                                if (shouldJump) {
                                    val targetSection = currentSong.sections.getOrNull(currentPending)
                                    val rawTargetPos = if (targetSection != null) sectionPositions[targetSection.id]?.toInt() ?: 0 else 0
                                    // Subtract offset (150px) so section appears near top but not at the very top
                                    val targetPos = (rawTargetPos - 150).coerceAtLeast(0).coerceAtMost(scrollState.maxValue)

                                    android.util.Log.d("AUTOSCROLL", "=== JUMP: pending=$currentPending, active=$activeSectionIndex, raw=$rawTargetPos, jumping to $targetPos ===")

                                    // INSTANT jump - but skip next 3 frames to let Compose catch up
                                    // Keeps the scroll speed calculation running without visual stutter
                                    scrollState.scrollTo(targetPos)
                                    lastScrollValue = scrollState.value
                                    // DON'T reset fractionalAccumulator - keep it flowing smoothly!
                                    skipFramesAfterJump = 3  // Skip visual updates for 3 frames (~50ms)
                                    lastActiveSectionTracked = activeSectionIndex
                                    pendingSectionIndex = null

                                    android.util.Log.d("AUTOSCROLL", "=== JUMP COMPLETE: now at ${scrollState.value}, skipping 3 frames ===")
                                }
                            }

                            // Update tracked section if it changed (but no pending navigation)
                            if (activeSectionIndex != lastActiveSectionTracked) {
                                lastActiveSectionTracked = activeSectionIndex
                            }

                            // If freeze frames remaining, let accumulator BUILD UP during freeze
                            if (freezeFramesRemaining > 0) {
                                lastScrollValue = scrollState.value
                                freezeFramesRemaining--
                            }

                            // Detect content size change (transpose, font change, etc.)
                            if (scrollState.maxValue != previousMaxValue) {
                                fractionalAccumulator = 0f
                                previousMaxValue = scrollState.maxValue

                                if (lastScrollValue > scrollState.maxValue) {
                                    lastScrollValue = scrollState.maxValue
                                    scrollState.scrollTo(lastScrollValue)
                                }
                            }

                            // Calculate effective speed
                            val effectiveSpeed = if (scrollMode == "BPM" && scrollState.maxValue > 0) {
                                val totalLines = currentSong.sections.sumOf { it.lines.size }
                                val beatsPerLine = 2.0f
                                val songDurationSeconds = (totalLines * beatsPerLine) / (manualBPM / 60f)
                                val pixelsPerSecond = scrollState.maxValue / songDurationSeconds
                                val calculatedSpeed = pixelsPerSecond / (60f * 1.67f)
                                calculatedSpeed.coerceIn(0.1f, 10.0f)
                            } else {
                                scrollSpeed
                            }

                            val scrollIncrementFloat = (effectiveSpeed * 1.67f).coerceIn(0f, 100f)
                            fractionalAccumulator += scrollIncrementFloat
                            fractionalAccumulator = fractionalAccumulator.coerceIn(0f, 20f)

                            val scrollIncrement = fractionalAccumulator.toInt()
                            fractionalAccumulator -= scrollIncrement

                            val expectedScroll = lastScrollValue + scrollIncrement

                            // If reached end AND has pending, jump immediately (can't wait for section change)
                            val currentPending2 = pendingSectionIndex
                            if (currentPending2 != null && lastScrollValue >= scrollState.maxValue) {
                                val targetSection2 = currentSong.sections.getOrNull(currentPending2)
                                val rawTargetPos = if (targetSection2 != null) sectionPositions[targetSection2.id]?.toInt() ?: 0 else 0
                                // Subtract offset (150px) so section appears near top but not at the very top
                                val targetPos = (rawTargetPos - 150).coerceAtLeast(0).coerceAtMost(scrollState.maxValue)

                                android.util.Log.d("AUTOSCROLL", "=== JUMP: reachedEnd, pending=$currentPending2, raw=$rawTargetPos, jumping to $targetPos ===")

                                // INSTANT jump - but skip next 3 frames to let Compose catch up
                                scrollState.scrollTo(targetPos)
                                lastScrollValue = scrollState.value
                                // DON'T reset fractionalAccumulator - keep it flowing smoothly!
                                skipFramesAfterJump = 3  // Skip visual updates for 3 frames (~50ms)
                                pendingSectionIndex = null

                                android.util.Log.d("AUTOSCROLL", "=== JUMP COMPLETE: now at ${scrollState.value}, skipping 3 frames ===")
                            }

                            try {
                                // Skip frames after jump OR freeze - but keep calculating!
                                if (skipFramesAfterJump > 0) {
                                    skipFramesAfterJump--
                                    lastScrollValue = scrollState.value
                                    // DON'T scroll, but accumulator keeps building
                                } else if (freezeFramesRemaining == 0) {
                                    if (scrollState.value == lastScrollValue) {
                                        val safeScroll = expectedScroll.coerceAtMost(scrollState.maxValue)

                                        // Try to scroll
                                        val beforeScroll = scrollState.value
                                        scrollState.scrollTo(safeScroll)
                                        val afterScroll = scrollState.value

                                        // Check if scroll actually moved
                                        if (afterScroll == beforeScroll && beforeScroll >= scrollState.maxValue) {
                                            // Reached end! Stop auto-scroll
                                            android.util.Log.d("AUTOSCROLL", "=== REACHED END: at $afterScroll, maxValue=${scrollState.maxValue} ===")
                                            isPlaying = false
                                            break
                                        }

                                        lastScrollValue = scrollState.value
                                    } else {
                                        android.util.Log.d("AUTOSCROLL", "ELSE BLOCK: scrollState=${scrollState.value} != last=$lastScrollValue -> MANUAL SCROLL DETECTED")
                                        lastScrollValue = scrollState.value
                                        fractionalAccumulator = 0f
                                    }
                                } else {
                                    lastScrollValue = scrollState.value
                                    // DON'T scroll during freeze, but accumulator keeps building
                                }
                            } catch (e: Exception) {
                                android.util.Log.d("AUTOSCROLL", "EXCEPTION: ${e.message}")
                                lastScrollValue = scrollState.value
                            }
                        }
                    }
                }

                // Helper function to abbreviate section labels for summary circles
                fun abbreviateLabel(section: Section, verseNumber: Int): String {
                    // CRITICAL: PRESERVE original labels! Never recalculate based on position.
                    // User wants sections to keep their identity when reordering
                    val customLabel = section.label

                    // If section has a label, ALWAYS use it (including "Verse N")
                    if (customLabel != null) {
                        val lower = customLabel.lowercase()
                        return when {
                            // ALL verse labels (including "Verse 1", "Verse 2") - extract number
                            lower.contains("verse") -> {
                                val num = customLabel.filter { it.isDigit() }.takeIf { it.isNotEmpty() } ?: verseNumber.toString()
                                "V$num"
                            }
                            lower.contains("pre") && lower.contains("chorus") -> "PC"
                            lower.contains("chorus") -> "C"
                            lower.contains("bridge") -> {
                                val num = customLabel.filter { it.isDigit() }
                                if (num.isNotEmpty()) "B$num" else "B"
                            }
                            lower.contains("interlude") -> "IN"
                            lower.contains("intro") -> "I"
                            lower.contains("outro") -> "O"
                            lower.contains("ending") -> "EN"
                            lower.contains("instrumental") || lower.contains("inst") -> "INST"
                            lower.contains("tab") -> "T"
                            // If label doesn't match patterns, use first 1-2 chars
                            else -> customLabel.take(2).uppercase()
                        }
                    }

                    // No label in file - use type-based defaults with verseNumber param
                    return when (section.type) {
                        SectionType.VERSE -> "V$verseNumber"
                        SectionType.CHORUS -> "C"
                        SectionType.BRIDGE -> "B"
                        SectionType.INTRO -> "I"
                        SectionType.OUTRO -> "O"
                        SectionType.ENDING -> "EN"
                        SectionType.INTERLUDE -> "IN"
                        SectionType.INST -> "INST"
                        SectionType.TAB -> "T"
                        else -> "?"
                    }
                }

                // Outer Column: Title/Metadata (fixed) + Summary (fixed) + Scrollable content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E0E0E))
                ) {
                    // Title and Metadata (fixed at top, not scrollable)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E0E0E))
                            .padding(contentPadding)
                    ) {
                        // Title
                        Text(
                            text = currentSong.title,
                            fontSize = (fontSize + 4).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Metadata in one line: Artist - Key - BPM
                        val metadataText = buildString {
                            currentSong.artist?.let {
                                append(it)
                            }
                            currentSong.key?.let {
                                if (isNotEmpty()) append(" - ")
                                append("Key: $it")
                            }
                            dbSong?.tempo?.let { tempo ->
                                if (isNotEmpty()) append(" - ")
                                append("BPM: $tempo")
                            }
                        }

                        if (metadataText.isNotEmpty()) {
                            Text(
                                text = metadataText,
                                fontSize = (fontSize - 2).sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFAAAAAA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))
                    }

                    // verseNumbers map already created at top level (after currentSong)
                    // Section Navigation Summary Row (fixed below title/metadata)
                    // Responsive: on large screens fills width with SpacedBy, on small screens scrolls horizontally
                    val isLargeScreen = screenWidth >= 600.dp
                    val isSmallScreen = screenWidth < 360.dp

                    // Calculate circle size once for all circles and drop indicator
                    val summaryCircleSize = when {
                        isLargeScreen && isLandscape -> 56.dp  // Tablet landscape: biggest
                        isLargeScreen -> 48.dp                  // Tablet portrait: big
                        isLandscape -> 40.dp               // Phone landscape: medium-large
                        isSmallScreen -> 28.dp             // Small screen: compact
                        else -> 36.dp                      // Phone portrait: medium
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (!isLargeScreen) {
                                    // Small screens: enable horizontal scroll
                                    Modifier.horizontalScroll(rememberScrollState())
                                } else {
                                    // Large screens: no scroll, badges fill available width
                                    Modifier
                                }
                            )
                            .background(Color(0xFF0E0E0E))
                            .padding(horizontal = contentPadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        currentSong.sections.forEachIndexed { index, section ->
                            key(section.id) {  // CRITICAL: Use section.id (UUID) not index - same as cards
                                // SIMPLIFIED: Show clear drop indicator bar instead of moving circles
                                val shouldShowDropIndicator = draggingSummaryIndex != null && summaryDropTargetIndex != null &&
                                    index == summaryDropTargetIndex && draggingSummaryIndex != index

                                // Drop indicator bar before this circle
                                if (shouldShowDropIndicator) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(summaryCircleSize)  // Matches circle size for responsiveness
                                            .background(
                                                color = Color(0xFF43A047),
                                                shape = RoundedCornerShape(2.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }

                                // Get verse number from SHARED map (same as cards)
                                // If not in map, extract from label, or use 0 as last resort
                                val verseNum = verseNumbers[section.id] ?: run {
                                    val extracted = section.label?.filter { it.isDigit() }?.toIntOrNull() ?: 0
                                    android.util.Log.d("CIRCLE_LABEL", "⚠️ Section ${section.id.take(8)} NOT in verseNumbers map! label='${section.label}' extracted=$extracted")
                                    extracted
                                }

                                // Circle label - use intelligent abbreviation from custom labels
                                val circleLabel = abbreviateLabel(section, verseNum)
                                android.util.Log.d("CIRCLE_LABEL", "🔵 Section ${section.id.take(8)} type=${section.type} label='${section.label}' verseNum=$verseNum → circleLabel='$circleLabel'")

                            // Section color (MUST match main section badges exactly)
                            val sectionColor = when (section.type) {
                                SectionType.VERSE -> Color(0xFF43A047) // Green
                                SectionType.CHORUS -> Color(0xFFFFA726) // Orange
                                SectionType.BRIDGE -> Color(0xFFAB47BC) // Purple
                                SectionType.INTRO -> Color(0xFF42A5F5) // Blue
                                SectionType.OUTRO -> Color(0xFFEF5350) // Red
                                SectionType.ENDING -> Color(0xFFEC407A) // Pink
                                SectionType.INTERLUDE -> Color(0xFF26C6DA) // Cyan
                                SectionType.INST -> Color(0xFFFFEB3B) // Yellow
                                SectionType.TAB -> Color(0xFF78909C) // Blue-gray
                                else -> Color(0xFF9E9E9E) // Gray
                            }

                            // Determine circle color based on state
                            val circleColor = if (!isPlaying) {
                                // Not playing: all sections INACTIVE (beige)
                                Color(0xFFC8B895)
                            } else {
                                // Playing state logic:
                                val isActive = (index == activeSectionIndex)
                                val isPending = (index == pendingSectionIndex)
                                when {
                                    isPending -> Color(0xFF42A5F5) // Pending pulses in BLUE
                                    isActive -> sectionColor // Active shows section color
                                    else -> Color(0xFFC8B895) // Inactive beige
                                }
                            }

                            // Text color should match circle color (so text pulses blue too when pending)
                            val textColor = circleColor

                            // Circle width - varies by label length, height already calculated above
                            // Need screen size flags for width calculation
                            val isTablet = screenWidth >= 600.dp
                            val isSmallScreen = screenWidth < 360.dp
                            val summaryCircleWidth = when (circleLabel.length) {
                                1 -> summaryCircleSize  // Single char (V, C, B, I, O, T, ?)
                                2 -> when {  // Two chars (PC, IL, V1, B2)
                                    isTablet && isLandscape -> 70.dp
                                    isTablet -> 60.dp
                                    isLandscape -> 50.dp
                                    isSmallScreen -> 34.dp
                                    else -> 44.dp
                                }
                                3 -> when {  // Three chars
                                    isTablet && isLandscape -> 84.dp
                                    isTablet -> 72.dp
                                    isLandscape -> 60.dp
                                    isSmallScreen -> 40.dp
                                    else -> 52.dp
                                }
                                else -> when {  // Four+ chars (INST)
                                    isTablet && isLandscape -> 98.dp
                                    isTablet -> 84.dp
                                    isLandscape -> 70.dp
                                    isSmallScreen -> 46.dp
                                    else -> 60.dp
                                }
                            }
                            val summaryFontSize = when {
                                isTablet && isLandscape -> 18.sp
                                isTablet -> 16.sp
                                isLandscape -> 14.sp
                                isSmallScreen -> 10.sp
                                else -> 12.sp
                            }

                            // Pulsing animation for pending section - ONLY create when actually pending
                            val isPending = (index == pendingSectionIndex)
                            val pulseAlpha = if (isPending) {
                                val infiniteTransition = rememberInfiniteTransition(label = "pending_pulse_$index")
                                val alpha by infiniteTransition.animateFloat(
                                    initialValue = 1f,
                                    targetValue = 0.3f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(500, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "pulse_alpha_$index"
                                )
                                alpha
                            } else {
                                1f
                            }

                            val isDraggingSummary = draggingSummaryIndex == index

                            Box(
                                modifier = Modifier
                                    // SIMPLIFIED: Don't offset the circle - keep it in place
                                    // Only show visual indicator at drop position
                                    .alpha(if (isDraggingSummary) 0.9f else if (draggingSummaryIndex != null) 0.5f else pulseAlpha)
                                    .scale(if (isDraggingSummary) 1.15f else 1f)
                                    .size(height = summaryCircleSize, width = summaryCircleWidth)
                                    .border(
                                        width = if (isDraggingSummary) 3.dp else 2.dp,
                                        color = if (isDraggingSummary) Color(0xFF43A047) else circleColor,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .background(Color(0xFF0E0E0E))
                                    .pointerInput(index) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                // Long press detected - start drag
                                                isPlaying = false // Pause auto-scroll
                                                draggingSummaryIndex = index
                                                summaryDragOffset = 0f
                                                summaryDropTargetIndex = index
                                                android.util.Log.d("SUMMARY_DRAG", "✅ Long press drag started on summary circle $index")
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (draggingSummaryIndex == index) {
                                                    summaryDragOffset += dragAmount.x

                                                    // Calculate using REAL circle width (varies by label length)
                                                    val totalSections = currentSong.sections.size

                                                    // Convert summaryCircleWidth (Dp) to pixels
                                                    val circleWidthPx = with(density) { summaryCircleWidth.toPx() }

                                                    // Adaptive threshold: 40% of circle width (same logic as vertical)
                                                    val threshold = circleWidthPx * 0.4f

                                                    // Calculate position change based on actual circle width
                                                    val positionChange = if (summaryDragOffset > threshold) {
                                                        ((summaryDragOffset - threshold) / circleWidthPx).toInt() + 1
                                                    } else if (summaryDragOffset < -threshold) {
                                                        ((summaryDragOffset + threshold) / circleWidthPx).toInt() - 1
                                                    } else {
                                                        0
                                                    }

                                                    val newTarget = (index + positionChange).coerceIn(0, totalSections - 1)

                                                    if (summaryDropTargetIndex != newTarget) {
                                                        android.util.Log.d("SUMMARY_DRAG", "🎯 Target: $index → $newTarget (offset=${summaryDragOffset.toInt()}px)")
                                                    }
                                                    summaryDropTargetIndex = newTarget
                                                }
                                            },
                                            onDragEnd = {
                                                // Handle drop
                                                if (draggingSummaryIndex == index) {
                                                    val toIndex = summaryDropTargetIndex ?: index

                                                    if (index != toIndex) {
                                                        android.util.Log.d("SUMMARY_DRAG", "📍 DROP: from=$index → to=$toIndex")

                                                        // CRITICAL: Reorder baseSong (untransposed), not currentSong
                                                        // Capture baseSong in local variable for smart cast
                                                        val currentBaseSong = baseSong
                                                        if (currentBaseSong == null) {
                                                            android.util.Log.e("SUMMARY_DRAG", "❌ baseSong is null, cannot reorder")
                                                        } else {
                                                            val newSections = currentBaseSong.sections.toMutableList()

                                                            // LOG: Original order (with first words to distinguish sections)
                                                            val sectionLabel = { s: Section ->
                                                                val preview = s.lines.firstOrNull()?.parts?.joinToString("") {
                                                                    when (it) {
                                                                        is LinePart.Text -> it.text
                                                                        is LinePart.ChordedText -> it.text
                                                                    }
                                                                }?.take(15) ?: ""
                                                                "${s.type}(${preview}...)"
                                                            }
                                                            android.util.Log.d("SUMMARY_DRAG", "BEFORE: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")

                                                            val movedSection = newSections.removeAt(index)
                                                            android.util.Log.d("SUMMARY_DRAG", "REMOVED ${sectionLabel(movedSection)} from $index")
                                                            android.util.Log.d("SUMMARY_DRAG", "AFTER REMOVE: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")

                                                            // toIndex is calculated as final position (index + positionChange)
                                                            // Count how many elements come before toIndex in original array (excluding index itself)
                                                            val elementsBefore = (0 until toIndex).count { it != index }
                                                            android.util.Log.d("SUMMARY_DRAG", "INSERT at $elementsBefore (toIndex=$toIndex, index=$index)")
                                                            newSections.add(elementsBefore, movedSection)

                                                            android.util.Log.d("SUMMARY_DRAG", "AFTER ADD at $elementsBefore: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")
                                                            android.util.Log.d("SUMMARY_DRAG", "✅ DONE: moved to position $elementsBefore")

                                                            // LOG: Show verse labels after reorder
                                                            android.util.Log.d("SUMMARY_DRAG", "🏷️ LABELS AFTER REORDER:")
                                                            newSections.forEachIndexed { i, s ->
                                                                if (s.type == SectionType.VERSE) {
                                                                    android.util.Log.d("SUMMARY_DRAG", "   [$i] VERSE id=${s.id.take(8)} label='${s.label}'")
                                                                }
                                                            }

                                                            // Create reordered song from baseSong
                                                            val reorderedSong = currentBaseSong.copy(sections = newSections)

                                                            // Serialize
                                                            val serializer = com.humbertofneto.teleprompter.serializer.ChordProSerializer()
                                                            val newContent = serializer.serialize(reorderedSong)

                                                            // Update baseSong → remember() recalculates currentSong → Compose recomposes
                                                            baseSong = reorderedSong
                                                            android.util.Log.d("SUMMARY_DRAG", "🔄 baseSong updated → currentSong will recalculate → Compose recomposes")

                                                            scope.launch {
                                                                try {
                                                                    viewModel?.updateSongContent(songId!!, newContent)
                                                                    chordProContent = newContent

                                                                    android.util.Log.d("SUMMARY_DRAG", "✅ Sections reordered from summary and saved")
                                                                } catch (e: Exception) {
                                                                    android.util.Log.e("SUMMARY_DRAG", "❌ Save failed: ${e.message}")
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Reset drag state
                                                draggingSummaryIndex = null
                                                summaryDragOffset = 0f
                                                summaryDropTargetIndex = null
                                            },
                                            onDragCancel = {
                                                // Reset drag state on cancel
                                                draggingSummaryIndex = null
                                                summaryDragOffset = 0f
                                                summaryDropTargetIndex = null
                                            }
                                        )
                                    }
                                    .pointerInput(index) {
                                        detectTapGestures(
                                            onTap = {
                                                // Simple tap - navigate (only if not dragging)
                                                if (draggingSummaryIndex == null) {
                                                    if (isPlaying && index != activeSectionIndex) {
                                                        // During playback: schedule navigation to this section
                                                        android.util.Log.d("AUTOSCROLL", "=== CLICK: label='$circleLabel', pending=$index, current active=$activeSectionIndex ===")
                                                        pendingSectionIndex = index
                                                    } else if (!isPlaying) {
                                                        // Not playing: instant jump (consistent with card click)
                                                        val rawTarget = sectionPositions[section.id]?.toInt() ?: 0
                                                        // Subtract offset (150px) so section appears near top but not at the very top
                                                        val clampedTarget = (rawTarget - 150).coerceAtLeast(0).coerceAtMost(scrollState.maxValue)
                                                        android.util.Log.d("AUTOSCROLL", "=== CLICK (not playing): label='$circleLabel', index=$index, raw=$rawTarget, target=$clampedTarget, maxValue=${scrollState.maxValue} ===")
                                                        scope.launch {
                                                            scrollState.scrollTo(clampedTarget)
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = circleLabel,
                                    color = textColor,  // Text color matches circle (pulses blue when pending)
                                    fontSize = summaryFontSize,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = summaryFontSize,  // Remove extra line spacing
                                    modifier = Modifier.offset(y = 0.dp)  // Ensure no offset
                                )
                            }
                            }
                        }
                    }

                    // Scrollable content (existing Column)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(contentPadding)
                    ) {
                        // Phase 1: Display capo if present
                currentSong.capo?.let {
                    Text(
                        text = "Capo: $it",
                        fontSize = (fontSize - 2).sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFFFA726), // Orange to stand out
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 24.dp))

                // verseNumbers map already created above (shared with summary circles)
                // Section rendering loop
                currentSong.sections.forEachIndexed { index, section ->
                    key(section.id) {  // Use stable UUID for identity across reordering

                    // Determine section label and colors (sober QME style)
                    // CRITICAL: PRESERVE original labels when reordering!
                    // User wants sections to KEEP their original identity (Verse 2 stays "Verse 2")
                    val sectionLabel = when {
                        // If section has a label (from file), ALWAYS use it - NEVER recalculate!
                        section.label != null -> {
                            android.util.Log.d("SECTION_LABEL", "Section ${section.id.take(8)} has label='${section.label}' → display='${section.label.uppercase()}'")
                            section.label.uppercase()
                        }
                        // Only use verseNumbers for verses WITHOUT labels in file
                        section.type == SectionType.VERSE -> {
                            val num = verseNumbers[section.id] ?: 0
                            android.util.Log.d("SECTION_LABEL", "Section ${section.id.take(8)} NO LABEL, using verseNumbers[$section.id.take(8))] = $num")
                            "VERSE $num"
                        }
                        // Other section types: use type name
                        section.type == SectionType.CHORUS -> "CHORUS"
                        section.type == SectionType.BRIDGE -> "BRIDGE"
                        section.type == SectionType.INTRO -> "INTRO"
                        section.type == SectionType.OUTRO -> "OUTRO"
                        section.type == SectionType.ENDING -> "ENDING"
                        section.type == SectionType.INTERLUDE -> "INTERLUDE"
                        section.type == SectionType.INST -> "INST"
                        section.type == SectionType.TAB -> "TAB"
                        else -> section.type.name
                    }

                    // Section color (original color for each type)
                    val sectionColor = when (section.type) {
                        SectionType.VERSE -> Color(0xFF43A047) // Green
                        SectionType.CHORUS -> Color(0xFFFFA726) // Orange
                        SectionType.BRIDGE -> Color(0xFFAB47BC) // Purple
                        SectionType.INTRO -> Color(0xFF42A5F5) // Blue
                        SectionType.OUTRO -> Color(0xFFEF5350) // Red
                        SectionType.ENDING -> Color(0xFFEC407A) // Pink
                        SectionType.INTERLUDE -> Color(0xFF26C6DA) // Cyan
                        SectionType.INST -> Color(0xFFFFEB3B) // Yellow
                        SectionType.TAB -> Color(0xFF78909C) // Blue-gray
                        else -> Color(0xFF9E9E9E) // Gray
                    }

                    // Color logic based on isPlaying state:
                    // - NOT playing: ALL sections show original colors
                    // - Playing: active/inactive system works
                    val borderColor = if (!isPlaying) {
                        // Paused/stopped: all sections with original colors
                        sectionColor
                    } else {
                        // Playing: active = colored, inactive = gray
                        val isActive = (index == activeSectionIndex)
                        if (isActive) sectionColor else Color(0xFF757575)
                    }

                    val badgeColor = if (!isPlaying) {
                        // Paused/stopped: all sections with original colors
                        sectionColor
                    } else {
                        // Playing: active = colored, inactive = beige
                        val isActive = (index == activeSectionIndex)
                        if (isActive) sectionColor else Color(0xFFC8B895)
                    }

                    // Circle identifier label (V1, C, B, I, O, EN, IN, INST, T)
                    val circleLabel = when (section.type) {
                        SectionType.VERSE -> "V${verseNumbers[section.id]}"
                        SectionType.CHORUS -> "C"
                        SectionType.BRIDGE -> "B"
                        SectionType.INTRO -> "I"
                        SectionType.OUTRO -> "O"
                        SectionType.ENDING -> "EN"
                        SectionType.INTERLUDE -> "IN"
                        SectionType.INST -> "INST"
                        SectionType.TAB -> "T"
                        else -> "?"
                    }

                    // Responsive sizes for circle (INST needs more width for 4 letters)
                    val isInstSection = section.type == SectionType.INST
                    val circleSize = if (isLandscape) 24.dp else 32.dp
                    val circleWidth = if (isInstSection) {
                        if (isLandscape) 36.dp else 48.dp
                    } else {
                        circleSize
                    }
                    val circleFontSize = if (isLandscape) 9.sp else 11.sp

                    // Container for section - Box to overlay header on card border
                    val isDragging = draggingIndex == index

                    // SIMPLIFIED: Show clear drop indicator instead of animated spacing
                    val shouldShowDropIndicator = draggingIndex != null && dropTargetIndex != null &&
                        index == dropTargetIndex && draggingIndex != index

                    // Drop indicator bar before this section
                    if (shouldShowDropIndicator) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    color = Color(0xFF43A047),
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .onGloballyPositioned { coordinates ->
                                sectionPositions[section.id] = coordinates.positionInParent().y
                                sectionHeights[section.id] = coordinates.size.height.toFloat()
                            }
                            // SIMPLIFIED: Don't offset card - keep it in place
                            // Only show drop indicator bar at target position
                            .alpha(if (isDragging) 0.9f else if (draggingIndex != null) 0.5f else 1f)
                            .scale(if (isDragging) 1.02f else 1f)
                            .pointerInput(index) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        isPlaying = false // Pause auto-scroll
                                        draggingIndex = index
                                        dragOffset = 0f
                                        dropTargetIndex = index
                                        android.util.Log.d("DRAG_DROP", "✅ Long press drag started on section $index")
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggingIndex == index) {
                                            dragOffset += dragAmount.y

                                            // Auto-scroll when dragging near screen edges
                                            val touchY = change.position.y
                                            val autoScrollZone = 150f
                                            autoScrollDirection = when {
                                                touchY < autoScrollZone && scrollState.value > 0 -> -1 // Near top
                                                touchY > screenHeightPx - autoScrollZone && scrollState.value < scrollState.maxValue -> 1 // Near bottom
                                                else -> 0
                                            }

                                            // Calculate position change using REAL section heights from map
                                            // Much more accurate than fixed 400px estimate
                                            val totalSections = currentSong.sections.size

                                            // Get ACTUAL height of dragged section (or use 300px default if not measured yet)
                                            val draggedHeight = sectionHeights[section.id] ?: 300f

                                            // Threshold is 40% of section height (more intuitive than fixed 200px)
                                            // Small sections = small threshold, large sections = large threshold
                                            val threshold = draggedHeight * 0.4f

                                            // Calculate how many sections we've moved past
                                            // Uses dragged section's own height as reference
                                            val positionChange = if (dragOffset > threshold) {
                                                // Moving down: each draggedHeight worth of movement = 1 position
                                                ((dragOffset - threshold) / draggedHeight).toInt() + 1
                                            } else if (dragOffset < -threshold) {
                                                // Moving up: each draggedHeight worth of movement = 1 position
                                                ((dragOffset + threshold) / draggedHeight).toInt() - 1
                                            } else {
                                                0
                                            }

                                            val newTarget = (index + positionChange).coerceIn(0, totalSections - 1)

                                            if (dropTargetIndex != newTarget) {
                                                android.util.Log.d("DRAG_DROP", "🎯 Target: $index → $newTarget (offset=${dragOffset.toInt()}px)")
                                            }
                                            dropTargetIndex = newTarget
                                        }
                                    },
                                    onDragEnd = {
                                        // Handle drop
                                        if (draggingIndex == index) {
                                            val toIndex = dropTargetIndex ?: index

                                            if (index != toIndex) {
                                                android.util.Log.d("DRAG_DROP", "📍 DROP: from=$index → to=$toIndex")

                                                // CRITICAL: Always reorder baseSong (untransposed), not currentSong
                                                // If we reorder currentSong when transposition is active, we save the TRANSPOSED version!
                                                // Also, Compose won't detect change because we're not updating baseSong
                                                // Capture baseSong in local variable for smart cast
                                                val currentBaseSong = baseSong
                                                if (currentBaseSong == null) {
                                                    android.util.Log.e("DRAG_DROP", "❌ baseSong is null, cannot reorder")
                                                } else {
                                                    val newSections = currentBaseSong.sections.toMutableList()

                                                    // LOG: Original order (with first words to distinguish sections)
                                                    val sectionLabel = { s: Section ->
                                                        val preview = s.lines.firstOrNull()?.parts?.joinToString("") {
                                                            when (it) {
                                                                is LinePart.Text -> it.text
                                                                is LinePart.ChordedText -> it.text
                                                            }
                                                        }?.take(15) ?: ""
                                                        "${s.type}(${preview}...)"
                                                    }
                                                    android.util.Log.d("DRAG_DROP", "BEFORE: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")

                                                    val movedSection = newSections.removeAt(index)
                                                    android.util.Log.d("DRAG_DROP", "REMOVED ${sectionLabel(movedSection)} from $index")
                                                    android.util.Log.d("DRAG_DROP", "AFTER REMOVE: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")

                                                    // toIndex is already the correct insert position (number of sections before)
                                                    // After removeAt, we insert at toIndex directly
                                                    android.util.Log.d("DRAG_DROP", "INSERT at $toIndex")
                                                    newSections.add(toIndex, movedSection)

                                                    android.util.Log.d("DRAG_DROP", "AFTER ADD at $toIndex: ${newSections.mapIndexed { i, s -> "$i:${sectionLabel(s)}" }.joinToString(", ")}")
                                                    android.util.Log.d("DRAG_DROP", "✅ DONE: moved to position $toIndex")

                                                    // LOG: Show verse labels after reorder
                                                    android.util.Log.d("DRAG_DROP", "🏷️ LABELS AFTER REORDER:")
                                                    newSections.forEachIndexed { i, s ->
                                                        if (s.type == SectionType.VERSE) {
                                                            android.util.Log.d("DRAG_DROP", "   [$i] VERSE id=${s.id.take(8)} label='${s.label}'")
                                                        }
                                                    }

                                                    // Create reordered song from baseSong (not currentSong!)
                                                    val reorderedSong = currentBaseSong.copy(sections = newSections)

                                                    // Serialize
                                                    val serializer = com.humbertofneto.teleprompter.serializer.ChordProSerializer()
                                                    val newContent = serializer.serialize(reorderedSong)

                                                    // Update baseSong - remember(baseSong, transposeSemitones) will recalculate currentSong
                                                    // This triggers recomposition with correct order
                                                    baseSong = reorderedSong
                                                    android.util.Log.d("DRAG_DROP", "🔄 baseSong updated → currentSong will recalculate → Compose recomposes")

                                                    android.util.Log.d("DRAG_DROP", "💾 Saving reordered content...")

                                                    // Save asynchronously
                                                    scope.launch {
                                                        try {
                                                            viewModel?.updateSongContent(songId!!, newContent)
                                                            chordProContent = newContent

                                                            android.util.Log.d("DRAG_DROP", "✅ Sections reordered and saved")
                                                        } catch (e: Exception) {
                                                            android.util.Log.e("DRAG_DROP", "❌ Save failed: ${e.message}")
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Reset drag state
                                        draggingIndex = null
                                        dragOffset = 0f
                                        dropTargetIndex = null
                                        autoScrollDirection = 0 // Stop auto-scroll
                                    },
                                    onDragCancel = {
                                        // Reset drag state on cancel
                                        draggingIndex = null
                                        dragOffset = 0f
                                        dropTargetIndex = null
                                        autoScrollDirection = 0 // Stop auto-scroll
                                    }
                                )
                            }
                            .pointerInput(index) {
                                detectTapGestures(
                                    onTap = {
                                        // Simple tap - navigate to section (only if not dragging)
                                        if (draggingIndex == null) {
                                            scope.launch {
                                                val targetPosition = sectionPositions[section.id] ?: 0f
                                                val jumpTarget = (targetPosition - 150).coerceAtLeast(0f).toInt()
                                                scrollState.scrollTo(jumpTarget)
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        // Card with section content
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = circleSize / 2),
                            border = BorderStroke(2.dp, borderColor),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF0E0E0E)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(cardInnerPadding)
                                    .padding(top = 8.dp)
                            ) {
                                // Section lines - with intelligent wrapping
                            section.lines.forEach { line ->
                                // Break line into visual chunks that fit screen width
                                val wrappedLines = breakLineIntoChunks(line, maxCharsPerLine)

                                wrappedLines.forEach { chunk ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Render chord line for this chunk
                                        if (chunk.hasChords) {
                                            Text(
                                                text = chunk.chordsText,
                                                fontSize = fontSize.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = Color(0xFF64B5F6),
                                                softWrap = false,
                                                lineHeight = fontSize.sp * 1.2f
                                            )
                                        }

                                        // Render lyrics line for this chunk (if not blank)
                                        if (chunk.lyricsText.isNotBlank()) {
                                            Text(
                                                text = chunk.lyricsText,
                                                fontSize = fontSize.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = Color.White,
                                                softWrap = false,
                                                lineHeight = fontSize.sp * 1.2f
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                        // Drop indicator removed - now using animated spacing above

                        // Header row overlay - ON THE BORDERLINE
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 12.dp)
                                .background(Color(0xFF0E0E0E)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Circle/Badge identifier - border only, no solid background
                            Box(
                                modifier = Modifier
                                    .width(circleWidth)
                                    .height(circleSize)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF0E0E0E))
                                    .border(2.dp, badgeColor, RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = circleLabel,
                                    fontSize = circleFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }

                            // Section name with background - ALWAYS WHITE
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF0E0E0E))
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = sectionLabel,
                                    fontSize = (fontSize - 1).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.White
                                )
                            }
                        }
                    } // End Box container for section (card + header overlay)
                    }
                }
            } // End scrollable Column
            } // End outer Column (summary + scrollable)
            }  // End BoxWithConstraints
        } else {
            // Loading state - responsive
            val loadingTextSize = if (isLandscape) 14.sp else 16.sp

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLoading) "Loading..." else "No song loaded",
                    fontSize = loadingTextSize,
                    color = Color.White
                )
            }
        }

        // Control bar - Clean layout with essential controls

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF121212))
                .padding(bottom = 4.dp, top = 4.dp)
        ) {
            // ===== COMPACT BAR WITH ALL CONTROLS =====
            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF000000))
            ) {
                // Calculate sizes based on screen width (responsive - balanced growth)
                val screenWidth = maxWidth
                val isLargeScreen = screenWidth >= 700.dp  // Tablet threshold (safer for small tablets)
                val baseSizePx = (screenWidth.value / 17).coerceIn(44f, 52f)  // Min 44dp for comfortable touch targets

                val compactButtonSize = baseSizePx.dp
                val compactFontSize = (baseSizePx / 3.5f).coerceIn(10f, 15f).sp
                val compactLabelSize = (baseSizePx / 4.5f).coerceIn(8f, 12f).sp
                val compactValueSize = (baseSizePx / 3f).coerceIn(12f, 17f).sp
                val compactPaddingV = (baseSizePx / 5f).coerceIn(6f, 11f).dp
                val compactBarPadding = (baseSizePx / 5f).coerceIn(6f, 11f).dp
                val compactButtonSpacing = (baseSizePx / 7f).coerceIn(4f, 9f).dp
                val compactBorderRadius = (baseSizePx / 4f).coerceIn(8f, 13f).dp

                Row(
                    modifier = Modifier
                        .then(
                            if (isLargeScreen) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.horizontalScroll(rememberScrollState())
                            }
                        )
                        .padding(horizontal = compactBarPadding, vertical = compactBarPadding),
                    horizontalArrangement = if (isLargeScreen) {
                        Arrangement.SpaceEvenly
                    } else {
                        Arrangement.spacedBy(16.dp)
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                // === 1. MODE (Manual / BPM) ===
                Column(
                    modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Mode",
                        fontSize = compactLabelSize,
                        color = Color(0xFF888888),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = if (isLargeScreen) Modifier.fillMaxWidth() else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 80.dp)
                                    } else {
                                        Modifier.widthIn(min = 70.dp)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(if (scrollMode == "MANUAL") Color(0xFF3A3A3A) else Color(0xFF2A2A2A))
                                .clickable {
                                    scrollMode = "MANUAL"
                                    songId?.let { viewModel?.updateScrollMode(it, "MANUAL") }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Manual",
                                fontSize = compactFontSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 80.dp)
                                    } else {
                                        Modifier.widthIn(min = 55.dp)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(if (scrollMode == "BPM") Color(0xFF3A3A3A) else Color(0xFF2A2A2A))
                                .clickable {
                                    dbSong?.tempo?.let { bpm ->
                                        scrollMode = "BPM"
                                        manualBPM = bpm
                                        songId?.let { viewModel?.updateScrollMode(it, "BPM") }
                                    } ?: run {
                                        isEditingExistingBPM = false
                                        showBPMDialog = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "BPM",
                                fontSize = compactFontSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }


                // === 2. BPM (disabled in MANUAL mode) ===
                val bpmEnabled = scrollMode == "BPM"
                Column(
                    modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "BPM",
                        fontSize = compactLabelSize,
                        color = Color(0xFF888888),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = if (isLargeScreen) Modifier.fillMaxWidth(0.9f) else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(if (bpmEnabled) Color(0xFF2A2A2A) else Color(0xFF1A1A1A))
                                .clickable(enabled = bpmEnabled) {
                                    if (bpmEnabled) {
                                        manualBPM = (manualBPM - 1).coerceAtLeast(10)
                                        // Auto-save BPM adjustment to database
                                        if (songId != null && viewModel != null) {
                                            viewModel.updateSongTempo(songId, manualBPM)
                                            dbSong = dbSong?.copy(tempo = manualBPM)
                                        }
                                        showBPMChange()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "−",
                                fontSize = compactValueSize,
                                color = if (bpmEnabled) Color(0xFFCCCCCC) else Color(0xFF555555),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }

                        Text(
                            text = if (bpmEnabled) manualBPM.toString() else "—",
                            fontSize = compactValueSize,
                            color = if (bpmEnabled) Color.White else Color(0xFF555555),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .widthIn(min = 50.dp)
                                .clickable(enabled = bpmEnabled) {
                                    if (bpmEnabled) {
                                        bpmInputText = manualBPM.toString()
                                        isEditingExistingBPM = true
                                        showBPMDialog = true
                                    }
                                },
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(if (bpmEnabled) Color(0xFF2A2A2A) else Color(0xFF1A1A1A))
                                .clickable(enabled = bpmEnabled) {
                                    if (bpmEnabled) {
                                        manualBPM = (manualBPM + 1).coerceAtMost(300)
                                        // Auto-save BPM adjustment to database
                                        if (songId != null && viewModel != null) {
                                            viewModel.updateSongTempo(songId, manualBPM)
                                            dbSong = dbSong?.copy(tempo = manualBPM)
                                        }
                                        showBPMChange()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "+",
                                fontSize = compactValueSize,
                                color = if (bpmEnabled) Color(0xFFCCCCCC) else Color(0xFF555555),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }
                    }
                }


                // === 3. KEY (Transpose) ===
                Column(
                    modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "KEY",
                        fontSize = compactLabelSize,
                        color = Color(0xFF888888),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = if (isLargeScreen) Modifier.fillMaxWidth(0.9f) else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(Color(0xFF2A2A2A))
                                .clickable {
                                    transposeSemitones--
                                    showTransposeChange()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "−",
                                fontSize = compactValueSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }

                        Text(
                            text = currentSong?.key ?: "?",
                            fontSize = compactValueSize,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(min = 40.dp),
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(Color(0xFF2A2A2A))
                                .clickable {
                                    transposeSemitones++
                                    showTransposeChange()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "+",
                                fontSize = compactValueSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }
                    }
                }


                // === 4. FONT SIZE ===
                Column(
                    modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Font",
                        fontSize = compactLabelSize,
                        color = Color(0xFF888888),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = if (isLargeScreen) Modifier.fillMaxWidth(0.9f) else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(Color(0xFF2A2A2A))
                                .clickable {
                                    if (fontSize > 10) {
                                        fontSize--
                                        showFontChange()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "−",
                                fontSize = compactValueSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }

                        Text(
                            text = "${fontSize}sp",
                            fontSize = compactValueSize,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(min = 55.dp),
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 60.dp)
                                    } else {
                                        Modifier.size(compactButtonSize)
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(Color(0xFF2A2A2A))
                                .clickable {
                                    if (fontSize < 32) {
                                        fontSize++
                                        showFontChange()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "+",
                                fontSize = compactValueSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = compactPaddingV)
                            )
                        }
                    }
                }


                // === 5. SPEED (Scroll Speed) ===
                Column(
                    modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Speed",
                        fontSize = compactLabelSize,
                        color = Color(0xFF888888),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = if (isLargeScreen) Modifier.fillMaxWidth() else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isLargeScreen) {
                                        Modifier.weight(1f).widthIn(min = 80.dp)
                                    } else {
                                        Modifier.wrapContentWidth()
                                    }
                                )
                                .height(44.dp)
                                .clip(RoundedCornerShape(compactBorderRadius))
                                .background(Color(0xFF2A2A2A))
                                .clickable {
                                    speedInputText = String.format(Locale.US, "%.1f", scrollSpeed)
                                    showSpeedDialog = true
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                String.format(Locale.US, "%.1fx", scrollSpeed),
                                fontSize = compactFontSize,
                                color = Color(0xFFCCCCCC),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }


                // === 6. EDIT SONG ===
                if (songId != null && onEditSong != null) {
                    Column(
                        modifier = if (isLargeScreen) Modifier.weight(1f) else Modifier,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Edit",
                            fontSize = compactLabelSize,
                            color = Color(0xFF888888),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = if (isLargeScreen) Modifier.fillMaxWidth() else Modifier,
                            horizontalArrangement = Arrangement.spacedBy(compactButtonSpacing, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (isLargeScreen) {
                                            Modifier.weight(1f).widthIn(min = 80.dp)
                                        } else {
                                            Modifier.wrapContentWidth()
                                        }
                                    )
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(compactBorderRadius))
                                    .background(Color(0xFF2A2A2A))
                                    .clickable {
                                        onEditSong(songId)
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Edit Song",
                                    fontSize = compactFontSize,
                                    color = Color(0xFFCCCCCC),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                }
            }

            // Small space between compact bar and main controls bar
            Spacer(modifier = Modifier.height(2.dp))

            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Adapt to screen size
                val isSmallScreen = maxWidth < 400.dp
                val buttonSpacing = if (isSmallScreen) 2.dp else 4.dp
                val horizontalPadding = if (isSmallScreen) 2.dp else 4.dp
                val playButtonSize = if (isSmallScreen) 44.dp else 52.dp
                val barHeight = if (isSmallScreen) 52.dp else 56.dp
                val buttonHeight = if (isSmallScreen) 40.dp else 44.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .padding(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: Previous/Next (if playlist) - Together
                    if (playlistSongs != null && currentSongIndex != null && onPreviousSong != null && onNextSong != null) {
                        // Previous
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentSongIndex > 0) Color(0xFFF57C00) else Color(0xFF424242))
                                .pointerInput(currentSongIndex) {
                                    detectTapGestures(
                                        onTap = {
                                            if (currentSongIndex > 0) {
                                                onPreviousSong()
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⏮",
                                fontSize = if (isLandscape) 13.sp else 16.sp,
                                color = if (currentSongIndex > 0) Color.White else Color(0xFF757575)
                            )
                        }

                        // Next
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (currentSongIndex < playlistSongs.size - 1) Color(0xFFF57C00) else Color(0xFF424242))
                                .pointerInput(currentSongIndex, playlistSongs.size) {
                                    detectTapGestures(
                                        onTap = {
                                            if (currentSongIndex < playlistSongs.size - 1) {
                                                onNextSong()
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⏭",
                                fontSize = if (isLandscape) 13.sp else 16.sp,
                                color = if (currentSongIndex < playlistSongs.size - 1) Color.White else Color(0xFF757575)
                            )
                        }

                        // CENTER: Play/Pause Button (Red - Round, adaptive size)
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(500, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "scale"
                        )

                        Box(
                            modifier = Modifier
                                .size(playButtonSize)
                                .scale(if (isPlaying) scale else 1f)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color(0xFFF44336) else Color(0xFF43A047))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            isPlaying = !isPlaying
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Use Material Icon to avoid emoji rendering issues
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(if (isSmallScreen) 28.dp else 32.dp)
                            )
                        }

                        // RIGHT: Speed controls (Green - Responsive)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF388E3C))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            scrollSpeed = (scrollSpeed - 0.2f).coerceAtLeast(0.1f)
                                            showSpeedChange()
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("−", fontSize = if (isLandscape) 14.sp else 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF388E3C))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            scrollSpeed = (scrollSpeed + 0.2f).coerceAtMost(10f)
                                            showSpeedChange()
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", fontSize = if (isLandscape) 14.sp else 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Not in playlist: Speed controls flanking centered play button
                        // LEFT: Speed decrease (Green - fills space)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF388E3C))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            scrollSpeed = (scrollSpeed - 0.2f).coerceAtLeast(0.1f)
                                            showSpeedChange()
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("−", fontSize = if (isLandscape) 14.sp else 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        // CENTER: Play/Pause Button (Red - Round, adaptive size)
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(500, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "scale"
                        )

                        Box(
                            modifier = Modifier
                                .size(playButtonSize)
                                .scale(if (isPlaying) scale else 1f)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color(0xFFF44336) else Color(0xFF43A047))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            isPlaying = !isPlaying
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(if (isSmallScreen) 28.dp else 32.dp)
                            )
                        }

                        // RIGHT: Speed increase (Green - fills space)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF388E3C))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            scrollSpeed = (scrollSpeed + 0.2f).coerceAtMost(10f)
                                            showSpeedChange()
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", fontSize = if (isLandscape) 14.sp else 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                }  // End Row
            }  // End BoxWithConstraints (main controls)
        }  // End main Column (back button + content + controls)

        // Overlays (inside main Box but outside Column)
        val overlayPadding = if (isLandscape) 16.dp else 32.dp
        val overlayTextSize = if (isLandscape) 18.sp else 24.sp
        val overlayPaddingHorizontal = if (isLandscape) 24.dp else 32.dp
        val overlayPaddingVertical = if (isLandscape) 12.dp else 16.dp

        // Speed indicator overlay
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = showSpeedIndicator,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .padding(overlayPadding)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0x66388E3C),  // Transparent green (40% opacity)
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = overlayPaddingHorizontal, vertical = overlayPaddingVertical)
            ) {
                Text(
                    text = String.format(Locale.US, "Speed: %.1fx", scrollSpeed),
                    fontSize = overlayTextSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        }  // End Box for speed indicator

        // Font size indicator overlay
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = showFontIndicator,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .padding(overlayPadding)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0x661976D2),  // Transparent blue (40% opacity)
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = overlayPaddingHorizontal, vertical = overlayPaddingVertical)
            ) {
                Text(
                    text = "Font: ${fontSize}sp",
                    fontSize = overlayTextSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        }  // End Box for font indicator

        // Transpose indicator overlay
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = showTransposeIndicator,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .padding(overlayPadding)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0x661976D2),  // Transparent blue (40% opacity)
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = overlayPaddingHorizontal, vertical = overlayPaddingVertical)
            ) {
                Text(
                    text = "Transpose: ${if (transposeSemitones > 0) "+$transposeSemitones" else "$transposeSemitones"}",
                    fontSize = overlayTextSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        }  // End Box for transpose indicator

        // BPM indicator overlay
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = showBPMIndicator,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .padding(overlayPadding)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0x66F57C00),  // Transparent orange (40% opacity)
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = overlayPaddingHorizontal, vertical = overlayPaddingVertical)
            ) {
                Text(
                    text = "BPM: $manualBPM",
                    fontSize = overlayTextSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        }  // End Box for BPM indicator

        // BPM Dialog (when song has no BPM defined)
        if (showBPMDialog) {
            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints {
                val isSmallScreen = maxWidth < 360.dp
                val titleSize = if (isSmallScreen) 16.sp else 18.sp
                val textSize = if (isSmallScreen) 12.sp else 14.sp
                val buttonTextSize = if (isSmallScreen) 12.sp else 14.sp

                AlertDialog(
                    onDismissRequest = {
                        showBPMDialog = false
                        isEditingExistingBPM = false
                        bpmError = null
                    },
                    modifier = Modifier.widthIn(max = 320.dp),
                    containerColor = Color(0xE61E1E1E),
                    shape = RoundedCornerShape(16.dp),
                    titleContentColor = Color.White,
                    textContentColor = Color.White,
                    title = {
                        Text(
                            if (isEditingExistingBPM) "Edit BPM" else "Set BPM",
                            fontSize = titleSize,
                            color = Color.White
                        )
                    },
                    text = {
                        Column {
                            Text(
                                if (isEditingExistingBPM) {
                                    "Enter new BPM value:"
                                } else {
                                    "This song doesn't have a BPM defined. Enter BPM value:"
                                },
                                fontSize = textSize,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Helper text with valid range
                            Text(
                                "Valid range: 40-300 BPM",
                                fontSize = (textSize.value * 0.85f).sp,
                                color = Color(0xFF888888)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            TextField(
                                value = bpmInputText,
                                onValueChange = {
                                    if (it.all { char -> char.isDigit() } && it.length <= 3) {
                                        bpmInputText = it
                                        bpmError = null  // Clear error on change
                                    }
                                },
                                placeholder = { Text("e.g., 120", fontSize = textSize, color = Color(0xFF757575)) },
                                singleLine = true,
                                isError = bpmError != null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color(0xFF2E2E2E),
                                    unfocusedContainerColor = Color(0xFF2E2E2E),
                                    errorContainerColor = Color(0xFF3E2E2E),
                                    cursorColor = Color(0xFF43A047),
                                    focusedIndicatorColor = Color(0xFF43A047),
                                    unfocusedIndicatorColor = Color(0xFF616161),
                                    errorIndicatorColor = Color(0xFFE53935)
                                ),
                                textStyle = TextStyle(
                                    fontSize = textSize,
                                    textAlign = TextAlign.Center
                                )
                            )

                            // Error message
                            if (bpmError != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = bpmError!!,
                                    fontSize = (textSize.value * 0.85f).sp,
                                    color = Color(0xFFE53935),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val bpm = bpmInputText.toIntOrNull()

                                // Validate input with specific error messages
                                when {
                                    bpm == null -> {
                                        bpmError = "Please enter a valid number"
                                        return@Button  // Don't close dialog
                                    }
                                    bpm < 10 -> {
                                        bpmError = "BPM too low (minimum 10)"
                                        return@Button
                                    }
                                    bpm > 300 -> {
                                        bpmError = "BPM too high (maximum 300)"
                                        return@Button
                                    }
                                    songId == null || viewModel == null -> {
                                        bpmError = "Cannot save BPM"
                                        return@Button
                                    }
                                    else -> {
                                        // Valid input, proceed
                                        viewModel.updateSongTempo(songId, bpm)
                                        dbSong = dbSong?.copy(tempo = bpm)
                                        manualBPM = bpm
                                        scrollMode = "BPM"
                                        // Save scroll mode preference
                                        viewModel.updateScrollMode(songId, "BPM")

                                        showBPMDialog = false
                                        isEditingExistingBPM = false
                                        bpmInputText = "120"
                                        bpmError = null

                                        // Show BPM indicator popup
                                        showBPMChange()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF43A047)
                            )
                        ) {
                            Text(
                                if (isEditingExistingBPM) "Save" else "Create",
                                fontSize = buttonTextSize
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showBPMDialog = false
                                isEditingExistingBPM = false
                                bpmInputText = "120"
                                bpmError = null
                            }
                        ) {
                            Text("Cancel", fontSize = buttonTextSize, color = Color(0xFF9E9E9E))
                        }
                    }
                )
            }
        }

        // Speed Dialog
        if (showSpeedDialog) {
            @Suppress("UnusedBoxWithConstraintsScope")
            BoxWithConstraints {
                val isSmallScreen = maxWidth < 360.dp
                val titleSize = if (isSmallScreen) 16.sp else 18.sp
                val textSize = if (isSmallScreen) 12.sp else 14.sp
                val buttonTextSize = if (isSmallScreen) 12.sp else 14.sp

                AlertDialog(
                    onDismissRequest = {
                        showSpeedDialog = false
                        speedError = null
                    },
                    modifier = Modifier.widthIn(max = 320.dp),
                    containerColor = Color(0xE61E1E1E),
                    shape = RoundedCornerShape(16.dp),
                    titleContentColor = Color.White,
                    textContentColor = Color.White,
                    title = {
                        Text(
                            "Set Scroll Speed",
                            fontSize = titleSize,
                            color = Color.White
                        )
                    },
                    text = {
                        Column {
                            Text(
                                "Enter scroll speed value:",
                                fontSize = textSize,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Helper text with valid range
                            Text(
                                "Valid range: 0.1 - 10.0",
                                fontSize = (textSize.value * 0.85f).sp,
                                color = Color(0xFF888888)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            TextField(
                                value = speedInputText,
                                onValueChange = {
                                    // Allow digits and one decimal point
                                    if (it.all { char -> char.isDigit() || char == '.' } &&
                                        it.count { char -> char == '.' } <= 1 &&
                                        it.length <= 5) {
                                        speedInputText = it
                                        speedError = null  // Clear error on change
                                    }
                                },
                                placeholder = { Text("e.g., 1.5", fontSize = textSize, color = Color(0xFF757575)) },
                                singleLine = true,
                                isError = speedError != null,
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color(0xFF2E2E2E),
                                    unfocusedContainerColor = Color(0xFF2E2E2E),
                                    errorContainerColor = Color(0xFF3E2E2E),
                                    cursorColor = Color(0xFF43A047),
                                    focusedIndicatorColor = Color(0xFF43A047),
                                    unfocusedIndicatorColor = Color(0xFF616161),
                                    errorIndicatorColor = Color(0xFFE53935)
                                ),
                                textStyle = TextStyle(
                                    fontSize = textSize,
                                    textAlign = TextAlign.Center
                                )
                            )

                            // Error message
                            if (speedError != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = speedError!!,
                                    fontSize = (textSize.value * 0.85f).sp,
                                    color = Color(0xFFE53935),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val speed = speedInputText.toFloatOrNull()

                                // Validate input with specific error messages
                                when {
                                    speed == null -> {
                                        speedError = "Please enter a valid number"
                                        return@Button  // Don't close dialog
                                    }
                                    speed < 0.1f -> {
                                        speedError = "Speed too low (minimum 0.1)"
                                        return@Button
                                    }
                                    speed > 10.0f -> {
                                        speedError = "Speed too high (maximum 10.0)"
                                        return@Button
                                    }
                                    else -> {
                                        // Valid input, proceed
                                        scrollSpeed = speed
                                        showSpeedDialog = false
                                        speedInputText = "1.0"
                                        speedError = null

                                        // Show speed indicator popup
                                        showSpeedChange()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF43A047)
                            )
                        ) {
                            Text(
                                "Save",
                                fontSize = buttonTextSize
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showSpeedDialog = false
                                speedInputText = "1.0"
                                speedError = null
                            }
                        ) {
                            Text("Cancel", fontSize = buttonTextSize, color = Color(0xFF9E9E9E))
                        }
                    }
                )
            }
        }
    }
}
