package com.example.cybershield.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybershield.data.repository.AuthRepository
import com.example.cybershield.data.repository.EmailVerificationRequired
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val emailError: String? = null,
    val isAuthenticated: Boolean = false,
    val verificationMessage: String? = null,
    val offerResend: Boolean = false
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
        if (user != null && !user.isEmailVerified) authRepository.logout()
        _uiState.update { it.copy(isAuthenticated = user?.isEmailVerified == true) }
    }

    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        if (_uiState.value.isLoading || !validateEmail(email)) return
        if (pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, verificationMessage = null, offerResend = false) }
            val result = authRepository.login(email.trim(), pass)
            _uiState.update { it.copy(isLoading = false) }

            result.fold(
                onSuccess = {
                    _uiState.update { AuthUiState(isAuthenticated = true) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            errorMessage = error.localizedMessage ?: "Authentication failed",
                            offerResend = error is EmailVerificationRequired
                        )
                    }
                }
            )
        }
    }

    fun register(name: String, email: String, pass: String, confirmPass: String, onSuccess: () -> Unit) {
        if (_uiState.value.isLoading || !validateEmail(email)) return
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
            _uiState.update { it.copy(isLoading = true, errorMessage = null, verificationMessage = null, offerResend = false) }
            val result = authRepository.register(email.trim(), pass, name.trim())
            _uiState.update { it.copy(isLoading = false) }

            result.fold(
                onSuccess = { sent ->
                    _uiState.value = AuthUiState(
                        verificationMessage = if (sent) {
                            "Account created. Open the link in your verification email, then sign in."
                        } else {
                            "Account created. Enter your email and password below to resend the verification link."
                        },
                        offerResend = !sent
                    )
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { state -> state.copy(errorMessage = error.localizedMessage ?: "Registration failed") }
                }
            )
        }
    }

    fun resendVerification(email: String, pass: String) {
        if (_uiState.value.isLoading || !validateEmail(email)) return
        if (pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your password to resend the verification email.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, verificationMessage = null) }
            authRepository.resendVerification(email.trim(), pass).fold(
                onSuccess = { sent ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            offerResend = sent,
                            verificationMessage = if (sent) {
                                "Verification email sent. Check your inbox and spam folder, then sign in."
                            } else {
                                "Your email is verified. Sign in to continue."
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Unable to send the verification email."
                        )
                    }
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

    fun clearVerification() {
        _uiState.update { it.copy(verificationMessage = null, offerResend = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, emailError = null) }
    }
}
