package com.example.cybershield.ui.quiz_history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.R
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*
import com.example.cybershield.core.util.ConnectivityObserver
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ScanHistoryScreen(
    onBackClick: () -> Unit = {},
    viewModel: HistoryViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Scans, 1: Quiz Results

    val context = LocalContext.current
    val connectivityObserver = remember { ConnectivityObserver(context) }
    val isOffline by connectivityObserver.isOffline.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        CyberTopBar(
            title = "Activity & Scan History",
            onBackClick = onBackClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isOffline) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = WarningOrange.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.CloudOff, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.offline_banner),
                        color = WarningOrange,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Tabs for Scans vs Quiz Results
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = PrimaryBlue
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Scans (${uiState.scans.size})", color = if (selectedTab == 0) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant) },
                icon = { Icon(imageVector = Icons.Default.History, contentDescription = null, tint = if (selectedTab == 0) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Quiz results (${uiState.quizResults.size})", color = if (selectedTab == 1) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant) },
                icon = { Icon(imageVector = Icons.Default.Quiz, contentDescription = null, tint = if (selectedTab == 1) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val syncMessage = if (selectedTab == 0) uiState.scansMessage else uiState.quizzesMessage
        (uiState.errorMessage ?: syncMessage)?.let { message ->
            CyberCard(borderColor = WarningOrange) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = viewModel::loadHistory, enabled = !uiState.isLoading) { Text("Retry sync") }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        } else {
            if (selectedTab == 0) {
                // Scan and password rating history
                if (uiState.scans.isEmpty()) {
                    EmptyHistoryState("Link scans and saved password ratings will appear here.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.scans, key = { it.scanId }) { scan ->
                            val isPasswordRating = scan.type == "PASSWORD"
                            val badge = when (scan.result.lowercase()) {
                                "phishing", "dangerous" -> CyberStatus.DANGER
                                "suspicious", "very weak", "weak", "medium" -> CyberStatus.WARNING
                                else -> CyberStatus.SAFE
                            }
                            val dateStr = formatTimestamp(scan.scannedAt)

                            CyberCard(borderColor = if (badge == CyberStatus.DANGER) DangerRed else OutlineColor) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isPasswordRating) "Password strength" else scan.target,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isPasswordRating) "Rated on: $dateStr" else "Scanned on: $dateStr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CyberBadge(
                                            status = badge,
                                            label = scan.result
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(onClick = { viewModel.deleteScan(scan.scanId) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Scan",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Quiz Results List
                if (uiState.quizResults.isEmpty()) {
                    EmptyHistoryState("Complete a quiz to see your result here.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.quizResults, key = { it.resultId }) { quiz ->
                            val dateStr = formatTimestamp(quiz.completedAt)

                            CyberCard(borderColor = if (quiz.scorePercent >= 70) SuccessGreen else WarningOrange) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Cybersecurity Challenge",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Completed on: $dateStr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp
                                        )
                                    }
                                    CyberBadge(
                                        status = if (quiz.scorePercent >= 70) CyberStatus.SAFE else CyberStatus.WARNING,
                                        label = "${quiz.scorePercent}% Score"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyHistoryState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
