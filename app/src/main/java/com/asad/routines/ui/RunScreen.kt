package com.asad.routines.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine
import com.asad.routines.data.RunState

/**
 * The routine running: one step at a time with a big timer that shrinks.
 * [nowMinuteOfDay] is the local clock, used for the "finish by" check.
 */
@Composable
fun RunContent(
    routine: Routine,
    run: RunState,
    now: Long,
    nowMinuteOfDay: Int,
    confirmingStop: Boolean,
    onDone: () -> Unit,
    onAddMinute: () -> Unit,
    onPauseToggle: () -> Unit,
    onAskStop: () -> Unit,
    onStop: () -> Unit,
    onCancelStop: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val next = routine.steps.getOrNull(run.stepIndex + 1)
    val left = Engine.leftMs(run, now)
    val over = left < 0
    val progress by animateFloatAsState(Engine.progress(routine, run, now), label = "ring")
    val ahead = Engine.minutesAhead(routine, run, now, nowMinuteOfDay)
    val finishAt = nowMinuteOfDay + ((Engine.expectedFinish(routine, run, now) - now) / Engine.MINUTE).toInt()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopRow(left = { CloseIcon(onAskStop) }, title = "${routine.emoji} ${routine.name}")

        // Step dots
        StepBar(count = routine.steps.size, current = run.stepIndex)
        Spacer(Modifier.height(6.dp))
        Text(
            "Step ${run.stepIndex + 1} of ${routine.steps.size}",
            style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
        )

        Spacer(Modifier.weight(0.6f))

        AnimatedContent(
            targetState = run.stepIndex,
            transitionSpec = { slideStep(forward = targetState > initialState) },
            modifier = Modifier.fillMaxWidth(),
            label = "step",
        ) { index ->
            val step = routine.steps[index]
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(step.emoji, fontSize = 52.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    step.title,
                    style = MaterialTheme.typography.headlineLarge, color = Palette.Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Timer ring
        Box(
            Modifier.fillMaxWidth(0.78f).widthIn(max = 320.dp).aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            val track by animateColorAsState(if (over) Palette.SunSoft else Palette.IrisSoft, label = "track")
            val fill by animateColorAsState(
                when {
                    over -> Palette.Sun
                    run.isPaused -> Palette.Muted
                    else -> Palette.Iris
                },
                label = "fill",
            )
            Canvas(Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.085f
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                // Time LEFT shrinks: draw the remaining part, clockwise from 12 o'clock.
                val remaining = if (over) 1f else 1f - progress
                if (remaining > 0f) {
                    drawArc(
                        fill, -90f, 360f * remaining, false, Offset(inset, inset), arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    Engine.clock(left),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (over) Palette.SunDeep else Palette.Ink,
                )
                Text(
                    when {
                        run.isPaused -> "paused"
                        over -> "over time"
                        else -> "left"
                    },
                    style = MaterialTheme.typography.titleMedium, color = Palette.Muted,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        if (over) {
            Pill("Time's up. Tap Done when you're ready.", Palette.SunSoft, Palette.SunDeep)
        } else {
            FinishLine(finishAt = finishAt, ahead = ahead)
        }

        Spacer(Modifier.weight(1f))

        next?.let {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Palette.Card)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Next", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                Spacer(Modifier.width(10.dp))
                Text(
                    "${it.emoji}  ${it.title}",
                    style = MaterialTheme.typography.titleSmall, color = Palette.Ink, modifier = Modifier.weight(1f),
                )
                Text(Engine.duration(it.minutes), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            }
            Spacer(Modifier.height(12.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftButton("+1 min", onClick = onAddMinute, modifier = Modifier.weight(1f))
            SoftButton(if (run.isPaused) "▶  Resume" else "❚❚  Pause", onClick = onPauseToggle, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        BigButton(
            text = if (next == null) "✓  Finish" else "✓  Done",
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDone()
            },
            color = if (over) Palette.Mint else Palette.Iris,
        )
        Spacer(Modifier.height(16.dp))
    }

    if (confirmingStop) {
        AlertDialog(
            onDismissRequest = onCancelStop,
            title = { Text("Stop ${routine.name}?") },
            text = { Text("You can start it again any time. It won't count as done today.") },
            confirmButton = { TextButton(onClick = onStop) { Text("Stop", color = Palette.Danger) } },
            dismissButton = { TextButton(onClick = onCancelStop) { Text("Keep going") } },
            containerColor = Palette.Card,
        )
    }
}

@Composable
private fun StepBar(count: Int, current: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(count) { i ->
            val color by animateColorAsState(
                when {
                    i < current -> Palette.Mint
                    i == current -> Palette.Iris
                    else -> Palette.Line
                },
                label = "step bar",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun FinishLine(finishAt: Int, ahead: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Done around ${Engine.timeOfDay(finishAt)}",
            style = MaterialTheme.typography.titleSmall, color = Palette.Ink,
        )
        if (ahead != null) {
            Spacer(Modifier.width(10.dp))
            when {
                ahead > 0 -> Pill("$ahead min early", Palette.MintSoft, Palette.Mint)
                ahead == 0 -> Pill("On time", Palette.IrisSoft, Palette.IrisDeep)
                else -> Pill("${-ahead} min behind", Palette.SunSoft, Palette.SunDeep)
            }
        }
    }
}

/** The celebration at the end. [still] freezes the animation at a moment between 0 and 1 (for screenshots). */
@Composable
fun DoneContent(routine: Routine, tookMs: Long, streak: Int, onHome: () -> Unit, still: Float? = null) {
    val pop = remember { Animatable(if (still == null) 0.5f else 1f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Confetti(still)
    val minutes = ((tookMs + 30_000) / Engine.MINUTE).toInt().coerceAtLeast(1)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(140.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .clip(RoundedCornerShape(70.dp))
                .background(Palette.MintSoft),
            contentAlignment = Alignment.Center,
        ) { Text("🎉", fontSize = 64.sp) }
        Spacer(Modifier.height(24.dp))
        Text(
            "${routine.name} done!",
            style = MaterialTheme.typography.headlineLarge, color = Palette.Ink, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "All ${routine.steps.size} steps in ${Engine.duration(minutes)}. That's a real win.",
            style = MaterialTheme.typography.bodyLarge, color = Palette.Muted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        if (streak > 0) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔥", fontSize = 32.sp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            "$streak ${if (streak == 1) "day" else "days"} in a row",
                            style = MaterialTheme.typography.titleLarge, color = Palette.Ink,
                        )
                        Text(
                            if (streak == 1) "Come back tomorrow to start a streak." else "Keep it going tomorrow.",
                            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        BigButton("Back to my routines", onClick = onHome)
        Spacer(Modifier.height(16.dp))
    }
}
