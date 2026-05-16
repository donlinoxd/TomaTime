package com.pomodoro.app.ui.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pomodoro.app.timer.TimerState
import com.pomodoro.app.ui.theme.*
import com.pomodoro.shared.data.model.SessionType
import com.pomodoro.shared.data.model.Task
import java.util.Calendar

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val timerState by viewModel.timerState.collectAsState()
    val activeTasks by viewModel.activeTasks.collectAsState()
    val pomodorosToday by viewModel.pomodorosToday.collectAsState()
    val todayInterruptions by viewModel.todayInterruptions.collectAsState()
    val selectedTaskId by viewModel.selectedTaskId.collectAsState()
    val focusDurationSeconds by viewModel.focusDurationSeconds.collectAsState()

    val isRunning = timerState is TimerState.Running
    val isPaused  = timerState is TimerState.Paused

    val sessionType = when (timerState) {
        is TimerState.Running -> (timerState as TimerState.Running).sessionType
        is TimerState.Paused  -> (timerState as TimerState.Paused).sessionType
        else -> null
    }

    val headerGradient = when (sessionType) {
        SessionType.SHORT_BREAK, SessionType.LONG_BREAK ->
            Brush.verticalGradient(listOf(Color(0xFF2E7D32), Color(0xFF388E3C)))
        else ->
            Brush.verticalGradient(listOf(Tomato800, Tomato700))
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        // ── Header ──────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerGradient)
                .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 32.dp)
        ) {
            Column {
                Text(
                    text = greeting(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = sessionLabel(timerState),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Pomodoro count badge top-right
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$pomodorosToday today",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ── Timer Card ──────────────────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .offset(y = (-24).dp),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Session type pill
                val pillColor = when (sessionType) {
                    SessionType.FOCUS -> Tomato50
                    SessionType.SHORT_BREAK -> Color(0xFFE8F5E9)
                    SessionType.LONG_BREAK  -> Color(0xFFE8F5E9)
                    null -> Tomato50
                }
                val pillText = when (sessionType) {
                    SessionType.FOCUS -> "Focus Session"
                    SessionType.SHORT_BREAK -> "Short Break"
                    SessionType.LONG_BREAK  -> "Long Break"
                    null -> if (timerState is TimerState.Finished) "Well done!" else "Ready to focus"
                }
                val pillTextColor = when (sessionType) {
                    SessionType.FOCUS, null -> Tomato700
                    else -> BreakGreen
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = pillColor
                ) {
                    Text(
                        text = pillText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = pillTextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Timer circle
                TimerCircle(timerState = timerState, sessionType = sessionType, idleDurationSeconds = focusDurationSeconds)

                Spacer(Modifier.height(28.dp))

                // Controls
                TimerControls(
                    timerState = timerState,
                    onStart = { viewModel.startTimer() },
                    onPause = { viewModel.pauseTimer() },
                    onResume = { viewModel.resumeTimer() },
                    onSkip = { viewModel.skipSession() },
                    onStop = { viewModel.stopTimer() },
                    onInterruption = { viewModel.logInterruption() }
                )
            }
        }

        // ── Today's Stats ────────────────────────────────────────────────────
        Column(modifier = Modifier.padding(horizontal = 20.dp).offset(y = (-12).dp)) {
            Text(
                text = "Today's Progress",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Timer,
                    label = "Sessions",
                    value = "$pomodorosToday",
                    accent = Tomato500
                )
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.FiberManualRecord,
                    label = "Interruptions",
                    value = "$todayInterruptions",
                    accent = AmberWarn
                )
                StatMiniCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Star,
                    label = "Score",
                    value = "${(pomodorosToday * 100).coerceAtMost(999)}",
                    accent = Color(0xFF7B1FA2)
                )
            }
        }

        // ── Task Selector ────────────────────────────────────────────────────
        if (activeTasks.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Working on",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        TaskPill(
                            label = "Free Focus",
                            isSelected = selectedTaskId == null,
                            onClick = { viewModel.selectTask(null) }
                        )
                    }
                    items(activeTasks) { task ->
                        TaskPill(
                            label = task.title,
                            isSelected = task.id == selectedTaskId,
                            onClick = { viewModel.selectTask(task.id) }
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ── Timer Circle ─────────────────────────────────────────────────────────────

@Composable
private fun TimerCircle(timerState: TimerState, sessionType: SessionType?, idleDurationSeconds: Int) {
    val (timeRemaining, totalTime) = when (timerState) {
        is TimerState.Running -> timerState.timeRemainingSeconds to timerState.totalSeconds
        is TimerState.Paused  -> timerState.timeRemainingSeconds to timerState.totalSeconds
        else -> idleDurationSeconds to idleDurationSeconds
    }
    val isPaused = timerState is TimerState.Paused

    val progress = if (totalTime > 0) timeRemaining.toFloat() / totalTime.toFloat() else 1f
    val minutes = timeRemaining / 60
    val seconds = timeRemaining % 60

    val trackColor = MaterialTheme.colorScheme.outline

    val activeColor = when (sessionType) {
        SessionType.SHORT_BREAK, SessionType.LONG_BREAK -> BreakGreen
        else -> Tomato700
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = if (timerState is TimerState.Running) 1.03f else 1f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "pulse_anim"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset  = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f, sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            // Progress
            drawArc(
                color = activeColor,
                startAngle = -90f, sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%02d:%02d".format(minutes, seconds),
                fontSize = (52 * pulse).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 2.sp
            )
            if (isPaused) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Tomato100
                ) {
                    Text(
                        text = "PAUSED",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Tomato700,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }
    }
}

// ── Controls ─────────────────────────────────────────────────────────────────

@Composable
private fun TimerControls(
    timerState: TimerState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onInterruption: () -> Unit
) {
    when (timerState) {
        is TimerState.Idle, is TimerState.Finished -> {
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Tomato700),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start Focus", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
        is TimerState.Running -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Stop
                OutlinedIconButton(
                    onClick = onStop,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Pause (primary)
                Button(
                    onClick = onPause,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Tomato700)
                ) {
                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pause", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                // Skip
                OutlinedIconButton(
                    onClick = onSkip,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Skip", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Interrupt
                OutlinedIconButton(
                    onClick = onInterruption,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Icon(Icons.Rounded.FiberManualRecord, contentDescription = "Log interruption", tint = AmberWarn)
                }
            }
        }
        is TimerState.Paused -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedIconButton(
                    onClick = onStop,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Tomato700)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resume", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                OutlinedIconButton(
                    onClick = onSkip,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Skip", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ── Stat Mini Card ────────────────────────────────────────────────────────────

@Composable
private fun StatMiniCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── Task Pill ────────────────────────────────────────────────────────────────

@Composable
private fun TaskPill(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = if (isSelected) Tomato700 else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        shadowElevation = if (isSelected) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isSelected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = textColor, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun greeting(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11  -> "Good morning!"
        in 12..16 -> "Good afternoon!"
        in 17..20 -> "Good evening!"
        else      -> "Working late?"
    }
}

private fun sessionLabel(state: TimerState): String = when (state) {
    is TimerState.Running -> when (state.sessionType) {
        SessionType.FOCUS       -> state.taskName?.let { "Working on $it" } ?: "Deep focus mode"
        SessionType.SHORT_BREAK -> "Take a short break"
        SessionType.LONG_BREAK  -> "Enjoy a long break"
    }
    is TimerState.Paused  -> "Session paused"
    is TimerState.Finished -> "Session complete!"
    else -> "What will you focus on?"
}

private val BreakGreen = Color(0xFF2E7D32)
private val AmberWarn  = Color(0xFFF57F17)
private val Tomato700  = Color(0xFFD32F2F)
private val Tomato100  = Color(0xFFFFCDD2)
private val Tomato50   = Color(0xFFFFEBEE)
private val Tomato500  = Color(0xFFE53935)
private val Tomato800  = Color(0xFFC62828)
