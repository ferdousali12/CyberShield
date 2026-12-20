package com.example.cybershield.ui.password

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.core.util.PasswordAnalysisResult
import com.example.cybershield.core.util.PasswordAnalyzer
import com.example.cybershield.data.repository.HistoryRepository
import com.example.cybershield.data.repository.HistorySave
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class PasswordUiState(
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val analysisResult: PasswordAnalysisResult = PasswordAnalyzer.evaluate(""),
    val isCheckingLeak: Boolean = false,
    val leakCheckResult: String? = null,
    val isSavingStrength: Boolean = false,
    val isStrengthSaved: Boolean = false,
    val strengthSaveMessage: String? = null
)

class PasswordViewModel(
    private val historyRepository: HistoryRepository = HistoryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PasswordUiState())
    val uiState: StateFlow<PasswordUiState> = _uiState.asStateFlow()

    fun updatePassword(password: String) {
        val analysis = PasswordAnalyzer.evaluate(password)
        _uiState.update {
            it.copy(
                passwordInput = password,
                analysisResult = analysis,
                leakCheckResult = null,
                isStrengthSaved = false,
                strengthSaveMessage = null
            )
        }
    }

    fun toggleVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun clearPassword() {
        _uiState.update {
            PasswordUiState(isSavingStrength = it.isSavingStrength)
        }
    }

    fun savePasswordStrength() {
        val analysis = _uiState.value.let { state ->
            if (state.passwordInput.isBlank() || state.isSavingStrength || state.isStrengthSaved) return
            state.analysisResult
        }
        _uiState.update { it.copy(isSavingStrength = true, strengthSaveMessage = null) }

        viewModelScope.launch {
            val result = historyRepository.savePasswordStrength(analysis.strength)
            _uiState.update { current ->
                val stillShowingRating = current.analysisResult === analysis
                current.copy(
                    isSavingStrength = false,
                    isStrengthSaved = stillShowingRating && result.isSuccess,
                    strengthSaveMessage = if (!stillShowingRating) null else result.fold(
                        onSuccess = { status ->
                            if (status == HistorySave.SYNCED) "Rating saved to scan history."
                            else "Rating saved on this device. Cloud sync is pending."
                        },
                        onFailure = {
                            (it as? IllegalStateException)?.message ?: "Could not save the rating. Try again."
                        }
                    )
                )
            }
        }
    }

    fun checkPasswordLeak() {
        val pwd = _uiState.value.passwordInput
        if (pwd.isBlank()) {
            _uiState.update { it.copy(leakCheckResult = "Please enter a password to check for leaks.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingLeak = true, leakCheckResult = null) }
            try {
                val sha1 = sha1Hash(pwd)
                val prefix = sha1.take(5)
                val suffix = sha1.drop(5)

                val url = URL("https://api.pwnedpasswords.com/range/$prefix")
                val connection = withContext(Dispatchers.IO) {
                    url.openConnection() as HttpURLConnection
                }
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val responseStr = withContext(Dispatchers.IO) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                }

                var foundCount = 0
                responseStr.lineSequence().forEach { line ->
                    val parts = line.split(":")
                    if (parts.size == 2 && parts[0].trim().equals(suffix, ignoreCase = true)) {
                        foundCount = parts[1].trim().toIntOrNull() ?: 1
                    }
                }

                val resultMsg = if (foundCount > 0) {
                    "Seen %,d times in known leaks. Do not use it.".format(foundCount)
                } else {
                    "Not found in known leaks."
                }

                _uiState.update { it.copy(isCheckingLeak = false, leakCheckResult = resultMsg) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isCheckingLeak = false, leakCheckResult = "Unable to check leaks (network offline).") }
            }
        }
    }

    private fun sha1Hash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.uppercase()
    }
}
