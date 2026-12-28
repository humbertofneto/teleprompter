package com.humbertofneto.teleprompter.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val artist: String? = null,
    val chordProContent: String, // Full ChordPro file content
    val key: String? = null,
    val tempo: Int? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastPlayed: Long? = null,
    // Phase 1: Extended metadata (ChordPro spec)
    val subtitle: String? = null,
    val album: String? = null,
    val composer: String? = null,
    val copyright: String? = null,
    val capo: Int? = null,
    val time: String? = null,  // Time signature (e.g., "4/4")
    // User preferences
    val preferredScrollSpeed: Float? = null,  // Auto-scroll speed preference (default 1.0x if null)
    val preferredScrollMode: String? = null,  // Scroll mode preference: "MANUAL" or "BPM" (default MANUAL if null)
    val preferredFontSize: Int? = null,       // Font size preference (default 18 if null)
    val preferredBPM: Int? = null,            // BPM preference for BPM mode (overrides tempo if set)
    val preferredTranspose: Int? = null,      // Transpose in semitones (default 0 if null)
    // Migration marker for UTF-8 encoding fix (v1.6.0)
    val _utf8_migration_marker: Int? = 1      // Internal marker - forces UTF-8 re-encoding
)
