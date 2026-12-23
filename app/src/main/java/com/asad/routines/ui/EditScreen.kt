package com.asad.routines.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asad.routines.data.Engine
import com.asad.routines.data.MAX_STEP_MINUTES
import com.asad.routines.data.Routine
import com.asad.routines.data.Step
import com.asad.routines.data.Templates
import com.asad.routines.storage.Store

@Composable
fun EditContent(
    draft: Routine,
    isNew: Boolean,
    onChange: (Routine) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    isPremium: Boolean = false,
    onNeedPremium: () -> Unit = {},
) {
    // Which emoji picker is open: "routine", a step id, or null.
    var pickingEmojiFor by remember { mutableStateOf<String?>(null) }
    var pickingTime by remember { mutableStateOf(false) }
    var pickingRemind by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(Modifier.padding(horizontal = 12.dp)) {
            TopRow(
                left = { BackIcon(onBack) },
                title = if (isNew) "New routine" else "Edit routine",
                right = if (!isNew) ({
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete routine", tint = Palette.Muted)
                    }
                }) else null,
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Name + emoji
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CircleShape).clickable { pickingEmojiFor = "routine" }) {
                    EmojiBadge(draft.emoji, size = 60.dp)
                }
                Spacer(Modifier.width(14.dp))
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { onChange(draft.copy(name = it.take(40))) },
                    placeholder = { Text("Routine name, e.g. Morning") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(18.dp))

            // Finish by
            Panel(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Finish by a set time", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
                        Text(
                            "Shows if you're on track while the routine runs.",
                            style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                        )
                    }
                    Switch(
                        checked = draft.finishBy != null,
                        onCheckedChange = { on ->
                            if (on) pickingTime = true else onChange(draft.copy(finishBy = null))
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Palette.Iris),
                    )
                }
                draft.finishBy?.let { finishBy ->
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Palette.IrisSoft)
                            .clickable { pickingTime = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "Finish by ${Engine.timeOfDay(finishBy)}  ✎",
                            style = MaterialTheme.typography.titleMedium, color = Palette.IrisDeep,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Reminder (Premium)
            Panel(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (isPremium) "Remind me to start" else "Remind me to start  ✨",
                            style = MaterialTheme.typography.titleSmall, color = Palette.Ink,
                        )
                        Text(
                            if (isPremium) "A nudge at the same time on the days you pick."
                            else "Premium: a nudge at the same time on the days you pick.",
                            style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                        )
                    }
                    Switch(
                        checked = isPremium && draft.remindAt != null,
                        onCheckedChange = { on ->
                            when {
                                !isPremium -> onNeedPremium()
                                on -> pickingRemind = true
                                else -> onChange(draft.copy(remindAt = null))
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Palette.Iris),
                    )
                }
                if (isPremium) draft.remindAt?.let { remindAt ->
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Palette.IrisSoft)
                            .clickable { pickingRemind = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "At ${Engine.timeOfDay(remindAt)} · ${Engine.daysLabel(draft.remindDays)}  ✎",
                            style = MaterialTheme.typography.titleMedium, color = Palette.IrisDeep,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Engine.DAY_SHORT.forEachIndexed { i, label ->
                            val day = i + 1
                            val on = day in draft.remindDays
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(if (on) Palette.Iris else Palette.Line)
                                    .clickable {
                                        val days = if (on) draft.remindDays - day else draft.remindDays + day
                                        if (days.isNotEmpty()) onChange(draft.copy(remindDays = days))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label.take(1),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (on) androidx.compose.ui.graphics.Color.White else Palette.Muted,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Steps", style = MaterialTheme.typography.titleLarge, color = Palette.Ink, modifier = Modifier.weight(1f))
                Text(
                    "Total ${Engine.duration(draft.totalMinutes)}",
                    style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
                )
            }
            Spacer(Modifier.height(10.dp))

            draft.steps.forEachIndexed { index, step ->
                StepEditor(
                    step = step,
                    index = index,
                    count = draft.steps.size,
                    onChange = { updated ->
                        onChange(draft.copy(steps = draft.steps.toMutableList().also { it[index] = updated }))
                    },
                    onMove = { delta ->
                        val target = index + delta
                        if (target in draft.steps.indices) {
                            val list = draft.steps.toMutableList()
                            list[index] = list[target].also { list[target] = list[index] }
                            onChange(draft.copy(steps = list))
                        }
                    },
                    onRemove = { onChange(draft.copy(steps = draft.steps.filterIndexed { i, _ -> i != index })) },
                    onPickEmoji = { pickingEmojiFor = step.id },
                )
                Spacer(Modifier.height(10.dp))
            }

            SoftButton(
                "＋  Add a step",
                onClick = {
                    onChange(draft.copy(steps = draft.steps + Step(Store.newId(), "", "⭐", 5)))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }

        val canSave = draft.name.isNotBlank() && draft.steps.isNotEmpty() && draft.steps.all { it.title.isNotBlank() }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (!canSave) {
                Text(
                    when {
                        draft.name.isBlank() -> "Give your routine a name."
                        draft.steps.isEmpty() -> "Add at least one step."
                        else -> "Every step needs a name."
                    },
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            BigButton("Save routine", onClick = onSave, enabled = canSave)
        }
    }

    pickingEmojiFor?.let { target ->
        EmojiPicker(
            onPick = { emoji ->
                if (target == "routine") onChange(draft.copy(emoji = emoji))
                else onChange(draft.copy(steps = draft.steps.map { if (it.id == target) it.copy(emoji = emoji) else it }))
                pickingEmojiFor = null
            },
            onDismiss = { pickingEmojiFor = null },
        )
    }

    if (pickingTime) {
        TimeDialog(
            title = "Finish by",
            initial = draft.finishBy ?: (8 * 60),
            onPick = { onChange(draft.copy(finishBy = it)); pickingTime = false },
            onDismiss = { pickingTime = false },
        )
    }

    if (pickingRemind) {
        TimeDialog(
            title = "Remind me at",
            initial = draft.remindAt ?: draft.finishBy?.let { (it - draft.totalMinutes).mod(24 * 60) } ?: (7 * 60),
            onPick = { onChange(draft.copy(remindAt = it)); pickingRemind = false },
            onDismiss = { pickingRemind = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${draft.name}\"?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete", color = Palette.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep it") } },
            containerColor = Palette.Card,
        )
    }
}

@Composable
private fun StepEditor(
    step: Step,
    index: Int,
    count: Int,
    onChange: (Step) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    onPickEmoji: () -> Unit,
) {
    Panel(padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(CircleShape).clickable(onClick = onPickEmoji)) {
                EmojiBadge(step.emoji, size = 44.dp)
            }
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = step.title,
                onValueChange = { onChange(step.copy(title = it.take(40))) },
                placeholder = { Text("Step ${index + 1}") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Minutes: - 5 min +
            RoundIcon(Icons.Rounded.Remove, "Less time", enabled = step.minutes > 1) {
                onChange(step.copy(minutes = (step.minutes - stepSize(step.minutes, down = true)).coerceAtLeast(1)))
            }
            Text(
                Engine.duration(step.minutes),
                style = MaterialTheme.typography.titleMedium, color = Palette.Ink,
                modifier = Modifier.width(86.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            RoundIcon(Icons.Rounded.Add, "More time", enabled = step.minutes < MAX_STEP_MINUTES) {
                onChange(step.copy(minutes = (step.minutes + stepSize(step.minutes, down = false)).coerceAtMost(MAX_STEP_MINUTES)))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onMove(-1) }, enabled = index > 0) {
                Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = if (index > 0) Palette.Muted else Palette.Line)
            }
            IconButton(onClick = { onMove(1) }, enabled = index < count - 1) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = if (index < count - 1) Palette.Muted else Palette.Line)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, "Remove step", tint = Palette.Muted)
            }
        }
    }
}

/** 1-minute steps up to 10 min, then 5-minute steps. */
private fun stepSize(minutes: Int, down: Boolean): Int = when {
    down && minutes <= 10 -> 1
    !down && minutes < 10 -> 1
    else -> 5
}

@Composable
private fun RoundIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (enabled) Palette.IrisSoft else Palette.Line)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (enabled) Palette.IrisDeep else Palette.Muted)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Iris,
    unfocusedBorderColor = Palette.Line,
    focusedContainerColor = Palette.Card,
    unfocusedContainerColor = Palette.Card,
    cursorColor = Palette.Iris,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmojiPicker(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick an icon") },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Templates.emojis.forEach { e ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Palette.Line, RoundedCornerShape(12.dp))
                            .clickable { onPick(e) },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 24.sp) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        containerColor = Palette.Card,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimeInput(state = state) },
        confirmButton = { TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Palette.Card,
    )
}
