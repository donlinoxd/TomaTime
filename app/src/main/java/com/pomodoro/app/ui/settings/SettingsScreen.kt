package com.pomodoro.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

private val Tomato700 = Color(0xFFD32F2F)
private val Tomato800 = Color(0xFFC62828)
private val Tomato50  = Color(0xFFFFEBEE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val hasDndPermission = viewModel.hasDndPermission()

    var showWorkEndTimePicker by remember { mutableStateOf(false) }
    var showPeakHoursPicker   by remember { mutableStateOf(false) }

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
                        "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Customize your focus experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Timer section
        item {
            SettingsSection(
                title = "Timer Durations",
                icon = Icons.Rounded.Timer
            ) {
                DurationRow(
                    label = "Focus Session",
                    description = "Length of each focus block",
                    value = settings.focusDurationMinutes,
                    unit = "min",
                    range = 5..90,
                    step = 5,
                    onDecrease = { viewModel.setFocusDuration(settings.focusDurationMinutes - 5) },
                    onIncrease = { viewModel.setFocusDuration(settings.focusDurationMinutes + 5) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                DurationRow(
                    label = "Short Break",
                    description = "Rest between focus sessions",
                    value = settings.shortBreakMinutes,
                    unit = "min",
                    range = 1..30,
                    step = 1,
                    onDecrease = { viewModel.setShortBreak(settings.shortBreakMinutes - 1) },
                    onIncrease = { viewModel.setShortBreak(settings.shortBreakMinutes + 1) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                DurationRow(
                    label = "Long Break",
                    description = "Extended rest every 4 sessions",
                    value = settings.longBreakMinutes,
                    unit = "min",
                    range = 5..60,
                    step = 5,
                    onDecrease = { viewModel.setLongBreak(settings.longBreakMinutes - 5) },
                    onIncrease = { viewModel.setLongBreak(settings.longBreakMinutes + 5) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                DurationRow(
                    label = "Long Break Interval",
                    description = "Sessions before a long break",
                    value = settings.longBreakInterval,
                    unit = "sessions",
                    range = 2..8,
                    step = 1,
                    onDecrease = { viewModel.setLongBreakInterval(settings.longBreakInterval - 1) },
                    onIncrease = { viewModel.setLongBreakInterval(settings.longBreakInterval + 1) }
                )
            }
        }

        // Automation section
        item {
            SettingsSection(
                title = "Automation",
                icon = Icons.Rounded.AutoMode
            ) {
                ToggleRow(
                    label = "Auto-start Breaks",
                    description = "Start breaks automatically when focus ends",
                    checked = settings.autoStartBreaks,
                    onCheckedChange = { viewModel.setAutoStartBreaks(it) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ToggleRow(
                    label = "Auto-start Focus",
                    description = "Resume focus automatically after a break",
                    checked = settings.autoStartPomodoros,
                    onCheckedChange = { viewModel.setAutoStartPomodoros(it) }
                )
            }
        }

        // Focus & Boundaries
        item {
            SettingsSection(
                title = "Focus & Boundaries",
                icon = Icons.Rounded.WorkspacePremium
            ) {
                ToggleRow(
                    label = "Do Not Disturb",
                    description = if (hasDndPermission)
                        "Silence notifications during focus sessions"
                    else
                        "Tap to grant permission",
                    checked = settings.dndEnabled && hasDndPermission,
                    onCheckedChange = {
                        if (!hasDndPermission) viewModel.openDndSettings()
                        else viewModel.setDndEnabled(it)
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ToggleRow(
                    label = "Work Boundary Alert",
                    description = "Warn when you're still working past your end time",
                    checked = settings.workBoundaryEnabled,
                    onCheckedChange = { viewModel.setWorkBoundaryEnabled(it) }
                )
                if (settings.workBoundaryEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    TappableRow(
                        label = "Work End Time",
                        value = "%02d:%02d".format(settings.workEndHour, settings.workEndMinute),
                        onClick = { showWorkEndTimePicker = true }
                    )
                }
            }
        }

        // Peak Hours
        item {
            SettingsSection(
                title = "Peak Hours",
                icon = Icons.Rounded.TrendingUp
            ) {
                TappableRow(
                    label = "Peak Focus Window",
                    value = "${settings.peakStartHour}:00 – ${settings.peakEndHour}:00",
                    onClick = { showPeakHoursPicker = true }
                )
            }
        }
    }

    if (showWorkEndTimePicker) {
        TimeDialog(
            title = "Work End Time",
            initialHour = settings.workEndHour,
            initialMinute = settings.workEndMinute,
            onConfirm = { h, m -> viewModel.setWorkEndTime(h, m); showWorkEndTimePicker = false },
            onDismiss = { showWorkEndTimePicker = false }
        )
    }

    if (showPeakHoursPicker) {
        PeakHoursDialog(
            initialStart = settings.peakStartHour,
            initialEnd = settings.peakEndHour,
            onConfirm = { s, e -> viewModel.setPeakHours(s, e); showPeakHoursPicker = false },
            onDismiss = { showPeakHoursPicker = false }
        )
    }
}

// ── Section wrapper ────────────────────────────────────────────────────────────

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Tomato50),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Tomato700, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Tomato700
            )
        }
        Card(
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

// ── Row types ──────────────────────────────────────────────────────────────────

@Composable
private fun DurationRow(
    label: String,
    description: String,
    value: Int,
    unit: String,
    range: IntRange,
    step: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onDecrease, enabled = value > range.first, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Surface(shape = RoundedCornerShape(10.dp), color = Tomato50) {
                Text(
                    "$value $unit",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Tomato700
                )
            }
            IconButton(onClick = onIncrease, enabled = value < range.last, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Tomato700
            )
        )
    }
}

@Composable
private fun TappableRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = Tomato700)) {
            Text(value, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

// ── Dialogs ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour, initialMinute, true)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { TimePicker(state = state) },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour, state.minute) },
                colors = ButtonDefaults.buttonColors(containerColor = Tomato700),
                shape = RoundedCornerShape(12.dp)
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PeakHoursDialog(
    initialStart: Int,
    initialEnd: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var startHour by remember { mutableIntStateOf(initialStart) }
    var endHour   by remember { mutableIntStateOf(initialEnd) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Peak Focus Hours", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("When are you most productive?", style = MaterialTheme.typography.bodyMedium)
                HourPickerRow(label = "Start", hour = startHour,
                    onDecrease = { startHour = (startHour - 1).coerceAtLeast(0) },
                    onIncrease = { startHour = (startHour + 1).coerceAtMost(endHour - 1) }
                )
                HourPickerRow(label = "End", hour = endHour,
                    onDecrease = { endHour = (endHour - 1).coerceAtLeast(startHour + 1) },
                    onIncrease = { endHour = (endHour + 1).coerceAtMost(23) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(startHour, endHour) },
                colors = ButtonDefaults.buttonColors(containerColor = Tomato700),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun HourPickerRow(label: String, hour: Int, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(52.dp))
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onDecrease, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Surface(shape = RoundedCornerShape(10.dp), color = Tomato50) {
            Text(
                "%02d:00".format(hour),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Tomato700
            )
        }
        IconButton(onClick = onIncrease, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}
