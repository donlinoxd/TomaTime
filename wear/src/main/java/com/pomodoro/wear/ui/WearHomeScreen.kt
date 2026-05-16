package com.pomodoro.wear.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import androidx.wear.compose.material.*
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.Wearable
import com.pomodoro.wear.data.WearDataClient
import com.pomodoro.wear.data.WearTimerState
import com.pomodoro.wear.ui.theme.WearPomodoroBlue
import com.pomodoro.wear.ui.theme.WearPomodoroGreen
import com.pomodoro.wear.ui.theme.WearPomodoroRed
import kotlinx.coroutines.tasks.await

@Composable
fun WearHomeScreen(context: Context) {
    val timerState by WearDataClient.timerState.collectAsState()

    WearTimerDisplay(
        state = timerState,
        onPlayPause = {
            val cmd = when {
                timerState.isRunning -> WearDataClient.CMD_PAUSE
                timerState.isPaused  -> WearDataClient.CMD_RESUME
                else                 -> WearDataClient.CMD_START  // IDLE or FINISHED
            }
            sendCommandToPhone(context, cmd)
        },
        onSkip = { sendCommandToPhone(context, WearDataClient.CMD_SKIP) },
        onStop = { sendCommandToPhone(context, WearDataClient.CMD_STOP) }
    )
}

@Composable
private fun WearTimerDisplay(
    state: WearTimerState,
    onPlayPause: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit
) {
    val minutes = state.timeRemainingSeconds / 60
    val seconds = state.timeRemainingSeconds % 60

    val sessionColor = when (state.sessionType) {
        "FOCUS" -> WearPomodoroRed
        "SHORT_BREAK" -> WearPomodoroGreen
        "LONG_BREAK" -> WearPomodoroBlue
        else -> WearPomodoroRed
    }

    val sessionLabel = when (state.sessionType) {
        "FOCUS" -> "Focus"
        "SHORT_BREAK" -> "Short Break"
        "LONG_BREAK" -> "Long Break"
        else -> "Focus"
    }

    Scaffold(
        timeText = {
            TimeText()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = sessionLabel,
                color = sessionColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "%02d:%02d".format(minutes, seconds),
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            if (state.taskName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.taskName,
                    color = Color(0xFFAAAAAA),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "🍅 ${state.pomodoroCount}",
                color = Color.White,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stop — only show when active
                if (!state.isIdle) {
                    Button(
                        onClick = onStop,
                        modifier = Modifier.size(32.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = Color(0xFF333333)
                        )
                    ) {
                        Text(text = "■", color = Color.White, fontSize = 12.sp)
                    }
                }

                // Play / Pause / Resume / Start
                Button(
                    onClick = onPlayPause,
                    modifier = Modifier.size(44.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = sessionColor)
                ) {
                    val label = when {
                        state.isRunning -> "⏸"
                        state.isPaused  -> "▶"
                        else            -> "▶"
                    }
                    Text(text = label, color = Color.White, fontSize = 18.sp)
                }

                // Skip — only show when active
                if (!state.isIdle) {
                    Button(
                        onClick = onSkip,
                        modifier = Modifier.size(32.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = Color(0xFF333333)
                        )
                    ) {
                        Text(text = "⏭", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun sendCommandToPhone(context: Context, command: String) {
    val messageClient = Wearable.getMessageClient(context)
    val nodeClient = Wearable.getNodeClient(context)

    nodeClient.connectedNodes.addOnSuccessListener { nodes ->
        nodes.forEach { node ->
            messageClient.sendMessage(
                node.id,
                WearDataClient.PATH_COMMAND,
                command.toByteArray()
            )
        }
    }
}
