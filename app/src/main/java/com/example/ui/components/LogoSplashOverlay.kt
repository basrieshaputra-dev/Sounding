package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sqrt

private val SplashWhite = Color(0xFFFFFFFF)
private val SplashCreditColor = Color(0xFF0A3832)

private enum class PieceColor(val color: Color) {
    GREEN(Color(0xFF5D7440)),
    YELLOW(Color(0xFFD7AE38)),
    TEAL(Color(0xFF074955)),
    LEAF(Color(0xFF4F7E4A))
}

/** Satu potongan pita; titik dinormalisasi relatif ke pusat logo (rentang sekitar -0.5..0.5). */
private class LogoPiece(val color: PieceColor, val points: FloatArray) {
    val centerX: Float = (0 until points.size / 2).map { points[it * 2] }.average().toFloat()
    val centerY: Float = (0 until points.size / 2).map { points[it * 2 + 1] }.average().toFloat()
    val isCenterMark: Boolean get() = color == PieceColor.TEAL || color == PieceColor.LEAF
}

private val LOGO_PIECES = listOf(
    LogoPiece(PieceColor.GREEN, floatArrayOf(-0.0806f, -0.2620f, -0.1032f, -0.2591f, -0.4848f, 0.1234f, -0.4848f, 0.1421f, -0.4612f, 0.1509f, -0.4100f, 0.2109f, -0.3982f, 0.2089f, -0.0147f, -0.1726f, -0.0157f, -0.1952f)),
    LogoPiece(PieceColor.YELLOW, floatArrayOf(-0.3874f, -0.2257f, -0.4061f, -0.2148f, -0.4267f, -0.1735f, -0.4562f, -0.1460f, -0.4592f, -0.1283f, -0.3668f, -0.0221f, -0.2783f, -0.1214f, -0.3727f, -0.2217f)),
    LogoPiece(PieceColor.GREEN, floatArrayOf(-0.3923f, -0.5000f, -0.4838f, -0.4174f, -0.4838f, -0.4046f, -0.2389f, -0.1480f, -0.1406f, -0.2502f, -0.3786f, -0.4971f)),
    LogoPiece(PieceColor.YELLOW, floatArrayOf(-0.1357f, -0.4774f, -0.1662f, -0.4420f, -0.1967f, -0.4282f, -0.1986f, -0.3948f, -0.0108f, -0.2139f, 0.0128f, -0.1657f, 0.1554f, -0.0172f, 0.1770f, -0.0123f, 0.2458f, -0.0870f, 0.2439f, -0.1028f, -0.0964f, -0.4764f, -0.1131f, -0.4843f)),
    LogoPiece(PieceColor.GREEN, floatArrayOf(0.1209f, -0.4646f, 0.0187f, -0.3732f, 0.1042f, -0.2758f, 0.2085f, -0.3781f, 0.1937f, -0.4125f, 0.1544f, -0.4292f)),
    LogoPiece(PieceColor.YELLOW, floatArrayOf(0.3835f, -0.4764f, 0.3668f, -0.4715f, 0.1426f, -0.2384f, 0.2409f, -0.1342f, 0.2586f, -0.1411f, 0.4710f, -0.3830f, 0.4690f, -0.3948f)),
    LogoPiece(PieceColor.GREEN, floatArrayOf(0.3884f, -0.2207f, 0.3786f, -0.2198f, 0.2704f, -0.1047f, 0.2576f, -0.0742f, 0.2006f, -0.0103f, 0.1495f, 0.0221f, -0.0010f, 0.1706f, 0.0787f, 0.2581f, 0.0934f, 0.2561f, 0.2360f, 0.1087f, 0.2645f, 0.0949f, 0.4671f, -0.1244f, 0.4641f, -0.1352f, 0.4395f, -0.1460f)),
    LogoPiece(PieceColor.YELLOW, floatArrayOf(0.3697f, 0.0143f, 0.2920f, 0.0910f, 0.2881f, 0.1067f, 0.3795f, 0.2001f, 0.4061f, 0.2148f, 0.4267f, 0.1981f, 0.4395f, 0.1676f, 0.4739f, 0.1460f, 0.4808f, 0.1273f)),
    LogoPiece(PieceColor.GREEN, floatArrayOf(0.2321f, 0.1391f, 0.1327f, 0.2483f, 0.3648f, 0.4794f, 0.3972f, 0.5000f, 0.4887f, 0.3889f, 0.2527f, 0.1480f)),
    LogoPiece(PieceColor.GREEN, floatArrayOf(-0.1082f, 0.2699f, -0.2193f, 0.3810f, -0.2144f, 0.4027f, -0.1327f, 0.4764f, -0.0197f, 0.3682f)),
    LogoPiece(PieceColor.YELLOW, floatArrayOf(-0.4887f, 0.3977f, -0.4149f, 0.4862f, -0.3933f, 0.4971f, -0.1209f, 0.2247f, 0.1278f, 0.4951f, 0.1445f, 0.4931f, 0.2212f, 0.4135f, 0.0993f, 0.2807f, 0.0639f, 0.2699f, -0.0167f, 0.1873f, -0.0334f, 0.1529f, -0.1573f, 0.0005f, -0.2458f, 0.0772f, -0.2478f, 0.0919f, -0.2291f, 0.1067f, -0.2301f, 0.1155f)),
    LogoPiece(PieceColor.TEAL, floatArrayOf(-0.0678f, -0.0418f, -0.0944f, -0.0103f, -0.0964f, 0.0025f, -0.0088f, 0.1126f, 0.0000f, 0.1155f, 0.0265f, 0.0851f, 0.0295f, 0.0742f, -0.0295f, -0.0015f, -0.0285f, -0.0113f, -0.0108f, -0.0379f, -0.0157f, -0.0428f)),
    LogoPiece(PieceColor.LEAF, floatArrayOf(0.0590f, -0.0772f, 0.0098f, -0.0762f, 0.0069f, -0.0733f, 0.0079f, -0.0664f, 0.0236f, -0.0467f, 0.0256f, -0.0369f, 0.0039f, -0.0084f, 0.0020f, 0.0005f, 0.0315f, 0.0369f, 0.0423f, 0.0310f, 0.0924f, -0.0329f, 0.0885f, -0.0467f, 0.0688f, -0.0723f))
)

