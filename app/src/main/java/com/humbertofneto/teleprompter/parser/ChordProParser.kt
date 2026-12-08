package com.humbertofneto.teleprompter.parser

import com.humbertofneto.teleprompter.model.*

class ChordProParser {

    fun parse(chordProText: String): ChordProSong {
        val lines = chordProText.lines()

        var title = "Untitled"
        var artist: String? = null
        var key: String? = null
        var tempo: Int? = null

        val sections = mutableListOf<Section>()
        var currentSectionType: SectionType? = null
        var currentSectionLines = mutableListOf<Line>()

        for (line in lines) {
            val trimmed = line.trim()

            if (trimmed.isEmpty()) continue

            // Parse directives
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                val directive = trimmed.substring(1, trimmed.length - 1)

                when {
                    directive.startsWith("title:") -> {
                        title = directive.substringAfter("title:").trim()
                    }
                    directive.startsWith("artist:") -> {
                        artist = directive.substringAfter("artist:").trim()
                    }
                    directive.startsWith("key:") -> {
                        key = directive.substringAfter("key:").trim()
                    }
                    directive.startsWith("tempo:") -> {
                        tempo = directive.substringAfter("tempo:").trim().toIntOrNull()
                    }
                    directive.startsWith("start_of_") -> {
                        // Save previous section if exists
                        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
                            sections.add(Section(currentSectionType, currentSectionLines.toList()))
                            currentSectionLines.clear()
                        }

                        currentSectionType = when {
                            directive.contains("verse") -> SectionType.VERSE
                            directive.contains("chorus") -> SectionType.CHORUS
                            directive.contains("bridge") -> SectionType.BRIDGE
                            directive.contains("intro") -> SectionType.INTRO
                            directive.contains("outro") -> SectionType.OUTRO
                            else -> SectionType.UNKNOWN
                        }
                    }
                    directive.startsWith("end_of_") -> {
                        // Section ended, save it
                        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
                            sections.add(Section(currentSectionType, currentSectionLines.toList()))
                            currentSectionLines.clear()
                        }
                        currentSectionType = null
                    }
                }
                continue
            }

            // Parse line with chords
            val parsedLine = parseLine(trimmed)
            if (parsedLine.parts.isNotEmpty()) {
                currentSectionLines.add(parsedLine)
            }
        }

        // Save last section if exists
        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
            sections.add(Section(currentSectionType, currentSectionLines.toList()))
        }

        return ChordProSong(
            title = title,
            artist = artist,
            key = key,
            tempo = tempo,
            sections = sections
        )
    }

    private fun parseLine(line: String): Line {
        val parts = mutableListOf<LinePart>()
        var i = 0

        while (i < line.length) {
            if (line[i] == '[') {
                // Find chord end
                val chordEnd = line.indexOf(']', i)
                if (chordEnd == -1) {
                    // Malformed, treat as text
                    parts.add(LinePart.Text(line.substring(i)))
                    break
                }

                val chord = line.substring(i + 1, chordEnd)
                i = chordEnd + 1

                // Get text after chord (until next chord or end)
                val nextChordStart = line.indexOf('[', i)
                val text = if (nextChordStart == -1) {
                    line.substring(i)
                } else {
                    line.substring(i, nextChordStart)
                }

                parts.add(LinePart.ChordedText(chord, text))
                i += text.length

            } else {
                // Plain text until next chord
                val nextChordStart = line.indexOf('[', i)
                val text = if (nextChordStart == -1) {
                    line.substring(i)
                } else {
                    line.substring(i, nextChordStart)
                }

                if (text.isNotEmpty()) {
                    parts.add(LinePart.Text(text))
                }
                i += text.length
            }
        }

        return Line(parts)
    }
}
