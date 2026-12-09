// app/src/main/java/com/klutz/phonelauncher/ui/ClockBlock.kt
// The big time + date block at the top of the home screen (4 icons wide, 2 rows tall).
// Text auto-shrinks to fit, so it never clips even when the phone's font size is turned up.

package com.klutz.phonelauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClockBlock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now = rememberCurrentTime()

    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    val time = SimpleDateFormat(if (is24Hour) "H:mm" else "h:mm", locale).format(Date(now))
    val amPm = if (is24Hour) null else SimpleDateFormat("a", locale).format(Date(now))
    // Locale-aware long date, e.g. "Tuesday, 9 December" or "Tuesday, December 9".
    val date = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(Date(now))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(LauncherDimens.ClockHeight)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().weight(0.68f), contentAlignment = Alignment.Center) {
            BasicText(
                text = buildAnnotatedString {
                    append(time)
                    if (amPm != null) withStyle(SpanStyle(fontSize = 0.32.em, fontWeight = FontWeight.Medium)) { append(" $amPm") }
                },
                style = TextStyle(color = LauncherColors.Text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 132.sp),
            )
        }
        Box(Modifier.fillMaxWidth().weight(0.32f), contentAlignment = Alignment.Center) {
            BasicText(
                text = date,
                style = TextStyle(color = LauncherColors.SubtleText, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 34.sp),
            )
        }
    }
}

/**
 * Current time in millis, refreshed every minute by the system's TIME_TICK broadcast and on every resume.
 * A delay() loop would stall while the phone sleeps and show a stale time on wake-up.
 */
@Composable
private fun rememberCurrentTime(): Long {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { now = System.currentTimeMillis() }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return now
}
