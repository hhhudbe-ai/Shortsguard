package com.shortsguard.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shortsguard.app.data.GuardStore
import com.shortsguard.app.data.Snapshot
import com.shortsguard.app.notify.Notifier
import com.shortsguard.app.util.humanSpan

@Composable
fun SettingsScreen(snap: Snapshot, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val store = remember { GuardStore.get(ctx) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        item {
            SoftCard {
                SectionTitle("Fixed rules")
                Text(
                    "These can't be changed. That is the point.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                RuleRow("Free scrolling each round", "${store.freeMin} min")
                RuleRow("Extra time after the warning", "${store.graceMin} min")
                RuleRow("Shorts / Reels block", humanSpan(store.blockMin * 60))
                RuleRow("YouTube in a row", "${store.ytLimitSec / 60} min, then ${humanSpan(store.ytBlockMs / 1000)} block")
                RuleRow("\"What are we doing?\" check-in", "every ${store.checkinSec / 60} min")
                RuleRow("Sleep mode", "23:00 to 06:30")
            }
        }

        item {
            SoftCard {
                SectionTitle("Tools")
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { Notifier.warn(ctx, store) }) { Text("Test warning") }
                    OutlinedButton(onClick = { SleepLockActivity.launch(ctx, preview = true) }) {
                        Text("Preview STOP screen")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Last short-video screen seen",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (snap.lastDetect.isBlank()) "Nothing yet - open Shorts or Reels once." else snap.lastDetect,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun RuleRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
