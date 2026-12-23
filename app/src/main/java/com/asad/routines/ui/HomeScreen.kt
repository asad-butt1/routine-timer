package com.asad.routines.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine

/** What the "turn on alerts" banner should say, if anything. */
enum class AlertProblem { None, Notifications, OnTime }

@Composable
fun HomeContent(
    greeting: String,
    routines: List<Routine>,
    doneToday: Set<String>,
    streak: Int,
    atFreeLimit: Boolean,
    alertProblem: AlertProblem,
    onFixAlerts: () -> Unit,
    onStart: (Routine) -> Unit,
    onEdit: (Routine) -> Unit,
    onAdd: () -> Unit,
    isPremium: Boolean = false,
    onPremium: () -> Unit = {},
    onPrivacy: () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.bodyLarge, color = Palette.Muted)
                Text("Your routines", style = MaterialTheme.typography.headlineLarge, color = Palette.Ink)
            }
            if (streak > 0) {
                Pill(
                    "🔥 $streak ${if (streak == 1) "day" else "days"}",
                    background = Palette.SunSoft,
                    color = Palette.SunDeep,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        if (alertProblem != AlertProblem.None) {
            AlertBanner(alertProblem, onFixAlerts)
            Spacer(Modifier.height(16.dp))
        }

        routines.forEach { routine ->
            RoutineCard(
                routine = routine,
                doneToday = routine.id in doneToday,
                onStart = { onStart(routine) },
                onEdit = { onEdit(routine) },
            )
            Spacer(Modifier.height(14.dp))
        }

        AddCard(atFreeLimit = atFreeLimit, onClick = onAdd)
        if (!isPremium) {
            Spacer(Modifier.height(14.dp))
            SoftButton("✨  Get reminders with Premium", onClick = onPremium, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "Tip: start your routine the moment you wake up, before you pick up anything else.",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.Muted,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        // Google Play requires the privacy policy to be reachable from inside the app.
        TextButton(onClick = onPrivacy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Privacy policy", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AlertBanner(problem: AlertProblem, onFix: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.SunSoft)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔔", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (problem == AlertProblem.Notifications) "Turn on alerts" else "Ring exactly on time",
                style = MaterialTheme.typography.titleSmall, color = Palette.Ink,
            )
            Text(
                if (problem == AlertProblem.Notifications) "So your phone rings when each step's time is up."
                else "Allow alarms so \"time's up\" doesn't arrive late.",
                style = MaterialTheme.typography.bodySmall, color = Palette.SunDeep,
            )
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(
            onClick = onFix,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, Palette.Sun),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Palette.Card, contentColor = Palette.SunDeep),
        ) { Text("Turn on", style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun RoutineCard(routine: Routine, doneToday: Boolean, onStart: () -> Unit, onEdit: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(routine.emoji, size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(routine.name, style = MaterialTheme.typography.titleLarge, color = Palette.Ink)
                Text(
                    "${routine.steps.size} ${if (routine.steps.size == 1) "step" else "steps"} · " +
                        Engine.duration(routine.totalMinutes),
                    style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${routine.name}", tint = Palette.Muted)
            }
        }
        if (doneToday || routine.finishBy != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doneToday) Pill("Done today ✓", Palette.MintSoft, Palette.Mint)
                routine.finishBy?.let {
                    Pill("Finish by ${Engine.timeOfDay(it)}", Palette.IrisSoft, Palette.IrisDeep)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        BigButton(
            text = "▶  Start",
            onClick = onStart,
            enabled = routine.steps.isNotEmpty(),
        )
    }
}

@Composable
private fun AddCard(atFreeLimit: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(2.dp, Palette.Line, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("＋  New routine", style = MaterialTheme.typography.titleMedium, color = Palette.Iris)
            if (atFreeLimit) {
                Spacer(Modifier.size(4.dp))
                Text(
                    "Free plan has 2 routines. Get more with Premium.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                )
            }
        }
    }
}

/** Choose a ready-made routine to start from. */
@Composable
fun PickTemplateContent(
    templates: List<Routine>,
    onPick: (Routine) -> Unit,
    onBlank: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        TopRow(left = { BackIcon(onBack) }, title = "New routine")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Start from one of these. You can change every step and time afterwards.",
                style = MaterialTheme.typography.bodyLarge, color = Palette.Muted,
            )
            Spacer(Modifier.height(16.dp))
            templates.forEach { t ->
                Panel(Modifier.clickable { onPick(t) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(t.emoji)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                            Text(
                                t.steps.joinToString(" · ") { it.title },
                                style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(Engine.duration(t.totalMinutes), style = MaterialTheme.typography.labelMedium, color = Palette.Iris)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            SoftButton("Start from blank", onClick = onBlank, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}
