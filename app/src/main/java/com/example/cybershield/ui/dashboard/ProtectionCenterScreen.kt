package com.example.cybershield.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*

@Composable
fun ProtectionCenterScreen(
    onNavigateToUrlScanner: () -> Unit,
    onNavigateToMessageScam: () -> Unit,
    onNavigateToQrScanner: () -> Unit,
    onNavigateToPasswordChecker: () -> Unit,
    onNavigateToPasswordGenerator: () -> Unit,
    onNavigateToEmailBreach: () -> Unit,
    onNavigateToSecurityScore: () -> Unit,
    onNavigateToIncidentGuide: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header: Protect
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Protect",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    fontSize = 22.sp
                )
                Text(
                    text = "Check links, messages, and passwords.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Section: Check & detect
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Check what you received",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            ProtectToolCard(
                title = "Check a link",
                subtitle = "Inspect a suspicious URL for phishing and malware",
                icon = Icons.Default.Language,
                onClick = onNavigateToUrlScanner
            )

            ProtectToolCard(
                title = "Check a message",
                subtitle = "Spot common scam signals in SMS or WhatsApp",
                icon = Icons.AutoMirrored.Filled.Chat,
                onClick = onNavigateToMessageScam
            )

            ProtectToolCard(
                title = "Scan a QR code",
                subtitle = "Preview the link before you open it",
                icon = Icons.Default.QrCodeScanner,
                onClick = onNavigateToQrScanner
            )
        }

        // Section: Passwords
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Protect your accounts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            ProtectToolCard(
                title = "Check password strength",
                subtitle = "Check a password privately using local entropy analysis",
                icon = Icons.Default.Lock,
                onClick = onNavigateToPasswordChecker
            )

            ProtectToolCard(
                title = "Password generator",
                subtitle = "Create a stronger cryptographic password",
                icon = Icons.Default.VpnKey,
                onClick = onNavigateToPasswordGenerator
            )

            ProtectToolCard(
                title = "Email breach demo",
                subtitle = "Try a fictional address and see a sample report",
                icon = Icons.Default.MarkEmailRead,
                onClick = onNavigateToEmailBreach
            )
        }

        // Bottom Attention Card: Something went wrong? (#E8B76A)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onNavigateToIncidentGuide() },
            colors = CardDefaults.cardColors(containerColor = WarningOrangeBg),
            border = BorderStroke(1.dp, AttentionColor.copy(alpha = 0.4f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WarningOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SupportAgent,
                        contentDescription = null,
                        tint = AttentionColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Something went wrong?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AttentionColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Get step-by-step recovery help",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AttentionColor
                )
            }
        }

        // Bottom padding so list scrolls far enough above bottom navigation
    }
}

@Composable
fun ProtectToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    CyberCard(modifier = Modifier.clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}
