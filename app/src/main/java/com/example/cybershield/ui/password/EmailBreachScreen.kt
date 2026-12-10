package com.example.cybershield.ui.password

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cybershield.core.components.CyberCard
import com.example.cybershield.core.components.CyberTopBar

@Composable
fun EmailBreachScreen(onBackClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CyberTopBar(title = "Email breach example", onBackClick = onBackClick)

        CyberCard {
            Text("Example report", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "This example uses a fictional account. Live email breach lookup is unavailable in CyberShield.",
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "In this example, a breach exposed the email address and password for learner@example.com.",
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        CyberCard {
            Text("What to do after a breach", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Change the exposed password and replace it anywhere you reused it. Turn on multi-factor authentication where available.",
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
