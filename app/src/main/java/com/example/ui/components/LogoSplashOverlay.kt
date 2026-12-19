package com.example.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.screens.AppSplashScreen

/** Teks identitas pembuat aplikasi. */
@Composable
internal fun SplashCredit(color: Color, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.splash_deployed_author),
        color = color,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

/**
 * Layar pembuka statis tanpa animasi yang mendelegasikan langsung ke [AppSplashScreen].
 */
@Composable
fun LogoSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppSplashScreen(
        onSplashFinished = onFinished,
        modifier = modifier
    )
}
