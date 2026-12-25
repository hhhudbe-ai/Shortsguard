package com.shortsguard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.platform.LocalContext
import com.shortsguard.app.data.DayStat
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.shortsguard.app.data.GuardStore
import com.shortsguard.app.util.SystemDisplay
import com.shortsguard.app.data.Phase
import com.shortsguard.app.data.Snapshot
import com.shortsguard.app.ui.theme.Amber
import com.shortsguard.app.ui.theme.Coral
import com.shortsguard.app.ui.theme.Mint
import com.shortsguard.app.util.clock
import com.shortsguard.app.util.humanSpan
import com.shortsguard.app.util.shortMinutes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    snap: Snapshot,
    setup: SetupState,
    actions: SetupActions,
    modifier: Modifier = Modifier,
) {
    val canInvert = SystemDisplay.canWrite(LocalContext.current)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Header(active = setup.accessibility) }
        if (!setup.complete) {
            item { SetupCard(setup, actions) }
        }
        if (setup.accessibility) {
            item { HeroCard(snap) }
            item { PlanCard(snap) }
            item { StatsRow(snap) }
            item { SleepCard(snap) }
            if (!canInvert) item { InversionCard() }
            item { YoutubeCard(snap) }
            item { WeekCard(snap.week) }
            item { JournalCard(snap.journalCount) }
        }
    }
}

@Composable
private fun Header(active: Boolean) {
    val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                "ShortsGuard",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                date,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (active) StatusPill("Protection on", Mint) else StatusPill("Setup needed", Amber)
    }
}

// ---------- hero ring ----------

private data class Hero(
    val color: Color,
    val chip: String,
    val big: String,
    val small: String,
    val progress: Float,
)

