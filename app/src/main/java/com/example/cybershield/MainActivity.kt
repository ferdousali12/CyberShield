package com.example.cybershield

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cybershield.core.theme.CyberShieldTheme
import com.example.cybershield.navigation.CyberShieldNavGraph
import com.example.cybershield.ui.auth.ThemeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeViewModel: ThemeViewModel = viewModel()
            val lightMode by themeViewModel.lightMode.collectAsState()

            CyberShieldTheme(lightMode = lightMode) {
                CyberShieldNavGraph()
            }
        }
    }
}
