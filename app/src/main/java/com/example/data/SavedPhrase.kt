package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_phrases")
data class SavedPhrase(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val textColorHex: String = "#FFFF00", // Yellow default
    val backgroundColorHex: String = "#000000", // Black default
    val speed: Float = 3f, // 1f to 5f
    val isBlinking: Boolean = false,
    val showLedFilter: Boolean = true,
    val fontStyle: String = "Mono", // Mono, Sans, Serif, Bold
    val timestamp: Long = System.currentTimeMillis()
)
