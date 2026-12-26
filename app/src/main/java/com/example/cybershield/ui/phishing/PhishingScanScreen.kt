package com.example.cybershield.ui.phishing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*
import com.example.cybershield.data.model.ThreatLevel

@Composable
fun PhishingScanScreen(
    prefilledUrl: String = "",
    viewModel: PhishingViewModel = viewModel(),
    onBackClick: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(prefilledUrl) {
        if (prefilledUrl.isNotBlank() && uiState.urlInput.isBlank()) {
            viewModel.updateUrlInput(prefilledUrl)
            viewModel.scanUrl()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        CyberTopBar(
            title = if (uiState.scanResult == null) "Phishing & URL Scanner" else "Scan result",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Scan Results Section
        uiState.scanResult?.let { result ->
            val (statusColor, titleText) = when (result.threatLevel) {
                ThreatLevel.SAFE -> SuccessGreen to "URL appears low risk"
                ThreatLevel.SUSPICIOUS -> WarningOrange to "Suspicious URL"
                ThreatLevel.DANGEROUS -> DangerRed to "High-risk phishing threat"
            }

            ToolCard {
                ToolResultHeader(
                    title = titleText,
                    riskScore = result.riskScore,
                    icon = if (result.threatLevel == ThreatLevel.SAFE) Icons.Default.Security else Icons.Default.Warning,
                    accent = statusColor
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Scanned address", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = result.url,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            ToolNextStep("Verify the address before entering personal information. A low risk result cannot guarantee a safe website.")

            Spacer(modifier = Modifier.height(10.dp))
            ToolCard {
                Text("Why this result", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))

                result.reasons.forEach { reason ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(text = "• ", color = statusColor, fontWeight = FontWeight.Bold)
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

            }

            Spacer(modifier = Modifier.height(12.dp))
            CyberOutlinedButton(
                text = "Scan another URL",
                icon = Icons.Default.Refresh,
                onClick = { viewModel.resetScan() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Scanner Input Card
        ToolCard {
            Text(
                text = "Check a website",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Enter the address you want to review.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            CyberTextField(
                value = uiState.urlInput,
                onValueChange = { viewModel.updateUrlInput(it) },
                label = "Website URL",
                leadingIcon = Icons.Default.Language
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = PrimaryBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Checking the link…",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                CyberButton(
                    text = "Scan URL",
                    icon = Icons.Default.Language,
                    onClick = { viewModel.scanUrl() }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
