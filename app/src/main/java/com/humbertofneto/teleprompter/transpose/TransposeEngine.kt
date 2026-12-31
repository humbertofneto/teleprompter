package com.humbertofneto.teleprompter.transpose

class TransposeEngine {

    private val notes = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val flatToSharp = mapOf(
        "Db" to "C#",
        "Eb" to "D#",
        "Gb" to "F#",
        "Ab" to "G#",
        "Bb" to "A#"
    )

    fun transpose(chord: String, semitones: Int): String {
        if (chord.isEmpty()) return chord

        // Parse chord: root + quality + bass
        val (root, quality, bass) = parseChord(chord)

        // Normalize flat to sharp
        val normalizedRoot = flatToSharp[root] ?: root
        val normalizedBass = bass?.let { flatToSharp[it] ?: it }

        // Transpose root
        val transposedRoot = transposeNote(normalizedRoot, semitones)

        // Transpose bass if exists
        val transposedBass = normalizedBass?.let { transposeNote(it, semitones) }

        // Rebuild chord
        return buildChord(transposedRoot, quality, transposedBass)
    }

    private fun parseChord(chord: String): Triple<String, String, String?> {
        // Handle bass note (e.g., C/G)
        val parts = chord.split("/")
        val mainChord = parts[0]
        val bass = if (parts.size > 1) parts[1] else null

        // Extract root note (1 or 2 characters: C or C#)
        val root = when {
            mainChord.length >= 2 && (mainChord[1] == '#' || mainChord[1] == 'b') -> {
                mainChord.substring(0, 2)
            }
            else -> mainChord.substring(0, 1)
        }

        val quality = mainChord.substring(root.length)

        return Triple(root, quality, bass)
    }

    private fun transposeNote(note: String, semitones: Int): String {
        val index = notes.indexOf(note)
        if (index == -1) return note // Unknown note, return as is

        val newIndex = (index + semitones).mod(12)
        return notes[newIndex]
    }

    private fun buildChord(root: String, quality: String, bass: String?): String {
        val main = root + quality
        return if (bass != null) "$main/$bass" else main
    }

    fun transposeSong(
        song: com.humbertofneto.teleprompter.model.ChordProSong,
        semitones: Int
    ): com.humbertofneto.teleprompter.model.ChordProSong {
        val transposedSections = song.sections.map { section ->
            val transposedLines = section.lines.map { line ->
                val transposedParts = line.parts.map { part ->
                    when (part) {
                        is com.humbertofneto.teleprompter.model.LinePart.Text -> part
                        is com.humbertofneto.teleprompter.model.LinePart.ChordedText -> {
                            part.copy(chord = transpose(part.chord, semitones))
                        }
                    }
                }
                com.humbertofneto.teleprompter.model.Line(transposedParts)
            }
            // CRITICAL: Preserve section ID and label when transposing
            // ID must remain stable so position tracking works across transposition
            com.humbertofneto.teleprompter.model.Section(section.type, transposedLines, section.label, section.id)
        }

        val transposedKey = song.key?.let { transpose(it, semitones) }

        return song.copy(
            key = transposedKey,
            sections = transposedSections
        )
    }
}
