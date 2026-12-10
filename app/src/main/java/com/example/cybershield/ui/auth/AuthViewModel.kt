package com.example.cybershield.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val emailError: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        checkCurrentUser()
    }

    private fun checkCurrentUser() {
        val user = authRepository.currentUser
        _uiState.update { it.copy(isAuthenticated = user != null) }
    }

    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        if (!validateEmail(email)) return
        if (pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(email.trim(), pass)
            _uiState.update { it.copy(isLoading = false) }

            result.fold(
                onSuccess = {
                    _uiState.update { state -> state.copy(isAuthenticated = true, errorMessage = null) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { state -> state.copy(errorMessage = error.localizedMessage ?: "Authentication failed") }
                }
            )
        }
    }

    fun register(name: String, email: String, pass: String, confirmPass: String, onSuccess: () -> Unit) {
        if (!validateEmail(email)) return
        if (name.isBlank() || pass.isBlank() || confirmPass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "All fields are required") }
            return
        }
        if (pass != confirmPass) {
            _uiState.update { it.copy(errorMessage = "Passwords do not match") }
            return
        }
        if (pass.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.register(email.trim(), pass, name.trim())
            _uiState.update { it.copy(isLoading = false) }

            result.fold(
                onSuccess = {
                    _uiState.update { state -> state.copy(isAuthenticated = true, errorMessage = null) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { state -> state.copy(errorMessage = error.localizedMessage ?: "Registration failed") }
                }
            )
        }
    }

    fun logout(onLogout: () -> Unit) {
        authRepository.logout()
        _uiState.update { AuthUiState(isAuthenticated = false) }
        onLogout()
    }

    private fun validateEmail(email: String): Boolean {
        if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) return true
        _uiState.update { it.copy(errorMessage = null, emailError = "Enter a valid email address.") }
        return false
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, emailError = null) }
    }
}
