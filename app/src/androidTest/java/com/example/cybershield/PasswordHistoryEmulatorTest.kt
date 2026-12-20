package com.example.cybershield

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cybershield.core.util.PasswordAnalyzer
import com.example.cybershield.data.repository.HistoryRepository
import com.example.cybershield.data.repository.HistorySave
import com.example.cybershield.ui.dashboard.SecurityScoreViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PasswordHistoryEmulatorTest {
    @Test
    fun savesOnlyTheRatingInTheSignedInUsersHistory() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("firebaseHistory") == "true")

        FirebaseApp.getInstance().delete()
        val options = FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:0123456789abcdef")
            .setApiKey("fake-api-key")
            .setProjectId("demo-cybershield")
            .build()
        FirebaseApp.initializeApp(instrumentation.targetContext, options)

        val auth = FirebaseAuth.getInstance().apply { useEmulator("10.0.2.2", 9099) }
        val db = FirebaseFirestore.getInstance().apply { useEmulator("10.0.2.2", 8080) }
        try {
            withTimeout(45_000) {
                val user = requireNotNull(auth.signInAnonymously().await().user)
                val repository = HistoryRepository()
                val rating = PasswordAnalyzer.evaluate("Demo-only-example-42!").strength
                repository.savePasswordStrength(rating).getOrThrow()

                val row = repository.getScans().getOrThrow().single()
                assertEquals("PASSWORD", row.type)
                assertEquals(rating.label, row.result)
                assertEquals("", row.target)

                val saved = db.collection("users").document(user.uid).collection("scans").document(row.scanId)
                val data = requireNotNull(saved.get(Source.SERVER).await().data)
                assertEquals(setOf("type", "result", "scannedAt"), data.keys)

                assertEquals(HistorySave.SYNCED, repository.saveQuiz(4, 5, 10, "first-quiz").getOrThrow())
                db.disableNetwork().await()
                try {
                    assertEquals(HistorySave.SAVED_ON_DEVICE,
                        repository.saveQuiz(2, 5, 20, "offline-quiz").getOrThrow())
                    val offlineScores = repository.loadQuizResults().getOrThrow()
                    assertTrue(offlineScores.syncMessage != null)
                    assertEquals(listOf(40, 80), offlineScores.records.map { it.scorePercent })
                } finally {
                    db.enableNetwork().await()
                }
                db.waitForPendingWrites().await()
                val syncedScores = repository.loadQuizResults().getOrThrow().records
                assertEquals(2, syncedScores.size)
                assertEquals(60.0, syncedScores.map { it.scorePercent }.average(), 0.0)

                // The emulator rules intentionally deny the optional score and challenge collections.
                val checkup = withContext(Dispatchers.Main) { SecurityScoreViewModel() }
                val score = checkup.uiState.first { !it.isLoading && it.categories.isNotEmpty() }
                assertTrue(score.isPartial)
                assertEquals(null, score.errorMessage)
                assertEquals(40, score.overallScore)
                assertEquals(20, score.categories.first { it.title == "Password Security Checklist" }.earnedPoints)


                auth.signOut()
                auth.signInAnonymously().await()
                assertTrue(repository.getQuizResults().getOrThrow().isEmpty())
                val failure = runCatching { saved.get(Source.SERVER).await() }.exceptionOrNull()
                assertTrue(failure is FirebaseFirestoreException &&
                    failure.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
            }
        } finally {
            auth.signOut()
        }
    }
}
