package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay

private val SplashPureWhite = Color(0xFFFFFFFF)
private val SplashDeepTealText = Color(0xFF0A3832)
private val SplashMutedSlateText = Color(0xFF6C7675)

private const val STATIC_SPLASH_HOLD_MS = 550L

/**
 * Pixel-locked static splash screen for E - TXT on a clean pure white (#FFFFFF) canvas.
 * Reuses the exact same 288dp [R.drawable.ic_splash_etxt_static_logo] centered at the true
 * full-bleed window center so the handoff from Android's system SplashScreen has zero
 * blank screen, zero circular clip, zero position jump, and zero morphing/double blink.
 */
@Composable
fun AppSplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnSplashFinished by rememberUpdatedState(onSplashFinished)

    LaunchedEffect(Unit) {
        delay(STATIC_SPLASH_HOLD_MS)
        currentOnSplashFinished()
    }

    val logoDescription = stringResource(R.string.cd_splash_logo)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SplashPureWhite)
            .testTag("app_splash_screen")
    ) {
        val iconCanvasSize = min(min(maxWidth, maxHeight), 288.dp)
        val titleOffsetY = iconCanvasSize * (92f / 288f)

        // Centered identically to Android 12+'s 288dp system splash icon (no inset shift)
        Image(
            painter = painterResource(id = R.drawable.ic_splash_etxt_static_logo),
            contentDescription = logoDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .size(iconCanvasSize)
                .testTag("splash_logo_image")
        )

        Text(
            text = stringResource(R.string.app_header_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                letterSpacing = 2.6.sp
            ),
            color = SplashDeepTealText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = titleOffsetY)
                .testTag("splash_app_title")
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .testTag("splash_deploy_footer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = stringResource(R.string.splash_deployed_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                ),
                color = SplashMutedSlateText,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.splash_deployed_author),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp
                ),
                color = SplashDeepTealText,
                textAlign = TextAlign.Center
            )
        }
    }
}
