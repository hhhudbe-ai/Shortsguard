package com.shortsguard.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shortsguard.app.data.GuardStore
import com.shortsguard.app.data.SleepSchedule
import com.shortsguard.app.ui.theme.Coral
import com.shortsguard.app.ui.theme.ShortsGuardTheme
import com.shortsguard.app.util.clock
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The "STOP" screen: the phone is unusable for 15 minutes because you kept using it after bedtime.
 * Calls and the alarm clock still work, because those apps are never blocked.
 */
class SleepLockActivity : ComponentActivity() {

    private var preview = false

    companion object {
        const val EXTRA_PREVIEW = "preview"

        fun launch(ctx: Context, preview: Boolean = false) {
            ctx.startActivity(
                Intent(ctx, SleepLockActivity::class.java)
                    .putExtra(EXTRA_PREVIEW, preview)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preview = intent.getBooleanExtra(EXTRA_PREVIEW, false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            ShortsGuardTheme(darkTheme = true) {
                SleepLockScreen(
                    preview = preview,
                    onClose = { finish() },
                    onDial = {
                        try {
                            startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Throwable) {
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newPreview = intent.getBooleanExtra(EXTRA_PREVIEW, false)
        if (newPreview != preview) {
            setIntent(intent)
            recreate()
        }
    }
}

@Composable
fun SleepLockScreen(preview: Boolean, onClose: () -> Unit, onDial: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { GuardStore.get(ctx) }
    val previewEnd = remember { System.currentTimeMillis() + 10_000L }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val until = if (preview) previewEnd else store.sleepLockUntil()
    val total = if (preview) 10_000L else SleepSchedule.LOCK_MS
    val active = if (preview) until > now else store.sleepLockActive(now)
    val remaining = (until - now).coerceAtLeast(0L)

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            val stillActive = if (preview) previewEnd > now else store.sleepLockActive(now)
            if (!stillActive) {
                onClose()
                break
            }
            delay(500L)
        }
    }

    // No way out with Back during the real lock.
    BackHandler(enabled = !preview) { }

    val endLabel = remember(until) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(until)) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF3A0D14), Color(0xFF0A0A0D))))
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            StatusPill(if (preview) "PREVIEW" else "SLEEP TIME", Coral)
            Spacer(Modifier.height(20.dp))
            Text(
                "STOP.",
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "It is sleep time. Put the phone down.",
                color = Color(0xFFE8ECF1),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(24.dp))
            RingGauge(
                progress = if (active) remaining.toFloat() / total else 0f,
                color = Coral,
                modifier = Modifier.size(220.dp),
                strokeWidth = 14.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        clock(remaining / 1000),
                        color = Color.White,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 44.sp,
                        ),
                    )
                    Text(
                        "locked until $endLabel",
                        color = Color(0xFF9AA4B2),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "You kept using the phone after bedtime, so it is locked. Everything unlocks at 06:30. " +
                    "Your alarm and phone calls still work.",
                color = Color(0xFFB4BCC8),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
            if (preview) {
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color(0xFF0E1116)),
                ) { Text("Close preview", fontWeight = FontWeight.Bold) }
            } else {
                OutlinedButton(
                    onClick = onDial,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                ) { Text("Phone (calls and emergency)", color = Color(0xFFD7DDE5)) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
