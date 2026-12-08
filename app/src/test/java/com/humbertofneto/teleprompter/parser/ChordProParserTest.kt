package com.humbertofneto.teleprompter.parser

import com.humbertofneto.teleprompter.model.LinePart
import com.humbertofneto.teleprompter.model.SectionType
import org.junit.Assert.*
import org.junit.Test

class ChordProParserTest {

    private val parser = ChordProParser()

    @Test
    fun `parse title directive`() {
        val chordPro = "{title: Test Song}"
        val song = parser.parse(chordPro)
        assertEquals("Test Song", song.title)
    }

    @Test
    fun `parse artist directive`() {
        val chordPro = """
            {title: Test}
            {artist: John Doe}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals("John Doe", song.artist)
    }

    @Test
    fun `parse key directive`() {
        val chordPro = """
            {title: Test}
            {key: G}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals("G", song.key)
    }

    @Test
    fun `parse tempo directive`() {
        val chordPro = """
            {title: Test}
            {tempo: 120}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals(120, song.tempo)
    }

    @Test
    fun `parse verse section`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            Test line
            {end_of_verse}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals(1, song.sections.size)
        assertEquals(SectionType.VERSE, song.sections[0].type)
    }

    @Test
    fun `parse chorus section`() {
        val chordPro = """
            {title: Test}
            {start_of_chorus}
            Test line
            {end_of_chorus}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals(1, song.sections.size)
        assertEquals(SectionType.CHORUS, song.sections[0].type)
    }

    @Test
    fun `parse line with single chord`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            [G]Hello world
            {end_of_verse}
        """.trimIndent()
        val song = parser.parse(chordPro)
        val line = song.sections[0].lines[0]
        assertEquals(1, line.parts.size)
        val part = line.parts[0] as LinePart.ChordedText
        assertEquals("G", part.chord)
        assertEquals("Hello world", part.text)
    }

    @Test
    fun `parse line with multiple chords`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            [G]Hello [Am]beautiful [D]world
            {end_of_verse}
        """.trimIndent()
        val song = parser.parse(chordPro)
        val line = song.sections[0].lines[0]
        assertEquals(3, line.parts.size)

        val part1 = line.parts[0] as LinePart.ChordedText
        assertEquals("G", part1.chord)
        assertEquals("Hello ", part1.text)

        val part2 = line.parts[1] as LinePart.ChordedText
        assertEquals("Am", part2.chord)
        assertEquals("beautiful ", part2.text)

        val part3 = line.parts[2] as LinePart.ChordedText
        assertEquals("D", part3.chord)
        assertEquals("world", part3.text)
    }

    @Test
    fun `parse line with text before chord`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            Hello [G]world
            {end_of_verse}
        """.trimIndent()
        val song = parser.parse(chordPro)
        val line = song.sections[0].lines[0]
        assertEquals(2, line.parts.size)

        val part1 = line.parts[0] as LinePart.Text
        assertEquals("Hello ", part1.text)

        val part2 = line.parts[1] as LinePart.ChordedText
        assertEquals("G", part2.chord)
        assertEquals("world", part2.text)
    }

    @Test
    fun `parse multiple sections`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            Verse line
            {end_of_verse}
            {start_of_chorus}
            Chorus line
            {end_of_chorus}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals(2, song.sections.size)
        assertEquals(SectionType.VERSE, song.sections[0].type)
        assertEquals(SectionType.CHORUS, song.sections[1].type)
    }

    @Test
    fun `ignore empty lines`() {
        val chordPro = """
            {title: Test}
            {start_of_verse}
            Line 1

            Line 2
            {end_of_verse}
        """.trimIndent()
        val song = parser.parse(chordPro)
        assertEquals(2, song.sections[0].lines.size)
    }
}
