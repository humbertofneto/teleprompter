package com.humbertofneto.teleprompter.parser

import com.humbertofneto.teleprompter.model.*

class ChordProParser {

    fun parse(chordProText: String): ChordProSong {
        val lines = chordProText.lines()

        var title = "Untitled"
        var artist: String? = null
        var key: String? = null
        var tempo: Int? = null
        // Phase 1: Extended metadata
        var subtitle: String? = null
        var album: String? = null
        var composer: String? = null
        var copyright: String? = null
        var capo: Int? = null
        var time: String? = null

        val sections = mutableListOf<Section>()
        var currentSectionType: SectionType? = null
        var currentSectionLabel: String? = null
        var currentSectionLines = mutableListOf<Line>()
        var pendingComment: String? = null // Store comment for implicit sections
        var pendingSectionId: String? = null // Store section UUID from comment
        var lastChorus: Section? = null // Store last chorus for {chorus} directive

        for (line in lines) {
            val trimmed = line.trim()

            if (trimmed.isEmpty()) continue

            // Parse section ID comments (# section_id: UUID)
            if (trimmed.startsWith("# section_id:")) {
                pendingSectionId = trimmed.substringAfter("# section_id:").trim()
                continue // Skip to next line
            }

            // Parse directives
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                val directive = trimmed.substring(1, trimmed.length - 1)

                when {
                    directive.startsWith("title:") || directive.startsWith("t:") -> {
                        title = directive.substringAfter(":").trim()
                    }
                    directive.startsWith("subtitle:") || directive.startsWith("st:") -> {
                        subtitle = directive.substringAfter(":").trim()
                    }
                    directive.startsWith("artist:") -> {
                        artist = directive.substringAfter("artist:").trim()
                    }
                    directive.startsWith("album:") -> {
                        album = directive.substringAfter("album:").trim()
                    }
                    directive.startsWith("composer:") -> {
                        composer = directive.substringAfter("composer:").trim()
                    }
                    directive.startsWith("copyright:") -> {
                        copyright = directive.substringAfter("copyright:").trim()
                    }
                    directive.startsWith("key:") -> {
                        key = directive.substringAfter("key:").trim()
                    }
                    directive.startsWith("capo:") -> {
                        val capoValue = directive.substringAfter("capo:").trim().toIntOrNull()
                        // Validate capo range (1-12 is typical, 0 means no capo)
                        capo = if (capoValue != null && capoValue in 0..12) capoValue else null
                    }
                    directive.startsWith("time:") -> {
                        time = directive.substringAfter("time:").trim()
                    }
                    directive.startsWith("tempo:") -> {
                        val tempoValue = directive.substringAfter("tempo:").trim().toIntOrNull()
                        // Validate tempo range (1-500 BPM covers all practical music)
                        tempo = if (tempoValue != null && tempoValue in 1..500) tempoValue else null
                    }
                    directive.startsWith("comment:") || directive.startsWith("c:") -> {
                        // Store comment text for potential use as section label
                        pendingComment = directive.substringAfter(":").trim()
                    }
                    directive == "chorus" || directive == "c" -> {
                        // Repeat last chorus - CREATE A COPY to avoid duplicate Section objects in array
                        // If we reuse the same object, multiple positions point to same Section
                        // This breaks position tracking in drag & drop (map keys conflict)
                        if (lastChorus != null) {
                            sections.add(lastChorus.copy())
                        }
                    }
                    directive.startsWith("start_of_") || directive.startsWith("sov") ||
                    directive.startsWith("soc") || directive.startsWith("sob") ||
                    directive.startsWith("sot") -> {
                        // Save previous section if exists
                        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
                            sections.add(Section(
                                type = currentSectionType,
                                lines = currentSectionLines.toList(),
                                label = currentSectionLabel,
                                id = pendingSectionId ?: java.util.UUID.randomUUID().toString()
                            ))
                            currentSectionLines.clear()
                            currentSectionLabel = null
                            pendingSectionId = null // Clear after use
                        }

                        // Parse section type and optional label
                        // Format: {start_of_verse: Verse 1} or {start_of_verse: label="Verse 1"}
                        val parts = directive.split(":", limit = 2)
                        val sectionName = parts[0].trim()
                        val labelPart = if (parts.size > 1) parts[1].trim() else null

                        currentSectionType = when {
                            sectionName.contains("verse") || sectionName == "sov" -> SectionType.VERSE
                            sectionName.contains("chorus") || sectionName == "soc" -> SectionType.CHORUS
                            sectionName.contains("bridge") || sectionName == "sob" -> SectionType.BRIDGE
                            sectionName.contains("intro") -> SectionType.INTRO
                            sectionName.contains("outro") -> SectionType.OUTRO
                            sectionName.contains("ending") -> SectionType.ENDING
                            sectionName.contains("interlude") -> SectionType.INTERLUDE
                            sectionName.contains("instrumental") -> SectionType.INST
                            sectionName.contains("tab") || sectionName == "sot" -> SectionType.TAB
                            else -> SectionType.UNKNOWN
                        }

                        // Extract label if present
                        currentSectionLabel = labelPart?.let {
                            // Handle both: label="text" and plain text
                            if (it.startsWith("label=")) {
                                it.substringAfter("label=").trim().removeSurrounding("\"")
                            } else {
                                it.trim().removeSurrounding("\"")
                            }
                        }

                        // Clear pending comment since we have an explicit section
                        pendingComment = null
                    }
                    directive.startsWith("end_of_") || directive.startsWith("eov") ||
                    directive.startsWith("eoc") || directive.startsWith("eob") ||
                    directive.startsWith("eot") -> {
                        // Section ended, save it
                        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
                            val section = Section(
                                type = currentSectionType,
                                lines = currentSectionLines.toList(),
                                label = currentSectionLabel,
                                id = pendingSectionId ?: java.util.UUID.randomUUID().toString()
                            )
                            sections.add(section)
                            pendingSectionId = null // Clear after use

                            // Save chorus for potential {chorus} directive later
                            if (currentSectionType == SectionType.CHORUS) {
                                lastChorus = section
                            }

                            currentSectionLines.clear()
                        }
                        currentSectionType = null
                        currentSectionLabel = null
                    }
                }
                continue
            }

            // Parse line with chords
            val parsedLine = parseLine(trimmed)
            if (parsedLine.parts.isNotEmpty()) {
                // If we have lines but no section type yet, create an implicit section
                if (currentSectionType == null) {
                    // Use pending comment to determine section type, or default to UNKNOWN
                    currentSectionType = when {
                        pendingComment?.contains("intro", ignoreCase = true) == true -> SectionType.INTRO
                        pendingComment?.contains("outro", ignoreCase = true) == true -> SectionType.OUTRO
                        pendingComment?.contains("instrumental", ignoreCase = true) == true -> SectionType.INST
                        else -> SectionType.UNKNOWN
                    }
                    currentSectionLabel = pendingComment
                    pendingComment = null
                }
                currentSectionLines.add(parsedLine)
            }
        }

        // Save last section if exists
        if (currentSectionType != null && currentSectionLines.isNotEmpty()) {
            sections.add(Section(
                type = currentSectionType,
                lines = currentSectionLines.toList(),
                label = currentSectionLabel,
                id = pendingSectionId ?: java.util.UUID.randomUUID().toString()
            ))
        }

        // CRITICAL: Assign permanent labels to verses
        // This preserves verse identity through reordering!
        // User wants "Verse 2" to stay "Verse 2" when moved above "Verse 1"
        // Handle: null, "Verse" (no number), "Verse 1" (with number)
        var verseCounter = 0
        val sectionsWithLabels = sections.map { section ->
            if (section.type == SectionType.VERSE) {
                val label = section.label
                val hasNumber = label?.contains(Regex("\\d+")) == true

                if (label != null && hasNumber) {
                    // Label has number ("Verse 1", "Verse 2") - preserve it!
                    android.util.Log.d("PARSER", "✅ VERSE has label with number: '${label}' → preserved, id=${section.id.take(8)}")
                    section
                } else {
                    // No label OR label without number ("Verse") - assign number
                    verseCounter++
                    val newLabel = "Verse $verseCounter"
                    android.util.Log.d("PARSER", "🏷️ VERSE had label='${label}' (no number) → assigned '${newLabel}', id=${section.id.take(8)}")
                    section.copy(label = newLabel, id = section.id) // CRITICAL: Preserve UUID!
                }
            } else {
                section
            }
        }

        return ChordProSong(
            title = title,
            artist = artist,
            key = key,
            tempo = tempo,
            sections = sectionsWithLabels,
            subtitle = subtitle,
            album = album,
            composer = composer,
            copyright = copyright,
            capo = capo,
            time = time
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
