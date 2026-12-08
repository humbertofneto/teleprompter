package com.humbertofneto.teleprompter.model

data class ChordProSong(
    val title: String,
    val artist: String? = null,
    val key: String? = null,
    val tempo: Int? = null,
    val sections: List<Section>
)

data class Section(
    val type: SectionType,
    val lines: List<Line>
)

enum class SectionType {
    VERSE,
    CHORUS,
    BRIDGE,
    INTRO,
    OUTRO,
    UNKNOWN
}

data class Line(
    val parts: List<LinePart>
)

sealed class LinePart {
    data class Text(val text: String) : LinePart()
    data class ChordedText(val chord: String, val text: String) : LinePart()
}
