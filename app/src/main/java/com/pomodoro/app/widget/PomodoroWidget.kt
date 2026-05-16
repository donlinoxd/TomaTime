package com.pomodoro.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.pomodoro.app.MainActivity
import com.pomodoro.app.PomodoroApp
import com.pomodoro.app.R
import com.pomodoro.app.timer.TimerService

class PomodoroWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetContent(context) }
    }
}

@Composable
private fun WidgetContent(context: Context) {
    val prefs         = currentState<androidx.datastore.preferences.core.Preferences>()
    val timeRemaining = prefs[WidgetStateKeys.TIME_REMAINING] ?: (25 * 60)
    val totalTime     = prefs[WidgetStateKeys.TOTAL_TIME]     ?: (25 * 60)
    val isRunning     = prefs[WidgetStateKeys.IS_RUNNING]     ?: false
    val timerStatus   = prefs[WidgetStateKeys.TIMER_STATUS]   ?: PomodoroApp.TIMER_STATUS_IDLE
    val sessionType   = prefs[WidgetStateKeys.SESSION_TYPE]   ?: "FOCUS"
    val taskName      = prefs[WidgetStateKeys.TASK_NAME]      ?: ""
    val pomodoroCount = prefs[WidgetStateKeys.POMODORO_COUNT] ?: 0

    val minutes  = timeRemaining / 60
    val seconds  = timeRemaining % 60
    val timeText = "%02d:%02d".format(minutes, seconds)
    val progress = if (totalTime > 0) timeRemaining.toFloat() / totalTime.toFloat() else 1f

    val bgColorRes = when (sessionType) {
        "SHORT_BREAK" -> R.color.widget_break_bg
        "LONG_BREAK"  -> R.color.widget_long_break_bg
        else          -> R.color.widget_focus_bg
    }
    val sessionLabel = when (sessionType) {
        "SHORT_BREAK" -> "☕  Short Break"
        "LONG_BREAK"  -> "🌿  Long Break"
        else          -> "🍅  Focus"
    }

    val openAppAction = actionStartActivity(Intent(context, MainActivity::class.java))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(bgColorRes))
            .cornerRadius(20.dp)
            .clickable(openAppAction),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {

            // ── Top row: session label + pomodoro dots ─────────────────────
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sessionLabel,
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_white_mid),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(GlanceModifier.defaultWeight())
                if (pomodoroCount > 0) {
                    Text(
                        text = "●".repeat(pomodoroCount.coerceAtMost(4)),
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_white_mid),
                            fontSize = 8.sp
                        )
                    )
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            // ── Timer ───────────────────────────────────────────────────────
            Text(
                text = timeText,
                style = TextStyle(
                    color = ColorProvider(R.color.widget_white),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            // ── Task name ───────────────────────────────────────────────────
            if (taskName.isNotBlank()) {
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = taskName,
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_white_mid),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    maxLines = 1
                )
            }

            Spacer(GlanceModifier.defaultWeight())

            // ── Progress dots ───────────────────────────────────────────────
            ProgressDots(progress = progress)

            Spacer(GlanceModifier.height(12.dp))

            // ── Controls ────────────────────────────────────────────────────
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (playPauseLabel, playPauseAction) = when (timerStatus) {
                    PomodoroApp.TIMER_STATUS_RUNNING -> "⏸  Pause" to actionStartService(
                        Intent(context, TimerService::class.java)
                            .apply { action = PomodoroApp.ACTION_PAUSE }
                    )
                    PomodoroApp.TIMER_STATUS_PAUSED -> "▶  Resume" to actionStartService(
                        Intent(context, TimerService::class.java)
                            .apply { action = PomodoroApp.ACTION_RESUME }
                    )
                    else -> "▶  Start" to actionStartService(
                        Intent(context, TimerService::class.java)
                            .apply { action = PomodoroApp.ACTION_START }
                    )
                }

                WidgetButton(
                    text = playPauseLabel,
                    isPrimary = true,
                    action = playPauseAction
                )

                Spacer(GlanceModifier.width(8.dp))

                WidgetButton(
                    text = "⏭  Skip",
                    isPrimary = false,
                    action = actionStartService(
                        Intent(context, TimerService::class.java)
                            .apply { action = PomodoroApp.ACTION_SKIP }
                    )
                )

                Spacer(GlanceModifier.defaultWeight())

                WidgetRoundButton(
                    text = "■",
                    action = actionStartService(
                        Intent(context, TimerService::class.java)
                            .apply { action = PomodoroApp.ACTION_STOP }
                    )
                )
            }
        }
    }
}

// ── Progress dots (10 segments) ───────────────────────────────────────────────

@Composable
private fun ProgressDots(progress: Float) {
    val total  = 10
    val filled = (progress * total).toInt().coerceIn(0, total)
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val colorRes = if (i < filled) R.color.widget_white else R.color.widget_white_low
            Box(
                modifier = GlanceModifier
                    .width(16.dp)
                    .height(4.dp)
                    .background(ColorProvider(colorRes))
                    .cornerRadius(2.dp)
            ) {}
            if (i < total - 1) Spacer(GlanceModifier.width(3.dp))
        }
    }
}

// ── Button components ─────────────────────────────────────────────────────────

@Composable
private fun WidgetButton(
    text: String,
    isPrimary: Boolean,
    action: androidx.glance.action.Action
) {
    val bgRes = if (isPrimary) R.color.widget_white_low else R.color.widget_white_verylow
    Box(
        modifier = GlanceModifier
            .background(ColorProvider(bgRes))
            .cornerRadius(20.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(R.color.widget_white),
                fontSize = 12.sp,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
private fun WidgetRoundButton(
    text: String,
    action: androidx.glance.action.Action
) {
    Box(
        modifier = GlanceModifier
            .size(34.dp)
            .background(ColorProvider(R.color.widget_white_verylow))
            .cornerRadius(17.dp)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(R.color.widget_white_mid),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
