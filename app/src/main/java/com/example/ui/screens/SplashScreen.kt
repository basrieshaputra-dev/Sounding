package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashPureWhite = Color(0xFFFFFFFF)
private val LogoOliveGreen = Color(0xFF5E7D3B)
private val LogoGoldenYellow = Color(0xFFE0B43B)
private val LogoCoreTeal = Color(0xFF0B4C5A)
private val LogoCoreGreen = Color(0xFF4A7B46)
private val SplashDeepTealText = Color(0xFF0A3832)
private val SplashMutedSlateText = Color(0xFF5A6B67)

private val MagneticLockEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

/**
 * Full-bleed pure white (#FFFFFF) opening splash screen for E - TXT.
 * Seamlessly takes over from the Android 12+ AVD splash icon and animates 4 separate "T"
 * elements (Olive Green #5E7D3B and Golden Yellow #E0B43B) gliding in from the 4 corners
 * to lock together into the woven E - TXT emblem with its teal-green center core,
 * followed by the E - TXT title and deploy footer.
 */
@Composable
fun AppSplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topLeftProgress = remember { Animatable(0f) }
    val topRightProgress = remember { Animatable(0f) }
    val bottomRightProgress = remember { Animatable(0f) }
    val bottomLeftProgress = remember { Animatable(0f) }

    val weaveBlend = remember { Animatable(0f) }
    val assemblyScale = remember { Animatable(1f) }
    val coreScale = remember { Animatable(0.2f) }
    val coreAlpha = remember { Animatable(0f) }

    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(14f) }
    val footerAlpha = remember { Animatable(0f) }
    val footerOffsetY = remember { Animatable(10f) }

    LaunchedEffect(Unit) {
        // Phase 1: 4 "T" pieces glide from the 4 corners (Olive diagonal then Golden diagonal)
        launch {
            topLeftProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = MagneticLockEasing)
            )
        }
        launch {
            bottomRightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = MagneticLockEasing)
            )
        }
        launch {
            delay(70L)
            launch {
                topRightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = MagneticLockEasing)
                )
            }
            launch {
                bottomLeftProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = MagneticLockEasing)
                )
            }
        }

        // Smoothly carve the woven over/under channels right as the 4 T pieces interlock
        launch {
            delay(230L)
            weaveBlend.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }

        // Phase 2: Subtle mechanical lock pulse + teal-green center core bloom
        launch {
            delay(500L)
            launch {
                assemblyScale.animateTo(
                    targetValue = 1.045f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                )
                assemblyScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.62f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                coreAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
            launch {
                coreScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }

        // Phase 3: Reveal E - TXT title and deploy footer
        launch {
            delay(680L)
            launch {
                titleAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }
            launch {
                titleOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }
            delay(110L)
            launch {
                footerAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }
            launch {
                footerOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }
        }

        delay(1780L)
        onSplashFinished()
    }

    val logoDescription = stringResource(R.string.cd_splash_logo)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SplashPureWhite)
            .testTag("app_splash_screen")
    ) {
        val canvasSize = min(min(maxWidth * 0.92f, maxHeight * 0.52f), 288.dp)

        // Centered 4-"T" corner-entry Canvas matched to the 288dp native Android 12+ splash geometry
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(canvasSize)
                .graphicsLayer {
                    scaleX = assemblyScale.value
                    scaleY = assemblyScale.value
                }
                .semantics { contentDescription = logoDescription }
                .testTag("splash_logo_image")
        ) {
            AnimatedEtxtLogoCanvas(
                topLeftProgress = topLeftProgress.value,
                topRightProgress = topRightProgress.value,
                bottomRightProgress = bottomRightProgress.value,
                bottomLeftProgress = bottomLeftProgress.value,
                weaveBlend = weaveBlend.value,
                coreScale = coreScale.value,
                coreAlpha = coreAlpha.value,
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = stringResource(R.string.app_header_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                letterSpacing = 2.4.sp
            ),
            color = SplashDeepTealText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 188.dp)
                .graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .graphicsLayer {
                    alpha = footerAlpha.value
                    translationY = footerOffsetY.value
                }
                .testTag("splash_deploy_footer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.splash_deployed_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                ),
                color = SplashMutedSlateText,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.splash_deployed_author),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = SplashDeepTealText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AnimatedEtxtLogoCanvas(
    topLeftProgress: Float,
    topRightProgress: Float,
    bottomRightProgress: Float,
    bottomLeftProgress: Float,
    weaveBlend: Float,
    coreScale: Float,
    coreAlpha: Float,
    modifier: Modifier = Modifier
) {
    val leftCorePath = remember { Path() }
    val rightCorePath = remember { Path() }

    Canvas(modifier = modifier) {
        val unit = minOf(size.width, size.height) / 288f
        val maxCornerTravel = 66f * unit
        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f

        // 1. Top-Left "T" (Olive Green #5E7D3B) sliding from Top-Left corner
        drawWovenT(
            color = LogoOliveGreen,
            rotationDegrees = 45f,
            centerX = centerX,
            centerY = centerY,
            offsetX = -maxCornerTravel * (1f - topLeftProgress),
            offsetY = -maxCornerTravel * (1f - topLeftProgress),
            unit = unit,
            weaveBlend = weaveBlend
        )

        // 2. Top-Right "T" (Golden Yellow #E0B43B) sliding from Top-Right corner
        drawWovenT(
            color = LogoGoldenYellow,
            rotationDegrees = 135f,
            centerX = centerX,
            centerY = centerY,
            offsetX = maxCornerTravel * (1f - topRightProgress),
            offsetY = -maxCornerTravel * (1f - topRightProgress),
            unit = unit,
            weaveBlend = weaveBlend
        )

        // 3. Bottom-Right "T" (Olive Green #5E7D3B) sliding from Bottom-Right corner
        drawWovenT(
            color = LogoOliveGreen,
            rotationDegrees = 225f,
            centerX = centerX,
            centerY = centerY,
            offsetX = maxCornerTravel * (1f - bottomRightProgress),
            offsetY = maxCornerTravel * (1f - bottomRightProgress),
            unit = unit,
            weaveBlend = weaveBlend
        )

        // 4. Bottom-Left "T" (Golden Yellow #E0B43B) sliding from Bottom-Left corner
        drawWovenT(
            color = LogoGoldenYellow,
            rotationDegrees = 315f,
            centerX = centerX,
            centerY = centerY,
            offsetX = -maxCornerTravel * (1f - bottomLeftProgress),
            offsetY = maxCornerTravel * (1f - bottomLeftProgress),
            unit = unit,
            weaveBlend = weaveBlend
        )

        // 5. Teal-Green interlocking center core
        if (coreAlpha > 0.005f) {
            drawCenterCore(
                leftPath = leftCorePath,
                rightPath = rightCorePath,
                centerX = centerX,
                centerY = centerY,
                unit = unit,
                scaleFactor = coreScale,
                alpha = coreAlpha
            )
        }
    }
}

private fun DrawScope.drawWovenT(
    color: Color,
    rotationDegrees: Float,
    centerX: Float,
    centerY: Float,
    offsetX: Float,
    offsetY: Float,
    unit: Float,
    weaveBlend: Float
) {
    val cornerRadius = CornerRadius(2.6f * unit, 2.6f * unit)
    val bridgeAlpha = (1f - weaveBlend).coerceIn(0f, 1f)

    translate(left = centerX + offsetX, top = centerY + offsetY) {
        rotate(degrees = rotationDegrees, pivot = Offset.Zero) {
            // Stem pointing toward the piece's corner, fused into the crossbar
            drawRoundRect(
                color = color,
                topLeft = Offset(-58f * unit, -7.5f * unit),
                size = Size(31f * unit, 15f * unit),
                cornerRadius = cornerRadius
            )

            // Crossbar main body + over-arm
            drawRoundRect(
                color = color,
                topLeft = Offset(-29f * unit, -10.8f * unit),
                size = Size(15f * unit, 56.8f * unit),
                cornerRadius = cornerRadius
            )

            // Crossbar under-stub emerging cleanly past the neighboring crossbar
            drawRoundRect(
                color = color,
                topLeft = Offset(-29f * unit, -45.2f * unit),
                size = Size(15f * unit, 13.0f * unit),
                cornerRadius = cornerRadius
            )

            // Solid bridge across the under-gap while sliding in, dissolving into the woven gap as it locks
            if (bridgeAlpha > 0.01f) {
                drawRect(
                    color = color.copy(alpha = bridgeAlpha),
                    topLeft = Offset(-29f * unit, -34.0f * unit),
                    size = Size(15f * unit, 25.0f * unit)
                )
            }
        }
    }
}

private fun DrawScope.drawCenterCore(
    leftPath: Path,
    rightPath: Path,
    centerX: Float,
    centerY: Float,
    unit: Float,
    scaleFactor: Float,
    alpha: Float
) {
    leftPath.reset()
    leftPath.moveTo(-5.6f * unit, -4.8f * unit)
    leftPath.lineTo(-1.0f * unit, -4.8f * unit)
    leftPath.quadraticTo(0.2f * unit, -4.8f * unit, 0.0f, -3.6f * unit)
    leftPath.lineTo(-0.5f * unit, -2.4f * unit)
    leftPath.quadraticTo(-0.8f * unit, -1.7f * unit, -1.6f * unit, -1.0f * unit)
    leftPath.lineTo(-3.8f * unit, 1.0f * unit)
    leftPath.lineTo(2.0f * unit, 7.4f * unit)
    leftPath.quadraticTo(2.7f * unit, 8.2f * unit, 1.9f * unit, 9.0f * unit)
    leftPath.lineTo(-0.2f * unit, 11.0f * unit)
    leftPath.quadraticTo(-1.0f * unit, 11.7f * unit, -1.8f * unit, 10.9f * unit)
    leftPath.lineTo(-10.2f * unit, 1.6f * unit)
    leftPath.quadraticTo(-11.0f * unit, 0.7f * unit, -10.2f * unit, -0.2f * unit)
    leftPath.lineTo(-6.6f * unit, -4.3f * unit)
    leftPath.quadraticTo(-6.2f * unit, -4.8f * unit, -5.6f * unit, -4.8f * unit)
    leftPath.close()

    rightPath.reset()
    rightPath.moveTo(1.6f * unit, -8.6f * unit)
    rightPath.lineTo(6.0f * unit, -8.6f * unit)
    rightPath.quadraticTo(6.8f * unit, -8.6f * unit, 7.3f * unit, -8.0f * unit)
    rightPath.lineTo(10.4f * unit, -4.3f * unit)
    rightPath.quadraticTo(11.1f * unit, -3.5f * unit, 10.4f * unit, -2.7f * unit)
    rightPath.lineTo(4.6f * unit, 3.6f * unit)
    rightPath.quadraticTo(3.8f * unit, 4.4f * unit, 3.0f * unit, 3.6f * unit)
    rightPath.lineTo(1.0f * unit, 1.5f * unit)
    rightPath.quadraticTo(0.3f * unit, 0.7f * unit, 1.0f * unit, -0.1f * unit)
    rightPath.lineTo(4.2f * unit, -3.6f * unit)
    rightPath.lineTo(1.4f * unit, -6.6f * unit)
    rightPath.quadraticTo(0.6f * unit, -7.5f * unit, 1.1f * unit, -8.3f * unit)
    rightPath.quadraticTo(1.3f * unit, -8.6f * unit, 1.6f * unit, -8.6f * unit)
    rightPath.close()

    translate(left = centerX, top = centerY) {
        scale(scale = scaleFactor, pivot = Offset.Zero) {
            drawPath(
                path = leftPath,
                color = LogoCoreTeal.copy(alpha = alpha)
            )
            drawPath(
                path = rightPath,
                color = LogoCoreGreen.copy(alpha = alpha)
            )
        }
    }
}
