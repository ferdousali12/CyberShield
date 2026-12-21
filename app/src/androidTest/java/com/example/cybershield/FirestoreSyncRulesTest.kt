package com.example.cybershield

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cybershield.core.util.PasswordAnalyzer
import com.example.cybershield.data.repository.HistoryRepository
import com.example.cybershield.data.repository.HistorySave
import com.example.cybershield.ui.auth.ProfileViewModel
import com.example.cybershield.ui.dashboard.SecurityScoreViewModel
import com.example.cybershield.ui.quiz_history.HistoryViewModel
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FirestoreSyncRulesTest {
    @Test
    fun verifiesUserScopedSyncAndCheckup() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("firestoreSyncRules") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        FirebaseApp.getInstance().delete()
        FirebaseApp.initializeApp(context, FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:0123456789abcdef")
            .setApiKey("fake-api-key")
            .setProjectId("demo-cybershield")
            .build())
        val auth = FirebaseAuth.getInstance().apply { useEmulator("10.0.2.2", 9099) }
        val db = FirebaseFirestore.getInstance().apply { useEmulator("10.0.2.2", 8080) }
        check(auth.currentUser == null) { "Expected a fresh emulator with no existing account." }
        val nonce = UUID.randomUUID().toString().replace("-", "")
        val user = try {
            requireNotNull(bounded { auth.createUserWithEmailAndPassword(
                "cybershield-test-${nonce}@example.com", "Verification-${UUID.randomUUID()}!"
            ).await() }.user)
        } catch (e: Exception) {
            throw AssertionError("Firestore emulator sign-up failed: ${tag(e)}")
        }

        val home = db.collection("users").document(user.uid)
        val repo = HistoryRepository()
        val failures = mutableListOf<String>()
        fun report(name: String, detail: String, success: Boolean) {
            println("FIRESTORE_RULES_VERIFY $name: $detail")
            if (!success) failures.add("$name: $detail")
        }
        println("FIRESTORE_RULES_VERIFY Authentication: isolated account created")
        val paths = listOf("scans", "quizResults")
        try {
            val rating = PasswordAnalyzer.evaluate("Temporary demonstration phrase 218!").strength
            val password = bounded { repo.savePasswordStrength(rating).getOrThrow() }
            val link = bounded { repo.saveUrl("https://example.com", "Safe", "verification", 10L).getOrThrow() }
            val quiz1 = bounded { repo.saveQuiz(2, 5, 10L, "verification-40").getOrThrow() }
            val quiz2 = bounded { repo.saveQuiz(4, 5, 20L, "verification-80").getOrThrow() }
            val directReads = paths.associateWith { path ->
                try {
                    val server = bounded { home.collection(path).get(Source.SERVER).await() }
                    server.documents.count { !it.metadata.hasPendingWrites() }.toString()
                } catch (e: Exception) {
                    tag(e)
                }
            }
            report("Firestore scans", "${directReads["scans"]} confirmed server rows, password=$password, link=$link",
                directReads["scans"] == "2" && password == HistorySave.SYNCED && link == HistorySave.SYNCED)
            report("Firestore quiz", "${directReads["quizResults"]} confirmed server rows, writes=$quiz1/$quiz2",
                directReads["quizResults"] == "2" && quiz1 == HistorySave.SYNCED && quiz2 == HistorySave.SYNCED)

            val history = withContext(Dispatchers.Main) { HistoryViewModel() }
            val list = bounded { history.uiState.first { !it.isLoading &&
                (it.scans.isNotEmpty() || it.scansMessage != null || it.quizzesMessage != null) } }
            val hasPassword = list.scans.any { it.type == "PASSWORD" && it.target.isEmpty() && it.result == rating.label }
            val hasLink = list.scans.any { it.type == "URL" && it.target == "https://example.com" }
            val quizValues = list.quizResults.map { it.scorePercent }.sorted()
            report("Activity history", "password=$hasPassword, link=$hasLink, quiz percentages=$quizValues, " +
                "scansCloud=${list.scansMessage == null}, quizzesCloud=${list.quizzesMessage == null}",
                hasPassword && hasLink && quizValues == listOf(40, 80))

            val profile = withContext(Dispatchers.Main) { ProfileViewModel().also { it.loadUserProfileData() } }
            val stats = bounded { profile.uiState.first { !it.isLoading && (it.email.isNotBlank() || it.errorMessage != null) } }
            report("Profile quiz average", "average=${stats.quizAverageScore}, checks=${stats.totalScans}",
                stats.quizAverageScore == 60 && stats.totalScans == 2)

            suspend fun permission(task: () -> Task<*>): String = try {
                bounded { task().await() }
                "readable"
            } catch (e: Exception) {
                tag(e)
            }
            val scoreAccess = permission { home.collection("securityScore").document("profile").get(Source.SERVER) }
            val challengeAccess = permission { home.collection("dailyChallenges").whereEqualTo("completed", true).get(Source.SERVER) }
            val rejectsExtraPasswordField = permission {
                home.collection("scans").document("invalid-password").set(mapOf(
                    "type" to "PASSWORD", "result" to "Strong", "scannedAt" to 10L,
                    "target" to "must not be stored"
                ))
            }
            val rejectsPlaintextInResult = permission {
                home.collection("scans").document("invalid-rating").set(mapOf(
                    "type" to "PASSWORD", "result" to "must not be stored", "scannedAt" to 10L
                ))
            }
            report("Password history validation", "$rejectsExtraPasswordField, $rejectsPlaintextInResult",
                rejectsExtraPasswordField == "PERMISSION_DENIED" && rejectsPlaintextInResult == "PERMISSION_DENIED")
            val checkup = withContext(Dispatchers.Main) { SecurityScoreViewModel() }
            val score = bounded { checkup.uiState.first { !it.isLoading && (it.categories.isNotEmpty() || it.errorMessage != null) } }
            report("Continue Checkup", "points=${score.overallScore}, categories=${score.categories.size}, " +
                "partial=${score.isPartial}, uiError=${score.errorMessage != null}, " +
                "scoreAccess=$scoreAccess, challengeAccess=$challengeAccess",
                score.errorMessage == null && score.categories.isNotEmpty() && score.overallScore == 40 &&
                !score.isPartial && scoreAccess == "readable" && challengeAccess == "readable")

            val otherApp = FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, "other-user")
            try {
                val otherAuth = FirebaseAuth.getInstance(otherApp).apply { useEmulator("10.0.2.2", 9099) }
                val other = requireNotNull(bounded { otherAuth.signInAnonymously().await() }.user)
                val otherDb = FirebaseFirestore.getInstance(otherApp).apply { useEmulator("10.0.2.2", 8080) }
                val otherHome = otherDb.collection("users").document(user.uid)
                try {
                    val attempts = listOf(
                        permission { otherHome.collection("scans").get(Source.SERVER) },
                        permission { otherHome.collection("quizResults").get(Source.SERVER) },
                        permission { otherHome.collection("securityScore").document("profile").get(Source.SERVER) },
                        permission { otherHome.collection("dailyChallenges").get(Source.SERVER) },
                        permission { otherHome.collection("quizResults").document("verification-40").delete() }
                    )
                    report("Cross-account isolation", attempts.joinToString(), attempts.all { it == "PERMISSION_DENIED" })
                } finally {
                    bounded { other.delete().await() }
                }
            } finally {
                otherApp.delete()
            }
        } catch (e: Exception) {
            throw AssertionError("Firestore emulator verification stopped: ${tag(e)}")
        } finally {
            val cleanup = paths.map { path ->
                try {
                    val snap = bounded { home.collection(path).get(Source.SERVER).await() }
                    for (row in snap.documents) bounded { row.reference.delete().await() }
                    "$path=removed"
                } catch (e: Exception) {
                    "$path=${tag(e)}"
                }
            }
            val accountCleanup = try {
                bounded { user.delete().await() }
                "account=removed"
            } catch (e: Exception) {
                "account=${tag(e)}"
            } finally {
                auth.signOut()
            }
            println("FIRESTORE_RULES_VERIFY Cleanup: ${cleanup.joinToString()}, $accountCleanup")
        }
        check(failures.isEmpty()) { failures.joinToString("\n") }
    }

    private suspend fun <T> bounded(block: suspend () -> T): T = withTimeout(18_000) { block() }

    private fun tag(error: Exception): String = when (error) {
        is FirebaseFirestoreException -> error.code.name
        is com.google.firebase.auth.FirebaseAuthException -> error.errorCode
        is CancellationException -> "TIMEOUT"
        else -> error.javaClass.simpleName
    }
}
