package com.example.cybershield.ui.quiz_history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.model.QuizQuestion
import com.example.cybershield.data.repository.QuizRepository
import com.example.cybershield.data.repository.HistoryRepository
import com.example.cybershield.data.repository.HistorySave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class QuizUiState(
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val isAnswerSubmitted: Boolean = false,
    val isQuizFinished: Boolean = false,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val percentageScore: Int = 0,
    val pointsEarned: Int = 0,
    val saveMessage: String? = null,
    val isSavingResult: Boolean = false,
    val canRetrySave: Boolean = false
)

class QuizViewModel(
    private val repository: QuizRepository = QuizRepository(),
    private val history: HistoryRepository = HistoryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var attemptId = UUID.randomUUID().toString()
    private var completedAt = 0L

    init {
        startQuiz()
    }

    fun startQuiz() {
        if (_uiState.value.isSavingResult) return
        attemptId = UUID.randomUUID().toString()
        val allQuestions = repository.getQuestions()
        // Exactly 5 questions per attempt
        val selectedQuestions = allQuestions.shuffled().take(5)
        _uiState.update {
            QuizUiState(
                questions = selectedQuestions,
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                isAnswerSubmitted = false,
                isQuizFinished = false
            )
        }
    }

    fun selectOption(optionIndex: Int) {
        if (_uiState.value.isAnswerSubmitted) return
        val currentQIndex = _uiState.value.currentIndex
        _uiState.update {
            it.copy(selectedAnswers = it.selectedAnswers + (currentQIndex to optionIndex))
        }
    }

    fun submitAnswer() {
        val state = _uiState.value
        if (state.isQuizFinished || state.currentIndex !in state.selectedAnswers) return
        _uiState.update { it.copy(isAnswerSubmitted = true) }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.isQuizFinished || !state.isAnswerSubmitted) return
        val nextIndex = state.currentIndex + 1
        if (nextIndex < state.questions.size) {
            _uiState.update {
                it.copy(
                    currentIndex = nextIndex,
                    isAnswerSubmitted = false
                )
            }
        } else {
            var correct = 0
            state.questions.forEachIndexed { index, question ->
                val selected = state.selectedAnswers[index]
                if (selected == question.correctAnswerIndex) {
                    correct++
                }
            }

            val incorrect = state.questions.size - correct
            val percentage = (correct * 100) / state.questions.size // e.g. 4/5 = 80%
            val points = correct * 20 // 20 points per correct answer

            completedAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isQuizFinished = true,
                    correctCount = correct,
                    incorrectCount = incorrect,
                    percentageScore = percentage,
                    pointsEarned = points
                )
            }

            saveResult()
        }
    }

    fun saveResult() {
        val state = _uiState.value
        if (!state.isQuizFinished || state.isSavingResult || (state.saveMessage != null && !state.canRetrySave)) return
        _uiState.update { it.copy(isSavingResult = true, canRetrySave = false, saveMessage = "Saving quiz result…") }
        viewModelScope.launch {
            val result = history.saveQuiz(state.correctCount, state.questions.size, completedAt, attemptId)
            _uiState.update {
                it.copy(
                    isSavingResult = false,
                    canRetrySave = result.isFailure,
                    saveMessage = result.fold(
                        onSuccess = { status ->
                            if (status == HistorySave.SYNCED) "Quiz result saved to history."
                            else "Quiz result saved on this device. Cloud sync is pending."
                        },
                        onFailure = { "Could not save the quiz result. Try again before leaving." }
                    )
                )
            }
        }
    }
}
