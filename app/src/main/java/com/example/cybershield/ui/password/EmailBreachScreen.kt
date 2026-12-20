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
import com.example.cybershield.core.components.CyberCard
import com.example.cybershield.core.components.CyberTopBar
import com.example.cybershield.core.components.PrimaryButton

internal enum class DemoBreachResult { INVALID, SIMULATED_MATCH, NO_SAMPLE_MATCH }

private const val sampleBreachAddress = "alex@example.com"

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

    Column(
        modifier = Modifier.fillMaxSize().imePadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CyberTopBar(title = "Email breach demo", onBackClick = onBackClick)
        CyberCard {
            Text("Check a fictional email address", style = MaterialTheme.typography.titleMedium)
            Text("This demo uses sample records on your device. Try alex@example.com for a match or sam@example.com for no match.")
            Spacer(modifier = Modifier.height(12.dp))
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
            TextButton(onClick = { email = sampleBreachAddress; result = null }) { Text("Use sample email") }
            PrimaryButton(text = "Check sample data", enabled = email.isNotBlank(), onClick = {
                focus.clearFocus()
                result = checkDemoBreach(email)
            })
        }
        when (result) {
            DemoBreachResult.SIMULATED_MATCH -> CyberCard {
                Text("Sample breach match", style = MaterialTheme.typography.titleMedium)
                Text("The fictional report lists this address in a sample forum breach. In a real incident, change reused passwords and enable two-step verification.")
            }
            DemoBreachResult.NO_SAMPLE_MATCH -> CyberCard {
                Text("No match in the sample data", style = MaterialTheme.typography.titleMedium)
                Text("This result only covers the fictional records in this demo.")
            }
            DemoBreachResult.INVALID, null -> Unit
        }
    }
}
