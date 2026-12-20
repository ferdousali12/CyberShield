package com.example.cybershield.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.model.ScanHistoryRecord
import com.google.firebase.auth.FirebaseAuth
import com.example.cybershield.data.repository.HistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
                val history = HistoryRepository()
                val scanRead = async { history.getScans() }
                val quizRead = async { history.getQuizResults() }
                val scans = scanRead.await().getOrDefault(emptyList()).filter { it.type == "URL" }
                val quizResults = quizRead.await().getOrDefault(emptyList())

                // Check needs attention items
                val attentionList = mutableListOf<AttentionCardItem>()

                val sevenDaysAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
                val recentScan = scans.firstOrNull { it.scannedAt > sevenDaysAgo }
                if (recentScan == null) {
                    attentionList.add(AttentionCardItem("1", "Check a link you received recently", "No URL scans recorded in the last 7 days", "phishing"))
                }

                if (quizResults.none { it.completedAt > sevenDaysAgo }) {
                    attentionList.add(AttentionCardItem("3", "Take this week's quiz", "Test your cybersecurity knowledge and earn points", "quiz"))
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        userName = if (name.isBlank()) "Cyber Cadet" else name,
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
