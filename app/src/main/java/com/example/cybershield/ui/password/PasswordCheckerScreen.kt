package com.example.cybershield.ui.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.core.components.CyberButton
import com.example.cybershield.core.components.CyberTopBar
import com.example.cybershield.core.components.ToolResultNote
import com.example.cybershield.core.theme.AppBackground

@Composable
fun PasswordToolsScreen(
    onBackClick: () -> Unit,
    startWithGenerator: Boolean = false
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(if (startWithGenerator) 1 else 0) }
    Column(
        modifier = Modifier.fillMaxSize().background(AppBackground).padding(16.dp)
    ) {
        CyberTopBar(title = "Password tools", onBackClick = onBackClick)
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            TabRow(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Strength checker") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Generator") }
                )
            }
        }
        Box(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
            if (selectedTab == 0) PasswordCheckerContent() else PasswordGeneratorContent()
        }
    }
}

@Composable
private fun PasswordCheckerContent(
    viewModel: PasswordViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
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
            ToolResultNote(message)
        }
    }
}
