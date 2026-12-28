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
            Text("Profile", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = uiState.displayName.trim().split(Regex("\\s+"))
                                    .take(2).joinToString("") { it.take(1).uppercase() },
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Account", style = MaterialTheme.typography.labelLarge)
                        Text(uiState.displayName, style = MaterialTheme.typography.titleLarge)
                        if (uiState.email.isNotBlank()) {
                            Text(uiState.email, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProfileMetric("Checks", uiState.totalScans.toString(), Modifier.weight(1f))
                    ProfileMetric("Flagged threats", uiState.threatsDetected.toString(), Modifier.weight(1f))
                    ProfileMetric("Quiz average", uiState.quizAverageScore?.let { "$it%" } ?: "—", Modifier.weight(1f))
                }
                ProfileRowItem(title = "Scan history", trailingText = null, icon = Icons.Default.History, onClick = onOpenHistory)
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
            }

            ToolCard {
                Text("About CyberShield", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Sign out button
            OutlinedButton(
                onClick = { viewModel.setLogoutDialogVisible(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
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
private fun ProfileMetric(label: String, value: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileRowItem(title: String, trailingText: String?, icon: ImageVector, onClick: (() -> Unit)? = null) {
    ToolCard(modifier = onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = ContentIconColor, modifier = Modifier.size(20.dp))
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
    ToolCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = ContentIconColor, modifier = Modifier.size(20.dp))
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
