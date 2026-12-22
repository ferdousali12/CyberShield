package com.example.cybershield.ui.password

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cybershield.core.components.ToolCard
import com.example.cybershield.core.components.ToolResultNote
import com.example.cybershield.core.components.CyberTopBar
import com.example.cybershield.core.components.PrimaryButton

internal enum class DemoBreachResult { INVALID, SIMULATED_MATCH, NO_SAMPLE_MATCH }

private const val sampleBreachAddress = "alex@example.com"
private const val sampleNoMatchAddress = "sam@example.com"

internal fun checkDemoBreach(input: String): DemoBreachResult {
    val email = input.trim()
    if (!Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""").matches(email)) return DemoBreachResult.INVALID
    return if (email.equals(sampleBreachAddress, ignoreCase = true)) {
        DemoBreachResult.SIMULATED_MATCH
    } else {
        DemoBreachResult.NO_SAMPLE_MATCH
    }
}

@Composable
fun EmailBreachScreen(onBackClick: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<DemoBreachResult?>(null) }
    val focus = LocalFocusManager.current

    fun checkAddress(address: String) {
        focus.clearFocus()
        email = address
        result = checkDemoBreach(address)
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CyberTopBar(title = "Email breach demo", onBackClick = onBackClick)
        ToolCard {
            Text("Practice with fictional records", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Both examples run on your device. They show what a breach report can look like.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { checkAddress(sampleBreachAddress) }, modifier = Modifier.weight(1f)) {
                    Text("Try a match")
                }
                OutlinedButton(onClick = { checkAddress(sampleNoMatchAddress) }, modifier = Modifier.weight(1f)) {
                    Text("Try no match")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; result = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Demo email address") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                isError = result == DemoBreachResult.INVALID,
                supportingText = { if (result == DemoBreachResult.INVALID) Text("Enter an address like alex@example.com.") }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PrimaryButton(
                text = "Check sample data",
                enabled = email.isNotBlank(),
                onClick = { checkAddress(email) }
            )
        }
        when (result) {
            DemoBreachResult.SIMULATED_MATCH -> ToolCard {
                Text("Sample breach match", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("This address appears in a fictional forum breach.")
                Spacer(modifier = Modifier.height(12.dp))
                ToolResultNote("In a real breach, change the exposed password and any passwords you reused. Turn on two-step verification.")
            }
            DemoBreachResult.NO_SAMPLE_MATCH -> ToolCard {
                Text("No match in the sample data", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("This address is absent from the sample records. The demo does not check real accounts.")
            }
            DemoBreachResult.INVALID, null -> Unit
        }
    }
}
