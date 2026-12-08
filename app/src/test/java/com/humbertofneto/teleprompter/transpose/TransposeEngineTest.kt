package com.humbertofneto.teleprompter.transpose

import org.junit.Assert.*
import org.junit.Test

class TransposeEngineTest {

    private val engine = TransposeEngine()

    @Test
    fun `transpose C up 2 semitones to D`() {
        assertEquals("D", engine.transpose("C", 2))
    }

    @Test
    fun `transpose G up 2 semitones to A`() {
        assertEquals("A", engine.transpose("G", 2))
    }

    @Test
    fun `transpose A up 3 semitones to C`() {
        assertEquals("C", engine.transpose("A", 3))
    }

    @Test
    fun `transpose B up 1 semitone to C`() {
        assertEquals("C", engine.transpose("B", 1))
    }

    @Test
    fun `transpose C down 1 semitone to B`() {
        assertEquals("B", engine.transpose("C", -1))
    }

    @Test
    fun `transpose D down 2 semitones to C`() {
        assertEquals("C", engine.transpose("D", -2))
    }

    @Test
    fun `transpose C up 12 semitones to C (octave)`() {
        assertEquals("C", engine.transpose("C", 12))
    }

    @Test
    fun `transpose C down 12 semitones to C (octave)`() {
        assertEquals("C", engine.transpose("C", -12))
    }

    @Test
    fun `transpose sharp chord C# up 1 to D`() {
        assertEquals("D", engine.transpose("C#", 1))
    }

    @Test
    fun `transpose flat chord Db up 1 to D`() {
        assertEquals("D", engine.transpose("Db", 1))
    }

    @Test
    fun `transpose minor chord Am up 2 to Bm`() {
        assertEquals("Bm", engine.transpose("Am", 2))
    }

    @Test
    fun `transpose seventh chord G7 up 2 to A7`() {
        assertEquals("A7", engine.transpose("G7", 2))
    }

    @Test
    fun `transpose major seventh Cmaj7 up 2 to Dmaj7`() {
        assertEquals("Dmaj7", engine.transpose("Cmaj7", 2))
    }

    @Test
    fun `transpose minor seventh Am7 up 2 to Bm7`() {
        assertEquals("Bm7", engine.transpose("Am7", 2))
    }

    @Test
    fun `transpose suspended Csus4 up 2 to Dsus4`() {
        assertEquals("Dsus4", engine.transpose("Csus4", 2))
    }

    @Test
    fun `transpose diminished Cdim up 2 to Ddim`() {
        assertEquals("Ddim", engine.transpose("Cdim", 2))
    }

    @Test
    fun `transpose augmented Caug up 2 to Daug`() {
        assertEquals("Daug", engine.transpose("Caug", 2))
    }

    @Test
    fun `transpose chord with bass C slash G up 2 to D slash A`() {
        assertEquals("D/A", engine.transpose("C/G", 2))
    }

    @Test
    fun `transpose complex chord Am7 slash G up 2 to Bm7 slash A`() {
        assertEquals("Bm7/A", engine.transpose("Am7/G", 2))
    }

    @Test
    fun `transpose chord with flat quality Cmb5 up 2 to Dmb5`() {
        assertEquals("Dmb5", engine.transpose("Cmb5", 2))
    }

    @Test
    fun `transpose empty string returns empty`() {
        assertEquals("", engine.transpose("", 2))
    }

    @Test
    fun `transpose zero semitones returns same chord`() {
        assertEquals("Am7", engine.transpose("Am7", 0))
    }

    @Test
    fun `transpose all natural notes up one semitone`() {
        assertEquals("C#", engine.transpose("C", 1))
        assertEquals("D#", engine.transpose("D", 1))
        assertEquals("F", engine.transpose("E", 1))
        assertEquals("F#", engine.transpose("F", 1))
        assertEquals("G#", engine.transpose("G", 1))
        assertEquals("A#", engine.transpose("A", 1))
        assertEquals("C", engine.transpose("B", 1))
    }

    @Test
    fun `transpose all natural notes down one semitone`() {
        assertEquals("B", engine.transpose("C", -1))
        assertEquals("C#", engine.transpose("D", -1))
        assertEquals("D#", engine.transpose("E", -1))
        assertEquals("E", engine.transpose("F", -1))
        assertEquals("F#", engine.transpose("G", -1))
        assertEquals("G#", engine.transpose("A", -1))
        assertEquals("A#", engine.transpose("B", -1))
    }
}
