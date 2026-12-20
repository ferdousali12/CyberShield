package com.example.cybershield.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.repository.HistoryRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class ScoreCategory(val label: String, val minRange: Int, val maxRange: Int) {
    NEEDS_IMPROVEMENT("Needs Improvement", 0, 39),
    BASIC("Basic", 40, 59),
    GOOD("Good", 60, 79),
    EXCELLENT("Excellent", 80, 100);

    companion object {
        fun fromScore(score: Int): ScoreCategory = when {
            score >= 80 -> EXCELLENT
            score >= 60 -> GOOD
            score >= 40 -> BASIC
            else -> NEEDS_IMPROVEMENT
        }
    }
}

data class ScoreCategoryItem(
    val title: String,
    val weight: Int,
    val earnedPoints: Int,
    val status: ItemStatus,
    val description: String
)

enum class ItemStatus(val label: String) {
    VERIFIED("Verified"),
    INCOMPLETE("Incomplete"),
    UNKNOWN("Unknown")
}

data class SecurityScoreUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val overallScore: Int = 0,
    val isPartial: Boolean = false,
    val category: ScoreCategory = ScoreCategory.NEEDS_IMPROVEMENT,
    val categories: List<ScoreCategoryItem> = emptyList(),
    val suggestions: List<String> = emptyList()
)

