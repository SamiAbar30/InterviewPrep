package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interviews")
data class Interview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobTitle: String,
    val difficulty: String, // "Easy", "Medium", "Hard"
    val jobDescription: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val overallScore: Int = 0, // 0-100
    val grammarScore: Int = 0, // 0-100
    val pronunciationScore: Int = 0 // 0-100
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val interviewId: Long,
    val role: String, // "interviewer" or "user"
    val text: String,
    val translation: String? = null,
    val grammarCorrection: String? = null, // Feedback / Corrections
    val grammarScore: Int? = null, // Grammar score out of 100
    val suggestedPhrasing: String? = null, // Native phrasing suggestion
    val originalText: String? = null, // Spoken version
    val pronunciationBreakdown: String? = null, // Syllable breakdown or suggestions
    val pronunciationScore: Int? = null, // Pronunciation score out of 100
    val timestamp: Long = System.currentTimeMillis()
)
