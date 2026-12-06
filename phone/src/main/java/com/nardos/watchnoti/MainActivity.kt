@file:OptIn(ExperimentalTextApi::class)

package com.nardos.watchnoti

import android.Manifest
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// Focus "Momentum" tokens, taken from Focus's mobile.css
private data class Palette(
    val bg: Color, val card: Color, val card2: Color, val ink: Color, val muted: Color,
    val stroke: Color, val accent: Color, val pb: Color, val pi: Color,
    val selBg: Color, val selInk: Color,
    val runBg: Color, val runInk: Color, val runNum: Color, val runTrack: Color, val runPill: Color,
)

private val Light = Palette(
    bg = Color(0xFFFFFFFF), card = Color(0xFFF4F4F0), card2 = Color(0xFFF0F0EC), ink = Color(0xFF111111),
    muted = Color(0xFF6B6B63), stroke = Color(0xFFE2E2DC), accent = Color(0xFFC8F03C),
    pb = Color(0xFF111111), pi = Color(0xFFC8F03C), selBg = Color(0xFF111111), selInk = Color(0xFFFFFFFF),
    runBg = Color(0xFFC8F03C), runInk = Color(0xFF111111), runNum = Color(0xFF111111),
    runTrack = Color(0x26111111), runPill = Color(0x14111111),
)

private val Dark = Palette(
    bg = Color(0xFF0C0D0A), card = Color(0xFF17180F), card2 = Color(0xFF23241B), ink = Color(0xFFF1F1EA),
    muted = Color(0xFFA3A398), stroke = Color(0xFF33342A), accent = Color(0xFFC8F03C),
    pb = Color(0xFFC8F03C), pi = Color(0xFF0C0D0A), selBg = Color(0xFFF1F1EA), selInk = Color(0xFF111111),
    runBg = Color(0xFF17180F), runInk = Color(0xFFF1F1EA), runNum = Color(0xFFC8F03C),
    runTrack = Color(0xFF2E2F25), runPill = Color(0xFF23241B),
)

private fun bricolage(weight: Int) = Font(
    R.font.bricolage, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val Bricolage = FontFamily(bricolage(400), bricolage(600), bricolage(700), bricolage(800))

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Alerts.ensureChannel(this)
        setContent { App() }
    }

    override fun onResume() {
        super.onResume()
        Store(this).sendSettings()
        askWatchForUpdate()
    }

    /** Ask the watch to send its battery right now, instead of waiting up to 15 min. */
    private fun askWatchForUpdate() = lifecycleScope.launch {
        runCatching {
            val nodes = Wearable.getNodeClient(this@MainActivity).connectedNodes.await()
            val messages = Wearable.getMessageClient(this@MainActivity)
            nodes.forEach { messages.sendMessage(it.id, "/battery/request", ByteArray(0)).await() }
        }
    }
}

@Composable
private fun App() {
    val c = if (isSystemInDarkTheme()) Dark else Light
    val context = LocalContext.current
    val store = remember { Store(context) }

    // Redraw whenever the watch sends something or a setting changes.
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> tick++ }
        store.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // Keep "updated 3 min ago" fresh.
    LaunchedEffect(Unit) { while (true) { delay(30_000); tick++ } }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val level = tick.let { store.level } // reading tick makes this screen refresh
    val charging = store.charging
    val threshold = store.threshold
    val enabled = store.enabled

    val base = TextStyle(fontFamily = Bricolage, color = c.ink, fontSize = 16.sp)

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, top = 38.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Galaxy Watch", style = base.copy(fontSize = 13.sp, color = c.muted))
            Spacer(Modifier.height(6.dp))
            Text(
                "Watch battery",
                style = base.copy(fontSize = 34.sp, fontWeight = FontWeight(800), letterSpacing = (-0.03).em, lineHeight = 34.sp),
            )
        }

        // Hero card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(c.runBg)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    if (level < 0) "Waiting" else if (charging) "Charging" else if (level < threshold) "Charge soon" else "Doing fine",
                    bg = c.runPill, ink = c.runInk, base = base,
                )
            }
            Text(
                if (level < 0) "--" else "$level%",
                style = base.copy(
                    fontSize = 96.sp, fontWeight = FontWeight(800), color = c.runNum,
                    letterSpacing = (-0.05).em, lineHeight = 92.sp,
                ),
            )
            BatteryBar(level, threshold, c)
            Text(
                if (level < 0) "Open Watch Noti on your watch once to connect it."
                else "Updated ${ago(store.time)}",
                style = base.copy(fontSize = 14.sp, color = c.runInk.copy(alpha = 0.7f)),
            )
        }

        // Threshold
        Card(c) {
            Text("Alert me below", style = base.copy(fontSize = 17.sp, fontWeight = FontWeight(700)))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(20, 25, 30, 40, 50).forEach { value ->
                    val sel = value == threshold
                    Text(
                        "$value%",
                        style = base.copy(
                            fontSize = 14.sp, fontWeight = FontWeight(if (sel) 700 else 600),
                            color = if (sel) c.selInk else c.ink,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) c.selBg else c.bg)
                            .clickable { store.threshold = value; store.alerted = false; Alerts.check(context) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // On / off
        Card(c) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Low battery alerts", style = base.copy(fontSize = 17.sp, fontWeight = FontWeight(700)))
                    Text(
                        "On your phone and watch. One reminder each time it drops, until you charge it.",
                        style = base.copy(fontSize = 13.sp, color = c.muted),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Toggle(enabled, c) { store.enabled = it; if (it) Alerts.check(context) }
            }
        }

        // Test
        Text(
            "Send a test notification",
            style = base.copy(fontSize = 15.sp, fontWeight = FontWeight(700), color = c.pi),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(c.pb)
                .clickable {
                    Alerts.show(
                        context,
                        "Your watch is at ${if (level < 0) 29 else level}%",
                        "This is a test. Real alerts look just like this.",
                    )
                }
                .wrapContentHeight(Alignment.CenterVertically),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Text(
            "Your watch checks in about every 15 minutes.",
            style = base.copy(fontSize = 12.sp, color = c.muted),
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun Card(c: Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(c.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
private fun Pill(text: String, bg: Color, ink: Color, base: TextStyle) {
    Text(
        text,
        style = base.copy(fontSize = 13.sp, fontWeight = FontWeight(700), color = ink),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun BatteryBar(level: Int, threshold: Int, c: Palette) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(c.runTrack)
    ) {
        val fill = (level.coerceIn(0, 100) / 100f)
        Box(
            Modifier
                .fillMaxHeight()
                .width(maxWidth * fill)
                .clip(RoundedCornerShape(999.dp))
                .background(c.runNum)
        )
        // Where the alert kicks in
        Box(
            Modifier
                .offset(x = maxWidth * (threshold / 100f) - 1.dp)
                .width(2.dp)
                .fillMaxHeight()
                .background(c.runInk.copy(alpha = 0.45f))
        )
    }
}

@Composable
private fun Toggle(on: Boolean, c: Palette, onChange: (Boolean) -> Unit) {
    Box(
        Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) c.pb else c.stroke)
            .clickable { onChange(!on) }
            .padding(4.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (on) c.pi else c.bg)
        )
    }
}

private fun ago(time: Long): String {
    if (time <= 0L) return "never"
    val min = ((System.currentTimeMillis() - time) / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> "just now"
        min < 60 -> "$min min ago"
        min < 60 * 24 -> "${min / 60} h ago"
        else -> "${min / (60 * 24)} days ago"
    }
}
