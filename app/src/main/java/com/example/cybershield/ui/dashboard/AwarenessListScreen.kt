package com.example.cybershield.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.core.components.*
import com.example.cybershield.core.theme.*
import com.example.cybershield.data.model.AwarenessArticle

private enum class LessonFilter(val label: String, val category: String?) {
    FOR_YOU("For you", null),
    PRIVACY("Privacy", "Data Protection"),
    PASSWORDS("Passwords", "Identity")
}

@Composable
fun AwarenessListScreen(
    onArticleClick: (String) -> Unit,
    onQuizClick: () -> Unit,
    lastOpenedLessonId: String?,
    viewModel: AwarenessViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedFilter by rememberSaveable { mutableStateOf(LessonFilter.FOR_YOU) }
    val lastOpenedLesson = uiState.articles.find { it.id == lastOpenedLessonId }
    val featuredLesson = lastOpenedLesson
        ?: uiState.articles.find { it.category == "Threats" }
        ?: uiState.articles.firstOrNull()
    val visibleLessons = selectedFilter.category?.let { category ->
        uiState.articles.filter { it.category == category }
    } ?: uiState.articles

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "heading") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Learn",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        if (featuredLesson != null && selectedFilter == LessonFilter.FOR_YOU) {
            item(key = "featured") {
                val scheme = MaterialTheme.colorScheme
                Card(
                    onClick = { onArticleClick(featuredLesson.id) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lastOpenedLesson == null) "Featured lesson" else "Continue learning",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = featuredLesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(featuredLesson.readTime, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null
                        )
                    }
                }
            }
        }

        item(key = "practice") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Practice what you learned", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedButton(
                    onClick = onQuizClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Take the quiz")
                }
            }
        }

        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LessonFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        item(key = "lesson-list-heading") {
            Text(
                text = "Browse lessons",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        items(visibleLessons, key = { it.id }) { article ->
            AwarenessCard(
                article = article,
                onClick = { onArticleClick(article.id) }
            )
        }
    }
}

@Composable
fun AwarenessCard(
    article: AwarenessArticle,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (article.iconName) {
        "Security" -> Icons.Default.Security
        "Email" -> Icons.Default.Email
        "Lock" -> Icons.Default.Lock
        "VpnKey" -> Icons.Default.VpnKey
        "VisibilityOff" -> Icons.Default.VisibilityOff
        "Language" -> Icons.Default.Language
        "People" -> Icons.Default.People
        "Wifi" -> Icons.Default.Wifi
        else -> Icons.AutoMirrored.Filled.MenuBook
    }

    CyberCard(
        modifier = Modifier.clickable { onClick() },
        borderColor = OutlineColor
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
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
                Column {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = article.readTime,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}
