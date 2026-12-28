package com.example.cybershield.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cybershield.core.components.CyberButton
import com.example.cybershield.core.components.ToolCard
import com.example.cybershield.core.components.CyberTextField
import com.example.cybershield.core.components.CyberShieldBrandMark
import com.example.cybershield.core.components.ToolResultNote
import com.example.cybershield.core.theme.*

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    authViewModel: AuthViewModel
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val uiState by authViewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CyberShieldBrandMark(modifier = Modifier.size(56.dp))

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "CyberShield",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )

            Text(
                text = "Check links and protect your accounts",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            ToolCard {
                Text(
                    text = "Sign in",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                uiState.verificationMessage?.let { message ->
                    Spacer(modifier = Modifier.height(12.dp))
                    ToolResultNote(message)
                }

                Spacer(modifier = Modifier.height(16.dp))

                CyberTextField(
                    value = email,
                    onValueChange = { email = it; authViewModel.clearError() },
                    label = "Email address",
                    leadingIcon = Icons.Default.Email,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    errorText = uiState.emailError
                )

                Spacer(modifier = Modifier.height(12.dp))

                CyberTextField(
                    value = password,
                    onValueChange = { password = it; authViewModel.clearError() },
                    label = "Password",
                    leadingIcon = Icons.Default.Lock,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(text = if (passwordVisible) "Hide" else "Show", color = PrimaryAccent, fontSize = 12.sp)
                        }
                    }
                )

                if (uiState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.errorMessage ?: "",
                        color = DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryAccent)
                    }
                } else {
                    CyberButton(
                        text = "Login",
                        enabled = !uiState.isLoading,
                        containerColor = PrimaryAccent,
                        onClick = {
                            authViewModel.login(email, password, onLoginSuccess)
                        }
                    )
                    if (uiState.offerResend) {
                        TextButton(onClick = { authViewModel.resendVerification(email, password) }) {
                            Text("Resend verification email")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onNavigateToRegister, enabled = !uiState.isLoading) {
                Text(
                    text = "Create an account",
                    color = PrimaryAccent,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
