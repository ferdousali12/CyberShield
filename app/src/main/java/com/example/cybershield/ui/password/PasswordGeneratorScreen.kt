package com.example.cybershield.ui.password

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cybershield.core.components.ToolCard
import com.example.cybershield.core.theme.PrimaryBlue
import com.example.cybershield.core.theme.OnAccent
import com.example.cybershield.core.components.PrimaryButton
import com.example.cybershield.core.util.PasswordAnalyzer

@Composable
internal fun PasswordGeneratorContent() {
    var wordsInput by remember { mutableStateOf("") }
    var wordsError by remember { mutableStateOf(false) }
    var passwordLength by remember { mutableStateOf(16f) }
    var includeUppercase by remember { mutableStateOf(true) }
    var includeLowercase by remember { mutableStateOf(true) }
    var includeNumbers by remember { mutableStateOf(true) }
    var includeSymbols by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<String?>(null) }

    val passphraseMode = wordsInput.isNotBlank()
    val hasCharacterSet = includeUppercase || includeLowercase || includeNumbers || includeSymbols
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()

    LaunchedEffect(result, scroll.maxValue) {
        if (result != null && scroll.maxValue in 1 until Int.MAX_VALUE) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ToolCard {
            Text("Create a password or passphrase", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = wordsInput,
                onValueChange = {
                    wordsInput = it
                    wordsError = false
                    result = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Words for your passphrase") },
                placeholder = { Text("coffee river") },
                supportingText = {
                    Text(
                        if (wordsError) {
                            "Enter 2–6 words using letters, with up to 24 letters per word."
                        } else {
                            "Use 2–6 words. Leave blank for a random password."
                        }
                    )
                },
                isError = wordsError,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            if (!passphraseMode) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Length: ${passwordLength.toInt()} characters")
                Slider(
                    value = passwordLength,
                    onValueChange = {
                        passwordLength = it
                        result = null
                    },
                    valueRange = 8f..32f,
                    steps = 23
                )
                ToggleRow("Uppercase letters", includeUppercase) {
                    includeUppercase = it
                    result = null
                }
                ToggleRow("Lowercase letters", includeLowercase) {
                    includeLowercase = it
                    result = null
                }
                ToggleRow("Numbers", includeNumbers) {
                    includeNumbers = it
                    result = null
                }
                ToggleRow("Symbols", includeSymbols) {
                    includeSymbols = it
                    result = null
                }
                if (!hasCharacterSet) {
                    Text("Select at least one character type.", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            PrimaryButton(
                text = if (result == null) "Generate" else "Generate again",
                icon = Icons.Default.Refresh,
                enabled = passphraseMode || hasCharacterSet,
                onClick = {
                    val words = parsePassphraseWords(wordsInput)
                    if (passphraseMode && !areValidPassphraseWords(words)) {
                        wordsError = true
                    } else {
                        focus.clearFocus()
                        result = if (passphraseMode) {
                            generatePassphrase(words)
                        } else {
                            generateSecurePassword(
                                passwordLength.toInt(),
                                includeUppercase,
                                includeLowercase,
                                includeNumbers,
                                includeSymbols
                            )
                        }
                    }
                }
            )
        }

        result?.let { value ->
            val strength = remember(value) { PasswordAnalyzer.evaluate(value).strength.label }
            ToolCard {
                Text(
                    text = if (passphraseMode) "Generated passphrase" else "Generated password",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = value,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Strength estimate: $strength", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { copyPassword(context, value) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy")
                }
            }
        }
    }
}

private fun copyPassword(context: Context, value: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText("CyberShield password", value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = OnAccent, checkedTrackColor = PrimaryBlue)
        )
    }
}
