package com.pomodoro.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pomodoro.app.ui.theme.*
import com.pomodoro.shared.data.model.Session
import com.pomodoro.shared.data.model.SessionStatus
import com.pomodoro.shared.data.model.SessionType
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val weeklyData = viewModel.getWeeklyData()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Tomato800, Tomato700)))
                    .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 32.dp)
            ) {
                Column {
                    Text(
                        "Statistics",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your focus patterns & trends",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Focus Score hero card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-24).dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(Tomato700, Tomato500))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            "Today's Focus Score",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${uiState.todayStats.focusScore}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Tomato700
                            )
                            Text(
                                " pts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Today stats grid
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp).offset(y = (-10).dp)) {
                SectionTitle("Today", Icons.Rounded.Today)
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Timer,
                        label = "Focus Time",
                        value = "${uiState.todayStats.focusMinutes}",
                        unit = "min",
                        accent = Tomato700
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.CheckCircle,
                        label = "Sessions",
                        value = "${uiState.todayStats.completedSessions}",
                        unit = "done",
                        accent = Color(0xFF2E7D32)
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Warning,
                        label = "Interruptions",
                        value = "${uiState.todayStats.interruptions}",
                        unit = "logged",
                        accent = Color(0xFFF57F17)
                    )
                }
            }
        }

        // Weekly chart
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SectionTitle("This Week", Icons.Rounded.DateRange)
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    WeeklyStatPill(
                        modifier = Modifier.weight(1f),
                        label = "Focus",
                        value = "${uiState.weeklyFocusMinutes} min"
                    )
                    WeeklyStatPill(
                        modifier = Modifier.weight(1f),
                        label = "Sessions",
                        value = "${uiState.weeklyCompletedSessions} total"
                    )
                }
                WeeklyBarChart(data = weeklyData)
            }
        }

        // Recent sessions
        if (uiState.recentSessions.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    SectionTitle("Recent Sessions", Icons.Rounded.History)
                }
            }
            items(uiState.recentSessions) { session ->
                SessionRow(session = session)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Tomato700, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Column {
                Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WeeklyStatPill(modifier: Modifier, label: String, value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Tomato50)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Tomato700)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Tomato700)
        }
    }
}

@Composable
private fun WeeklyBarChart(data: List<Pair<String, Int>>) {
    val maxValue = (data.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Daily focus (minutes)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                data.forEach { (day, minutes) ->
                    val fraction = (minutes.toFloat() / maxValue.toFloat()).coerceAtLeast(0.04f)
                    val isToday = day == data.lastOrNull()?.first
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 5.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(
                                modifier = Modifier.fillMaxWidth().fillMaxHeight(fraction)
                            ) {
                                drawRoundRect(
                                    brush = if (isToday)
                                        Brush.verticalGradient(listOf(Tomato500, Tomato700))
                                    else Brush.verticalGradient(
                                        listOf(Color(0xFFEF9A9A), Color(0xFFFFCDD2))
                                    ),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            day,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) Tomato700 else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(session: Session) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val (icon, label, accent) = when (session.type) {
        SessionType.FOCUS       -> Triple(Icons.Rounded.Timer, "Focus", Tomato700)
        SessionType.SHORT_BREAK -> Triple(Icons.Rounded.Coffee, "Short Break", Color(0xFF2E7D32))
        SessionType.LONG_BREAK  -> Triple(Icons.Rounded.SelfImprovement, "Long Break", Color(0xFF2E7D32))
    }
    val statusColor = when (session.status) {
        SessionStatus.COMPLETED   -> Color(0xFF2E7D32)
        SessionStatus.INTERRUPTED -> Color(0xFFF57F17)
        SessionStatus.SKIPPED     -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                "${session.durationSeconds / 60} min · ${session.status.name.lowercase().replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.bodySmall,
                color = statusColor
            )
        }
        Text(
            timeFormat.format(Date(session.startTime)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val Tomato700 = Color(0xFFD32F2F)
private val Tomato800 = Color(0xFFC62828)
private val Tomato500 = Color(0xFFE53935)
private val Tomato50  = Color(0xFFFFEBEE)
