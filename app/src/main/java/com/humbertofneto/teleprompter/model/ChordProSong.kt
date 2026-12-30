package com.humbertofneto.teleprompter.model

data class ChordProSong(
    val title: String,
    val artist: String? = null,
    val key: String? = null,
    val tempo: Int? = null,
    val sections: List<Section>,
    // Phase 1: Extended metadata
    val subtitle: String? = null,
    val album: String? = null,
    val composer: String? = null,
    val copyright: String? = null,
    val capo: Int? = null,
    val time: String? = null  // e.g., "4/4", "3/4", "6/8"
)

data class Section(
    val type: SectionType,
    val lines: List<Line>,
    val label: String? = null,  // Phase 1: Section labels (e.g., "Verse 1", "Chorus (2x)")
    val id: String = java.util.UUID.randomUUID().toString()  // Unique ID for drag & drop tracking
)

enum class SectionType {
    VERSE,
    CHORUS,
    BRIDGE,
    INTRO,
    OUTRO,
    ENDING,
    INTERLUDE,
    INST,
    TAB,      // Phase 1: Tablature sections
    UNKNOWN
}

data class Line(
    val parts: List<LinePart>
)

sealed class LinePart {
    data class Text(val text: String) : LinePart()
    data class ChordedText(val chord: String, val text: String) : LinePart()
}
