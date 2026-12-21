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
import com.example.cybershield.core.theme.WarningOrange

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
        CyberCard {
            Text("Practice responding to a breach", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Try a fictional address. This demo runs on your device using sample records.")
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { checkAddress(sampleBreachAddress) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Try a match")
                }
                OutlinedButton(
                    onClick = { checkAddress(sampleNoMatchAddress) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Try no match")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    result = null
                },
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
            DemoBreachResult.SIMULATED_MATCH -> CyberCard(borderColor = WarningOrange) {
                Text("Sample breach match", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("This address appears in a fictional forum breach.")
                Spacer(modifier = Modifier.height(12.dp))
                Text("What to do in a real breach", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Change the exposed password and any accounts where you reused it. Enable two-step verification.")
            }
            DemoBreachResult.NO_SAMPLE_MATCH -> CyberCard {
                Text("No match in the sample data", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("This address is absent from the fictional records. This sample result cannot tell you if a real account was exposed.")
            }
            DemoBreachResult.INVALID, null -> Unit
        }
    }
}
