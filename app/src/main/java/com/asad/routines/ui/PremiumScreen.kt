package com.asad.routines.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.fillMaxWidth
import com.asad.routines.service.PremiumPrices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Premium: unlimited routines, daily reminders and the home screen widget.
 * Prices come from Google Play in the person's own currency; [prices] is null until Play answers.
 */
@Composable
fun PremiumContent(
    prices: PremiumPrices?,
    isPremium: Boolean,
    note: String?,
    onBuy: (yearly: Boolean) -> Unit,
    onRestore: () -> Unit,
    onCode: (String) -> Unit,
    onBack: () -> Unit,
) {
    var askCode by remember { mutableStateOf(false) }
    if (askCode) {
        CodeDialog(
            onUnlock = { askCode = false; onCode(it) },
            onDismiss = { askCode = false },
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        TopRow(left = { BackIcon(onBack) }, title = "Premium")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            Text("✨", fontSize = 44.sp)
            Text(
                if (isPremium) "You have Premium.\nThank you!" else "More routines,\nfewer missed mornings",
                style = MaterialTheme.typography.headlineLarge, color = Palette.Ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The free plan stays free: 2 routines, all the timers and alerts, no ads.",
                style = MaterialTheme.typography.bodyLarge, color = Palette.Muted,
            )
            Spacer(Modifier.height(20.dp))
            Panel {
                Benefit("♾️", "Unlimited routines", "Morning, school, bedtime, weekends: as many as you need.")
                Benefit("⏰", "Reminders to start", "Your phone nudges you at 7:00, on the days you pick. Tap it and the routine starts.")
                Benefit("🧩", "Home screen widget", "Start your first 3 routines with one tap.", last = true)
            }
            Spacer(Modifier.height(16.dp))
            Panel {
                Text("No surprise charges", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "No free trial that quietly starts charging you. You only pay if you choose to, " +
                        "and you can cancel any time in Google Play.",
                    style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                )
            }
            note?.let {
                Spacer(Modifier.height(16.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.IrisDeep)
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(vertical = 12.dp)) {
            if (isPremium) {
                BigButton("Back to my routines", onClick = onBack)
            } else {
                val yearly = prices?.yearly
                val monthly = prices?.monthly
                BigButton(
                    if (yearly != null) "$yearly a year" else "Yearly plan",
                    onClick = { onBuy(true) },
                    enabled = prices != null,
                )
                Spacer(Modifier.height(10.dp))
                SoftButton(
                    if (monthly != null) "$monthly a month" else "Monthly plan",
                    onClick = { onBuy(false) },
                    enabled = prices != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.align(Alignment.CenterHorizontally)) {
                    TextButton(onClick = onRestore) {
                        Text(
                            if (prices == null) "Connecting… Tap to retry" else "Already paid? Restore",
                            style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
                        )
                    }
                    TextButton(onClick = { askCode = true }) {
                        Text("Have a code?", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeDialog(onUnlock: (String) -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter your code") },
        text = { OutlinedTextField(value = code, onValueChange = { code = it }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { onUnlock(code) }, enabled = code.isNotBlank()) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Benefit(emoji: String, title: String, text: String, last: Boolean = false) {
    Row(verticalAlignment = Alignment.Top) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
    if (!last) Spacer(Modifier.height(14.dp))
}