/** Teks identitas pembuat aplikasi. */
@Composable
internal fun SplashCredit(color: Color, modifier: Modifier = Modifier) {
    Text(
        text = "Deployed by Basri Syaputra \u2022 ID 11536",
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

private fun easeOutBack(x: Float): Float {
    val c1 = 1.35f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

private fun easeInOut(x: Float): Float =
    if (x < 0.5f) 2f * x * x else 1f - (-2f * x + 2f).pow(2) / 2f

// ---- Animasi penuh sekali per hari (dan setelah update aplikasi); selain itu versi singkat ----
private const val PREFS_NAME = "logo_splash_prefs"
private const val KEY_LAST_FULL = "last_full_animation"
private const val FULL_DURATION_MS = 2000
private const val FAST_DURATION_MS = 1000
private const val FAST_START = 0.70f

private fun currentStamp(context: Context): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val version = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
    return "$date|$version"
}

private fun shouldUseFastMode(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_LAST_FULL, null) == currentStamp(context)

private fun markShown(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit().putString(KEY_LAST_FULL, currentStamp(context)).apply()
}

/**
 * Layar pembuka: pita-pita meluncur dari segala arah ke tengah dan menyusun logo,
 * dengan identitas "Deployed by Basri Syaputra \u2022 ID 11536" tepat di bawah logo.
 *
 * - Pertama kali dibuka hari ini (atau setelah update): animasi penuh 2 detik.
 * - Pembukaan berikutnya di hari yang sama: versi singkat 1 detik.
 * - Ketuk layar untuk melewati. Latar putih agar menyatu dengan splash bawaan Android.
 */
@Composable
fun LogoSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fastMode = remember { shouldUseFastMode(context) }
    val progress = remember { Animatable(0f) }
    val currentOnFinished by rememberUpdatedState(onFinished)
    var done by remember { mutableStateOf(false) }
    val finish: () -> Unit = {
        if (!done) {
            done = true
            currentOnFinished()
        }
    }

    val paths = remember {
        LOGO_PIECES.map { piece ->
            Path().apply {
                val n = piece.points.size / 2
                moveTo(piece.points[0], piece.points[1])
                for (i in 1 until n) lineTo(piece.points[i * 2], piece.points[i * 2 + 1])
                close()
            }
        }
    }

    LaunchedEffect(Unit) {
        markShown(context)
        if (fastMode) {
            progress.snapTo(FAST_START)
            progress.animateTo(1f, tween(durationMillis = FAST_DURATION_MS, easing = LinearEasing))
        } else {
            progress.animateTo(1f, tween(durationMillis = FULL_DURATION_MS, easing = LinearEasing))
        }
        finish()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // 0..0.85 tampil penuh, 0.85..1 memudar
                val fade = ((progress.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
                alpha = 1f - easeInOut(fade)
            }
            .background(SplashWhite)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finish() }
    ) {
        val logoSide = if (maxWidth < maxHeight) maxWidth * 0.62f else maxHeight * 0.62f
        val travelDp = hypot(maxWidth.value, maxHeight.value) * 0.75f

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(modifier = Modifier.size(logoSide)) {
                val t = progress.value
                val s = size.minDimension
                val travel = travelDp.dp.toPx()
                val ribbonCount = LOGO_PIECES.count { !it.isCenterMark }
                var ribbonIndex = 0

                LOGO_PIECES.forEachIndexed { index, piece ->
                    val path = paths[index]
                    val local: Float
                    if (piece.isCenterMark) {
                        local = ((t - 0.50f) / 0.16f).coerceIn(0f, 1f)
                    } else {
                        val delay = ribbonIndex * (0.22f / ribbonCount)
                        local = ((t - delay) / 0.30f).coerceIn(0f, 1f)
                        ribbonIndex++
                    }
                    if (local <= 0f) return@forEachIndexed

                    val alpha = (local / 0.25f).coerceIn(0f, 1f)
                    val fill = piece.color.color.copy(alpha = alpha)

                    translate(left = s / 2f, top = s / 2f) {
                        scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                            val pv = Offset(piece.centerX, piece.centerY)
                            if (piece.isCenterMark) {
                                val sc = easeOutBack(local)
                                scale(scaleX = sc, scaleY = sc, pivot = pv) {
                                    drawPath(path, fill)
                                    drawPath(path, fill, style = Stroke(width = 0.006f, join = StrokeJoin.Round))
                                }
                            } else {
                                val remain = 1f - easeOutBack(local)
                                val len = sqrt(piece.centerX * piece.centerX + piece.centerY * piece.centerY)
                                    .coerceAtLeast(0.001f)
                                val dx = piece.centerX / len * (travel / s) * remain
                                val dy = piece.centerY / len * (travel / s) * remain
                                translate(left = dx, top = dy) {
                                    rotate(degrees = remain * 40f, pivot = pv) {
                                        drawPath(path, fill)
                                        drawPath(path, fill, style = Stroke(width = 0.006f, join = StrokeJoin.Round))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            SplashCredit(
                color = SplashCreditColor.copy(alpha = 0.85f),
                modifier = Modifier.graphicsLayer {
                    alpha = ((progress.value - 0.40f) / 0.20f).coerceIn(0f, 1f)
                }
            )
        }
    }
}
