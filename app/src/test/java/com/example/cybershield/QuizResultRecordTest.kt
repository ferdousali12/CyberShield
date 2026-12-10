package com.example.cybershield

import com.example.cybershield.data.model.QuizResultRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizResultRecordTest {
    @Test
    fun savedPercentageTakesPrecedence() {
        assertEquals(80, QuizResultRecord(score = 4, totalQuestions = 5, percentage = 80).scorePercent)
    }

    @Test
    fun correctAnswerCountIsConvertedToPercentage() {
        assertEquals(80, QuizResultRecord(score = 4, totalQuestions = 5).scorePercent)
        assertEquals(100, QuizResultRecord(score = 5, totalQuestions = 5).scorePercent)
        assertEquals(0, QuizResultRecord(score = 0, totalQuestions = 5).scorePercent)
    }

    @Test
    fun legacyPercentageIsPreserved() {
        assertEquals(90, QuizResultRecord(score = 90, totalQuestions = 10).scorePercent)
    }
}
