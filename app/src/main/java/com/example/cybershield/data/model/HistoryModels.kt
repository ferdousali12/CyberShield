package com.example.cybershield.data.model

import com.google.firebase.firestore.Exclude

data class ScanHistoryRecord(
    val scanId: String = "",
    val type: String = "URL",
    val target: String = "",
    val result: String = "Safe", // Safe / Phishing
    val scannedAt: Long = System.currentTimeMillis(),
    val source: String = "local" // local or safe_browsing
)

data class QuizResultRecord(
    val resultId: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 10,
    val completedAt: Long = System.currentTimeMillis(),
    val percentage: Int? = null
) {
    @get:Exclude
    val scorePercent: Int
        get() = (percentage ?: if (totalQuestions > 0 && score in 0..totalQuestions) {
            score * 100 / totalQuestions
        } else {
            score
        }).coerceIn(0, 100)
}
