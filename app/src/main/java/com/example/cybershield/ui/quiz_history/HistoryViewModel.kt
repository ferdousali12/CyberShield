package com.example.cybershield.ui.quiz_history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.model.QuizResultRecord
import com.example.cybershield.data.model.ScanHistoryRecord
import com.example.cybershield.data.repository.HistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = false,
    val scans: List<ScanHistoryRecord> = emptyList(),
    val quizResults: List<QuizResultRecord> = emptyList(),
    val errorMessage: String? = null,
    val scansMessage: String? = null,
    val quizzesMessage: String? = null
)

class HistoryViewModel(
    private val repository: HistoryRepository = HistoryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val scans = async { repository.loadScans() }
            val quizzes = async { repository.loadQuizResults() }
            val scanResult = scans.await()
            val quizResult = quizzes.await()

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    scans = scanResult.getOrNull()?.records ?: state.scans,
                    quizResults = quizResult.getOrNull()?.records ?: state.quizResults,
                    scansMessage = scanResult.getOrNull()?.syncMessage
                        ?: scanResult.exceptionOrNull()?.localizedMessage,
                    quizzesMessage = quizResult.getOrNull()?.syncMessage
                        ?: quizResult.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun deleteScan(scanId: String) {
        viewModelScope.launch {
            val result = repository.deleteScan(scanId)
            result.onSuccess {
                _uiState.update { state ->
                    state.copy(scans = state.scans.filter { it.scanId != scanId })
                }
            }.onFailure { error ->
                _uiState.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to delete record.") }
            }
        }
    }
}