class SecurityScoreViewModel(
    private val historyRepository: HistoryRepository = HistoryRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(SecurityScoreUiState())
    val uiState: StateFlow<SecurityScoreUiState> = _uiState.asStateFlow()

    init {
        loadSecurityScore()
    }

    fun loadSecurityScore() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Sign in to view your security checkup.") }
                    return@launch
                }

                val user = runCatching { FirebaseFirestore.getInstance().collection("users").document(uid) }
                    .getOrNull()
                val profileRead = async {
                    user?.let { account ->
                        cloudOrCache { source ->
                            account.collection("securityScore").document("profile").get(source)
                        }
                    }
                }
                val challengesRead = async {
                    user?.let { account ->
                        cloudOrCache { source ->
                            account.collection("dailyChallenges").whereEqualTo("completed", true).get(source)
                        }
                    }
                }
                val scoresRead = async { historyRepository.loadQuizResults().getOrNull() }
                val scansRead = async { historyRepository.loadScans().getOrNull() }

                val profile = profileRead.await()
                val challenges = challengesRead.await()
                val quizzes = scoresRead.await()
                val scans = scansRead.await()

                val awarenessCount = profile?.data?.let {
                    (it.getLong("awarenessCompletedCount") ?: 0L).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                }
                val dailyChallenges = challenges?.data?.size()
                val recommendationsReviewed = profile?.data?.let { it.getBoolean("recommendationsReviewed") ?: false }
                val storedPasswordCount = scans?.records?.count { it.type.equals("PASSWORD", ignoreCase = true) }
                val profilePasswordCount = profile?.data?.let { it.getLong("passwordsCheckedCount") ?: 0L }
                val passwordChecks = listOfNotNull(
                    profilePasswordCount?.coerceIn(0, Int.MAX_VALUE.toLong())?.toInt(),
                    storedPasswordCount?.takeIf { it > 0 || scans?.syncMessage == null }
                ).maxOrNull()
                val bestQuizScore = quizzes?.records?.maxOfOrNull { it.scorePercent }
                val isPartial = profile?.fromServer != true || challenges?.fromServer != true ||
                    quizzes == null || quizzes.syncMessage != null || scans == null || scans.syncMessage != null

                val quizScore = bestQuizScore ?: 0
                val awarenessPoints = (awarenessCount ?: 0).coerceIn(0, 4) * 5
                val quizPoints = ((quizScore / 100f) * 25).toInt().coerceAtMost(25)
                val challengePoints = (dailyChallenges ?: 0).coerceIn(0, 2) * 10
                val passwordPoints = if ((passwordChecks ?: 0) > 0) 20 else 0
                val recPoints = if (recommendationsReviewed == true) 15 else 0

                val totalScore = (awarenessPoints + quizPoints + challengePoints + passwordPoints + recPoints).coerceIn(0, 100)
                val scoreCategory = ScoreCategory.fromScore(totalScore)

                val categoryItems = listOf(
                    ScoreCategoryItem(
                        title = "Security Awareness Lessons",
                        weight = 20,
                        earnedPoints = awarenessPoints,
                        status = when {
                            awarenessCount == null -> ItemStatus.UNKNOWN
                            awarenessCount >= 4 -> ItemStatus.VERIFIED
                            else -> ItemStatus.INCOMPLETE
                        },
                        description = awarenessCount?.let { "$it of 4 core awareness articles completed." }
                            ?: "Lesson progress is unavailable."
                    ),
                    ScoreCategoryItem(
                        title = "Cybersecurity Quiz Performance",
                        weight = 25,
                        earnedPoints = quizPoints,
                        status = when {
                            bestQuizScore == null -> ItemStatus.UNKNOWN
                            quizScore >= 80 -> ItemStatus.VERIFIED
                            else -> ItemStatus.INCOMPLETE
                        },
                        description = bestQuizScore?.let { "Best quiz score: $it%. Target: 80%." }
                            ?: if (quizzes != null && quizzes.syncMessage == null) "No quiz attempts recorded." else "No saved quiz result is available."
                    ),
                    ScoreCategoryItem(
                        title = "Daily Challenge Participation",
                        weight = 20,
                        earnedPoints = challengePoints,
                        status = when {
                            dailyChallenges == null -> ItemStatus.UNKNOWN
                            dailyChallenges >= 2 -> ItemStatus.VERIFIED
                            else -> ItemStatus.INCOMPLETE
                        },
                        description = dailyChallenges?.let { "$it daily security challenges completed." }
                            ?: "Challenge progress is unavailable."
                    ),
                    ScoreCategoryItem(
                        title = "Password Security Checklist",
                        weight = 20,
                        earnedPoints = passwordPoints,
                        status = if ((passwordChecks ?: 0) > 0) ItemStatus.VERIFIED else ItemStatus.UNKNOWN,
                        description = when {
                            passwordChecks == null -> "Password history is unavailable."
                            passwordChecks > 0 -> "$passwordChecks saved password checks."
                            else -> "No password checks recorded yet."
                        }
                    ),
                    ScoreCategoryItem(
                        title = "Security Recommendations Review",
                        weight = 15,
                        earnedPoints = recPoints,
                        status = when (recommendationsReviewed) {
                            true -> ItemStatus.VERIFIED
                            false -> ItemStatus.INCOMPLETE
                            null -> ItemStatus.UNKNOWN
                        },
                        description = when (recommendationsReviewed) {
                            true -> "Reviewed proactive defense recommendations."
                            false -> "Pending recommendation review."
                            null -> "Review status is unavailable."
                        }
                    )
                )

                val suggestions = mutableListOf<String>()
                if (awarenessCount != null && awarenessCount < 4) suggestions.add("Read remaining awareness articles in the Learning Hub to improve foundational threat knowledge.")
                if (quizzes != null && quizScore < 80) suggestions.add("Retake the Cybersecurity Quiz and score 80% or higher to boost quiz performance points.")
                if (dailyChallenges != null && dailyChallenges < 2) suggestions.add("Complete additional Daily Cyber Challenges to maintain your security streak.")
                if (passwordChecks == 0) suggestions.add("Use the Password Strength Checker to evaluate your primary account passwords.")
                if (suggestions.isEmpty()) {
                    suggestions.add(if (isPartial) "Refresh when cloud activity is available to see more recommendations."
                        else "Keep your app updated and continue practicing good security habits.")
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        overallScore = totalScore,
                        isPartial = isPartial,
                        category = scoreCategory,
                        categories = categoryItems,
                        suggestions = suggestions
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Could not load your security checkup. Try again."
                    )
                }
            }
        }
    }

    private data class CloudRead<T>(val data: T?, val fromServer: Boolean)

    private suspend fun <T> cloudOrCache(request: (Source) -> Task<T>): CloudRead<T> {
        val server = readOrNull { request(Source.SERVER) }
        return if (server != null) CloudRead(server, true)
        else CloudRead(readOrNull { request(Source.CACHE) }, false)
    }

    private suspend fun <T> readOrNull(request: () -> Task<T>): T? = try {
        withTimeoutOrNull(3_000) { request().await() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
