package com.example.cybershield.core.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.example.cybershield.R

@Composable
fun CyberShieldLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.cybershield_handwritten_icon),
        contentDescription = null,
        modifier = modifier
    )
}
