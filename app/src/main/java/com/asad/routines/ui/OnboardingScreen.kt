package com.asad.routines.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ONBOARDING_PAGES = 3

/** The first-run intro. Keeps the current page and choice, also when the phone is rotated. */
@Composable
fun OnboardingScreen(
    templates: List<Routine>,
    needsAlertPermission: Boolean,
    onSkip: () -> Unit,
    onFinish: (template: Routine, turnOnAlerts: Boolean) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var pickedId by rememberSaveable { mutableStateOf(templates.first().id) }
    val picked = templates.firstOrNull { it.id == pickedId } ?: templates.first()

    BackHandler(enabled = page > 0) { page-- }
    OnboardingContent(
        page = page,
        templates = templates,
        picked = picked,
        needsAlertPermission = needsAlertPermission,
        onPick = { pickedId = it.id },
        onNext = { if (page < ONBOARDING_PAGES - 1) page++ },
        onSkip = onSkip,
        onFinish = { alerts -> onFinish(picked, alerts) },
    )
}

/** Three short pages: what the app does, the first routine, and alerts. */
@Composable
fun OnboardingContent(
    page: Int,
    templates: List<Routine>,
    picked: Routine,
    needsAlertPermission: Boolean,
    onPick: (Routine) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: (turnOnAlerts: Boolean) -> Unit,
) {
    val lastPage = page == ONBOARDING_PAGES - 1
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PageDots(page) }
            if (!lastPage) {
                TextButton(onClick = onSkip) {
                    Text("Skip", style = MaterialTheme.typography.labelLarge, color = Palette.Muted)
                }
            }
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = { slideStep(forward = targetState > initialState) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "onboarding page",
        ) { shown ->
            // Scrolls on small phones or with large text; otherwise it sits in the middle.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (shown) {
                        0 -> WhatItDoes()
                        1 -> FirstRoutine(templates, picked, onPick)
                        else -> Alerts()
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        when {
            page == 0 -> BigButton("Show me how", onClick = onNext)
            page == 1 -> BigButton("Start with ${picked.name}", onClick = onNext)
            needsAlertPermission -> BigButton("Turn on alerts", onClick = { onFinish(true) })
            else -> BigButton("Let's go", onClick = { onFinish(false) })
        }
        // Same height on every page, so the main button never jumps.
        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
            if (lastPage && needsAlertPermission) {
                TextButton(onClick = { onFinish(false) }) {
                    Text("Not now", style = MaterialTheme.typography.labelLarge, color = Palette.Muted)
                }
            }
        }
    }
}

@Composable
private fun PageDots(page: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(ONBOARDING_PAGES) { i ->
            val color by animateColorAsState(if (i == page) Palette.Iris else Palette.Line, label = "dot")
            Box(Modifier.size(width = 24.dp, height = 6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
    }
}

@Composable
private fun Heading(title: String, body: String) {
    Text(
        title,
        style = MaterialTheme.typography.headlineLarge, color = Palette.Ink, textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        body,
        style = MaterialTheme.typography.bodyLarge, color = Palette.Muted, textAlign = TextAlign.Center,
    )
}

/** Page 1: a small looping demo of the real timer. */
@Composable
private fun WhatItDoes() {
    val steps = remember { listOf("🛏️" to "Get out of bed", "🪥" to "Brush teeth", "👕" to "Get dressed") }
    var index by remember { mutableIntStateOf(0) }
    val ring = remember { Animatable(1f) }
    LaunchedEffect(index) {
        launch {
            ring.snapTo(1f)
            ring.animateTo(0.02f, tween(2400, easing = LinearEasing))
        }
        // The wait is separate, so the demo stays calm even with phone animations turned off.
        delay(2800)
        index = (index + 1) % steps.size
    }

    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.085f
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(Palette.IrisSoft, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
            drawArc(
                Palette.Iris, -90f, 360f * ring.value, false, topLeft, arc,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        AnimatedContent(targetState = index, transitionSpec = { slideStep(forward = true) }, label = "demo step") { i ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(steps[i].first, fontSize = 56.sp)
                Spacer(Modifier.height(4.dp))
                Text(steps[i].second, style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
            }
        }
    }
    Spacer(Modifier.height(36.dp))
    Heading("One step at a time", "Nudgely shows you one small step and one timer. No long list, nothing else to think about.")
}

/** Page 2: choose the first routine. */
@Composable
private fun FirstRoutine(templates: List<Routine>, picked: Routine, onPick: (Routine) -> Unit) {
    Heading("What's hardest to get through?", "We'll set it up for you. You can change every step later.")
    Spacer(Modifier.height(22.dp))
    templates.forEach { t ->
        val on = t.id == picked.id
        val background by animateColorAsState(if (on) Palette.IrisSoft else Palette.Card, label = "choice")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(background)
                .border(if (on) 2.dp else 1.dp, if (on) Palette.Iris else Palette.Line, RoundedCornerShape(20.dp))
                .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(t) })
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t.emoji, fontSize = 26.sp)
            Spacer(Modifier.width(14.dp))
            Text(
                t.name,
                style = MaterialTheme.typography.titleMedium, color = Palette.Ink, modifier = Modifier.weight(1f),
            )
            Text(Engine.duration(t.totalMinutes), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Page 3: why alerts matter, before Android asks for permission. */
@Composable
private fun Alerts() {
    val swing by rememberInfiniteTransition(label = "bell").animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 2600
                0f at 0
                14f at 120
                -12f at 260
                8f at 400
                -5f at 540
                0f at 680
            },
            RepeatMode.Restart,
        ),
        label = "swing",
    )
    Box(Modifier.size(132.dp).clip(CircleShape).background(Palette.SunSoft), contentAlignment = Alignment.Center) {
        Text(
            "🔔", fontSize = 60.sp,
            modifier = Modifier.graphicsLayer {
                rotationZ = swing
                transformOrigin = TransformOrigin(0.5f, 0.1f)
            },
        )
    }
    Spacer(Modifier.height(24.dp))
    Panel(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge("🪥", size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Time's up: Brush teeth", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                Text(
                    "Next: 💧 Wash face. Tap Done when you're ready.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                )
            }
        }
    }
    Spacer(Modifier.height(28.dp))
    Heading("A nudge when time's up", "If you drift off to something else, your phone brings you back. It only alerts you for your own routines.")
}
