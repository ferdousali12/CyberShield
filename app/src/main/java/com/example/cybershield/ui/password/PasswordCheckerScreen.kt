package com.example.cybershield.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.core.components.CyberButton
import com.example.cybershield.core.components.CyberTopBar
import com.example.cybershield.core.theme.AppBackground

@Composable
fun PasswordCheckerScreen(
    viewModel: PasswordViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        CyberTopBar(title = "Password Strength Checker")

        Spacer(modifier = Modifier.height(16.dp))

        PasswordCheckerComponent(
            passwordInput = uiState.passwordInput,
            isPasswordVisible = uiState.isPasswordVisible,
            analysisResult = uiState.analysisResult,
            isCheckingLeak = uiState.isCheckingLeak,
            leakCheckResult = uiState.leakCheckResult,
            onPasswordChange = { viewModel.updatePassword(it) },
            onToggleVisibility = { viewModel.toggleVisibility() },
            onClear = { viewModel.clearPassword() },
            onCheckLeak = { viewModel.checkPasswordLeak() }
        )

        Spacer(modifier = Modifier.height(12.dp))
        CyberButton(
            text = if (uiState.isSavingStrength) "Saving rating…" else "Save rating to history",
            onClick = viewModel::savePasswordStrength,
            enabled = uiState.passwordInput.isNotBlank() && !uiState.isSavingStrength && !uiState.isStrengthSaved
        )
        uiState.strengthSaveMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(message)
        }
    }
}