@Composable
private fun HeroCard(snap: Snapshot) {
    val hero = when (snap.phase) {
        Phase.FREE -> {
            val left = (snap.freeSec - snap.used).coerceAtLeast(0)
            Hero(
                Mint, "FREE TIME", clock(left.toLong()), "of free scrolling left",
                snap.used.toFloat() / snap.freeSec.coerceAtLeast(1),
            )
        }
        Phase.WARNED -> {
            val left = (snap.freeSec + snap.graceSec - snap.used).coerceAtLeast(0)
            Hero(
                Amber, "WARNING ZONE", clock(left.toLong()), "of scrolling until the block",
                (snap.used - snap.freeSec).toFloat() / snap.graceSec.coerceAtLeast(1),
            )
        }
        Phase.BLOCKED -> Hero(
            Coral, "BLOCKED", clock(snap.blockRemainingMs / 1000), "until short videos unlock",
            snap.blockRemainingMs.toFloat() / snap.blockTotalMs,
        )
    }

    SoftCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StatusPill(hero.chip, hero.color)
            Spacer(Modifier.height(18.dp))
            RingGauge(
                progress = hero.progress,
                color = hero.color,
                modifier = Modifier.size(252.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        hero.big,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 46.sp,
                        ),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        hero.small,
                        modifier = Modifier.padding(horizontal = 40.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Your counter resets every day at 00:00",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- plan timeline ----------

private enum class StepState { DONE, ACTIVE, TODO }

@Composable
private fun PlanCard(snap: Snapshot) {
    val phase = snap.phase
    val s1 = when (phase) {
        Phase.FREE -> StepState.ACTIVE
        else -> StepState.DONE
    }
    val s2 = when (phase) {
        Phase.FREE -> StepState.TODO
        Phase.WARNED -> StepState.ACTIVE
        Phase.BLOCKED -> StepState.DONE
    }
    val s3 = if (phase == Phase.BLOCKED) StepState.ACTIVE else StepState.TODO

    SoftCard {
        SectionTitle("How your round works")
        Spacer(Modifier.height(12.dp))
        StepRow(
            1, Mint,
            "${humanSpan(snap.freeSec)} of free scrolling",
            "Watch Shorts or Reels - the clock only runs while you're in them.",
            s1, last = false,
        )
        StepRow(
            2, Amber,
            "Buzz + \"Are you sure?\" warning",
            "Then ${humanSpan(snap.graceSec)} more before the lock.",
            s2, last = false,
        )
        StepRow(
            3, Coral,
            "Blocked for ${humanSpan(snap.blockMs / 1000)}",
            "Tapping a Shorts icon just walks you back out.",
            s3, last = true,
        )
    }
}

@Composable
private fun StepRow(
    number: Int,
    accent: Color,
    title: String,
    sub: String,
    state: StepState,
    last: Boolean,
) {
    val outline = MaterialTheme.colorScheme.outline
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val circleMod = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .let {
                    when (state) {
                        StepState.DONE -> it.background(accent)
                        StepState.ACTIVE -> it.background(accent.copy(alpha = 0.18f)).border(2.dp, accent, CircleShape)
                        StepState.TODO -> it.border(2.dp, outline, CircleShape)
                    }
                }
            Box(circleMod, contentAlignment = Alignment.Center) {
                if (state == StepState.DONE) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF0E1116),
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        "$number",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (state == StepState.ACTIVE) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!last) {
                Box(
                    Modifier
                        .width(2.dp)
                        .heightIn(min = 14.dp)
                        .weight(1f)
                        .background(outline)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.padding(bottom = if (last) 0.dp else 16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (state == StepState.TODO) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- stats ----------

@Composable
private fun StatsRow(snap: Snapshot) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile("Watched today", clock(snap.totalToday.toLong()), Modifier.weight(1f))
        StatTile("Blocks today", "${snap.blocksToday}", Modifier.weight(1f))
        StatTile("7-day average", shortMinutes(snap.weekAvgSec), Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            .padding(14.dp),
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------- week chart ----------

@Composable
private fun WeekCard(week: List<DayStat>) {
    val maxSec = maxOf(week.maxOfOrNull { it.seconds } ?: 0, 60)
    SoftCard {
        SectionTitle("Last 7 days")
        Text(
            "Time spent on short videos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(150.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            week.forEach { d ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        shortMinutes(d.seconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    val barHeight = (96f * d.seconds / maxSec).coerceAtLeast(4f)
                    Box(
                        Modifier
                            .width(22.dp)
                            .height(barHeight.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (d.isToday) Mint
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        d.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (d.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (d.isToday) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ---------- setup ----------

@Composable
private fun SetupCard(setup: SetupState, actions: SetupActions) {
    SoftCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionTitle("Finish setup")
            Text(
                "${setup.doneCount} of 3",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))

        SetupItem(
            title = "Turn on the ShortsGuard service",
            desc = "Settings > Accessibility > ShortsGuard > On. This is how the app notices Shorts and Reels.",
            done = setup.accessibility,
            action = "Enable",
            onClick = actions.accessibility,
        )
        if (!setup.accessibility) {
            TextButton(onClick = actions.appInfo) {
                Text("Toggle greyed out? Open app info > menu > Allow restricted settings")
            }
        }
        Hairline(Modifier.padding(vertical = 10.dp))
        SetupItem(
            title = "Allow notifications",
            desc = "Needed for the \"Are you sure?\" buzz.",
            done = setup.notifications,
            action = "Allow",
            onClick = actions.notifications,
        )
        Hairline(Modifier.padding(vertical = 10.dp))
        SetupItem(
            title = "Keep it running in the background",
            desc = "Set ShortsGuard to \"Not optimised\" so the phone never puts it to sleep.",
            done = setup.battery,
            action = "Fix",
            onClick = actions.battery,
        )
    }
}

@Composable
private fun SetupItem(
    title: String,
    desc: String,
    done: Boolean,
    action: String,
    onClick: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(
            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) Mint else MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!done) {
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onClick) { Text(action) }
        }
    }
}

// ---------- YouTube long-watch limit ----------

@Composable
private fun YoutubeCard(snap: Snapshot) {
    SoftCard {
        SectionTitle("YouTube long videos")
        Spacer(Modifier.height(8.dp))
        if (snap.ytBlocked) {
            Text(
                "Blocked - ${clock(snap.ytBlockRemainingMs / 1000)} left",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Coral,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "You watched ${humanSpan(snap.ytLimitSec)} in a row, so the whole app is locked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val share = snap.ytContSec.toFloat() / snap.ytLimitSec.coerceAtLeast(1)
            Text(
                "${clock(snap.ytContSec.toLong())} of ${clock(snap.ytLimitSec.toLong())} in a row",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { share.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = if (share > 0.75f) Amber else Mint,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Stay in YouTube ${humanSpan(snap.ytLimitSec)} without a break and it is blocked for " +
                    "${humanSpan(snap.ytBlockMs / 1000)}. A break of 2 minutes resets the count.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- check-in journal ----------

@Composable
private fun JournalCard(count: Int) {
    val ctx = LocalContext.current
    val store = remember { GuardStore.get(ctx) }
    val entries = remember(count) { store.journal().take(6) }
    val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }

    SoftCard {
        SectionTitle("Check-in journal")
        Text(
            "What you said you were doing",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Text(
                "Nothing yet. After 30 minutes of phone use you will be asked what you are doing.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            entries.forEachIndexed { i, e ->
                if (i > 0) Hairline(Modifier.padding(vertical = 8.dp))
                Text(
                    fmt.format(Date(e.time)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(e.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ---------- sleep mode ----------

@Composable
private fun SleepCard(snap: Snapshot) {
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    SoftCard {
        SectionTitle("Sleep mode")
        Spacer(Modifier.height(8.dp))
        if (snap.sleepActive) {
            StatusPill(if (snap.sleepLocked) "PHONE LOCKED" else "SLEEP MODE ON", Coral)
            Spacer(Modifier.height(10.dp))
            Text(
                if (snap.sleepLocked) {
                    "Locked until ${fmt.format(Date(snap.sleepLockUntil))} because you kept using the phone."
                } else {
                    "Social apps, YouTube, Google and Blackjack are blocked until 06:30. " +
                        "Keep using the phone and it locks for 15 minutes."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                if (snap.toBedMin in 1..180) {
                    "Starts at 23:00, in ${humanSpan(snap.toBedMin * 60)}."
                } else {
                    "Starts every night at 23:00 and ends at 06:30."
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "You get a warning 30, 20, 10 and 5 minutes before. At 23:00 colors invert and social apps, " +
                    "YouTube, X, Google and Blackjack are blocked. Alarm and calls always work.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val GRANT_COMMAND =
    "adb shell pm grant com.shortsguard.app android.permission.WRITE_SECURE_SETTINGS"

@Composable
private fun InversionCard() {
    val ctx = LocalContext.current
    SoftCard {
        SectionTitle("Night colour inversion (one-time setup)")
        Spacer(Modifier.height(4.dp))
        Text(
            "Android only lets an app flip the colors once a computer gives it permission. Everything else in " +
                "sleep mode already works without this. To switch it on: turn on USB debugging, plug the phone into a " +
                "computer that has ADB, and run this one command:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            GRANT_COMMAND,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
        )
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(onClick = {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("command", GRANT_COMMAND))
        }) { Text("Copy command") }
    }
}
