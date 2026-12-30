package com.humbertofneto.teleprompter.serializer

import com.humbertofneto.teleprompter.model.ChordProSong
import com.humbertofneto.teleprompter.model.Section
import com.humbertofneto.teleprompter.model.SectionType
import com.humbertofneto.teleprompter.model.Line
import com.humbertofneto.teleprompter.model.LinePart

class ChordProSerializer {

    /**
     * Serialize a ChordProSong back to ChordPro text format
     * Preserves metadata and section structure
     */
    fun serialize(song: ChordProSong): String {
        val builder = StringBuilder()

        // === METADATA SECTION ===
        // Title (required)
        builder.append("{title: ${song.title}}\n")

        // Artist
        song.artist?.let { builder.append("{artist: $it}\n") }

        // Subtitle
        song.subtitle?.let { builder.append("{subtitle: $it}\n") }

        // Album
        song.album?.let { builder.append("{album: $it}\n") }

        // Composer
        song.composer?.let { builder.append("{composer: $it}\n") }

        // Copyright
        song.copyright?.let { builder.append("{copyright: $it}\n") }

        // Key
        song.key?.let { builder.append("{key: $it}\n") }

        // Capo
        song.capo?.let { builder.append("{capo: $it}\n") }

        // Time signature
        song.time?.let { builder.append("{time: $it}\n") }

        // Tempo
        song.tempo?.let { builder.append("{tempo: $it}\n") }

        // === SECTIONS ===
        // Build verse numbers map to preserve identity when saving
        var verseCounter = 0
        val verseNumbers = mutableMapOf<Int, Int>()
        song.sections.forEachIndexed { index, section ->
            if (section.type == SectionType.VERSE) {
                verseCounter++
                verseNumbers[index] = verseCounter
            }
        }

        song.sections.forEachIndexed { index, section ->
            if (index > 0) {
                builder.append("\n") // Blank line between sections
            }

            // Start of section directive
            val sectionDirective = getSectionStartDirective(section)
            builder.append(sectionDirective)

            // CRITICAL: Preserve verse identity through labels
            // For VERSES: Always save "Verse N" based on CURRENT position in array
            // This ensures identity survives reorder + save + reload cycles
            // For custom labels (non-numeric): preserve them
            val labelToSave = when {
                section.type == SectionType.VERSE -> {
                    val currentNumber = verseNumbers[index]!!
                    // Check if section has custom non-numeric label
                    val hasCustomLabel = section.label != null &&
                                       !section.label!!.matches(Regex("Verse \\d+"))
                    if (hasCustomLabel) {
                        section.label // Preserve custom label like "Pre-Verse", "Solo Verse"
                    } else {
                        "Verse $currentNumber" // Always save position-based number
                    }
                }
                section.label != null -> section.label // Other sections: preserve label if exists
                else -> null
            }

            if (labelToSave != null) {
                builder.append(": $labelToSave")
            }
            builder.append("}\n")

            // Section lines
            section.lines.forEach { line ->
                val lineText = serializeLine(line)
                builder.append(lineText)
                builder.append("\n")
            }

            // End of section directive
            val endDirective = getSectionEndDirective(section.type)
            builder.append(endDirective)
            builder.append("\n")
        }

        return builder.toString()
    }

    /**
     * Get the start directive for a section type
     */
    private fun getSectionStartDirective(section: Section): String {
        return when (section.type) {
            SectionType.VERSE -> "{start_of_verse"
            SectionType.CHORUS -> "{start_of_chorus"
            SectionType.BRIDGE -> "{start_of_bridge"
            SectionType.INTRO -> "{start_of_intro"
            SectionType.OUTRO -> "{start_of_outro"
            SectionType.ENDING -> "{start_of_ending"
            SectionType.INTERLUDE -> "{start_of_interlude"
            SectionType.INST -> "{start_of_instrumental"
            SectionType.TAB -> "{start_of_tab"
            SectionType.UNKNOWN -> "{start_of_verse" // Fallback
        }
    }

    /**
     * Get the end directive for a section type
     */
    private fun getSectionEndDirective(type: SectionType): String {
        return when (type) {
            SectionType.VERSE -> "{end_of_verse}"
            SectionType.CHORUS -> "{end_of_chorus}"
            SectionType.BRIDGE -> "{end_of_bridge}"
            SectionType.INTRO -> "{end_of_intro}"
            SectionType.OUTRO -> "{end_of_outro}"
            SectionType.ENDING -> "{end_of_ending}"
            SectionType.INTERLUDE -> "{end_of_interlude}"
            SectionType.INST -> "{end_of_instrumental}"
            SectionType.TAB -> "{end_of_tab}"
            SectionType.UNKNOWN -> "{end_of_verse}" // Fallback
        }
    }

    /**
     * Serialize a single line back to ChordPro format
     */
    private fun serializeLine(line: Line): String {
        val builder = StringBuilder()

        line.parts.forEach { part ->
            when (part) {
                is LinePart.Text -> {
                    // Plain text, no brackets
                    builder.append(part.text)
                }
                is LinePart.ChordedText -> {
                    // Chord in brackets, followed by text
                    builder.append("[${part.chord}]")
                    builder.append(part.text)
                }
            }
        }

        return builder.toString()
    }
}
