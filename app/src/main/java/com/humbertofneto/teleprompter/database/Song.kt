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
    val lastPlayed: Long? = null
)
