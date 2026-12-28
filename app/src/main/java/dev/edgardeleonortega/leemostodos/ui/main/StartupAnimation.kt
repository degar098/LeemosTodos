package dev.edgardeleonortega.leemostodos.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.edgardeleonortega.leemostodos.R
import kotlin.math.floor

/** Bottom to top, the order they land on the stack. */
private val PARTS = listOf(
    R.drawable.splash_part_book,
    R.drawable.splash_part_comic,
    R.drawable.splash_part_manga,
    R.drawable.splash_part_pdf,
    R.drawable.splash_part_slide,
)

// Timeline in milliseconds, 1.5 s in total.
private const val TOTAL_MS = 1_500f
private const val BACK_MS = 220f
private const val FIRST_DROP_MS = 180f
private const val DROP_GAP_MS = 180f
private const val DROP_MS = 280f
private const val STARS_MS = 1_120f
private const val FADE_OUT_MS = 1_300f

/** Icon pixels each object falls from. */
private const val DROP_PIXELS = 9

// The layers are 108 units wide with the 36 x 36 pixel grid in the middle 72 (2 units a pixel),
// like any adaptive icon. Shown like the Android 12 launch screen: 288 dp, cropped to a 192 dp
// circle.
private val LAYER_SIZE = 288.dp
private val CIRCLE_SIZE = 192.dp
private const val UNITS_PER_ICON_PIXEL = 2f / 108f

/**
 * The launch screen: the format stack builds itself one object at a time (book, comic, manga,
 * PDF, slide), the stars blink in and the screen fades into the app. Moves in whole icon pixels,
 * to match the pixel art. Calls [onFinished] at the end; touches are blocked until then.
 */
@Composable
fun StartupAnimation(onFinished: () -> Unit) {
    val time = remember { Animatable(0f) }
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        time.animateTo(TOTAL_MS, tween(TOTAL_MS.toInt(), easing = LinearEasing))
        finished()
    }
    val iconPixelPx = with(LocalDensity.current) { LAYER_SIZE.toPx() } * UNITS_PER_ICON_PIXEL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - phase(time.value, FADE_OUT_MS, TOTAL_MS - FADE_OUT_MS) }
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(CIRCLE_SIZE)
                .graphicsLayer {
                    // Pops in slightly larger, then settles.
                    val p = phase(time.value, 0f, BACK_MS)
                    val scale = 0.7f + 0.3f * easeOutBack(p)
                    scaleX = scale
                    scaleY = scale
                    alpha = p
                }
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Layer(R.drawable.splash_back)
            PARTS.forEachIndexed { index, part ->
                val start = FIRST_DROP_MS + index * DROP_GAP_MS
                Layer(part) {
                    val p = phase(time.value, start, DROP_MS)
                    alpha = if (p > 0f) 1f else 0f
                    translationY = -dropPixels(p) * iconPixelPx
                }
            }
            Layer(R.drawable.splash_stars) {
                // Two quick blinks, then stays on.
                val t = time.value - STARS_MS
                alpha = if (t < 0f || t in 60f..110f) 0f else 1f
            }
        }
    }
}

@Composable
private fun Layer(drawable: Int, animate: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {}) {
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        modifier = Modifier.requiredSize(LAYER_SIZE).graphicsLayer(animate),
    )
}

/** 0 before [start], 1 after [start] + [length], linear in between. */
private fun phase(time: Float, start: Float, length: Float): Float =
    ((time - start) / length).coerceIn(0f, 1f)

/**
 * Height above its resting place, in whole icon pixels: falls faster and faster, lands, hops one
 * pixel and settles.
 */
private fun dropPixels(p: Float): Float {
    val height = when {
        p < 0.7f -> {
            val f = p / 0.7f
            DROP_PIXELS * (1f - f * f)
        }
        p < 0.85f -> (p - 0.7f) / 0.15f // up one pixel
        else -> 1f - (p - 0.85f) / 0.15f // and back down
    }
    return floor(height + 0.5f)
}

private fun easeOutBack(p: Float): Float {
    val c = 1.70158f
    val x = p - 1f
    return 1f + (c + 1f) * x * x * x + c * x * x
}
