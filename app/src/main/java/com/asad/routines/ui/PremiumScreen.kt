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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Premium. Buying isn't switched on yet (that comes with Google Play Billing in a later version),
 * so for now this explains what's coming and promises no surprise charges.
 */
@Composable
fun PremiumContent(onBack: () -> Unit) {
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
            Text("More routines,\nmore calm", style = MaterialTheme.typography.headlineLarge, color = Palette.Ink)
            Spacer(Modifier.height(8.dp))
            Text(
                "The free plan stays free: 2 routines, all the timers and alerts, no ads.",
                style = MaterialTheme.typography.bodyLarge, color = Palette.Muted,
            )
            Spacer(Modifier.height(20.dp))
            Panel {
                Benefit("♾️", "Unlimited routines", "Morning, school, bedtime, weekends: as many as you need.")
                Benefit("📅", "Different routines for different days", "Weekdays and weekends don't have to be the same.")
                Benefit("📈", "Your progress", "See which steps take longer than planned.")
                Benefit("🎨", "Colours and sounds", "Pick the look and the alert sound that works for you.")
                Benefit("🧩", "Home screen widget", "Start a routine with one tap.", last = true)
            }
            Spacer(Modifier.height(16.dp))
            Panel {
                Text("No surprise charges", style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "We don't use free trials that quietly start charging you. You only pay if you choose to, " +
                        "and you can cancel any time in Google Play.",
                    style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(vertical = 12.dp)) {
            BigButton("Coming soon", onClick = {}, enabled = false)
        }
    }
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
