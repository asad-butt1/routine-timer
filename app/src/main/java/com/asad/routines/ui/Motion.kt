package com.asad.routines.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.random.Random

// All motion here is short and calm. Compose turns it off by itself when the phone's
// "Remove animations" setting is on.

/** One screen gently replaces another. */
fun screenChange(): ContentTransform =
    (fadeIn(tween(240, delayMillis = 60)) + slideInVertically(tween(300)) { it / 24 }) togetherWith fadeOut(tween(120))

/** The next step slides in from the right and the old one leaves to the left (or the reverse). */
fun slideStep(forward: Boolean): ContentTransform {
    val way = if (forward) 1 else -1
    return (fadeIn(tween(260)) + slideInHorizontally(tween(320)) { way * it / 3 }) togetherWith
        (fadeOut(tween(160)) + slideOutHorizontally(tween(320)) { -way * it / 3 })
}

/** Ignores taps on a screen that is already on its way out, so nothing fires twice. */
fun Modifier.ignoreTouches(ignore: Boolean): Modifier =
    if (!ignore) this else pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

private class Piece(random: Random) {
    val vx = random.nextFloat() * 1.8f - 0.9f
    val vy = -(0.25f + random.nextFloat() * 0.75f)
    val width = 6 + random.nextInt(6)
    val height = 9 + random.nextInt(7)
    val spin = random.nextFloat() * 1080f - 540f
    val color = listOf(Palette.Iris, Palette.Sun, Palette.Mint, Palette.Danger).random(random)
}

/** One burst of confetti. [still] freezes it at a moment between 0 and 1 (for screenshots). */
@Composable
fun Confetti(still: Float? = null) {
    val pieces = remember { Random(7).let { r -> List(70) { Piece(r) } } }
    val time = remember { Animatable(still ?: 0f) }
    LaunchedEffect(Unit) {
        if (still == null) time.animateTo(1f, tween(2800, easing = LinearEasing))
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = time.value
        if (t <= 0f || t >= 1f) return@Canvas
        val alpha = ((1f - t) / 0.3f).coerceAtMost(1f)
        pieces.forEach { p ->
            val x = size.width * (0.5f + p.vx * t)
            val y = size.height * (0.34f + p.vy * t + 1.5f * t * t)
            val box = Size(p.width.dp.toPx(), p.height.dp.toPx())
            rotate(p.spin * t, pivot = Offset(x, y)) {
                drawRoundRect(
                    p.color, Offset(x - box.width / 2, y - box.height / 2), box,
                    CornerRadius(2.dp.toPx()), alpha = alpha,
                )
            }
        }
    }
}
