package com.example.cybershield.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.BuildConfig
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    themeViewModel: ThemeViewModel,
    onLogout: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(viewModel) { viewModel.loadUserProfileData() }
    val appearance by themeViewModel.appearance.collectAsState()
    var showAppearance by rememberSaveable { mutableStateOf(false) }
    val dailyTipsEnabled by themeViewModel.dailyTipsEnabled.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            themeViewModel.setDailyTipsEnabled(true, context)
        } else {
            themeViewModel.setDailyTipsEnabled(false, context)
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission is required to receive daily security tips.")
            }
        }
    }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "My profile",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        fontSize = 22.sp
                    )
                }
            }

            // User Info Card
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(PrimaryAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnAccent,
                            fontSize = 28.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (uiState.email.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.email,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = OutlineColor)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatItem(value = uiState.totalScans.toString(), label = "Checks", modifier = Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(30.dp), color = OutlineColor)
                    StatItem(value = uiState.threatsDetected.toString(), label = "Flagged threats", modifier = Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(30.dp), color = OutlineColor)
                    StatItem(
                        value = uiState.quizAverageScore?.let { "$it%" } ?: "—",
                        label = "Quiz average",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Checks include saved link scans and password ratings. Flagged threats are scans marked dangerous.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                val attemptText = if (uiState.quizAttempts == 1) "1 completed quiz" else "${uiState.quizAttempts} completed quizzes"
                Text(attemptText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                uiState.historyMessage?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    TextButton(onClick = viewModel::loadUserProfileData, enabled = !uiState.isLoading) { Text("Retry sync") }
                }
            }

            // Section: Preferences
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Preferences",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )

                ProfileRowItem(
                    title = "Appearance",
                    trailingText = if (appearance == AppAppearance.SYSTEM) "System" else appearance?.label,
                    icon = Icons.Default.Palette,
                    onClick = { showAppearance = true }
                )
                ProfileSwitchRow(title = "Daily reminders", checked = dailyTipsEnabled, icon = Icons.Default.Notifications) { checked ->
                    if (checked) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                                themeViewModel.setDailyTipsEnabled(true, context)
                            } else {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            themeViewModel.setDailyTipsEnabled(true, context)
                        }
                    } else {
                        themeViewModel.setDailyTipsEnabled(false, context)
                    }
                }
                ProfileRowItem(title = "Scan history", trailingText = null, icon = Icons.Default.History, onClick = onOpenHistory)
            }

            // Sign out button
            OutlinedButton(
                onClick = { viewModel.setLogoutDialogVisible(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(imageVector = Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(20.dp), tint = TextSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Sign out", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            // Footer version
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CyberShield ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showAppearance) {
            AlertDialog(
                onDismissRequest = { showAppearance = false },
                title = { Text("Appearance") },
                text = {
                    Column {
                        AppAppearance.entries.forEach { option ->
                            val selected = appearance == option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            themeViewModel.setAppearance(option)
                                            showAppearance = false
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Text(option.label, color = TextPrimary)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAppearance = false }) { Text("Cancel") }
                }
            )
        }

        // Logout Confirmation Dialog
        if (uiState.showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.setLogoutDialogVisible(false) },
                containerColor = CardSurface,
                title = { Text("Sign out", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = { Text("Are you sure you want to sign out of CyberShield?", color = TextSecondary) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.setLogoutDialogVisible(false)
                            authViewModel.logout(onLogout)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = OnAccent)
                    ) {
                        Text("Sign out", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.setLogoutDialogVisible(false) }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun StatItem(value: String, label: String, modifier: Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ProfileRowItem(title: String, trailingText: String?, icon: ImageVector, onClick: (() -> Unit)? = null) {
    CyberCard(modifier = onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, fontWeight = FontWeight.Medium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingText != null) {
                    Text(text = trailingText, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (onClick != null) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ProfileSwitchRow(title: String, checked: Boolean, icon: ImageVector, onCheckedChange: (Boolean) -> Unit) {
    CyberCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, fontWeight = FontWeight.Medium)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnAccent,
                    checkedTrackColor = PrimaryAccent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = CardSurfaceVariant
                )
            )
        }
    }
}
