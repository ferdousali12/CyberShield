package com.example.cybershield.ui.dashboard

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun HomeScreen(
    onNavigateToUrlScanner: (String) -> Unit,
    onNavigateToMessageScam: (String) -> Unit,
    onNavigateToQrScanner: () -> Unit,
    onNavigateToPasswordChecker: () -> Unit,
    onNavigateToPasswordGenerator: () -> Unit,
    onNavigateToEmailBreach: () -> Unit,
    onNavigateToDailyChallenge: () -> Unit,
    onNavigateToPhishingSim: () -> Unit,
    onNavigateToQuiz: () -> Unit,
    onNavigateToSecurityScore: () -> Unit,
    onNavigateToHistory: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val connectivityObserver = remember { ConnectivityObserver(context) }
    val isOffline by connectivityObserver.isOffline.collectAsState()

    // Staggered entrance animation trigger
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(key1 = true) {
        isVisible = true
    }

    // Snackbar handling
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.setSnackbarMessage(null)
        }
    }

    // Security score circular progress animation
    val animatedScoreProgress by animateFloatAsState(
        targetValue = uiState.securityScore / 100f,
        animationSpec = tween(durationMillis = 1200),
        label = "HeroScoreRing"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (isOffline) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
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
                }
            }

            // Header Section (Index 0)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { -30 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Welcome back,",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = uiState.userName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val (badgeLabel, badgeStatus) = when {
                            uiState.securityScore >= 71 -> "PROTECTED" to CyberStatus.SAFE
                            uiState.securityScore >= 41 -> "ATTENTION" to CyberStatus.WARNING
                            else -> "AT RISK" to CyberStatus.DANGER
                        }
                        CyberBadge(status = badgeStatus, label = badgeLabel)
                    }
                }
            }

            // Hero Card Section (Index 1)
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400, delayMillis = 60)) + slideInVertically(tween(400, delayMillis = 60)) { 40 }
                ) {
                    if (uiState.isLoading) {
                        HeroSkeletonCard()
                    } else {
                        val attentionCount = uiState.attentionItems.size
                        val statusLineText = if (attentionCount == 0) "All systems secured" else "$attentionCount things need attention"

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                )
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                                .padding(20.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "SECURITY SCORE",
                                            fontSize = 11.sp,
                                            color = AccentCyan,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                text = "${uiState.securityScore}",
                                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 44.sp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = " / 100",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = statusLineText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (attentionCount > 0) WarningOrange else SuccessGreen,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }

                                    // Animated Circular Score Ring in Cyan (#22D3EE)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clickable { onNavigateToSecurityScore() }
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { animatedScoreProgress },
                                            modifier = Modifier.size(68.dp),
                                            color = AccentCyan,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            strokeWidth = 6.dp
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = AccentCyan,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Smart Paste Bar
                                OutlinedTextField(
                                    value = uiState.smartPasteText,
                                    onValueChange = { viewModel.updateSmartPaste(it) },
                                    placeholder = { Text("Paste a link, message or number to check", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = clipboard.primaryClip
                                                if (clip != null && clip.itemCount > 0) {
                                                    val pastedText = clip.getItemAt(0).text?.toString() ?: ""
                                                    viewModel.updateSmartPaste(pastedText)
                                                    viewModel.setSnackbarMessage("Pasted from clipboard")
                                                }
                                            }
                                        ) {
                                            Icon(imageVector = Icons.Default.ContentPaste, contentDescription = "Paste", tint = AccentCyan)
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = PrimaryBlue,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Check Now Button with Smart Routing
                                CyberButton(
                                    text = "Check now",
                                    icon = Icons.Default.Search,
                                    containerColor = PrimaryBlue,
                                    onClick = {
                                        val text = uiState.smartPasteText.trim()
                                        if (text.isBlank()) {
                                            viewModel.setSnackbarMessage("Paste something to check")
                                        } else {
                                            val isUrl = text.startsWith("http://", ignoreCase = true) ||
                                                    text.startsWith("https://", ignoreCase = true) ||
                                                    text.startsWith("www.", ignoreCase = true) ||
                                                    (text.contains(".") && !text.contains(" ") && text.length < 100)

                                            if (isUrl) {
                                                onNavigateToUrlScanner(text)
                                            } else {
                                                onNavigateToMessageScam(text)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Tools Row Section (Index 2): 4 compact tiles with specific icon colors
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400, delayMillis = 120)) + slideInVertically(tween(400, delayMillis = 120)) { 40 }
                ) {
                    Column {
                        Text(
                            text = "Protection Suite",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ToolTile(title = "Scan URL", icon = Icons.Default.Language, iconColor = PrimaryBlue, onClick = { onNavigateToUrlScanner("") })
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                ToolTile(title = "Message", icon = Icons.AutoMirrored.Filled.Chat, iconColor = WarningOrange, onClick = { onNavigateToMessageScam("") })
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                ToolTile(title = "QR Code", icon = Icons.Default.QrCodeScanner, iconColor = AccentCyan, onClick = onNavigateToQrScanner)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                ToolTile(title = "Password", icon = Icons.Default.Lock, iconColor = SuccessGreen, onClick = onNavigateToPasswordChecker)
                            }
                        }
                    }
                }
            }

            // Needs Attention Section (Index 3)
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400, delayMillis = 180)) + slideInVertically(tween(400, delayMillis = 180)) { 40 }
                ) {
                    Column {
                        Text(
                            text = "Needs attention",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (uiState.isLoading) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SkeletonCardBlock()
                            }
                        } else if (uiState.attentionItems.isEmpty()) {
                            // All caught up green card
                            CyberCard(borderColor = SuccessGreen) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "You are all caught up", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "All security checks and weekly modules are up to date.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.attentionItems.forEach { item ->
                                    CyberCard(
                                        modifier = Modifier.clickable {
                                            when (item.route) {
                                                "phishing" -> onNavigateToUrlScanner("")
                                                "email_breach" -> onNavigateToPasswordGenerator()
                                                "quiz" -> onNavigateToQuiz()
                                                else -> onNavigateToUrlScanner("")
                                            }
                                        },
                                        borderColor = WarningOrange.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(24.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(text = item.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                            }
                                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity Section (Index 4)
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400, delayMillis = 240)) + slideInVertically(tween(400, delayMillis = 240)) { 40 }
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent activity",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = onNavigateToHistory) {
                                Text(text = "View all", color = PrimaryBlue)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (uiState.isLoading) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SkeletonCardBlock()
                            }
                        } else if (uiState.recentScans.isEmpty()) {
                            CyberCard(borderColor = MaterialTheme.colorScheme.outline) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "No scans yet. Check your first link above.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.recentScans.forEach { scan ->
                                    val isSafe = scan.result.equals("Safe", ignoreCase = true)
                                    val isSuspicious = scan.result.equals("Suspicious", ignoreCase = true)
                                    val statusColor = when {
                                        isSafe -> SuccessGreen
                                        isSuspicious -> WarningOrange
                                        else -> DangerRed
                                    }
                                    val badgeStatus = when {
                                        isSafe -> CyberStatus.SAFE
                                        isSuspicious -> CyberStatus.WARNING
                                        else -> CyberStatus.DANGER
                                    }

                                    CyberCard(borderColor = statusColor.copy(alpha = 0.4f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    imageVector = if (isSafe) Icons.Default.Security else Icons.Default.Warning,
                                                    contentDescription = null,
                                                    tint = statusColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = scan.target,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "${formatTimeAgo(scan.scannedAt)} • ${scan.type}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                            CyberBadge(status = badgeStatus, label = scan.result)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Banner Section (Index 5): Merged Daily Tip & Challenge Card
            item {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(tween(400, delayMillis = 300)) + slideInVertically(tween(400, delayMillis = 300)) { 40 }
                ) {
                    CyberCard(borderColor = AccentCyan.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(imageVector = Icons.Default.Lightbulb, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DAILY SECURITY TIP",
                                    fontSize = 11.sp,
                                    color = AccentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = uiState.dailyTip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(
                                    onClick = onNavigateToDailyChallenge,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = "Take today's challenge +50 XP →",
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun ToolTile(title: String, icon: ImageVector, iconColor: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.94f else 1f, animationSpec = spring(dampingRatio = 0.4f), label = "TileScale")

    Card(
        modifier = Modifier
            .scale(scale)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null) { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HeroSkeletonCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun SkeletonCardBlock() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

fun formatTimeAgo(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val hours = diff / (1000 * 60 * 60)
    val days = hours / 24
    return when {
        days > 0 -> "${days}d ago"
        hours > 0 -> "${hours}h ago"
        else -> "Just now"
    }
}
