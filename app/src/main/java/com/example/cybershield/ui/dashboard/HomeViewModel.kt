package com.example.cybershield.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.model.ScanHistoryRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AttentionCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val userName: String = "Cyber Cadet",
    val securityScore: Int = 85,
    val attentionItems: List<AttentionCardItem> = emptyList(),
    val recentScans: List<ScanHistoryRecord> = emptyList(),
    val smartPasteText: String = "",
    val dailyTip: String = "Always inspect sender addresses and HTTPS certificates before entering sensitive credentials.",
    val snackbarMessage: String? = null
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val user = FirebaseAuth.getInstance().currentUser
                val email = user?.email ?: ""
                val name = user?.displayName ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                val uid = user?.uid

                var scans = emptyList<ScanHistoryRecord>()
                var hasQuizRecently = false
                var hasBreachChecked = false

                if (uid != null) {
                    val db = FirebaseFirestore.getInstance()

                    // Scans
                    try {
                        val scanSnap = db.collection("users").document(uid).collection("scans")
                            .orderBy("scannedAt", Query.Direction.DESCENDING)
                            .get().await()
                        scans = scanSnap.documents.mapNotNull { it.toObject(ScanHistoryRecord::class.java)?.copy(scanId = it.id) }
                    } catch (_: Exception) {}

                    // Quiz records in last 7 days
                    try {
                        val sevenDaysAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
                        val quizSnap = db.collection("users").document(uid).collection("quizResults")
                            .whereGreaterThan("completedAt", sevenDaysAgo)
                            .get().await()
                        hasQuizRecently = !quizSnap.isEmpty
                    } catch (_: Exception) {}

                    // Breach checks
                    try {
                        val breachSnap = db.collection("users").document(uid).collection("breachScans")
                            .get().await()
                        hasBreachChecked = !breachSnap.isEmpty
                    } catch (_: Exception) {}
                }

                // Security score calculation
                var score = 85
                if (scans.isNotEmpty()) {
                    val safeCount = scans.count { it.result.equals("Safe", ignoreCase = true) }
                    score = (70 + ((safeCount.toFloat() / scans.size.toFloat()) * 25)).toInt().coerceIn(40, 100)
                }

                // Check needs attention items
                val attentionList = mutableListOf<AttentionCardItem>()

                val sevenDaysAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
                val recentScan = scans.firstOrNull { it.scannedAt > sevenDaysAgo }
                if (recentScan == null) {
                    attentionList.add(AttentionCardItem("1", "Check a link you received recently", "No URL scans recorded in the last 7 days", "phishing"))
                }

                if (!hasBreachChecked) {
                    attentionList.add(AttentionCardItem("2", "Check if your email was leaked", "Run an email breach check to verify data security", "email_breach"))
                }

                if (!hasQuizRecently) {
                    attentionList.add(AttentionCardItem("3", "Take this week's quiz", "Test your cybersecurity knowledge and earn points", "quiz"))
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        userName = if (name.isBlank()) "Cyber Cadet" else name,
                        securityScore = score,
                        attentionItems = attentionList,
                        recentScans = scans.take(3)
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to load dashboard"
                    )
                }
            }
        }
    }

    fun updateSmartPaste(text: String) {
        _uiState.update { it.copy(smartPasteText = text, snackbarMessage = null) }
    }

    fun setSnackbarMessage(msg: String?) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }
}
